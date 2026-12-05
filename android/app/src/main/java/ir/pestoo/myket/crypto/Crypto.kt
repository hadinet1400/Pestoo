package ir.pestoo.myket.crypto

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * All cryptography in the app goes through this object.
 *
 * Design notes:
 *  - AES-256-GCM with a 12-byte IV and a 128-bit tag, the standard AEAD shape.
 *  - PBKDF2-HMAC-SHA512 at 310k iterations. Native on API 26+, no extra payload.
 *  - Every ciphertext is bound to a purpose string through AAD, so a blob can
 *    never be replayed as metadata or as another file's content.
 */
object Crypto {

    const val VERSION: Byte = 1
    const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val KEY_BITS = 256
    const val ITERATIONS = 310_000
    const val SALT_BYTES = 16

    private val random = SecureRandom()

    fun randomBytes(size: Int): ByteArray = ByteArray(size).also(random::nextBytes)

    fun deriveKey(passcode: String, salt: ByteArray, iterations: Int = ITERATIONS): ByteArray {
        require(passcode.length >= MIN_PASSCODE) { "PASSCODE_TOO_SHORT" }
        val spec = PBEKeySpec(passcode.toCharArray(), salt, iterations, KEY_BITS)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA512")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }
    }

    /** Cipher primed for either direction, with the AAD already applied. */
    fun cipher(mode: Int, key: ByteArray, iv: ByteArray, aad: ByteArray): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, iv))
            updateAAD(aad)
        }

    /**
     * Envelope layout: [version][iv][ciphertext+tag].
     * The version byte lets a future format change be detected instead of
     * producing a confusing authentication failure.
     */
    fun encrypt(plain: ByteArray, key: ByteArray, aad: ByteArray): ByteArray {
        val iv = randomBytes(IV_BYTES)
        val body = cipher(Cipher.ENCRYPT_MODE, key, iv, aad).doFinal(plain)
        return ByteArray(1 + IV_BYTES + body.size).also { out ->
            out[0] = VERSION
            iv.copyInto(out, 1)
            body.copyInto(out, 1 + IV_BYTES)
        }
    }

    fun decrypt(envelope: ByteArray, key: ByteArray, aad: ByteArray): ByteArray {
        if (envelope.size < 1 + IV_BYTES + 16) throw VaultCryptoException("ENVELOPE_CORRUPT")
        if (envelope[0] != VERSION) throw VaultCryptoException("ENVELOPE_VERSION_UNSUPPORTED")
        val iv = envelope.copyOfRange(1, 1 + IV_BYTES)
        val body = envelope.copyOfRange(1 + IV_BYTES, envelope.size)
        return try {
            cipher(Cipher.DECRYPT_MODE, key, iv, aad).doFinal(body)
        } catch (error: Exception) {
            // Wrong key and tampered data are deliberately indistinguishable.
            throw VaultCryptoException("DECRYPT_FAILED", error)
        }
    }

    /** Base32 without 0/O/1/I so a recovery code can be read aloud and retyped. */
    fun generateRecoveryCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(20) {
            repeat(20) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
    }

    fun normalizeRecoveryCode(input: String): String =
        input.filterNot { it.isWhitespace() || it == '-' }.uppercase()

    fun wipe(bytes: ByteArray?) {
        bytes?.fill(0)
    }

    /**
     * Minimum secret length.
     *
     * This is 4 rather than 6 because a pattern is stored as the string of its
     * dots ("0124"), and a four-dot pattern is legitimate. The stricter
     * six-character rule is enforced in the UI for numeric PINs only, where it
     * actually means something. Keeping the hard limit here at 6 rejected valid
     * patterns during a passcode change, which looked like "the new passcode
     * does not save".
     */
    const val MIN_PASSCODE = 4

    /** Numeric PINs must be longer than the shortest useful pattern. */
    const val MIN_PIN = 6
}

class VaultCryptoException(message: String, cause: Throwable? = null) : Exception(message, cause)
