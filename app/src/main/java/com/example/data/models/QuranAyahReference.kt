package com.example.data.models

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

@Serializable(with = QuranAyahReferenceSerializer::class)
data class QuranAyahReference(
    val start: Int = 0,
    val end: Int? = null
) {
    fun isValid(): Boolean = start > 0 && (end == null || end >= start)
}

class QuranAyahReferenceSerializer : KSerializer<QuranAyahReference> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("QuranAyahReference", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): QuranAyahReference {
        val jsonDecoder = decoder as? JsonDecoder
            ?: return QuranAyahReference(0, null)
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonNull) {
            return QuranAyahReference(0, null)
        }
        if (element is JsonPrimitive) {
            if (element.isString) {
                val content = element.content.trim()
                if (content.isEmpty()) return QuranAyahReference(0, null)
                val parts = content.split("-")
                if (parts.size == 1) {
                    val value = parts[0].trim().toIntOrNull()
                    if (value == null || value <= 0) return QuranAyahReference(0, null)
                    return QuranAyahReference(value, null)
                }
                if (parts.size == 2) {
                    val start = parts[0].trim().toIntOrNull()
                    val end = parts[1].trim().toIntOrNull()
                    if (start == null || end == null || start <= 0 || end <= 0 || end < start) {
                        return QuranAyahReference(0, null)
                    }
                    if (start == end) return QuranAyahReference(start, null)
                    return QuranAyahReference(start, end)
                }
                return QuranAyahReference(0, null)
            }
            val intValue = element.content.toIntOrNull()
            if (intValue == null || intValue < 0) return QuranAyahReference(0, null)
            return QuranAyahReference(intValue, null)
        }
        return QuranAyahReference(0, null)
    }

    override fun serialize(encoder: Encoder, value: QuranAyahReference) {
        val jsonEncoder = encoder as? JsonEncoder
        if (jsonEncoder != null) {
            if (value.end == null) {
                jsonEncoder.encodeJsonElement(JsonPrimitive(value.start))
            } else {
                jsonEncoder.encodeJsonElement(JsonPrimitive("${value.start}-${value.end}"))
            }
        } else {
            if (value.end == null) encoder.encodeInt(value.start) else encoder.encodeString("${value.start}-${value.end}")
        }
    }
}

fun QuranAyahReference.toDisplayString(): String =
    if (!isValid()) "Ajeti ?" else if (end == null) "Ajeti $start" else "Ajeti $start-$end"