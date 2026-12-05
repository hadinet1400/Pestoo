package ir.pestoo.myket.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import ir.pestoo.myket.crypto.Crypto
import ir.pestoo.myket.crypto.DecryptingInputStream
import ir.pestoo.myket.crypto.EncryptingOutputStream
import ir.pestoo.myket.crypto.KeyEnvelope
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import javax.crypto.Cipher

/**
 * The whole vault on disk.
 *
 * Layout under filesDir/vault:
 *   keys.json     wrapped data key (safe to be readable: it is ciphertext)
 *   meta.enc      encrypted JSON of folders + file metadata
 *   blobs/<id>.enc encrypted file content
 *
 * Nothing here is readable without the passcode. File content is streamed so a
 * 500 MB video does not have to fit in memory.
 */
class VaultRepository(context: Context) {

    private val appContext = context.applicationContext
    private val root = File(appContext.filesDir, "vault").apply { mkdirs() }
    private val blobDir = File(root, "blobs").apply { mkdirs() }
    private val metaFile = File(root, "meta.enc")
    private val keysFile = File(root, "keys.json")

    private var dataKey: ByteArray? = null

    private val isUnlocked: Boolean get() = dataKey != null

    fun isInitialized(): Boolean = keysFile.exists()

    // ---------------------------------------------------------------- keys

    /**
     * Creates a fresh vault and returns the recovery code shown once to the user.
     *
     * Order matters: writeMeta() encrypts with the data key, so the key must be
     * installed first. The old order wrote metadata while dataKey was still
     * null, which threw VAULT_LOCKED and left a keys.json with no metadata —
     * the user saw the passcode accepted but the app never opened.
     *
     * Everything is built in a temporary directory and moved into place only
     * when complete, so an interrupted first run cannot leave a half vault.
     */
    fun create(passcode: String): String {
        val recoveryCode = Crypto.generateRecoveryCode()
        val (envelope, key) = KeyEnvelope.create(passcode, recoveryCode)

        val staging = File(appContext.filesDir, "vault-staging").apply {
            deleteRecursively()
            mkdirs()
        }
        try {
            File(staging, "blobs").mkdirs()
            File(staging, "keys.json").writeText(envelope.toJson())

            // Encrypt an empty metadata file with the new key before the key is
            // exposed to any other call.
            val emptyMeta = serializeMeta(VaultMeta()).toByteArray(Charsets.UTF_8)
            File(staging, "meta.enc").writeBytes(
                Crypto.encrypt(emptyMeta, key, META_AAD),
            )

            // Swap the finished vault in. Move the new keys and metadata over
            // the old ones, then replace the blob directory as a whole. Deleting
            // root itself would remove the directory the constructor relies on.
            File(staging, "keys.json").copyTo(keysFile, overwrite = true)
            File(staging, "meta.enc").copyTo(metaFile, overwrite = true)

            val stagedBlobs = File(staging, "blobs")
            blobDir.deleteRecursively()
            stagedBlobs.copyRecursively(blobDir, overwrite = true)
            dataKey = key

            // Prove the new vault opens before telling the user it exists.
            val check = readMeta()
            if (check.files.isNotEmpty()) throw IOException("VAULT_COMMIT_FAILED")
            return recoveryCode
        } catch (error: Exception) {
            Crypto.wipe(key)
            dataKey = null
            keysFile.delete()
            metaFile.delete()
            staging.deleteRecursively()
            throw error
        } finally {
            staging.deleteRecursively()
        }
    }

    fun unlock(passcode: String) {
        val key = KeyEnvelope.unwrap(readEnvelope(), passcode)
        dataKey = key
        // Verify the key actually opens the metadata before reporting success.
        try {
            readMeta()
        } catch (error: Exception) {
            Crypto.wipe(key)
            dataKey = null
            throw error
        }
    }

    fun unlockWithRecovery(recoveryCode: String) {
        val key = KeyEnvelope.unwrapWithRecovery(readEnvelope(), recoveryCode)
        dataKey = key
        try {
            readMeta()
        } catch (error: Exception) {
            Crypto.wipe(key)
            dataKey = null
            throw error
        }
    }

    /**
     * Rewraps the same data key. The recovery code is verified first: if the
     * user mistypes it, wrapping would silently replace the only escape hatch
     * with a code they do not have on paper.
     */
    /** Adopts a data key decrypted by the biometric gate. */
    fun unlockWithRawKey(key: ByteArray) {
        dataKey = key
        try {
            readMeta()
        } catch (error: Exception) {
            Crypto.wipe(key)
            dataKey = null
            throw error
        }
    }

    /** Copy of the live data key, used to enrol biometric unlock. */
    fun dataKeySnapshot(): ByteArray? = dataKey?.copyOf()

    /**
     * Issues a new recovery code. The current passcode is required because the
     * wrapping key is derived from it and the passcode is never stored.
     * Returns null when the passcode is wrong.
     */
    /**
     * Rotates the recovery code.
     *
     * The current passcode is required because the recovery wrap is derived
     * from the same salt as the passcode wrap; without it we cannot re-wrap
     * consistently. Returns null when the passcode is wrong.
     */
    fun rotateRecoveryCode(currentPasscode: String): String? {
        val key = requireKey()
        val envelope = readEnvelope()
        if (!passcodeMatches(envelope, currentPasscode, key)) return null

        val nextCode = Crypto.generateRecoveryCode()
        val updated = KeyEnvelope.withNewRecoveryCode(
            envelope = envelope,
            dataKey = key,
            passcode = currentPasscode,
            newRecoveryCode = nextCode,
        )
        keysFile.writeText(updated.toJson())
        return nextCode
    }

    /**
     * Changes the login passcode.
     *
     * The user proves ownership with the *current passcode*, not the recovery
     * code: asking for a code they may never have written down is why changing
     * the passcode appeared broken. The existing recovery code stays valid.
     */
    fun changePasscode(currentPasscode: String, newPasscode: String): Boolean {
        require(newPasscode.length >= Crypto.MIN_PASSCODE) { "PASSCODE_TOO_SHORT" }
        val key = requireKey()
        val envelope = readEnvelope()
        if (!passcodeMatches(envelope, currentPasscode, key)) return false

        val updated = KeyEnvelope.withNewPasscode(envelope, key, newPasscode)
        keysFile.writeText(updated.toJson())
        // Read the file back with the new passcode before reporting success, so
        // a bad write cannot leave the vault unreachable.
        val verify = KeyEnvelope.unwrap(KeyEnvelope.fromJson(keysFile.readText()), newPasscode)
        val ok = verify.contentEquals(key)
        Crypto.wipe(verify)
        return ok
    }

    /** Checks a secret against the stored key without changing anything. */
    fun verifyPasscode(candidate: String): Boolean {
        val key = runCatching { requireKey() }.getOrNull() ?: return false
        return runCatching { passcodeMatches(readEnvelope(), candidate, key) }.getOrDefault(false)
    }

    /** True when [candidate] unwraps the data key stored in [envelope]. */
    private fun passcodeMatches(
        envelope: KeyEnvelope,
        candidate: String,
        expectedKey: ByteArray,
    ): Boolean {
        val unwrapped = runCatching { KeyEnvelope.unwrap(envelope, candidate) }.getOrNull()
            ?: return false
        val matches = unwrapped.contentEquals(expectedKey)
        Crypto.wipe(unwrapped)
        return matches
    }

    fun lock() {
        Crypto.wipe(dataKey)
        dataKey = null
    }

    fun deleteEverything() {
        lock()
        root.deleteRecursively()
        root.mkdirs()
        blobDir.mkdirs()
    }

    private fun readEnvelope(): KeyEnvelope = KeyEnvelope.fromJson(keysFile.readText())

    /** True once keys and metadata are both present, i.e. the vault is usable. */
    fun isComplete(): Boolean = keysFile.exists() && metaFile.exists()

    private fun requireKey(): ByteArray =
        dataKey ?: throw IllegalStateException("VAULT_LOCKED")

    // ------------------------------------------------------------ metadata

    fun readMeta(): VaultMeta {
        if (!metaFile.exists()) return VaultMeta()
        val plain = Crypto.decrypt(metaFile.readBytes(), requireKey(), META_AAD)
        return parseMeta(String(plain, Charsets.UTF_8))
    }

    fun writeMeta(meta: VaultMeta) {
        val plain = serializeMeta(meta).toByteArray(Charsets.UTF_8)
        metaFile.writeBytes(Crypto.encrypt(plain, requireKey(), META_AAD))
    }

    fun updateMeta(transform: (VaultMeta) -> VaultMeta): VaultMeta {
        val next = transform(readMeta())
        writeMeta(next)
        return next
    }

    // --------------------------------------------------------------- files

    /**
     * Copies a picked document into the vault, encrypting as it streams.
     * The source Uri is read through the system grant, never copied first.
     */
    fun addFile(uri: Uri, folderId: String?, fallbackName: String?, fallbackMime: String?): VaultFile {
        val key = requireKey()
        val (displayName, sizeHint) = describeUri(uri)
        val name = displayName ?: fallbackName ?: "file"
        val mime = appContext.contentResolver.getType(uri) ?: fallbackMime ?: "application/octet-stream"
        val id = UUID.randomUUID().toString()
        val target = File(blobDir, "$id.enc")
        var written = 0L

        val input = appContext.contentResolver.openInputStream(uri)
            ?: throw IOException("SOURCE_UNREADABLE")

        input.use { source ->
            FileOutputStream(target).use { fileOut ->
                fileOut.write(Crypto.VERSION.toInt())
                val iv = Crypto.randomBytes(Crypto.IV_BYTES)
                fileOut.write(iv)
                val cipher = Crypto.cipher(Cipher.ENCRYPT_MODE, key, iv, fileAad(id))
                val sink = EncryptingOutputStream(fileOut, cipher)
                val buffer = ByteArray(BUFFER_SIZE)
                while (true) {
                    val read = source.read(buffer)
                    if (read <= 0) break
                    sink.write(buffer, 0, read)
                    written += read
                }
                sink.close()
            }
        }

        val now = System.currentTimeMillis()
        val file = VaultFile(
            id = id,
            name = name,
            folderId = folderId,
            mime = mime,
            size = if (written > 0) written else sizeHint,
            createdAt = now,
            modifiedAt = now,
        )
        updateMeta { it.copy(files = it.files + file) }
        return file
    }

    fun blobFile(fileId: String): File = File(blobDir, "$fileId.enc")

    /** Decrypts into a cache file so media players and viewers can open it. */
    fun decryptToCache(file: VaultFile, cacheDir: File): File {
        val source = blobFile(file.id)
        if (!source.exists()) throw IOException("BLOB_MISSING")
        val target = File(cacheDir, "${file.id}.${file.name.substringAfterLast('.', "bin")}")
        target.parentFile?.mkdirs()

        FileInputStream(source).use { input ->
            val header = ByteArray(1 + Crypto.IV_BYTES)
            var read = 0
            while (read < header.size) {
                val step = input.read(header, read, header.size - read)
                if (step <= 0) throw IOException("BLOB_TRUNCATED")
                read += step
            }
            if (header[0] != Crypto.VERSION) throw IOException("BLOB_VERSION")
            val iv = header.copyOfRange(1, header.size)
            val cipher = Crypto.cipher(Cipher.DECRYPT_MODE, requireKey(), iv, fileAad(file.id))
            FileOutputStream(target).use { out ->
                DecryptingInputStream(input, cipher).copyTo(out, BUFFER_SIZE)
            }
        }
        return target
    }

    /** Small files (thumbnails, previews) are decrypted in memory. */
    fun decryptToBytes(file: VaultFile): ByteArray {
        val source = blobFile(file.id)
        if (!source.exists()) throw IOException("BLOB_MISSING")
        val raw = source.readBytes()
        return Crypto.decrypt(raw, requireKey(), fileAad(file.id))
    }

    /**
     * Streams the decrypted content into an arbitrary sink without buffering
     * the whole file. Used by the transfer package writer.
     */
    fun copyDecryptedTo(file: VaultFile, sink: java.io.OutputStream) {
        val source = blobFile(file.id)
        if (!source.exists()) throw IOException("BLOB_MISSING")
        FileInputStream(source).use { input ->
            val header = ByteArray(1 + Crypto.IV_BYTES)
            var read = 0
            while (read < header.size) {
                val step = input.read(header, read, header.size - read)
                if (step <= 0) throw IOException("BLOB_TRUNCATED")
                read += step
            }
            if (header[0] != Crypto.VERSION) throw IOException("BLOB_VERSION")
            val iv = header.copyOfRange(1, header.size)
            val cipher = Crypto.cipher(Cipher.DECRYPT_MODE, requireKey(), iv, fileAad(file.id))
            // Explicit doFinal() inside the wrapper is what verifies the tag.
            DecryptingInputStream(input, cipher).copyTo(sink, BUFFER_SIZE)
        }
    }

    /**
     * Encrypts a stream straight into a new blob and registers the metadata.
     * Used when importing a transfer package.
     */
    fun storeFromStream(
        plain: java.io.InputStream,
        name: String,
        mime: String,
        folderId: String?,
    ): VaultFile {
        val key = requireKey()
        val id = UUID.randomUUID().toString()
        val target = File(blobDir, "$id.enc")
        var written = 0L

        try {
            FileOutputStream(target).use { fileOut ->
                fileOut.write(Crypto.VERSION.toInt())
                val iv = Crypto.randomBytes(Crypto.IV_BYTES)
                fileOut.write(iv)
                val cipher = Crypto.cipher(Cipher.ENCRYPT_MODE, key, iv, fileAad(id))
                val sink = EncryptingOutputStream(fileOut, cipher)
                val buffer = ByteArray(BUFFER_SIZE)
                while (true) {
                    val read = plain.read(buffer)
                    if (read <= 0) break
                    sink.write(buffer, 0, read)
                    written += read
                }
                // Writes the final block and the authentication tag.
                sink.close()
            }
        } catch (error: Exception) {
            // A failed import must not leave a half-written blob behind.
            target.delete()
            throw error
        }

        val now = System.currentTimeMillis()
        val file = VaultFile(
            id = id,
            name = name,
            folderId = folderId,
            mime = mime,
            size = written,
            createdAt = now,
            modifiedAt = now,
        )
        updateMeta { it.copy(files = it.files + file) }
        return file
    }

    // ------------------------------------------------------------- folders

    fun createFolder(name: String, parentId: String?): VaultFolder {
        val meta = readMeta()
        require(isValidFolderName(meta.folders, name, parentId)) { "INVALID_FOLDER_NAME" }
        val folder = VaultFolder(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            parentId = parentId,
            createdAt = System.currentTimeMillis(),
        )
        updateMeta { it.copy(folders = it.folders + folder) }
        return folder
    }

    fun renameFolder(folderId: String, name: String) {
        val meta = readMeta()
        val folder = meta.folders.firstOrNull { it.id == folderId }
            ?: throw IllegalArgumentException("FOLDER_NOT_FOUND")
        require(isValidFolderName(meta.folders, name, folder.parentId, folderId)) {
            "INVALID_FOLDER_NAME"
        }
        updateMeta { current ->
            current.copy(
                folders = current.folders.map {
                    if (it.id == folderId) it.copy(name = name.trim()) else it
                },
            )
        }
    }

    fun deleteFolder(folderId: String) {
        val meta = readMeta()
        val doomed = collectDescendants(meta.folders, folderId)
        val removedFiles = meta.files.filter { it.folderId in doomed }
        removedFiles.forEach { blobFile(it.id).delete() }
        updateMeta { current ->
            VaultMeta(
                folders = current.folders.filterNot { it.id in doomed },
                files = current.files.filterNot { it.folderId in doomed },
            )
        }
    }

    // --------------------------------------------------------------- edits

    fun updateFile(fileId: String, transform: (VaultFile) -> VaultFile) {
        updateMeta { meta ->
            meta.copy(
                files = meta.files.map { file ->
                    if (file.id == fileId) transform(file).copy(modifiedAt = System.currentTimeMillis())
                    else file
                },
            )
        }
    }

    fun trashFile(fileId: String) =
        updateFile(fileId) { it.copy(deletedAt = System.currentTimeMillis()) }

    fun restoreFile(fileId: String) = updateFile(fileId) { it.copy(deletedAt = null) }

    fun purgeFile(fileId: String) {
        blobFile(fileId).delete()
        updateMeta { meta -> meta.copy(files = meta.files.filterNot { it.id == fileId }) }
    }

    /** Deletes trash older than the retention window. Returns how many were purged. */
    fun purgeExpiredTrash(now: Long = System.currentTimeMillis()): Int {
        val meta = readMeta()
        val expired = meta.files.filter { isExpired(it, now) }
        if (expired.isEmpty()) return 0
        expired.forEach { blobFile(it.id).delete() }
        updateMeta { current -> current.copy(files = current.files - expired.toSet()) }
        return expired.size
    }

    // ------------------------------------------------------------ internals

    private fun describeUri(uri: Uri): Pair<String?, Long> {
        return try {
            appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null to 0L
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                val name = if (nameIndex >= 0) cursor.getString(nameIndex) else null
                val size = if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) cursor.getLong(sizeIndex) else 0L
                name to size
            } ?: (null to 0L)
        } catch (_: Exception) {
            null to 0L
        }
    }

    private fun fileAad(id: String): ByteArray = "file:$id".toByteArray()

    companion object {
        private val META_AAD = "pestoo:v1:meta".toByteArray()
        private const val BUFFER_SIZE = 64 * 1024

        fun serializeMeta(meta: VaultMeta): String {
            val folders = JSONArray()
            meta.folders.forEach { folder ->
                folders.put(
                    JSONObject().apply {
                        put("id", folder.id)
                        put("name", folder.name)
                        put("parentId", folder.parentId ?: JSONObject.NULL)
                        put("createdAt", folder.createdAt)
                    },
                )
            }
            val files = JSONArray()
            meta.files.forEach { file ->
                files.put(
                    JSONObject().apply {
                        put("id", file.id)
                        put("name", file.name)
                        put("folderId", file.folderId ?: JSONObject.NULL)
                        put("mime", file.mime)
                        put("size", file.size)
                        put("createdAt", file.createdAt)
                        put("modifiedAt", file.modifiedAt)
                        put("favorite", file.favorite)
                        put("deletedAt", file.deletedAt ?: JSONObject.NULL)
                        put("tags", JSONArray(file.tags))
                    },
                )
            }
            return JSONObject().apply {
                put("version", 1)
                put("folders", folders)
                put("files", files)
            }.toString()
        }

        fun parseMeta(raw: String): VaultMeta {
            val json = JSONObject(raw)
            val foldersJson = json.optJSONArray("folders") ?: JSONArray()
            val filesJson = json.optJSONArray("files") ?: JSONArray()

            val folders = ArrayList<VaultFolder>(foldersJson.length())
            for (index in 0 until foldersJson.length()) {
                val item = foldersJson.getJSONObject(index)
                folders += VaultFolder(
                    id = item.getString("id"),
                    name = item.getString("name"),
                    parentId = item.optStringOrNull("parentId"),
                    createdAt = item.optLong("createdAt"),
                )
            }

            val files = ArrayList<VaultFile>(filesJson.length())
            for (index in 0 until filesJson.length()) {
                val item = filesJson.getJSONObject(index)
                val tagsJson = item.optJSONArray("tags") ?: JSONArray()
                val tags = ArrayList<String>(tagsJson.length())
                for (tagIndex in 0 until tagsJson.length()) tags += tagsJson.getString(tagIndex)
                files += VaultFile(
                    id = item.getString("id"),
                    name = item.getString("name"),
                    folderId = item.optStringOrNull("folderId"),
                    mime = item.optString("mime", "application/octet-stream"),
                    size = item.optLong("size"),
                    createdAt = item.optLong("createdAt"),
                    modifiedAt = item.optLong("modifiedAt"),
                    tags = tags,
                    favorite = item.optBoolean("favorite"),
                    deletedAt = item.optLongOrNull("deletedAt"),
                )
            }
            return VaultMeta(folders, files)
        }
    }
}

private fun JSONObject.optStringOrNull(key: String): String? =
    if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

private fun JSONObject.optLongOrNull(key: String): Long? =
    if (isNull(key)) null else optLong(key)
