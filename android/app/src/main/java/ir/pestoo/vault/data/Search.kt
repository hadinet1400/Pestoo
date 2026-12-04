package ir.pestoo.vault.data

/**
 * Persian-aware search.
 *
 * Iranian users spell the same word several ways: Arabic yeh vs Persian yeh,
 * Arabic kaf vs Persian kaf, with or without ZWNJ, with diacritics, and with
 * either digit set. All of those must find the same file.
 */
fun normalizeForSearch(input: String): String = buildString(input.length) {
    for (character in input) {
        when (character) {
            in 'ً'..'ْ', 'ٰ', 'ـ' -> Unit // harakat + tatweel
            'ي' -> append('ی') // Arabic yeh -> Persian yeh
            'ك' -> append('ک') // Arabic kaf -> Persian kaf
            'ة' -> append('ه') // teh marbuta -> heh
            'أ', 'إ', 'آ' -> append('ا') // alef variants
            '‌', '‏', '‎' -> append(' ') // ZWNJ and marks
            in '۰'..'۹' -> append(character - '۰') // Persian digits
            in '٠'..'٩' -> append(character - '٠') // Arabic digits
            else -> append(character.lowercaseChar())
        }
    }
}.replace(Regex("\\s+"), " ").trim()

fun VaultFile.matchesSearch(needle: String): Boolean {
    if (needle.isEmpty()) return true
    val haystack = normalizeForSearch(name + " " + tags.joinToString(" "))
    // Every token must appear: "سفر ۱۴۰۳" narrows the result rather than widening it.
    return needle.split(' ').all { it.isEmpty() || haystack.contains(it) }
}

data class VaultQuery(
    val search: String = "",
    val folderId: String? = null,
    val restrictToFolder: Boolean = false,
    val kinds: Set<FileKind> = emptySet(),
    val favoritesOnly: Boolean = false,
    val scope: Scope = Scope.ACTIVE,
    val sort: SortKey = SortKey.DATE,
    val direction: SortDirection = SortDirection.DESCENDING,
)

fun queryFiles(files: List<VaultFile>, query: VaultQuery): List<VaultFile> {
    val needle = normalizeForSearch(query.search)
    val filtered = files.filter { file ->
        val inTrash = file.deletedAt != null
        when (query.scope) {
            Scope.ACTIVE -> if (inTrash) return@filter false
            Scope.TRASH -> if (!inTrash) return@filter false
        }
        if (query.restrictToFolder && file.folderId != query.folderId) return@filter false
        if (query.favoritesOnly && !file.favorite) return@filter false
        if (query.kinds.isNotEmpty() && detectKind(file.mime, file.name) !in query.kinds) return@filter false
        file.matchesSearch(needle)
    }

    val comparator: Comparator<VaultFile> = when (query.sort) {
        SortKey.SIZE -> compareBy { file -> file.size }
        SortKey.DATE -> compareBy { file -> file.modifiedAt }
        SortKey.NAME -> compareBy(String.CASE_INSENSITIVE_ORDER) { file -> file.name }
    }
    return if (query.direction == SortDirection.DESCENDING) filtered.sortedWith(comparator.reversed())
    else filtered.sortedWith(comparator)
}

fun formatBytes(bytes: Long, persian: Boolean): String {
    // Persian units keep the whole label right-to-left, so a size never renders
    // as "KB 1.5" inside a Persian sentence.
    val unitsFa = listOf("بایت", "کیلوبایت", "مگابایت", "گیگابایت", "ترابایت")
    val unitsEn = listOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1024 && unit < unitsEn.lastIndex) {
        value /= 1024
        unit += 1
    }
    val digits = if (value >= 100 || unit == 0) 0 else 1
    val text = String.format(java.util.Locale.US, "%.${digits}f", value)
    return if (persian) {
        toPersianDigits(text).replace('.', '٫') + " " + unitsFa[unit]
    } else {
        "$text ${unitsEn[unit]}"
    }
}

fun toPersianDigits(input: String): String = buildString(input.length) {
    for (character in input) {
        if (character in '0'..'9') append('۰' + (character - '0')) else append(character)
    }
}
