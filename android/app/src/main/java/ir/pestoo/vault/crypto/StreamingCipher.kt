package ir.pestoo.vault.crypto

import java.io.IOException
import java.io.InputStream
import javax.crypto.Cipher

/**
 * Streaming AES-GCM decryption that actually verifies the tag.
 *
 * Android's CipherInputStream has a long-standing problem: when the GCM tag
 * does not match it can simply end the stream instead of throwing, so a wrong
 * passphrase produced a truncated "successful" file. This wrapper feeds the
 * cipher manually and calls doFinal() at the end, which is the only point where
 * the authentication tag is checked. A mismatch therefore surfaces as an
 * IOException and the caller can discard the partial output.
 */
class DecryptingInputStream(
    private val source: InputStream,
    private val cipher: Cipher,
) : InputStream() {

    private var pending: ByteArray = ByteArray(0)
    private var pendingOffset = 0
    private var finished = false

    override fun read(): Int {
        val buffer = ByteArray(1)
        val count = read(buffer, 0, 1)
        return if (count <= 0) -1 else buffer[0].toInt() and 0xFF
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (len == 0) return 0
        while (pendingOffset >= pending.size) {
            if (finished) return -1
            if (!fill()) return -1
        }
        val count = minOf(len, pending.size - pendingOffset)
        System.arraycopy(pending, pendingOffset, b, off, count)
        pendingOffset += count
        return count
    }

    /** Pulls the next chunk from the source and runs it through the cipher. */
    private fun fill(): Boolean {
        val buffer = ByteArray(BUFFER_SIZE)
        val read = source.read(buffer)
        if (read <= 0) {
            // End of input: this is where a bad tag is detected.
            finished = true
            pending = try {
                cipher.doFinal()
            } catch (error: Exception) {
                throw IOException("DECRYPT_FAILED", error)
            }
            pendingOffset = 0
            return pending.isNotEmpty()
        }
        pending = cipher.update(buffer, 0, read) ?: ByteArray(0)
        pendingOffset = 0
        return true
    }

    override fun close() {
        source.close()
    }

    private companion object {
        const val BUFFER_SIZE = 64 * 1024
    }
}

/**
 * Streaming AES-GCM encryption that finalises the tag explicitly.
 *
 * Same reasoning as [DecryptingInputStream]: writing through CipherOutputStream
 * relies on close() being called at exactly the right moment, which is easy to
 * get wrong when the caller also owns the stream.
 */
class EncryptingOutputStream(
    private val target: java.io.OutputStream,
    private val cipher: Cipher,
) : java.io.OutputStream() {

    private var closed = false

    override fun write(b: Int) {
        write(byteArrayOf(b.toByte()), 0, 1)
    }

    override fun write(b: ByteArray, off: Int, len: Int) {
        val chunk = cipher.update(b, off, len) ?: return
        if (chunk.isNotEmpty()) target.write(chunk)
    }

    override fun flush() {
        target.flush()
    }

    /** Writes the final block and the authentication tag. */
    override fun close() {
        if (closed) return
        closed = true
        val tail = cipher.doFinal()
        if (tail.isNotEmpty()) target.write(tail)
        target.flush()
    }
}
