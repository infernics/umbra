package infernics.umbra

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteSearchTest {
    @Test
    fun searchIsCaseInsensitiveAndNormalizesRussianYo() {
        val note = Note(title = "Ёлка зимой", blocks = listOf(DocumentBlock(text = "Секретный проект")))
        assertTrue(noteMatchesSearch(note, "елка"))
        assertTrue(noteMatchesSearch(note, "ЁЛКА"))
        assertTrue(noteMatchesSearch(note, "ПРОЕКТ"))
    }

    @Test
    fun highlightRangesMapYoSearchBackToOriginalText() {
        val ranges = findNoteMatchRanges("Ёлка и елка", "елка")
        assertEquals(2, ranges.size)
        assertEquals(0, ranges.first().first)
        assertEquals(3, ranges.first().last)
        assertEquals(7, ranges.last().first)
    }

    @Test
    fun searchMatchesTagsAndFolderNames() {
        val note = Note(title = "Черновик", folderId = "f1", tags = listOf("важное"))
        assertTrue(noteMatchesSearch(note, "ВАЖНОЕ", "Работа"))
        assertTrue(noteMatchesSearch(note, "работа", "Работа"))
    }

    @Test
    fun folderAndTagFiltersSupportAnyAndAllModes() {
        val notes = listOf(
            Note(id = "a", folderId = "f1", tags = listOf("работа", "важное")),
            Note(id = "b", folderId = "f1", tags = listOf("работа")),
            Note(id = "c", folderId = "f2", tags = listOf("личное"))
        )
        val any = filterNotes(notes, "", "f1", setOf("работа", "важное"), NoteTagMatchMode.ANY, mapOf("f1" to "Работа"))
        val all = filterNotes(notes, "", "f1", setOf("работа", "важное"), NoteTagMatchMode.ALL, mapOf("f1" to "Работа"))
        assertEquals(listOf("a", "b"), any.map { it.id })
        assertEquals(listOf("a"), all.map { it.id })
    }

    @Test
    fun pinProtectedNoteIsNotExposedByContentSearch() {
        val protected = Note(id = "secret", title = "Секретное название", body = "Секретный текст", pinSalt = "salt", pinHash = "hash")
        val normal = Note(id = "normal", title = "Обычная заметка", body = "Секретный текст")
        val result = filterNotes(listOf(protected, normal), "секретный", null, emptySet(), NoteTagMatchMode.ANY, emptyMap())
        assertEquals(listOf("normal"), result.map { it.id })
    }

    @Test
    fun pinProtectedNoteDoesNotRevealFolderOrTagMembership() {
        val protected = Note(id = "secret", folderId = "f1", tags = listOf("важное"), pinSalt = "salt", pinHash = "hash")
        val byFolder = filterNotes(listOf(protected), "", "f1", emptySet(), NoteTagMatchMode.ANY, mapOf("f1" to "Работа"))
        val byTag = filterNotes(listOf(protected), "", null, setOf("важное"), NoteTagMatchMode.ANY, emptyMap())
        assertTrue(byFolder.isEmpty())
        assertTrue(byTag.isEmpty())
    }

    @Test
    fun emptySearchDoesNotHidePinProtectedNotes() {
        val protected = Note(id = "secret", pinSalt = "salt", pinHash = "hash")
        assertTrue(filterNotes(listOf(protected), "", null, emptySet(), NoteTagMatchMode.ANY, emptyMap()).isNotEmpty())
    }

    @Test
    fun searchNormalizationUsesUnicodeCompatibilityNormalization() {
        assertEquals(normalizeNoteSearchText(" ＡBC "), normalizeNoteSearchText("abc"))
        assertFalse(normalizeNoteSearchText("abc").isBlank())
    }
}
