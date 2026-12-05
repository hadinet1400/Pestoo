package ir.pestoo.vault.data

import ir.pestoo.vault.crypto.Crypto
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream

/**
 * Offline transfer of a single file.
 *
 * The idea: a file leaves the vault as a `.pestoo` package that is encrypted
 * with a passphrase the sender chooses. That package can travel over any
 * channel — Telegram, Bluetooth, a USB stick — because whoever intercepts it
 * still needs the passphrase, which the sender shares separately.
 *
 * This is deliberately server-free: nothing has to be uploaded anywhere for
 * two users to exchange a file, which keeps the "your data never leaves your
 * phone" promise intact.
 *
 * Package layout:
 *   "PESTOO1"            7-byte magic
 *   headerLength         4 bytes, big-endian
 *   header               JSON: name, mime, salt, iterations
 *   iv                   12 bytes
 *   ciphertext           AES-256-GCM of the original bytes
 */
object TransferPackage {

    private val MAGIC = "PESTOO1".toByteArray(Charsets.US_ASCII)
    private const val BUFFER = 64 * 1024
    private val AAD = "pestoo:v1:transfer".toByteArray()

    fun isPackage(name: String): Boolean = name.endsWith(".pestoo", ignoreCase = true)

    /** Streams the decrypted content straight into an encrypted package. */
    fun export(
        repository: VaultRepository,
        file: VaultFile,
        passphrase: String,
        out: OutputStream,
    ) {
        require(passphrase.length >= 6) { "PASSPHRASE_TOO_SHORT" }
        val salt = Crypto.randomBytes(Crypto.SALT_BYTES)
        val exportKey = Crypto.deriveKey(passphrase, salt)
        try {
            val header = JSONObject().apply {
                put("name", file.name)
                put("mime", file.mime)
                put("salt", android.util.Base64.encodeToString(salt, android.util.Base64.NO_WRAP))
                put("iterations", Crypto.ITERATIONS)
            }.toString().toByteArray(Charsets.UTF_8)

            out.write(MAGIC)
            out.write(intToBytes(header.size))
            out.write(header)

            val iv = Crypto.randomBytes(Crypto.IV_BYTES)
            out.write(iv)

            val cipher = Crypto.cipher(Cipher.ENCRYPT_MODE, exportKey, iv, AAD)
            // CipherOutputStream must be closed to flush the GCM tag, but that
            // would close the caller's stream too — hence the shield wrapper.
            val sink = CipherOutputStream(NonClosingOutputStream(out), cipher)
            repository.copyDecryptedTo(file, sink)
            sink.close()
        } finally {
            Crypto.wipe(exportKey)
        }
    }

    /** Reads a package and stores it in the vault under a fresh id. */
    fun import(
        repository: VaultRepository,
        input: InputStream,
        passphrase: String,
        folderId: String?,
    ): VaultFile {
        val magic = ByteArray(MAGIC.size)
        readFully(input, magic)
        if (!magic.contentEquals(MAGIC)) throw IOException("NOT_A_PACKAGE")

        val lengthBytes = ByteArray(4)
        readFully(input, lengthBytes)
        val headerLength = bytesToInt(lengthBytes)
        if (headerLength <= 0 || headerLength > 64 * 1024) throw IOException("BAD_HEADER")

        val headerBytes = ByteArray(headerLength)
        readFully(input, headerBytes)
        val header = JSONObject(String(headerBytes, Charsets.UTF_8))
        val name = header.optString("name", "file")
        val mime = header.optString("mime", "application/octet-stream")
        val salt = android.util.Base64.decode(
            header.getString("salt"),
            android.util.Base64.NO_WRAP,
        )
        val iterations = header.optInt("iterations", Crypto.ITERATIONS)

        val iv = ByteArray(Crypto.IV_BYTES)
        readFully(input, iv)

        val exportKey = Crypto.deriveKey(passphrase, salt, iterations)
        return try {
            val decryptCipher = Crypto.cipher(Cipher.DECRYPT_MODE, exportKey, iv, AAD)
            val plain = CipherInputStream(input, decryptCipher)
            repository.storeFromStream(plain, name, mime, folderId)
        } catch (error: Exception) {
            // Wrong passphrase and a corrupted package look the same on purpose.
            throw IOException("IMPORT_FAILED", error)
        } finally {
            Crypto.wipe(exportKey)
        }
    }

    private fun intToBytes(value: Int): ByteArray = byteArrayOf(
        (value ushr 24).toByte(),
        (value ushr 16).toByte(),
        (value ushr 8).toByte(),
        value.toByte(),
    )

    private fun bytesToInt(bytes: ByteArray): Int =
        ((bytes[0].toInt() and 0xFF) shl 24) or
            ((bytes[1].toInt() and 0xFF) shl 16) or
            ((bytes[2].toInt() and 0xFF) shl 8) or
            (bytes[3].toInt() and 0xFF)

    private fun readFully(input: InputStream, target: ByteArray) {
        var offset = 0
        while (offset < target.size) {
            val read = input.read(target, offset, target.size - offset)
            if (read <= 0) throw IOException("UNEXPECTED_END")
            offset += read
        }
    }

    private class NonClosingOutputStream(private val inner: OutputStream) : OutputStream() {
        override fun write(b: Int) = inner.write(b)
        override fun write(b: ByteArray, off: Int, len: Int) = inner.write(b, off, len)
        override fun flush() = inner.flush()
        override fun close() = inner.flush()
    }
}

/** Writes a package into the app cache so it can be shared with an Intent. */
fun VaultRepository.exportToCache(file: VaultFile, passphrase: String, cacheDir: File): File {
    val safeName = file.name.substringBeforeLast('.').ifBlank { "file" }
    val target = File(cacheDir, "$safeName.pestoo")
    target.parentFile?.mkdirs()
    FileOutputStream(target).use { out ->
        TransferPackage.export(this, file, passphrase, out)
    }
    return target
}

/** Reads a picked `.pestoo` document straight out of its content Uri. */
fun VaultRepository.importFrom(
    input: InputStream,
    passphrase: String,
    folderId: String?,
): VaultFile = TransferPackage.import(this, input, passphrase, folderId)
