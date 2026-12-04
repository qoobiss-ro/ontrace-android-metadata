package com.qoobiss.ontraceexampleapp.result

import com.qoobiss.ontraceexampleapp.result.model.ValidationResponse
import kotlinx.serialization.json.Json
import java.io.IOException

/**
 * Reads the body of `validation/identity/result`: plain JSON when it starts with `{`,
 * otherwise Base64 of the AES-CBC report.
 */
class IdentityResultParser(
	private val decryptResponseUseCase: DecryptResponseUseCase,
) {
	private val json = Json {
		ignoreUnknownKeys = true
		isLenient = true
		coerceInputValues = true
	}

	fun parse(body: String): ValidationResponse {
		val trimmed = body.trim()
		if (trimmed.startsWith("{")) return decode(trimmed, what = "result JSON")

		if (!decryptResponseUseCase.hasKey) {
			throw IOException(
				"Result decryption key is empty. Set ONTRACE_DEMO_RESULT_DECRYPTION_KEY_PROD in local.properties and rebuild.",
			)
		}
		val decrypted = decryptResponseUseCase.call(trimmed)
			?: throw IOException("Could not decrypt result body")
		val jsonPart = DecryptResponseUseCase.extractJsonPart(decrypted)
			?: throw IOException("Decrypted result has no JSON object")
		return decode(jsonPart, what = "decrypted result JSON")
	}

	private fun decode(text: String, what: String): ValidationResponse {
		val response = try {
			json.decodeFromString(ValidationResponse.serializer(), text)
		} catch (e: IllegalArgumentException) {
			val reason = e.message?.substringBefore("\nJSON input")?.trim().orEmpty()
			throw IOException("Could not decode $what: $reason", e)
		}
		if (response.order == null && response.report == null && response.outcome == null) {
			throw IOException("No order, report or outcome in the $what")
		}
		return response
	}
}
