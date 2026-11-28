package infernics.umbra

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentMigrationTest {
    @Test
    fun ordinaryNoteMigratesToParagraphAndKeepsFormatting() {
        val styles = listOf(NoteTextStyle(0, 4, bold = true))
        val blocks = migrateLegacyDocument(NoteKind.NOTE, "Text", styles, emptyList())
        assertEquals(1, blocks.size)
        assertEquals(DocumentBlockType.PARAGRAPH, blocks[0].type)
        assertEquals("Text", blocks[0].text)
        assertEquals(styles, blocks[0].textStyles)
    }

    @Test
    fun legacyListKeepsItemsAndCheckedState() {
        val oldItems = listOf(ChecklistItem(text = "Done", checked = true), ChecklistItem(text = "Next"))
        val blocks = migrateLegacyDocument(NoteKind.LIST, "", emptyList(), oldItems)
        assertEquals(2, blocks.size)
        assertTrue(blocks.all { it.type == DocumentBlockType.CHECKLIST })
        assertTrue(blocks[0].checked)
        assertFalse(blocks[1].checked)
        assertEquals("Done", blocks[0].text)
    }

    @Test
    fun legacyListBodyIsPreservedBeforeTasks() {
        val blocks = migrateLegacyDocument(NoteKind.LIST, "Description", emptyList(), listOf(ChecklistItem(text = "Task")))
        assertEquals(DocumentBlockType.PARAGRAPH, blocks[0].type)
        assertEquals("Description", blocks[0].text)
        assertEquals(DocumentBlockType.CHECKLIST, blocks[1].type)
        assertEquals("Task", blocks[1].text)
    }

    @Test
    fun emptyLegacyListGetsAnEditableChecklistRow() {
        val blocks = migrateLegacyDocument(NoteKind.LIST, "", emptyList(), emptyList())
        assertEquals(1, blocks.size)
        assertEquals(DocumentBlockType.CHECKLIST, blocks.single().type)
        assertEquals("", blocks.single().text)
    }
}
