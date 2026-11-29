package infernics.umbra

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateContactsTest {
    @Test
    fun contactsAreSortedAlphabeticallyUsingRussianCollation() {
        val contacts = listOf(
            PrivateContact(id = "3", name = "Яна", phone = "3"),
            PrivateContact(id = "2", name = "Борис", phone = "2"),
            PrivateContact(id = "1", name = "Алексей", phone = "1")
        )

        assertEquals(
            listOf("Алексей", "Борис", "Яна"),
            sortPrivateContacts(contacts, Locale("ru")).map { it.name }
        )
    }

    @Test
    fun contactInputIsTrimmedButPhoneFormattingIsPreserved() {
        val normalized = validatePrivateContact("  Анна  ", " +49 (170) 123-45 ")

        assertEquals("Анна", normalized.first)
        assertEquals("+49 (170) 123-45", normalized.second)
    }

    @Test
    fun contactRequiresNameAndPhone() {
        assertTrue(runCatching { validatePrivateContact("", "123") }.isFailure)
        assertTrue(runCatching { validatePrivateContact("Имя", "   ") }.isFailure)
    }
}
