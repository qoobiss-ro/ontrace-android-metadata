package com.qoobiss.ontraceexampleapp.result

import com.qoobiss.ontraceexampleapp.result.model.ValidationResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Partner poll for `GET /api/v2/validation/identity/result?orderId=…`.
 *
 * `POST /token/client` with client id, client secret, and the SDK `requestId` as `orderId`,
 * then `Authorization: Bearer` on the result call.
 */
class IdentityResultRepository(
	private val clientId: String,
	private val clientSecret: String,
	baseUrl: String,
	decryptionKey: String,
	private val httpClient: OkHttpClient = OkHttpClient.Builder()
		.connectTimeout(15, TimeUnit.SECONDS)
		.readTimeout(60, TimeUnit.SECONDS)
		.writeTimeout(20, TimeUnit.SECONDS)
		.build(),
) {
	private val baseUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
	private val json = Json { ignoreUnknownKeys = true }
	private val parser = IdentityResultParser(DecryptResponseUseCase(decryptionKey))

	suspend fun fetchResult(requestId: String): ValidationResponse = withContext(Dispatchers.IO) {
		if (clientId.isBlank() || clientSecret.isBlank()) {
			throw IOException(
				"Client id or secret is empty. Set ONTRACE_DEMO_CLIENT_ID_PROD and " +
					"ONTRACE_DEMO_CLIENT_SECRET_PROD in local.properties and rebuild.",
			)
		}
		val accessToken = mintClientAccessToken(orderId = requestId)
		val urlString = "${baseUrl}validation/identity/result?orderId=$requestId"
		val request = Request.Builder()
			.url(urlString)
			.addHeader("Authorization", "Bearer $accessToken")
			.get()
			.build()

		httpClient.newCall(request).execute().use { response ->
			val body = response.body.string()
			if (!response.isSuccessful) {
				throw IOException("result HTTP ${response.code}: ${body.take(500).ifBlank { "<empty>" }}")
			}
			if (body.isBlank()) {
				throw IOException("Empty response body: http=${response.code}")
			}
			parser.parse(body)
		}
	}

	private fun mintClientAccessToken(orderId: String): String {
		val payload = json.encodeToString(
			ClientTokenRequest.serializer(),
			ClientTokenRequest(
				clientId = clientId,
				clientSecret = clientSecret,
				orderId = orderId,
			),
		)
		val request = Request.Builder()
			.url("${baseUrl}token/client")
			.post(payload.toRequestBody(JSON_MEDIA_TYPE))
			.build()

		httpClient.newCall(request).execute().use { response ->
			val body = response.body.string()
			if (!response.isSuccessful) {
				throw IOException("token/client HTTP ${response.code}: ${body.take(500).ifBlank { "<empty>" }}")
			}
			val token = runCatching {
				json.decodeFromString(ClientTokenResponse.serializer(), body).accessToken
			}.getOrNull()?.trim().orEmpty()
			if (token.isEmpty()) {
				throw IOException("token/client missing access_token: ${body.take(200)}")
			}
			return token
		}
	}

	@Serializable
	private data class ClientTokenRequest(
		val clientId: String,
		val clientSecret: String,
		val orderId: String,
	)

	@Serializable
	private data class ClientTokenResponse(
		@SerialName("access_token") val accessToken: String = "",
	)

	private companion object {
		val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
	}
}
