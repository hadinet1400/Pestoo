package ir.pestoo.vault.data

/**
 * Pure data model. No Android imports here on purpose: everything in this file
 * is unit-testable on the JVM.
 */

data class VaultFolder(
    val id: String,
    val name: String,
    val parentId: String?,
    val createdAt: Long,
)

data class VaultFile(
    val id: String,
    val name: String,
    val folderId: String?,
    val mime: String,
    val size: Long,
    val createdAt: Long,
    val modifiedAt: Long,
    val tags: List<String> = emptyList(),
    val favorite: Boolean = false,
    val deletedAt: Long? = null,
)

data class VaultMeta(
    val folders: List<VaultFolder> = emptyList(),
    val files: List<VaultFile> = emptyList(),
)

enum class FileKind { IMAGE, VIDEO, AUDIO, DOCUMENT, ARCHIVE, OTHER }

private val ARCHIVE_EXTENSIONS = setOf("zip", "rar", "7z", "tar", "gz", "bz2")
private val DOCUMENT_EXTENSIONS = setOf(
    "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "rtf", "csv", "md", "epub",
)

fun detectKind(mime: String, name: String): FileKind {
    val lower = mime.lowercase()
    if (lower.startsWith("image/")) return FileKind.IMAGE
    if (lower.startsWith("video/")) return FileKind.VIDEO
    if (lower.startsWith("audio/")) return FileKind.AUDIO

    val extension = name.substringAfterLast('.', "").lowercase()
    if (extension in ARCHIVE_EXTENSIONS) return FileKind.ARCHIVE
    if (extension in DOCUMENT_EXTENSIONS) return FileKind.DOCUMENT
    return FileKind.OTHER
}

const val TRASH_RETENTION_DAYS = 30
private const val DAY_MS = 24L * 60 * 60 * 1000

/** deletedAt can legitimately be 0, so this must not rely on truthiness. */
fun isExpired(file: VaultFile, now: Long): Boolean {
    val deletedAt = file.deletedAt ?: return false
    return now - deletedAt > TRASH_RETENTION_DAYS * DAY_MS
}

enum class SortKey { NAME, SIZE, DATE }

enum class SortDirection { ASCENDING, DESCENDING }

enum class Scope { ACTIVE, TRASH }
