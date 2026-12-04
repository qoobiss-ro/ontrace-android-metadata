package com.qoobiss.ontraceexampleapp.result.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/*
 * The numbers and flags of the report, read without failing the whole result when one of them is not the documented
 * type: a value that cannot be read becomes null and the screen shows the rest.
 */

/** A whole number from a JSON number or numeric string; a fraction (`87.5`) is rounded. Anything else is null. */
object FlexibleIntSerializer : KSerializer<Int?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("FlexibleInt", PrimitiveKind.INT)

    override fun deserialize(decoder: Decoder): Int? {
        val primitive = decoder.jsonPrimitiveOrNull() ?: return null
        primitive.longOrNull?.let { return it.takeIf { v -> v in INT_RANGE }?.toInt() }
        val number = primitive.contentOrNull?.trim()?.toDoubleOrNull() ?: return null
        return number.takeIf { it.isFinite() && it.roundToLong() in INT_RANGE }?.roundToInt()
    }

    override fun serialize(encoder: Encoder, value: Int?) = encoder.encodeFlexible(value?.let { JsonPrimitive(it) })
}

/** A JSON number or numeric string; anything else is null. */
object FlexibleDoubleSerializer : KSerializer<Double?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("FlexibleDouble", PrimitiveKind.DOUBLE)

    override fun deserialize(decoder: Decoder): Double? =
        decoder.jsonPrimitiveOrNull()?.contentOrNull?.trim()?.toDoubleOrNull()?.takeIf { it.isFinite() }

    override fun serialize(encoder: Encoder, value: Double?) = encoder.encodeFlexible(value?.let { JsonPrimitive(it) })
}

/** A JSON boolean, or its string / number forms (`"true"`, `1`); anything else is null. */
object FlexibleBooleanSerializer : KSerializer<Boolean?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("FlexibleBoolean", PrimitiveKind.BOOLEAN)

    override fun deserialize(decoder: Decoder): Boolean? {
        val primitive = decoder.jsonPrimitiveOrNull() ?: return null
        primitive.booleanOrNull?.let { return it }
        return when (primitive.contentOrNull?.trim()?.lowercase()) {
            "true", "1", "yes" -> true
            "false", "0", "no" -> false
            else -> null
        }
    }

    override fun serialize(encoder: Encoder, value: Boolean?) = encoder.encodeFlexible(value?.let { JsonPrimitive(it) })
}

private val INT_RANGE = Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()

/** The value as a JSON primitive; null for JSON null, an object or an array. */
private fun Decoder.jsonPrimitiveOrNull(): JsonPrimitive? {
    val jsonDecoder = this as? JsonDecoder
        ?: throw IllegalStateException("The flexible serializers read JSON only")
    return jsonDecoder.decodeJsonElement().let { it as? JsonPrimitive }?.takeIf { it !is JsonNull }
}

private fun Encoder.encodeFlexible(value: JsonElement?) {
    val jsonEncoder = this as? JsonEncoder
        ?: throw IllegalStateException("The flexible serializers write JSON only")
    jsonEncoder.encodeJsonElement(value ?: JsonNull)
}
