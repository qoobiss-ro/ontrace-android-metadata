package com.qoobiss.ontraceexampleapp.result

import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * AES-CBC decrypt for `validation/identity/result` bodies.
 * Key = UTF-8 of the result decryption key; IV = 16 zero bytes; PKCS7 padding.
 */
class DecryptResponseUseCase(
	private val decryptionKey: String,
) {
	val hasKey: Boolean get() = decryptionKey.isNotEmpty()

	fun call(inputText: String): String? {
		val encrypted = runCatching {
			Base64.getDecoder().decode(inputText.trim())
		}.getOrNull() ?: return null
		if (encrypted.isEmpty()) return null

		return runCatching {
			val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
			val keyBytes = decryptionKey.toByteArray(Charsets.UTF_8)
			cipher.init(
				Cipher.DECRYPT_MODE,
				SecretKeySpec(keyBytes, "AES"),
				IvParameterSpec(ByteArray(16)),
			)
			val decrypted = cipher.doFinal(encrypted)
			String(decrypted, Charsets.UTF_8)
		}.getOrNull()
	}

	companion object {
		/** Drop any prefix before the first `{`. */
		fun extractJsonPart(decrypted: String): String? {
			val index = decrypted.indexOf('{')
			if (index < 0) return null
			return decrypted.substring(index)
		}
	}
}
