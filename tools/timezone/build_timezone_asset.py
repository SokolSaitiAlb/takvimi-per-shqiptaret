#!/usr/bin/env python3
"""
Build-time generator for the bundled coordinate -> IANA timezone dataset.

Source data
-----------
evansiroky/timezone-boundary-builder, release 2026f
    assets: timezones.geojson.zip  (land zones, "comprehensive" variant)
    https://github.com/evansiroky/timezone-boundary-builder/releases/tag/2026f

Licence
-------
The timezone-boundary-builder *code* is MIT licensed. The *output data* is
licensed under the Open Data Commons Open Database License (ODbL-1.0), which
requires attribution. The generated asset in this repository is a derived
database and is therefore distributed under ODbL-1.0 as well. See
app/src/main/assets/timezone/NOTICE.txt for the required attribution.

What this script does
---------------------
1. Reads the timezone-boundary-builder GeoJSON.
2. Simplifies every polygon ring with Douglas-Peucker (epsilon in degrees).
3. Quantises coordinates to a 1/1000 degree grid.
4. Writes a compact little-endian binary asset with a per-zone bounding box
   index, so the Android runtime can decode it without any geometry library.

Asset layout
------------
  magic      : 4 bytes  "TZTZ"
  version    : uint32
  zoneCount  : uint32
  gridScale  : uint32   (coordinates are stored in 1/gridScale degrees)
  zone table : zoneCount entries, 28 bytes each
                nameOffset uint32 | nameLen uint16
                bboxMinLat int32  | bboxMinLon int32
                bboxMaxLat int32  | bboxMaxLon int32
                polyOffset uint32 | polyCount uint16
  name blob  : UTF-8 zone identifiers
  ring blob  : polygons -> varint ringCount -> rings -> varint vertexCount ->
               interleaved zig-zag varint deltas (lon, lat)

Usage
-----
  python3 build_timezone_asset.py <combined.json> <out.tzbin> [epsilon]
"""
import json
import struct
import sys

GRID_SCALE = 1000  # 0.001 degree quantisation (~110 m)


def douglas_peucker(points, epsilon):
    """Iterative Douglas-Peucker simplification of a list of (x, y) points."""
    count = len(points)
    if count < 3:
        return points
    keep = [False] * count
    keep[0] = keep[count - 1] = True
    stack = [(0, count - 1)]
    epsilon_squared = epsilon * epsilon
    while stack:
        first, last = stack.pop()
        if last <= first + 1:
            continue
        ax, ay = points[first]
        bx, by = points[last]
        dx = bx - ax
        dy = by - ay
        denominator = dx * dx + dy * dy
        best = -1.0
        best_index = -1
        for index in range(first + 1, last):
            px, py = points[index]
            if denominator == 0.0:
                distance = (px - ax) ** 2 + (py - ay) ** 2
            else:
                t = ((px - ax) * dx + (py - ay) * dy) / denominator
                t = max(0.0, min(1.0, t))
                ex = ax + t * dx - px
                ey = ay + t * dy - py
                distance = ex * ex + ey * ey
            if distance > best:
                best = distance
                best_index = index
        if best > epsilon_squared:
            keep[best_index] = True
            stack.append((first, best_index))
            stack.append((best_index, last))
    return [points[index] for index in range(count) if keep[index]]


def quantise(value):
    return int(round(value * GRID_SCALE))


def zigzag(value):
    return (value << 1) ^ (value >> 31) if value >= 0 else ((-value) << 1) - 1


def write_varint(buffer, value):
    while True:
        byte = value & 0x7F
        value >>= 7
        if value:
            buffer.append(byte | 0x80)
        else:
            buffer.append(byte)
            return


def simplify_ring(ring, epsilon):
    """ring is [[lon, lat], ...]. Returns simplified points or None."""
    if len(ring) < 4:
        return None
    if ring[0] == ring[-1]:
        ring = ring[:-1]
    if len(ring) < 3:
        return None
    simplified = douglas_peucker([(p[0], p[1]) for p in ring], epsilon)
    if len(simplified) < 3:
        return None
    return simplified + [simplified[0]]


def main():
    source = sys.argv[1]
    output = sys.argv[2]
    epsilon = float(sys.argv[3]) if len(sys.argv) > 3 else 0.002

    with open(source, "r", encoding="utf-8") as handle:
        data = json.load(handle)

    zones = []
    name_blob = bytearray()
    polygon_blob = bytearray()

    for feature in data["features"]:
        tzid = feature["properties"]["tzid"]
        geometry = feature["geometry"]
        if geometry is None:
            continue
        if geometry["type"] == "Polygon":
            polygons = [geometry["coordinates"]]
        elif geometry["type"] == "MultiPolygon":
            polygons = geometry["coordinates"]
        else:
            continue

        encoded_polygons = []
        for polygon in polygons:
            rings = []
            for ring in polygon:
                simplified = simplify_ring(ring, epsilon)
                if simplified is not None:
                    rings.append(simplified)
            if rings:
                encoded_polygons.append(rings)
        if not encoded_polygons:
            continue

        name_offset = len(name_blob)
        encoded_name = tzid.encode("utf-8")
        name_blob.extend(encoded_name)

        polygon_offset = len(polygon_blob)
        min_lat = 1e9
        max_lat = -1e9
        min_lon = 1e9
        max_lon = -1e9
        for rings in encoded_polygons:
            buffer = bytearray()
            write_varint(buffer, len(rings))
            for simplified in rings:
                write_varint(buffer, len(simplified))
                previous_x = 0
                previous_y = 0
                for x, y in simplified:
                    quantised_x = quantise(x)
                    quantised_y = quantise(y)
                    write_varint(buffer, zigzag(quantised_x - previous_x))
                    write_varint(buffer, zigzag(quantised_y - previous_y))
                    previous_x = quantised_x
                    previous_y = quantised_y
                    min_lon = min(min_lon, x)
                    max_lon = max(max_lon, x)
                    min_lat = min(min_lat, y)
                    max_lat = max(max_lat, y)
            polygon_blob.extend(buffer)

        zones.append(
            (
                name_offset,
                len(encoded_name),
                quantise(min_lat),
                quantise(min_lon),
                quantise(max_lat),
                quantise(max_lon),
                polygon_offset,
                len(encoded_polygons),
            )
        )

    header = bytearray()
    header.extend(b"TZTZ")
    header.extend(struct.pack("<III", 1, len(zones), GRID_SCALE))

    table = bytearray()
    for zone in zones:
        table.extend(struct.pack("<IHiiiiIH", *zone))

    raw = bytes(header) + bytes(table) + bytes(name_blob) + bytes(polygon_blob)
    with open(output, "wb") as handle:
        handle.write(raw)

    print("zones          :", len(zones))
    print("raw asset bytes:", len(raw))


if __name__ == "__main__":
    main()
