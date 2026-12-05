package ir.pestoo.vault.data

import ir.pestoo.vault.crypto.Crypto
import ir.pestoo.vault.crypto.DecryptingInputStream
import ir.pestoo.vault.crypto.EncryptingOutputStream
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import javax.crypto.Cipher

/**
 * Offline transfer of a single file.
 *
 * A file leaves the vault as a `.pestoo` package locked with a passphrase the
 * sender chooses, so it can travel over any messenger. The recipient opens the
 * package inside Pestoo with that passphrase.
 *
 * Package layout:
 *   "PESTOO1"       7 bytes, magic + format version
 *   headerLength    4 bytes, big-endian
 *   header          JSON: name, mime, salt, iterations
 *   iv              12 bytes
 *   ciphertext      AES-256-GCM of the original bytes, tag at the end
 */
object TransferPackage {

    private val MAGIC = "PESTOO1".toByteArray(Charsets.US_ASCII)
    private val AAD = "pestoo:v1:transfer".toByteArray()
    private const val MAX_HEADER = 64 * 1024
    const val EXTENSION = "pestoo"
    const val MIME = "application/x-pestoo"

    fun isPackage(name: String?): Boolean =
        name != null && name.endsWith(".$EXTENSION", ignoreCase = true)

    /** Writes the package for [file] into [out]. */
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
            // Two layers: the vault blob is decrypted, then re-encrypted with
            // the transfer passphrase, streaming through memory in 64 kB chunks.
            val encrypting = EncryptingOutputStream(out, cipher)
            repository.copyDecryptedTo(file, encrypting)
            encrypting.close()
            out.flush()
        } finally {
            Crypto.wipe(exportKey)
        }
    }

    /**
     * Reads a package and stores its content in the vault.
     *
     * A wrong passphrase fails at the end of the stream when the tag is checked,
     * so the partially written blob is deleted instead of being kept.
     */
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
        if (headerLength <= 0 || headerLength > MAX_HEADER) throw IOException("BAD_HEADER")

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
            val plain = DecryptingInputStream(input, decryptCipher)
            repository.storeFromStream(plain, name, mime, folderId)
        } catch (error: Exception) {
            // Wrong passphrase and a corrupted package are indistinguishable.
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
}

/**
 * Writes a package into the share cache and returns it.
 *
 * The name is sanitised and always ends in `.pestoo`, so the receiving app
 * shows a recognisable file and Pestoo can pick it up again.
 */
fun VaultRepository.exportToCache(file: VaultFile, passphrase: String, cacheDir: File): File {
    val base = file.name.substringBeforeLast('.').ifBlank { "file" }
        .replace(Regex("[^\\p{L}\\p{N}._ -]"), "_")
        .take(60)
    var target = File(cacheDir, "$base.${TransferPackage.EXTENSION}")
    var counter = 1
    while (target.exists()) {
        target = File(cacheDir, "$base ($counter).${TransferPackage.EXTENSION}")
        counter += 1
    }
    target.parentFile?.mkdirs()
    FileOutputStream(target).use { out ->
        TransferPackage.export(this, file, passphrase, out)
    }
    return target
}

/** Reads a picked or shared `.pestoo` document into the vault. */
fun VaultRepository.importFrom(
    input: InputStream,
    passphrase: String,
    folderId: String?,
): VaultFile = TransferPackage.import(this, input, passphrase, folderId)
