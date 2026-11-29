package infernics.umbra

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.Collator
import java.util.Locale
import java.util.UUID

data class PrivateContact(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val phone: String
)

internal fun sortPrivateContacts(
    contacts: List<PrivateContact>,
    locale: Locale = Locale.getDefault()
): List<PrivateContact> {
    val collator = Collator.getInstance(locale).apply { strength = Collator.PRIMARY }
    return contacts.sortedWith { first, second ->
        val byName = collator.compare(first.name.trim(), second.name.trim())
        if (byName != 0) byName else first.id.compareTo(second.id)
    }
}

internal fun validatePrivateContact(name: String, phone: String): Pair<String, String> {
    val normalizedName = name.trim()
    val normalizedPhone = phone.trim()
    require(normalizedName.isNotEmpty()) { "Введите имя контакта." }
    require(normalizedName.length <= 128) { "Имя контакта слишком длинное." }
    require(normalizedPhone.isNotEmpty()) { "Введите номер телефона." }
    require(normalizedPhone.length <= 64) { "Номер телефона слишком длинный." }
    return normalizedName to normalizedPhone
}

class ContactRepository(
    context: Context,
    private val crypto: Crypto,
    directoryName: String = DIRECTORY_NAME,
    vaultContext: String = MAIN_VAULT_CONTEXT
) {
    private val generation = StorageGate.currentGeneration()
    private val directory = StorageGate.withAccess(generation) {
        File(context.filesDir, directoryName).apply {
            check(isDirectory || mkdirs()) { "Не удалось подготовить зашифрованное хранилище контактов." }
        }
    }
    private val contactsFile = File(directory, FILE_NAME)
    private val contactsAad = Crypto.contextAad("private-contacts", vaultContext)

    @Synchronized
    fun loadAll(): List<PrivateContact> = StorageGate.withAccess(generation) {
        if (!AtomicFileIO.existsRecoverable(contactsFile)) return@withAccess emptyList()
        val encrypted = AtomicFileIO.readBytes(contactsFile)
        val jsonText = try {
            crypto.decryptToText(encrypted, contactsAad)
        } finally {
            encrypted.fill(0)
        }
        val root = JSONObject(jsonText)
        require(root.optInt("version", 0) == FORMAT_VERSION) { "Неизвестный формат списка контактов." }
        val items = root.optJSONArray("contacts") ?: JSONArray()
        require(items.length() <= MAX_CONTACTS) { "В хранилище слишком много контактов." }
        val loaded = buildList {
            for (index in 0 until items.length()) {
                val item = items.optJSONObject(index) ?: continue
                val id = item.optString("id").takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
                val (name, phone) = validatePrivateContact(
                    item.optString("name"),
                    item.optString("phone")
                )
                add(PrivateContact(id, name, phone))
            }
        }
        require(loaded.map { it.id }.distinct().size == loaded.size) { "В списке контактов обнаружены повторяющиеся записи." }
        sortPrivateContacts(loaded)
    }

    @Synchronized
    fun saveAll(contacts: List<PrivateContact>) = StorageGate.withAccess(generation) {
        require(contacts.size <= MAX_CONTACTS) { "Достигнут предел количества контактов." }
        require(contacts.all { it.id.isNotBlank() && it.id.length <= 128 }) { "Некорректный идентификатор контакта." }
        require(contacts.map { it.id }.distinct().size == contacts.size) { "В списке контактов обнаружены повторяющиеся записи." }
        val normalized = contacts.map { contact ->
            val (name, phone) = validatePrivateContact(contact.name, contact.phone)
            contact.copy(name = name, phone = phone)
        }
        val array = JSONArray().apply {
            sortPrivateContacts(normalized).forEach { contact ->
                put(
                    JSONObject()
                        .put("id", contact.id)
                        .put("name", contact.name)
                        .put("phone", contact.phone)
                )
            }
        }
        val plaintext = JSONObject()
            .put("version", FORMAT_VERSION)
            .put("contacts", array)
            .toString()
        val encrypted = crypto.encrypt(plaintext, contactsAad)
        try {
            AtomicFileIO.writeBytes(contactsFile, encrypted)
        } finally {
            encrypted.fill(0)
        }
    }

    companion object {
        const val DIRECTORY_NAME = "contacts"
        const val FILE_NAME = "contacts.enc"
        private const val FORMAT_VERSION = 1
        private const val MAX_CONTACTS = 10000
        const val MAIN_VAULT_CONTEXT = "main-vault"
        const val HIDDEN_VAULT_CONTEXT = "hidden-vault"
    }
}


internal fun validatePrivateContactsBackup(
    crypto: Crypto,
    encryptedFile: File,
    vaultContext: String = ContactRepository.MAIN_VAULT_CONTEXT
) {
    require(encryptedFile.isFile && encryptedFile.length() in 1L..(16L * 1024L * 1024L)) {
        "Некорректный размер списка контактов в резервной копии."
    }
    val encrypted = encryptedFile.readBytes()
    val jsonText = try {
        crypto.decryptToText(
            encrypted,
            Crypto.contextAad("private-contacts", vaultContext)
        )
    } finally {
        encrypted.fill(0)
    }
    val root = JSONObject(jsonText)
    require(root.optInt("version", 0) == 1) { "Неизвестный формат списка контактов в резервной копии." }
    val entries = root.optJSONArray("contacts") ?: JSONArray()
    require(entries.length() <= 10000) { "В резервной копии слишком много контактов." }
    val ids = HashSet<String>()
    for (index in 0 until entries.length()) {
        val entry = entries.optJSONObject(index) ?: error("Повреждена запись контакта в резервной копии.")
        val id = entry.optString("id")
        require(id.isNotBlank() && ids.add(id)) { "В резервной копии обнаружены повторяющиеся или пустые идентификаторы контактов." }
        validatePrivateContact(entry.optString("name"), entry.optString("phone"))
    }
}
