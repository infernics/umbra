package infernics.umbra

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteEditorTextLogicTest {
    @Test
    fun checkboxMarkerReservesSpaceAfterVisualCheckbox() {
        assertEquals(4, NOTE_CHECKBOX_MARKER_LENGTH)
        assertEquals(NOTE_CHECKBOX_MARKER_LENGTH, NOTE_CHECKBOX_EMPTY.length)
        assertEquals(NOTE_CHECKBOX_MARKER_LENGTH, NOTE_CHECKBOX_DONE.length)
        assertTrue(NOTE_CHECKBOX_EMPTY.endsWith("\u2002"))
        assertFalse(NOTE_CHECKBOX_EMPTY.startsWith("☐"))
        assertFalse(NOTE_CHECKBOX_DONE.startsWith("☑"))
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

    @Test
    fun backspaceInsideEmptyChecklistMarkerRemovesWholeMarkerAtomically() {
        val previous = NOTE_CHECKBOX_EMPTY
        val incomingText = NOTE_CHECKBOX_EMPTY.dropLast(1)
        val incoming = TextFieldValue(
            AnnotatedString(incomingText),
            selection = TextRange(incomingText.length)
        )

        val normalized = normalizeChecklistMarkerDeletion(previous, incoming)

        assertEquals("", normalized.text)
        assertEquals(0, normalized.selection.end)
        val blocks = editorBlocksFromValue(normalized.annotatedString, emptyList())
        assertEquals(DocumentBlockType.PARAGRAPH, blocks.single().type)
        assertEquals("", blocks.single().text)
    }

    @Test
    fun backspaceAtStartOfChecklistTextKeepsMarkerAndOnlyDeletesText() {
        val previous = NOTE_CHECKBOX_EMPTY + "A"
        val incoming = TextFieldValue(
            AnnotatedString(NOTE_CHECKBOX_EMPTY),
            selection = TextRange(NOTE_CHECKBOX_MARKER_LENGTH)
        )

        val normalized = normalizeChecklistMarkerDeletion(previous, incoming)

        assertEquals(NOTE_CHECKBOX_EMPTY, normalized.text)
        assertEquals(1, checklistMarkerLineStarts(normalized.text).size)
    }

    @Test
    fun imeSameTextUpdateRestoresInvisibleMarkersAndParagraphSpacing() {
        val blocks = listOf(
            DocumentBlock(type = DocumentBlockType.PARAGRAPH, text = "Обычная строка"),
            DocumentBlock(
                type = DocumentBlockType.CHECKLIST,
                text = "Задача",
                textStyles = listOf(NoteTextStyle(0, 6, bold = true))
            )
        )
        val canonical = buildEditorBody(blocks, Color.Blue, Color.Gray)
        // Simulate an IME update that returns identical characters but strips annotations.
        val incoming = TextFieldValue(AnnotatedString(canonical.text), selection = TextRange(canonical.length))

        val restored = restoreEditorTextFieldValue(blocks, incoming, Color.Blue, Color.Gray)

        assertEquals(canonical.text, restored.text)
        assertTrue(restored.annotatedString.paragraphStyles.any { it.item.lineHeight == 20.sp })
        assertTrue(restored.annotatedString.paragraphStyles.any { it.item.lineHeight == 25.sp })
        val markerStart = "Обычная строка\n".length
        assertTrue(restored.annotatedString.spanStyles.any {
            it.start == markerStart && it.end == markerStart + NOTE_CHECKBOX_MARKER_LENGTH && it.item.color.alpha == 0f
        })
        assertTrue(restored.annotatedString.spanStyles.any { it.item.fontWeight == FontWeight.Bold })
    }

    @Test
    fun checklistOverlayParserKeepsCheckedStateForEachLine() {
        val text = NOTE_CHECKBOX_EMPTY + "One\n" + NOTE_CHECKBOX_DONE + "Two"
        val secondMarkerStart = NOTE_CHECKBOX_EMPTY.length + "One\n".length
        assertEquals(listOf(0 to false, secondMarkerStart to true), checklistMarkerLineStarts(text))
    }

    @Test
    fun backspaceOnEmptyChecklistRowRemovesWholeRowAndPlacesCaretAtPreviousLineEnd() {
        val previous = "Before\n" + NOTE_CHECKBOX_EMPTY
        val incomingText = "Before\n" + NOTE_CHECKBOX_EMPTY.dropLast(1)
        val incoming = TextFieldValue(
            AnnotatedString(incomingText),
            selection = TextRange(incomingText.length)
        )

        val normalized = normalizeChecklistMarkerDeletion(previous, incoming)

        assertEquals("Before", normalized.text)
        assertEquals("Before".length, normalized.selection.end)
    }

}
