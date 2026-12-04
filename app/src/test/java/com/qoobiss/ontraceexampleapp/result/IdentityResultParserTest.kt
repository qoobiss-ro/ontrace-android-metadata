package com.qoobiss.ontraceexampleapp.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

class IdentityResultParserTest {

	private val key = "0123456789abcdef0123456789abcdef"
	private val otherKey = "fedcba9876543210fedcba9876543210"
	private val plain = """{"order":{"status":"Processed"},"outcome":{"overall":"passed"}}"""

	private fun parser(decryptionKey: String = key) =
		IdentityResultParser(DecryptResponseUseCase(decryptionKey))

	private fun encrypted(text: String, withKey: String = key): String {
		val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
		cipher.init(
			Cipher.ENCRYPT_MODE,
			SecretKeySpec(withKey.toByteArray(Charsets.UTF_8), "AES"),
			IvParameterSpec(ByteArray(16)),
		)
		return Base64.getEncoder().encodeToString(cipher.doFinal(text.toByteArray(Charsets.UTF_8)))
	}

	private fun failure(body: String, decryptionKey: String = key): IOException =
		assertThrows(IOException::class.java) { parser(decryptionKey).parse(body) }

	@Test
	fun plainJsonIsReadWithoutAKey() {
		val response = parser(decryptionKey = "").parse("  $plain\n")

		assertEquals("Processed", response.orderStatus)
		assertEquals("passed", response.overallOutcome)
	}

	@Test
	fun encryptedBodyIsDecryptedThenRead() {
		val response = parser().parse(encrypted(plain))

		assertEquals("Processed", response.orderStatus)
		assertEquals("passed", response.overallOutcome)
	}

	@Test
	fun decryptedJsonStartsAtTheFirstBrace() {
		val response = parser().parse(encrypted("0123456789abcdef$plain"))

		assertEquals("Processed", response.orderStatus)
	}

	@Test
	fun encryptedBodyWithoutAKeyNamesTheMissingSecret() {
		val error = failure(encrypted(plain), decryptionKey = "")

		assertTrue(error.message!!.contains("ONTRACE_DEMO_RESULT_DECRYPTION_KEY"))
	}

	@Test
	fun bodyEncryptedWithAnotherKeyIsADecryptionFailure() {
		assertEquals("Could not decrypt result body", failure(encrypted(plain, withKey = otherKey)).message)
	}

	@Test
	fun pascalCaseRunningPayloadIsAccepted() {
		val body =
			"""{"Report":{},"Order":{"Id":"35bac4d2-4521-48ee-a077-828673972fac","Status":"Running"},"Session":{}}"""

		val response = parser(decryptionKey = "").parse(body)

		assertEquals("Running", response.orderStatus)
		assertEquals("35bac4d2-4521-48ee-a077-828673972fac", response.order?.id)
	}

	@Test
	fun jsonThatIsNotAResultIsRejected() {
		val error = failure("""{"error":"order not found"}""")

		assertEquals("No order, report or outcome in the result JSON", error.message)
		assertFalse(error.message!!.contains("decrypt"))
	}
}
