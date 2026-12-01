package infernics.umbra

internal enum class NoteTagMatchMode { ANY, ALL }

internal fun noteMatchesSearch(
    note: Note,
    query: String,
    folderName: String? = null
): Boolean {
    val needle = normalizeNoteSearchText(query)
    if (needle.isBlank()) return true
    val searchable = buildList {
        add(note.title)
        add(note.body)
        note.blocks.forEach { add(it.text) }
        note.tags.forEach { add(it) }
        folderName?.let(::add)
    }
    return searchable.any { normalizeNoteSearchText(it).contains(needle) }
}

internal fun filterNotes(
    notes: List<Note>,
    query: String,
    folderId: String?,
    selectedTags: Set<String>,
    tagMatchMode: NoteTagMatchMode,
    folderNames: Map<String, String>
): List<Note> {
    val normalizedTags = selectedTags.map(::normalizeNoteSearchText).toSet()
    val filtered = notes.filter { note ->
        val protected = isNotePinProtected(note)
        val folderMatches = if (protected && folderId != null) false else when (folderId) {
            null -> true
            "__unfiled__" -> note.folderId == null
            else -> note.folderId == folderId
        }
        val tags = if (protected) emptySet() else note.tags.map(::normalizeNoteSearchText).toSet()
        val tagMatches = normalizedTags.isEmpty() || (!protected && when (tagMatchMode) {
            NoteTagMatchMode.ANY -> tags.any { it in normalizedTags }
            NoteTagMatchMode.ALL -> tags.containsAll(normalizedTags)
        })
        val queryMatches = if (query.isBlank()) true else {
            !protected && noteMatchesSearch(note, query, note.folderId?.let(folderNames::get))
        }
        folderMatches && tagMatches && queryMatches
    }
    return if (query.isBlank()) filtered else filtered.sortedWith(
        compareBy<Note> { rankNoteSearchResult(it, query) }.thenByDescending { it.updatedAt }
    )
}

internal fun findNoteMatchRanges(source: String, query: String): List<IntRange> {
    val needle = normalizeNoteSearchText(query)
    if (needle.isBlank() || source.isEmpty()) return emptyList()
    val normalized = StringBuilder()
    val originalStarts = ArrayList<Int>()
    val originalEnds = ArrayList<Int>()
    var offset = 0
    while (offset < source.length) {
        val codePoint = source.codePointAt(offset)
        val charCount = Character.charCount(codePoint)
        val chunk = java.text.Normalizer.normalize(
            String(Character.toChars(codePoint)).lowercase(java.util.Locale.ROOT).replace('ё', 'е'),
            java.text.Normalizer.Form.NFKC
        )
        chunk.forEach {
            normalized.append(it)
            originalStarts.add(offset)
            originalEnds.add(offset + charCount)
        }
        offset += charCount
    }
    val ranges = mutableListOf<IntRange>()
    var start = 0
    while (start <= normalized.length - needle.length) {
        val found = normalized.indexOf(needle, start)
        if (found < 0) break
        val originalStart = originalStarts[found]
        val originalEnd = originalEnds[found + needle.length - 1]
        ranges += originalStart until originalEnd
        start = found + needle.length
    }
    return ranges
}

internal fun rankNoteSearchResult(note: Note, query: String): Int {
    val needle = normalizeNoteSearchText(query)
    if (needle.isBlank()) return 0
    if (isNotePinProtected(note)) return Int.MAX_VALUE
    val title = normalizeNoteSearchText(note.title)
    return when {
        title == needle -> 0
        title.startsWith(needle) -> 1
        title.contains(needle) -> 2
        note.tags.any { normalizeNoteSearchText(it).contains(needle) } -> 3
        else -> 4
    }
}
