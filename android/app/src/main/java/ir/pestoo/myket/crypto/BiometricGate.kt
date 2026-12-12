package ir.pestoo.myket.crypto

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Fingerprint unlock without ever storing the passcode.
 *
 * The vault data key is encrypted with an AES key that lives inside the
 * Android Keystore and is flagged as requiring user authentication. The
 * ciphertext is useless on its own: decrypting it is only possible through a
 * BiometricPrompt that the OS itself gates. Disabling biometric, or enrolling
 * a new fingerprint, invalidates the key and the app falls back to the
 * passcode — which is still the only real key.
 */
class BiometricGate(private val context: Context) {

    private val prefs = context.getSharedPreferences("pestoo.biometric", Context.MODE_PRIVATE)

    fun isAvailable(): Boolean =
        BiometricManager.from(context)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS

    fun isEnrolled(): Boolean = prefs.contains(KEY_BLOB) && prefs.contains(KEY_IV)

    fun forget() {
        prefs.edit().clear().apply()
        runCatching {
            val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
            if (store.containsAlias(ALIAS)) store.deleteEntry(ALIAS)
        }
    }

    /** Cipher primed for encryption; pass it to BiometricPrompt as a CryptoObject. */
    fun encryptionCipher(): Cipher =
        Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.ENCRYPT_MODE, secretKey())
        }

    /** Stored IV + ciphertext, plus a cipher primed for decryption. */
    fun decryptionRequest(): Pair<Cipher, ByteArray>? {
        val iv = prefs.getString(KEY_IV, null)?.let(::decode) ?: return null
        val blob = prefs.getString(KEY_BLOB, null)?.let(::decode) ?: return null
        // Enrolling a new fingerprint invalidates the keystore key and init
        // throws. That is expected, not a crash: the caller falls back to the
        // passcode and drops the stale entry.
        val cipher = runCatching {
            Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
            }
        }.getOrNull() ?: return null
        return cipher to blob
    }

    fun store(cipher: Cipher, plaintext: ByteArray) {
        val encrypted = cipher.doFinal(plaintext)
        val iv = cipher.iv ?: return
        prefs.edit()
            .putString(KEY_IV, encode(iv))
            .putString(KEY_BLOB, encode(encrypted))
            .apply()
    }

    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (store.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setUserAuthenticationRequired(true)
                .setInvalidatedByBiometricEnrollment(true)
                .build(),
        )
        return generator.generateKey()
    }

    companion object {
        private const val PROVIDER = "AndroidKeyStore"
        private const val ALIAS = "pestoo.biometric.key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val KEY_IV = "iv"
        private const val KEY_BLOB = "blob"

        /**
         * Closing the prompt is not a failure worth a toast; a real error
         * (lockout, sensor unavailable) still is.
         */
        private fun cancelOrError(errorCode: Int, errString: CharSequence): String = when (errorCode) {
            BiometricPrompt.ERROR_USER_CANCELED,
            BiometricPrompt.ERROR_NEGATIVE_BUTTON,
            BiometricPrompt.ERROR_CANCELED,
            -> "CANCEL"

            else -> errString.toString()
        }

        private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
        private fun decode(text: String) = Base64.decode(text, Base64.NO_WRAP)

        /**
         * Enrolment: creates the Keystore key and authorises an encryption
         * cipher through the system prompt. The returned cipher can be used
         * exactly once, right after success, to wrap the live data key.
         */
        fun enroll(
            activity: FragmentActivity,
            gate: BiometricGate,
            title: String,
            negative: String,
            onCipher: (Cipher) -> Unit,
            onFailure: (String) -> Unit,
        ) {
            val cipher = runCatching { gate.encryptionCipher() }.getOrNull()
            if (cipher == null) {
                onFailure("KEY_UNAVAILABLE")
                return
            }
            val prompt = BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(activity),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        val authorised = result.cryptoObject?.cipher
                        if (authorised == null) onFailure("NO_CIPHER") else onCipher(authorised)
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        onFailure(cancelOrError(errorCode, errString))
                    }
                },
            )
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setNegativeButtonText(negative)
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .setConfirmationRequired(false)
                .build()
            prompt.authenticate(info, BiometricPrompt.CryptoObject(cipher))
        }

        /**
         * Runs the system prompt. The success callback receives the decrypted
         * data key, or nothing if the user cancelled or the key was invalidated.
         */
        fun authenticate(
            activity: FragmentActivity,
            gate: BiometricGate,
            title: String,
            negative: String,
            onKey: (ByteArray) -> Unit,
            onFailure: (String) -> Unit,
        ) {
            val request = gate.decryptionRequest()
            if (request == null) {
                // Stored blob present but unusable means the key was
                // invalidated, which needs a different message than "not set up".
                onFailure(if (gate.isEnrolled()) "BIOMETRIC_INVALID" else "NOT_ENROLLED")
                return
            }
            val (cipher, blob) = request
            val prompt = BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(activity),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        val unlockedCipher = result.cryptoObject?.cipher
                        if (unlockedCipher == null) {
                            onFailure("NO_CIPHER")
                            return
                        }
                        val key = runCatching { unlockedCipher.doFinal(blob) }.getOrNull()
                        if (key == null) onFailure("DECRYPT_FAILED") else onKey(key)
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        onFailure(cancelOrError(errorCode, errString))
                    }
                },
            )
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setNegativeButtonText(negative)
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .setConfirmationRequired(false)
                .build()
            prompt.authenticate(info, BiometricPrompt.CryptoObject(cipher))
        }
    }
}
