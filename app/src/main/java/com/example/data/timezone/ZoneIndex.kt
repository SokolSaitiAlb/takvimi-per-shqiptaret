package com.example.data.timezone

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap

/**
 * Decoded index of the bundled timezone boundary polygons.
 *
 * The zone table is parsed eagerly (it is small); the polygon geometry is decoded
 * lazily per zone, so a lookup only pays for the candidates it actually tests.
 */
internal class ZoneIndex private constructor(
    private val bytes: ByteArray,
    private val zoneCount: Int,
    private val gridScale: Int,
    private val zoneTableOffset: Int,
    private val nameBlobOffset: Int,
    private val polygonBlobOffset: Int
) {

    private data class ZoneEntry(
        val nameOffset: Int,
        val nameLength: Int,
        val minLatitude: Int,
        val minLongitude: Int,
        val maxLatitude: Int,
        val maxLongitude: Int,
        val polygonOffset: Int,
        val polygonCount: Int
    )

    /** Lazily decoded rings of one zone, grouped per polygon. */
    private class ZoneGeometry(val polygons: List<List<IntArray>>)

    private val decodedGeometry = ConcurrentHashMap<Int, ZoneGeometry>()

    /**
     * Finds the zone identifier whose polygons contain the position, or `null` when
     * the position lies outside every known zone (open sea, invalid input).
     */
    fun findZone(latitude: Double, longitude: Double): String? {
        val quantisedLatitude = Math.round(latitude * gridScale).toInt()
        val quantisedLongitude = Math.round(longitude * gridScale).toInt()

        for (zoneIndex in 0 until zoneCount) {
            val entry = readEntry(zoneIndex)
            if (quantisedLatitude < entry.minLatitude || quantisedLatitude > entry.maxLatitude) continue
            if (quantisedLongitude < entry.minLongitude || quantisedLongitude > entry.maxLongitude) continue

            val geometry = geometryFor(zoneIndex)
            for (polygon in geometry.polygons) {
                if (polygon.isEmpty()) continue
                if (!pointInRing(quantisedLongitude, quantisedLatitude, polygon[0])) continue
                var insideHole = false
                for (holeIndex in 1 until polygon.size) {
                    if (pointInRing(quantisedLongitude, quantisedLatitude, polygon[holeIndex])) {
                        insideHole = true
                        break
                    }
                }
                if (!insideHole) return zoneName(entry)
            }
        }
        return null
    }

    private fun zoneName(entry: ZoneEntry): String {
        val start = nameBlobOffset + entry.nameOffset
        return String(bytes, start, entry.nameLength, Charsets.UTF_8)
    }

    private fun readEntry(zoneIndex: Int): ZoneEntry {
        val offset = zoneTableOffset + zoneIndex * ZONE_ENTRY_BYTES
        val buffer = ByteBuffer.wrap(bytes, offset, ZONE_ENTRY_BYTES).order(ByteOrder.LITTLE_ENDIAN)
        return ZoneEntry(
            nameOffset = buffer.int,
            nameLength = buffer.short.toInt() and 0xFFFF,
            minLatitude = buffer.int,
            minLongitude = buffer.int,
            maxLatitude = buffer.int,
            maxLongitude = buffer.int,
            polygonOffset = buffer.int,
            polygonCount = buffer.short.toInt() and 0xFFFF
        )
    }

    private fun geometryFor(zoneIndex: Int): ZoneGeometry {
        decodedGeometry[zoneIndex]?.let { return it }

        val entry = readEntry(zoneIndex)
        val cursor = Cursor(bytes, polygonBlobOffset + entry.polygonOffset)
        val polygons = ArrayList<List<IntArray>>(entry.polygonCount)

        repeat(entry.polygonCount) {
            val ringCount = cursor.readVarInt()
            val rings = ArrayList<IntArray>(ringCount)
            repeat(ringCount) {
                val vertexCount = cursor.readVarInt()
                val vertices = IntArray(vertexCount * 2)
                var x = 0
                var y = 0
                for (vertex in 0 until vertexCount) {
                    x += unZigZag(cursor.readVarInt())
                    y += unZigZag(cursor.readVarInt())
                    vertices[vertex * 2] = x
                    vertices[vertex * 2 + 1] = y
                }
                rings.add(vertices)
            }
            polygons.add(rings)
        }

        val geometry = ZoneGeometry(polygons)
        decodedGeometry[zoneIndex] = geometry
        return geometry
    }

    private fun unZigZag(value: Int): Int = (value ushr 1) xor -(value and 1)

    /** Even-odd ray casting test on a closed ring of interleaved x/y pairs. */
    private fun pointInRing(x: Int, y: Int, ring: IntArray): Boolean {
        val vertexCount = ring.size / 2
        if (vertexCount < 3) return false

        var inside = false
        var j = vertexCount - 1
        for (i in 0 until vertexCount) {
            val xi = ring[i * 2]
            val yi = ring[i * 2 + 1]
            val xj = ring[j * 2]
            val yj = ring[j * 2 + 1]
            if ((yi > y) != (yj > y)) {
                val crossing = (xj - xi).toDouble() * (y - yi) / (yj - yi) + xi
                if (x < crossing) inside = !inside
            }
            j = i
        }
        return inside
    }

    /** Sequential reader over the polygon blob. */
    private class Cursor(private val bytes: ByteArray, private var position: Int) {
        fun readVarInt(): Int {
            var result = 0
            var shift = 0
            while (true) {
                val byte = bytes[position++].toInt() and 0xFF
                result = result or ((byte and 0x7F) shl shift)
                if (byte and 0x80 == 0) break
                shift += 7
            }
            return result
        }
    }

    companion object {
        private const val MAGIC = 0x5A545A54 // "TZTZ" little endian
        private const val VERSION = 1
        private const val HEADER_BYTES = 16
        private const val ZONE_ENTRY_BYTES = 28

        fun parse(bytes: ByteArray): ZoneIndex {
            require(bytes.size >= HEADER_BYTES) { "Timezone asset is truncated" }
            val header = ByteBuffer.wrap(bytes, 0, HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN)
            val magic = header.int
            require(magic == MAGIC) { "Unexpected timezone asset magic" }
            val version = header.int
            require(version == VERSION) { "Unsupported timezone asset version $version" }
            val zoneCount = header.int
            val gridScale = header.int
            require(gridScale > 0) { "Invalid timezone asset grid scale" }
            require(zoneCount >= 0) { "Invalid timezone zone count" }

            val zoneTableOffset = HEADER_BYTES
            val nameBlobOffset = zoneTableOffset + zoneCount * ZONE_ENTRY_BYTES
            require(nameBlobOffset <= bytes.size) { "Timezone asset is truncated" }

            // The name blob length is the sum of all name lengths; the polygon blob
            // starts right after it.
            var nameLengthSum = 0
            val tableBuffer = ByteBuffer.wrap(bytes, zoneTableOffset, zoneCount * ZONE_ENTRY_BYTES)
                .order(ByteOrder.LITTLE_ENDIAN)
            for (index in 0 until zoneCount) {
                tableBuffer.int // name offset
                nameLengthSum += tableBuffer.short.toInt() and 0xFFFF
                tableBuffer.int // min lat
                tableBuffer.int // min lon
                tableBuffer.int // max lat
                tableBuffer.int // max lon
                tableBuffer.int // polygon offset
                tableBuffer.short // polygon count
            }

            return ZoneIndex(
                bytes = bytes,
                zoneCount = zoneCount,
                gridScale = gridScale,
                zoneTableOffset = zoneTableOffset,
                nameBlobOffset = nameBlobOffset,
                polygonBlobOffset = nameBlobOffset + nameLengthSum
            )
        }
    }
}
