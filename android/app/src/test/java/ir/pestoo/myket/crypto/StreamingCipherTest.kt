package ir.pestoo.myket.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.crypto.Cipher

/**
 * The transfer package depends on these two wrappers, so they are tested on
 * their own: round-trip, wrong key detection and truncation.
 */
class StreamingCipherTest {

    private val key = Crypto.randomBytes(32)
    private val aad = "test:aad".toByteArray()

    private fun roundTrip(payload: ByteArray, keyForEncrypt: ByteArray = key): ByteArray {
        val iv = Crypto.randomBytes(Crypto.IV_BYTES)
        val out = ByteArrayOutputStream()
        val enc = Crypto.cipher(Cipher.ENCRYPT_MODE, keyForEncrypt, iv, aad)
        EncryptingOutputStream(out, enc).use { it.write(payload) }

        val dec = Crypto.cipher(Cipher.DECRYPT_MODE, key, iv, aad)
        return DecryptingInputStream(ByteArrayInputStream(out.toByteArray()), dec).use { it.readBytes() }
    }

    @Test
    fun `round-trips a small payload`() {
        val payload = "سلام دنیا".toByteArray()
        assertArrayEquals(payload, roundTrip(payload))
    }

    @Test
    fun `round-trips a payload larger than one buffer`() {
        val payload = Crypto.randomBytes(300_000)
        assertArrayEquals(payload, roundTrip(payload))
    }

    @Test
    fun `round-trips an empty payload`() {
        assertArrayEquals(ByteArray(0), roundTrip(ByteArray(0)))
    }

    @Test
    fun `wrong key fails instead of returning partial data`() {
        val payload = Crypto.randomBytes(200_000)
        val iv = Crypto.randomBytes(Crypto.IV_BYTES)
        val out = ByteArrayOutputStream()
        EncryptingOutputStream(
            out,
            Crypto.cipher(Cipher.ENCRYPT_MODE, key, iv, aad),
        ).use { it.write(payload) }

        val wrongKey = Crypto.randomBytes(32)
        val dec = Crypto.cipher(Cipher.DECRYPT_MODE, wrongKey, iv, aad)
        val stream = DecryptingInputStream(ByteArrayInputStream(out.toByteArray()), dec)

        var threw = false
        try {
            stream.use { it.readBytes() }
        } catch (_: IOException) {
            threw = true
        }
        assertTrue("wrong key must raise, not silently truncate", threw)
    }

    @Test
    fun `tampered ciphertext is rejected`() {
        val payload = Crypto.randomBytes(1000)
        val iv = Crypto.randomBytes(Crypto.IV_BYTES)
        val out = ByteArrayOutputStream()
        EncryptingOutputStream(
            out,
            Crypto.cipher(Cipher.ENCRYPT_MODE, key, iv, aad),
        ).use { it.write(payload) }

        val bytes = out.toByteArray()
        bytes[bytes.size - 1] = (bytes[bytes.size - 1].toInt() xor 0xFF).toByte()

        val dec = Crypto.cipher(Cipher.DECRYPT_MODE, key, iv, aad)
        var threw = false
        try {
            DecryptingInputStream(ByteArrayInputStream(bytes), dec).use { it.readBytes() }
        } catch (_: IOException) {
            threw = true
        }
        assertTrue(threw)
    }

    @Test
    fun `gzip then encrypt round-trips and actually shrinks text`() {
        // Highly compressible payload, like a text document or chat export.
        val payload = "پستو ".repeat(20_000).toByteArray()
        val iv = Crypto.randomBytes(Crypto.IV_BYTES)

        val out = ByteArrayOutputStream()
        val enc = EncryptingOutputStream(
            out,
            Crypto.cipher(Cipher.ENCRYPT_MODE, key, iv, aad),
        )
        java.util.zip.GZIPOutputStream(enc, 64 * 1024).use { it.write(payload) }
        enc.close()

        assertTrue(
            "compressed package should be far smaller than the original",
            out.size() < payload.size / 10,
        )

        val dec = Crypto.cipher(Cipher.DECRYPT_MODE, key, iv, aad)
        val plain = DecryptingInputStream(ByteArrayInputStream(out.toByteArray()), dec)
        val restored = java.util.zip.GZIPInputStream(plain).use { it.readBytes() }
        assertArrayEquals(payload, restored)
    }

    @Test
    fun `single byte reads match bulk reads`() {
        val payload = "abcdef".toByteArray()
        val iv = Crypto.randomBytes(Crypto.IV_BYTES)
        val out = ByteArrayOutputStream()
        EncryptingOutputStream(
            out,
            Crypto.cipher(Cipher.ENCRYPT_MODE, key, iv, aad),
        ).use { it.write(payload) }

        val dec = Crypto.cipher(Cipher.DECRYPT_MODE, key, iv, aad)
        DecryptingInputStream(ByteArrayInputStream(out.toByteArray()), dec).use { stream ->
            val collected = StringBuilder()
            while (true) {
                val value = stream.read()
                if (value < 0) break
                collected.append(value.toChar())
            }
            assertEquals("abcdef", collected.toString())
        }
    }
}
