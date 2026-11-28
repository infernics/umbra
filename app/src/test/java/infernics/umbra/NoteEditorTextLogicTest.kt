package infernics.umbra

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteEditorTextLogicTest {
    @Test
    fun checkboxMarkerReservesSpaceAfterVisualCheckbox() {
        assertEquals(3, NOTE_CHECKBOX_MARKER_LENGTH)
        assertEquals(NOTE_CHECKBOX_MARKER_LENGTH, NOTE_CHECKBOX_EMPTY.length)
        assertEquals(NOTE_CHECKBOX_MARKER_LENGTH, NOTE_CHECKBOX_DONE.length)
        assertTrue(NOTE_CHECKBOX_EMPTY.endsWith("\u2002"))
    }

    @Test
    fun pressingEnterInChecklistAddsNextCheckboxAndMovesCaretAfterIt() {
        val beforeEnter = NOTE_CHECKBOX_EMPTY + "Купить хлеб"
        val afterEnter = beforeEnter + "\n"
        val (updated, insertedPositions) = addChecklistPrefixesToNewLines(
            AnnotatedString(afterEnter),
            beforeEnter.length,
            afterEnter.length
        )

        assertEquals(afterEnter + NOTE_CHECKBOX_EMPTY, updated.text)
        assertEquals(listOf(afterEnter.length), insertedPositions)
        assertEquals(
            updated.text.length,
            mapEditorCaretOffsetAfterChecklistPrefixes(afterEnter.length, insertedPositions)
        )

        val parsed = editorBlocksFromValue(updated, emptyList())
        assertEquals(2, parsed.size)
        assertEquals(DocumentBlockType.CHECKLIST, parsed[0].type)
        assertEquals("Купить хлеб", parsed[0].text)
        assertEquals(DocumentBlockType.CHECKLIST, parsed[1].type)
        assertEquals("", parsed[1].text)
    }

    @Test
    fun alreadyPrefixedLinesDoNotReceiveDuplicateCheckboxes() {
        val text = NOTE_CHECKBOX_EMPTY + "Один\n" + NOTE_CHECKBOX_EMPTY + "Два"
        val (updated, insertedPositions) = addChecklistPrefixesToNewLines(
            AnnotatedString(text), 0, text.length
        )

        assertEquals(text, updated.text)
        assertTrue(insertedPositions.isEmpty())
    }

    @Test
    fun everyNewLineInPastedChecklistTextGetsItsOwnPrefix() {
        val text = NOTE_CHECKBOX_EMPTY + "Один\nДва\nТри"
        val (updated, insertedPositions) = addChecklistPrefixesToNewLines(
            AnnotatedString(text), 0, text.length
        )

        assertEquals(
            NOTE_CHECKBOX_EMPTY + "Один\n" + NOTE_CHECKBOX_EMPTY + "Два\n" + NOTE_CHECKBOX_EMPTY + "Три",
            updated.text
        )
        assertEquals(2, insertedPositions.size)
    }

    @Test
    fun spanStylesRemainValidAfterChecklistPrefixInsertion() {
        val text = NOTE_CHECKBOX_EMPTY + "Задача\n"
        val builder = AnnotatedString.Builder()
        builder.append(text)
        builder.addStyle(SpanStyle(fontWeight = FontWeight.Bold), 0, text.length)

        val (updated, _) = addChecklistPrefixesToNewLines(
            builder.toAnnotatedString(), text.length - 1, text.length
        )

        assertFalse(updated.spanStyles.isEmpty())
        updated.spanStyles.forEach { range ->
            assertTrue(range.start >= 0)
            assertTrue(range.end <= updated.length)
            assertTrue(range.end > range.start)
        }
    }

    @Test
    fun staleTextLayoutIsNotUsedForNewChecklistLines() {
        val layoutText = AnnotatedString(NOTE_CHECKBOX_EMPTY + "Первый")
        val editorText = AnnotatedString(NOTE_CHECKBOX_EMPTY + "Первый\n" + NOTE_CHECKBOX_EMPTY)

        assertFalse(isEditorLayoutCurrent(layoutText, editorText))
        assertTrue(isEditorLayoutCurrent(editorText, editorText))
    }

    @Test
    fun pressingEnterTwiceCreatesThreeChecklistRowsWithoutDuplicateMarkers() {
        val firstRow = NOTE_CHECKBOX_EMPTY + "Первый"
        val afterFirstEnter = firstRow + "\n"
        val (withSecondRow, firstPositions) = addChecklistPrefixesToNewLines(
            AnnotatedString(afterFirstEnter), firstRow.length, afterFirstEnter.length
        )
        val afterSecondEnter = withSecondRow.text + "\n"
        val (withThirdRow, secondPositions) = addChecklistPrefixesToNewLines(
            AnnotatedString(afterSecondEnter), withSecondRow.text.length, afterSecondEnter.length
        )

        assertEquals(firstRow + "\n" + NOTE_CHECKBOX_EMPTY + "\n" + NOTE_CHECKBOX_EMPTY, withThirdRow.text)
        assertEquals(1, firstPositions.size)
        assertEquals(1, secondPositions.size)
        val blocks = editorBlocksFromValue(withThirdRow, emptyList())
        assertEquals(3, blocks.size)
        assertTrue(blocks.all { it.type == DocumentBlockType.CHECKLIST })
    }

}
