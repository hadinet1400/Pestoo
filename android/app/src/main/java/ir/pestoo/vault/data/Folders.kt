package ir.pestoo.vault.data

/**
 * Folder tree helpers.
 *
 * Folders whose parent is missing, or that sit in a cycle created by corrupted
 * data, are promoted to the root instead of disappearing. Losing a user's
 * folder silently would be worse than showing it in the wrong place.
 */
fun folderChildren(folders: List<VaultFolder>, parentId: String?): List<VaultFolder> {
    val known = folders.mapTo(HashSet()) { it.id }
    return folders
        .filter { folder ->
            val effectiveParent = folder.parentId?.takeIf { it in known }
            effectiveParent == parentId
        }
        .sortedBy { it.name }
}

fun collectDescendants(folders: List<VaultFolder>, rootId: String): Set<String> {
    val result = linkedSetOf(rootId)
    val queue = ArrayDeque(listOf(rootId))
    while (queue.isNotEmpty()) {
        val current = queue.removeFirst()
        for (folder in folders) {
            if (folder.parentId == current && result.add(folder.id)) queue.addLast(folder.id)
        }
    }
    return result
}

fun folderPath(folders: List<VaultFolder>, folderId: String?): List<VaultFolder> {
    if (folderId == null) return emptyList()
    val byId = folders.associateBy { it.id }
    val path = ArrayDeque<VaultFolder>()
    val guard = HashSet<String>()
    var cursor: String? = folderId
    while (cursor != null && guard.add(cursor)) {
        val folder = byId[cursor] ?: break
        path.addFirst(folder)
        cursor = folder.parentId
    }
    return path.toList()
}

fun canMoveFolder(folders: List<VaultFolder>, folderId: String, targetParentId: String?): Boolean {
    if (folderId == targetParentId) return false
    if (targetParentId == null) return true
    return targetParentId !in collectDescendants(folders, folderId)
}

fun isValidFolderName(
    folders: List<VaultFolder>,
    name: String,
    parentId: String?,
    ignoreId: String? = null,
): Boolean {
    val trimmed = name.trim()
    if (trimmed.isEmpty() || trimmed.length > 60) return false
    return folders.none { folder ->
        folder.id != ignoreId &&
            folder.parentId == parentId &&
            folder.name.trim().equals(trimmed, ignoreCase = true)
    }
}
