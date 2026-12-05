package ir.pestoo.myket.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTest {

    private fun file(
        id: String,
        name: String,
        mime: String = "application/octet-stream",
        size: Long = 1000,
        modifiedAt: Long = 0,
        tags: List<String> = emptyList(),
        favorite: Boolean = false,
        folderId: String? = null,
        deletedAt: Long? = null,
    ) = VaultFile(
        id = id,
        name = name,
        folderId = folderId,
        mime = mime,
        size = size,
        createdAt = 0,
        modifiedAt = modifiedAt,
        tags = tags,
        favorite = favorite,
        deletedAt = deletedAt,
    )

    @Test
    fun `arabic and persian yeh normalize to the same letter`() {
        assertEquals(normalizeForSearch("كيك"), normalizeForSearch("کیک"))
    }

    @Test
    fun `diacritics, zwnj and digit script are ignored`() {
        assertEquals(normalizeForSearch("عكس‌هاي ۱۴۰۳"), normalizeForSearch("عکس های 1403"))
    }

    @Test
    fun `search finds a file spelled with arabic characters`() {
        val files = listOf(file("1", "عكس سفر.jpg", mime = "image/jpeg"))
        val result = queryFiles(files, VaultQuery(search = "عکس"))
        assertEquals(listOf("1"), result.map { it.id })
    }

    @Test
    fun `search also matches tags`() {
        val files = listOf(file("1", "a.jpg", tags = listOf("سفر")))
        assertEquals(1, queryFiles(files, VaultQuery(search = "سفر")).size)
    }

    @Test
    fun `multiple tokens narrow the result`() {
        val files = listOf(
            file("1", "عکس سفر.jpg"),
            file("2", "عکس تولد.jpg"),
        )
        assertEquals(1, queryFiles(files, VaultQuery(search = "عکس سفر")).size)
        assertEquals(0, queryFiles(files, VaultQuery(search = "عکس تولد سفر")).size)
    }

    @Test
    fun `trash is hidden by default and shown on request`() {
        val files = listOf(
            file("1", "a.jpg"),
            file("2", "b.jpg", deletedAt = 5),
        )
        assertEquals(1, queryFiles(files, VaultQuery()).size)
        assertEquals(1, queryFiles(files, VaultQuery(scope = Scope.TRASH)).size)
    }

    @Test
    fun `trash with deletedAt zero is still treated as deleted`() {
        val files = listOf(file("1", "a.jpg", deletedAt = 0))
        assertEquals(0, queryFiles(files, VaultQuery()).size)
        assertEquals(1, queryFiles(files, VaultQuery(scope = Scope.TRASH)).size)
    }

    @Test
    fun `kind filter uses mime first then extension`() {
        val files = listOf(
            file("1", "a.jpg", mime = "image/jpeg"),
            file("2", "b.mp4", mime = "video/mp4"),
            file("3", "c.zip"),
            file("4", "d.docx"),
        )
        assertEquals(listOf("1"), queryFiles(files, VaultQuery(kinds = setOf(FileKind.IMAGE))).map { it.id })
        assertEquals(
            listOf("3", "4"),
            queryFiles(files, VaultQuery(kinds = setOf(FileKind.ARCHIVE, FileKind.DOCUMENT)))
                .map { it.id }
                .sorted(),
        )
    }

    @Test
    fun `sorting by size and date works both ways`() {
        val files = listOf(
            file("1", "a", size = 300, modifiedAt = 30),
            file("2", "b", size = 100, modifiedAt = 10),
            file("3", "c", size = 900, modifiedAt = 20),
        )
        val ascending = queryFiles(files, VaultQuery(sort = SortKey.SIZE, direction = SortDirection.ASCENDING))
        assertEquals(listOf(100L, 300L, 900L), ascending.map { it.size })

        val descending = queryFiles(files, VaultQuery(sort = SortKey.DATE, direction = SortDirection.DESCENDING))
        assertEquals(listOf("1", "3", "2"), descending.map { it.id })
    }

    @Test
    fun `folder restriction is opt in so global search still works`() {
        val files = listOf(file("1", "a.jpg", folderId = "f1"), file("2", "b.jpg", folderId = "f2"))
        assertEquals(2, queryFiles(files, VaultQuery()).size)
        assertEquals(
            1,
            queryFiles(files, VaultQuery(folderId = "f1", restrictToFolder = true)).size,
        )
    }

    @Test
    fun `expiry only applies to trash past the retention window`() {
        val day = 24L * 60 * 60 * 1000
        assertFalse(isExpired(file("1", "a", deletedAt = 0), 10 * day))
        assertTrue(isExpired(file("1", "a", deletedAt = 0), 40 * day))
        assertFalse(isExpired(file("1", "a"), 40 * day))
    }

    @Test
    fun `format bytes is localized`() {
        assertEquals("1.5 KB", formatBytes(1536, persian = false))
        assertEquals("0 B", formatBytes(0, persian = false))
        // Persian output uses Persian digits and a Persian unit so the label
        // never reorders inside a right-to-left sentence.
        assertEquals("۱٫۵ کیلوبایت", formatBytes(1536, persian = true))
    }
}
