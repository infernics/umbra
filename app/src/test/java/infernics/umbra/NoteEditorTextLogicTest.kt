package infernics.umbra

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteEditorTextLogicTest {
    @Test
    fun imeBackspaceAtParagraphBoundaryIsRecognizedForEmptyAndNonEmptyBlocks() {
        val emptyPrevious = TextFieldValue("", selection = TextRange(0))
        val emptyIncoming = TextFieldValue("", selection = TextRange(0))
        assertTrue(isEditorBoundaryBackspace(emptyPrevious, emptyIncoming))

        val textPrevious = TextFieldValue("Следующая строка", selection = TextRange(0))
        val textIncoming = TextFieldValue("Следующая строка", selection = TextRange(0))
        assertTrue(isEditorBoundaryBackspace(textPrevious, textIncoming))

        val actualDeletion = TextFieldValue("Следующая строк", selection = TextRange(0))
        assertFalse(isEditorBoundaryBackspace(textPrevious, actualDeletion))
    }
    @Test
    fun mergingParagraphKeepsFocusedCurrentBlockIdentityAndPreviousFormatting() {
        val previous = DocumentBlock(
            id = "previous-id",
            type = DocumentBlockType.CHECKLIST,
            text = "Первая",
            checked = true
        )
        val current = DocumentBlock(
            id = "current-id",
            type = DocumentBlockType.PARAGRAPH,
            text = "Вторая"
        )

        val merged = mergeEditorBlocksPreservingCurrentIdentity(
            previous = previous,
            current = current,
            mergedText = "ПерваяВторая",
            mergedStyles = emptyList()
        )

        assertEquals("current-id", merged.id)
        assertEquals(DocumentBlockType.CHECKLIST, merged.type)
        assertEquals("ПерваяВторая", merged.text)
        assertTrue(merged.checked)
    }

    @Test
    fun checkboxMarkerIsZeroWidthAndIndentReservesCheckboxColumn() {
        assertEquals(1, NOTE_CHECKBOX_MARKER_LENGTH)
        assertEquals(NOTE_CHECKBOX_MARKER_LENGTH, NOTE_CHECKBOX_EMPTY.length)
        assertEquals(NOTE_CHECKBOX_MARKER_LENGTH, NOTE_CHECKBOX_DONE.length)
        assertEquals("\u200B", NOTE_CHECKBOX_EMPTY)
        assertEquals("\u200C", NOTE_CHECKBOX_DONE)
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
    fun pressingEnterTwiceWithTextInSecondRowCreatesThreeChecklistRowsWithoutDuplicateMarkers() {
        val firstRow = NOTE_CHECKBOX_EMPTY + "Первый"
        val afterFirstEnter = firstRow + "\n"
        val (withSecondRow, firstPositions) = addChecklistPrefixesToNewLines(
            AnnotatedString(afterFirstEnter), firstRow.length, afterFirstEnter.length
        )
        val secondRowWithText = withSecondRow.text + "Второй"
        val afterSecondEnter = secondRowWithText + "\n"
        val (withThirdRow, secondPositions) = addChecklistPrefixesToNewLines(
            AnnotatedString(afterSecondEnter), secondRowWithText.length, afterSecondEnter.length
        )

        assertEquals(
            firstRow + "\n" + NOTE_CHECKBOX_EMPTY + "Второй\n" + NOTE_CHECKBOX_EMPTY,
            withThirdRow.text
        )
        assertEquals(1, firstPositions.size)
        assertEquals(1, secondPositions.size)
        val blocks = editorBlocksFromValue(withThirdRow, emptyList())
        assertEquals(3, blocks.size)
        assertTrue(blocks.all { it.type == DocumentBlockType.CHECKLIST })
    }

    @Test
    fun pressingEnterOnAnEmptyChecklistItemExitsChecklistMode() {
        val previous = NOTE_CHECKBOX_EMPTY
        val incomingText = previous + "\n"
        val incoming = TextFieldValue(
            AnnotatedString(incomingText),
            selection = TextRange(incomingText.length)
        )

        val normalized = normalizeEmptyChecklistEnter(previous, incoming)

        assertEquals("", normalized.text)
        assertEquals(0, normalized.selection.end)
        val parsed = editorBlocksFromValue(normalized.annotatedString, emptyList())
        assertEquals(DocumentBlockType.PARAGRAPH, parsed.single().type)
    }

    @Test
    fun pressingEnterOnEmptyChecklistAfterParagraphKeepsOnePlainLine() {
        val previous = "Текст\n" + NOTE_CHECKBOX_EMPTY
        val incomingText = previous + "\n"
        val incoming = TextFieldValue(
            AnnotatedString(incomingText),
            selection = TextRange(incomingText.length)
        )

        val normalized = normalizeEmptyChecklistEnter(previous, incoming)

        assertEquals("Текст\n", normalized.text)
        assertEquals(normalized.text.length, normalized.selection.end)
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
        assertTrue(restored.annotatedString.paragraphStyles.all { it.item.lineHeight == 24.sp })
        assertTrue(restored.annotatedString.paragraphStyles.any {
            it.item.textIndent?.firstLine == 54.sp && it.item.textIndent?.restLine == 54.sp
        })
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

    @Test
    fun backspaceOnEmptyChecklistRowBetweenParagraphsJoinsNeighbouringRows() {
        val previous = "Before\n" + NOTE_CHECKBOX_EMPTY + "\nAfter"
        val incomingText = "Before\n\nAfter"
        val incoming = TextFieldValue(
            AnnotatedString(incomingText),
            selection = TextRange("Before\n".length)
        )

        val normalized = normalizeChecklistMarkerDeletion(previous, incoming)

        assertEquals("Before\nAfter", normalized.text)
        assertEquals("Before".length, normalized.selection.end)
    }

    @Test
    fun deletingChecklistMarkerDoesNotDeleteNonEmptyRowText() {
        val previous = "Before\\n" + NOTE_CHECKBOX_EMPTY + "Task"
        val incomingText = "Before\\nTask"
        val incoming = TextFieldValue(
            AnnotatedString(incomingText),
            selection = TextRange("Before\\n".length)
        )

        val normalized = normalizeChecklistMarkerDeletion(previous, incoming)

        assertEquals("Before\\nTask", normalized.text)
    }

    @Test
    fun activeTypingStyleAppliesToFollowingInputUntilToggledOff() {
        val normal = EditorTypingFormat()
        val boldMode = toggleEditorTypingFormat(normal, "bold")
        assertTrue(boldMode.bold)

        // Simulate separate IME callbacks for each typed character rather than
        // one bulk insertion: every character in the active mode must retain it.
        val first = applyTypingFormat(AnnotatedString("a"), 0, 1, boldMode)
        val secondRaw = AnnotatedString.Builder().apply { append(first); append("b") }.toAnnotatedString()
        val second = applyTypingFormat(secondRaw, 1, 2, boldMode)
        val thirdRaw = AnnotatedString.Builder().apply { append(second); append("c") }.toAnnotatedString()
        val third = applyTypingFormat(thirdRaw, 2, 3, boldMode)

        val turnedOff = toggleEditorTypingFormat(boldMode, "bold")
        val fourthRaw = AnnotatedString.Builder().apply { append(third); append("!") }.toAnnotatedString()
        val finalValue = applyTypingFormat(fourthRaw, 3, 4, turnedOff)
        val styles = editorBlocksFromValue(finalValue, emptyList()).single().textStyles

        assertTrue(styles.any { it.start == 0 && it.end == 3 && it.bold })
        // Default formatting is intentionally sparse in DocumentBlock.textStyles:
        // the plain trailing character must not have a bold range saved for it.
        assertTrue(finalValue.spanStyles.any { range ->
            range.start <= 3 && range.end >= 4 && range.item.fontWeight == FontWeight.Normal
        })
        assertFalse(styles.any { it.start < 4 && it.end > 3 && it.bold })
    }

    @Test
    fun selectedTextFormattingAlsoSetsTheFollowingTypingMode() {
        val initial = EditorTypingFormat(italic = true)
        val enabled = setEditorTypingFormat(initial, "bold", true)
        assertTrue(enabled.bold)
        assertTrue(enabled.italic)

        val toggledOff = setEditorTypingFormat(enabled, "bold", false)
        assertFalse(toggledOff.bold)
        assertTrue(toggledOff.italic)
    }

    @Test
    fun checkedChecklistTextIsStruckButTheDerivedStrikeIsNotSavedAsUserFormatting() {
        val checkedBlock = DocumentBlock(
            type = DocumentBlockType.CHECKLIST,
            text = "Сделать",
            checked = true
        )
        val checkedBody = buildEditorBody(listOf(checkedBlock), Color.Blue, Color.Gray)
        val textStart = NOTE_CHECKBOX_MARKER_LENGTH

        assertTrue(checkedBody.spanStyles.any { range ->
            range.start <= textStart && range.end >= textStart + "Сделать".length &&
                range.item.textDecoration?.contains(TextDecoration.LineThrough) == true
        })

        val parsedChecked = editorBlocksFromValue(checkedBody, listOf(checkedBlock)).single()
        assertTrue(parsedChecked.checked)
        assertFalse(parsedChecked.textStyles.any { it.strikethrough })

        // Simulate changing only the checkbox marker back to unchecked while
        // the old checked-state span is still present in the text field value.
        val uncheckedMarkerBody = AnnotatedString.Builder().apply {
            append(NOTE_CHECKBOX_EMPTY)
            append(checkedBody.subSequence(textStart, checkedBody.length))
        }.toAnnotatedString()
        val parsedUnchecked = editorBlocksFromValue(
            uncheckedMarkerBody,
            listOf(checkedBlock)
        ).single()
        assertFalse(parsedUnchecked.checked)
        assertFalse(parsedUnchecked.textStyles.any { it.strikethrough })

        val uncheckedBody = buildEditorBody(
            listOf(parsedUnchecked), Color.Blue, Color.Gray
        )
        assertFalse(uncheckedBody.spanStyles.any { range ->
            range.item.textDecoration?.contains(TextDecoration.LineThrough) == true
        })
    }

    @Test
    fun typingFormatSurvivesImeUpdatesThatDropPreviousSpanStyles() {
        val bold = toggleEditorTypingFormat(EditorTypingFormat(), "bold")
        val first = applyTypingFormat(AnnotatedString("a"), 0, 1, bold)

        // The IME reports the next value as plain text, losing the existing span.
        val rawNextText = "ab"
        val merged = mergeEditorSpanStyles(
            first,
            rawNextText,
            EditorTextChange(start = 1, oldEnd = 1, newEnd = 2)
        )
        val formatted = applyTypingFormat(merged, 1, 2, bold)
        val block = editorBlocksFromValue(formatted, emptyList()).single()

        assertTrue(block.textStyles.any { it.start == 0 && it.end == 2 && it.bold })
    }

    @Test
    fun insertingPlainTextDoesNotEraseStylesOnEitherSideOfTheInsertion() {
        val bold = toggleEditorTypingFormat(EditorTypingFormat(), "bold")
        val previous = applyTypingFormat(AnnotatedString("abcd"), 0, 4, bold)
        val newText = "abXcd"
        val merged = mergeEditorSpanStyles(
            previous,
            newText,
            EditorTextChange(start = 2, oldEnd = 2, newEnd = 3)
        )
        val plainInsertion = applyTypingFormat(merged, 2, 3, EditorTypingFormat())
        val styles = editorBlocksFromValue(plainInsertion, emptyList()).single().textStyles

        assertTrue(styles.any { it.start == 0 && it.end == 2 && it.bold })
        // Plain text is represented by the absence of a saved style range;
        // the live AnnotatedString still carries an explicit Normal override
        // so it does not inherit the bold style from adjacent characters.
        assertTrue(plainInsertion.spanStyles.any { range ->
            range.start <= 2 && range.end >= 3 && range.item.fontWeight == FontWeight.Normal
        })
        assertFalse(styles.any { it.start < 3 && it.end > 2 && it.bold })
        assertTrue(styles.any { it.start == 3 && it.end == 5 && it.bold })
    }

    @Test
    fun textColorSurvivesEditorBlockRoundTrip() {
        val selectedColor = 0xFF1565C0.toInt()
        val original = listOf(
            DocumentBlock(text = "Цветной текст", textStyles = listOf(NoteTextStyle(0, 7, colorArgb = selectedColor)))
        )
        val rendered = buildEditorBody(original, Color.Blue, Color.Gray)
        val parsed = editorBlocksFromValue(rendered, original)
        assertEquals(selectedColor, parsed.single().textStyles.single().colorArgb)
    }

    @Test
    fun blockBasedChecklistKeepsWrappedTextInsideItsOwnField() {
        val row = DocumentBlock(type = DocumentBlockType.CHECKLIST, text = "Очень длинная строка для переноса на несколько экранных строк")
        val split = splitEditorBlockOnEnter(row, AnnotatedString(row.text + "\n"), row.text.length + 1)

        assertEquals(2, split.blocks.size)
        assertEquals(DocumentBlockType.CHECKLIST, split.blocks[0].type)
        assertEquals(row.text, split.blocks[0].text)
        assertEquals(DocumentBlockType.CHECKLIST, split.blocks[1].type)
        assertEquals("", split.blocks[1].text)
        assertEquals(1, split.targetIndex)
        assertEquals(0, split.targetOffset)
        // The text model contains only the text; there is no invisible checkbox token
        // or indentation character for the layout engine to wrap onto another line.
        assertFalse(split.blocks.any { it.text.startsWith(NOTE_CHECKBOX_EMPTY) || it.text.startsWith(NOTE_CHECKBOX_DONE) })
    }

    @Test
    fun pressingEnterOnAnEmptyChecklistItemReturnsToPlainParagraph() {
        val empty = DocumentBlock(type = DocumentBlockType.CHECKLIST)
        val split = splitEditorBlockOnEnter(empty, AnnotatedString("\n"), 1)

        assertEquals(1, split.blocks.size)
        assertEquals(DocumentBlockType.PARAGRAPH, split.blocks.single().type)
        assertEquals("", split.blocks.single().text)
    }

    @Test
    fun splitChecklistPreservesTextColorAndFormattingOnBothSides() {
        val blue = 0xFF1565C0.toInt()
        val source = AnnotatedString.Builder().apply {
            append("красный/синий")
            addStyle(SpanStyle(color = Color(blue), fontWeight = FontWeight.Bold), 8, 13)
            append("\nпосле Enter")
        }.toAnnotatedString()
        val block = DocumentBlock(type = DocumentBlockType.CHECKLIST, text = "красный/синий\nпосле Enter")
        val split = splitEditorBlockOnEnter(block, source, source.length)

        assertEquals("красный/синий", split.blocks[0].text)
        assertEquals("после Enter", split.blocks[1].text)
        assertTrue(split.blocks[0].textStyles.any { it.colorArgb == blue && it.bold })
        assertEquals(1, split.targetIndex)
        assertEquals("после Enter".length, split.targetOffset)
    }

    @Test
    fun clearingTextColorPreservesOtherFormatting() {
        val blue = 0xFF1565C0.toInt()
        val styles = listOf(NoteTextStyle(0, 10, bold = true, colorArgb = blue))
        val cleared = removeTextColorFromStyles(styles, 3, 7)

        assertEquals(3, cleared.size)
        assertTrue(cleared.any { it.start == 0 && it.end == 3 && it.bold && it.colorArgb == blue })
        assertTrue(cleared.any { it.start == 3 && it.end == 7 && it.bold && it.colorArgb == null })
        assertTrue(cleared.any { it.start == 7 && it.end == 10 && it.bold && it.colorArgb == blue })
    }

}

