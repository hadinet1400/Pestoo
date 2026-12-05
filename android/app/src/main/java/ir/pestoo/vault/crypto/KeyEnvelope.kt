package ir.pestoo.vault.crypto

import android.util.Base64
import org.json.JSONObject

/**
 * The key hierarchy.
 *
 *   passcode ──PBKDF2──► key ──unwraps──► data key ──► files
 *   recovery code ─────────────────────► (same data key, second wrap)
 *
 * Files are encrypted with the data key, not with the passcode-derived key.
 * That is what makes a passcode change instant: only two small wrapped copies
 * are rewritten, never the files themselves.
 */
data class KeyEnvelope(
    val iterations: Int,
    val salt: ByteArray,
    val wrappedDataKey: ByteArray,
    val wrappedRecoveryKey: ByteArray,
) {
    fun toJson(): String = JSONObject().apply {
        put("version", 1)
        put("iterations", iterations)
        put("salt", salt.b64())
        put("wrappedDataKey", wrappedDataKey.b64())
        put("wrappedRecoveryKey", wrappedRecoveryKey.b64())
    }.toString()

    companion object {
        private const val WRAP_AAD = "pestoo:v1:data-key"
        private const val RECOVERY_AAD = "pestoo:v1:data-key:recovery"

        fun fromJson(raw: String): KeyEnvelope {
            val json = JSONObject(raw)
            return KeyEnvelope(
                iterations = json.getInt("iterations"),
                salt = json.getString("salt").unB64(),
                wrappedDataKey = json.getString("wrappedDataKey").unB64(),
                wrappedRecoveryKey = json.getString("wrappedRecoveryKey").unB64(),
            )
        }

        fun create(passcode: String, recoveryCode: String): Pair<KeyEnvelope, ByteArray> {
            val dataKey = Crypto.randomBytes(32)
            val envelope = wrap(dataKey, passcode, recoveryCode)
            return envelope to dataKey
        }

        fun wrap(dataKey: ByteArray, passcode: String, recoveryCode: String): KeyEnvelope {
            val salt = Crypto.randomBytes(Crypto.SALT_BYTES)
            val passKey = Crypto.deriveKey(passcode, salt)
            val recKey = Crypto.deriveKey(Crypto.normalizeRecoveryCode(recoveryCode), salt)
            try {
                return KeyEnvelope(
                    iterations = Crypto.ITERATIONS,
                    salt = salt,
                    wrappedDataKey = Crypto.encrypt(dataKey, passKey, WRAP_AAD.toByteArray()),
                    wrappedRecoveryKey = Crypto.encrypt(dataKey, recKey, RECOVERY_AAD.toByteArray()),
                )
            } finally {
                Crypto.wipe(passKey)
                Crypto.wipe(recKey)
            }
        }

        /**
         * Re-wraps the data key with a new passcode, keeping the existing salt
         * and the existing recovery wrap untouched.
         *
         * The previous implementation called wrap(), which generated a fresh
         * salt; the recovery key is derived from that salt, so changing a
         * passcode silently invalidated the recovery code on the user's paper.
         */
        fun withNewPasscode(
            envelope: KeyEnvelope,
            dataKey: ByteArray,
            newPasscode: String,
        ): KeyEnvelope {
            val passKey = Crypto.deriveKey(newPasscode, envelope.salt, envelope.iterations)
            try {
                return envelope.copy(
                    wrappedDataKey = Crypto.encrypt(dataKey, passKey, WRAP_AAD.toByteArray()),
                )
            } finally {
                Crypto.wipe(passKey)
            }
        }

        /** Same salt and same passcode, brand new recovery code. */
        fun withNewRecoveryCode(
            envelope: KeyEnvelope,
            dataKey: ByteArray,
            passcode: String,
            newRecoveryCode: String,
        ): KeyEnvelope {
            val passKey = Crypto.deriveKey(passcode, envelope.salt, envelope.iterations)
            val recKey = Crypto.deriveKey(
                Crypto.normalizeRecoveryCode(newRecoveryCode),
                envelope.salt,
                envelope.iterations,
            )
            try {
                return envelope.copy(
                    wrappedDataKey = Crypto.encrypt(dataKey, passKey, WRAP_AAD.toByteArray()),
                    wrappedRecoveryKey = Crypto.encrypt(
                        dataKey,
                        recKey,
                        RECOVERY_AAD.toByteArray(),
                    ),
                )
            } finally {
                Crypto.wipe(passKey)
                Crypto.wipe(recKey)
            }
        }

        fun unwrap(envelope: KeyEnvelope, passcode: String): ByteArray {
            val key = Crypto.deriveKey(passcode, envelope.salt, envelope.iterations)
            try {
                return Crypto.decrypt(envelope.wrappedDataKey, key, WRAP_AAD.toByteArray())
            } finally {
                Crypto.wipe(key)
            }
        }

        fun unwrapWithRecovery(envelope: KeyEnvelope, recoveryCode: String): ByteArray {
            val key = Crypto.deriveKey(
                Crypto.normalizeRecoveryCode(recoveryCode),
                envelope.salt,
                envelope.iterations,
            )
            try {
                return Crypto.decrypt(envelope.wrappedRecoveryKey, key, RECOVERY_AAD.toByteArray())
            } finally {
                Crypto.wipe(key)
            }
        }
    }
}

internal fun ByteArray.b64(): String = Base64.encodeToString(this, Base64.NO_WRAP)

internal fun String.unB64(): ByteArray = Base64.decode(this, Base64.NO_WRAP)
