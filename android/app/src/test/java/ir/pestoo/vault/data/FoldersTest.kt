package ir.pestoo.vault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FoldersTest {

    private fun folder(id: String, name: String, parentId: String? = null) =
        VaultFolder(id = id, name = name, parentId = parentId, createdAt = 0)

    private val folders = listOf(
        folder("root-a", "سفر"),
        folder("a1", "کیش", "root-a"),
        folder("a2", "شمال", "root-a"),
        folder("b1", "کار"),
    )

    @Test
    fun `children are returned sorted by name`() {
        assertEquals(listOf("شمال", "کیش"), folderChildren(folders, "root-a").map { it.name })
        assertEquals(2, folderChildren(folders, null).size)
    }

    @Test
    fun `orphaned folders are surfaced at the root instead of vanishing`() {
        val withOrphan = folders + folder("orphan", "بی‌والد", "missing")
        assertTrue(folderChildren(withOrphan, null).any { it.id == "orphan" })
    }

    @Test
    fun `descendants are collected for cascading deletes`() {
        assertEquals(setOf("root-a", "a1", "a2"), collectDescendants(folders, "root-a"))
    }

    @Test
    fun `breadcrumb path is built from root down`() {
        assertEquals(listOf("سفر", "کیش"), folderPath(folders, "a1").map { it.name })
        assertTrue(folderPath(folders, null).isEmpty())
    }

    @Test
    fun `moving a folder into its own descendant is refused`() {
        assertFalse(canMoveFolder(folders, "root-a", "a1"))
        assertTrue(canMoveFolder(folders, "a1", "root-a"))
        assertTrue(canMoveFolder(folders, "a1", null))
        assertFalse(canMoveFolder(folders, "a1", "a1"))
    }

    @Test
    fun `duplicate sibling names are refused but reuse elsewhere is allowed`() {
        assertFalse(isValidFolderName(folders, "سفر", null))
        assertTrue(isValidFolderName(folders, "سفر", "b1"))
        assertFalse(isValidFolderName(folders, "   ", null))
        assertTrue(isValidFolderName(folders, "سفر", null, ignoreId = "root-a"))
    }

    @Test
    fun `kind detection covers the common cases`() {
        assertEquals(FileKind.IMAGE, detectKind("image/png", "a.png"))
        assertEquals(FileKind.VIDEO, detectKind("video/mp4", "a.mp4"))
        assertEquals(FileKind.AUDIO, detectKind("audio/mpeg", "a.mp3"))
        assertEquals(FileKind.ARCHIVE, detectKind("application/octet-stream", "backup.zip"))
        assertEquals(FileKind.DOCUMENT, detectKind("application/octet-stream", "report.docx"))
        assertEquals(FileKind.OTHER, detectKind("application/octet-stream", "unknown"))
    }

}
