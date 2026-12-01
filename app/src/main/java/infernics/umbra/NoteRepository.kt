package infernics.umbra

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.util.UUID

data class ChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val checked: Boolean = false
)

enum class NoteKind { NOTE, LIST }

enum class DocumentBlockType { PARAGRAPH, CHECKLIST }

data class DocumentBlock(
    val id: String = UUID.randomUUID().toString(),
    val type: DocumentBlockType = DocumentBlockType.PARAGRAPH,
    val text: String = "",
    val checked: Boolean = false,
    val textStyles: List<NoteTextStyle> = emptyList()
)

data class NoteTextStyle(
    val start: Int,
    val end: Int,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val colorArgb: Int? = null
)

data class NoteFolder(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class Note(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val body: String = "",
    val textStyles: List<NoteTextStyle> = emptyList(),
    val checklist: List<ChecklistItem> = emptyList(),
    val blocks: List<DocumentBlock> = emptyList(),
    val kind: NoteKind = NoteKind.NOTE,
    val updatedAt: Long = System.currentTimeMillis(),
    
    val sortOrder: Long = Long.MAX_VALUE,
    val colorArgb: Int? = null,
    val pinSalt: String? = null,
    val pinHash: String? = null,
    val folderId: String? = null,
    val tags: List<String> = emptyList()
)



internal fun migrateLegacyDocument(
    kind: NoteKind,
    body: String,
    textStyles: List<NoteTextStyle>,
    checklist: List<ChecklistItem>
): List<DocumentBlock> = buildList {
    if (body.isNotBlank() || kind == NoteKind.NOTE) add(DocumentBlock(text = body, textStyles = textStyles))
    checklist.forEach { add(DocumentBlock(type = DocumentBlockType.CHECKLIST, text = it.text, checked = it.checked)) }
    if (isEmpty() && kind == NoteKind.LIST) add(DocumentBlock(type = DocumentBlockType.CHECKLIST))
}

internal fun swapNotePositions(notes: List<Note>, draggedId: String, targetId: String): List<Note> {
    val draggedIndex = notes.indexOfFirst { it.id == draggedId }
    val targetIndex = notes.indexOfFirst { it.id == targetId }
    if (draggedIndex < 0 || targetIndex < 0 || draggedIndex == targetIndex) return notes

    return notes.toMutableList().apply {
        val dragged = this[draggedIndex]
        this[draggedIndex] = this[targetIndex]
        this[targetIndex] = dragged
    }
}


class NoteRepository(context: Context, private val crypto: Crypto) {
    private val generation = StorageGate.currentGeneration()
    private val dir = StorageGate.withAccess(generation) {
        File(context.filesDir, "notes").apply { mkdirs() }
    }
    private val catalogFile = File(dir, "catalog.enc")

    @Synchronized
    fun loadAll(): List<Note> = StorageGate.withAccess(generation) {
        val noteFiles = dir.listFiles()
            .orEmpty()
            .mapNotNull { file ->
                when {
                    file.name == catalogFile.name || file.name == "catalog.enc.bak" -> null
                    file.name.endsWith(".enc") -> file
                    file.name.endsWith(".enc.bak") -> File(dir, file.name.removeSuffix(".bak"))
                    else -> null
                }
            }
            .distinctBy { it.name }
        val notes = noteFiles.mapNotNull { file ->
                runCatching {
                    val expectedId = file.name.removeSuffix(".enc")
                    val encrypted = AtomicFileIO.readBytes(file)
                    val legacyRecord = !crypto.isContextualRecord(encrypted)
                    val jsonText = try {
                        crypto.decryptToText(encrypted, Crypto.contextAad("note-record", expectedId))
                    } finally {
                        encrypted.fill(0)
                    }
                    val json = JSONObject(jsonText)
                    require(json.getString("id") == expectedId) { "Идентификатор заметки не совпадает с именем файла." }
                    val checklistJson = json.optJSONArray("checklist") ?: JSONArray()
                    val checklist = buildList {
                        for (index in 0 until checklistJson.length()) {
                            val item = checklistJson.optJSONObject(index) ?: continue
                            add(
                                ChecklistItem(
                                    id = item.optString("id", UUID.randomUUID().toString()),
                                    text = item.optString("text", ""),
                                    checked = item.optBoolean("checked", false)
                                )
                            )
                        }
                    }
                    val storedKind = json.optString("kind", "").uppercase()
                    val kind = when (storedKind) {
                        "LIST" -> NoteKind.LIST
                        "NOTE" -> NoteKind.NOTE
                        else -> if (checklist.isNotEmpty()) NoteKind.LIST else NoteKind.NOTE
                    }
                    val updatedAt = json.optLong("updatedAt", file.lastModified())
                    val stylesJson = json.optJSONArray("textStyles") ?: JSONArray()
                    val textStyles = buildList {
                        for (index in 0 until stylesJson.length()) {
                            val style = stylesJson.optJSONObject(index) ?: continue
                            val start = style.optInt("start", -1)
                            val end = style.optInt("end", -1)
                            if (start >= 0 && end > start) {
                                add(NoteTextStyle(
                                    start, end,
                                    style.optBoolean("bold"),
                                    style.optBoolean("italic"),
                                    style.optBoolean("underline"),
                                    style.optBoolean("strikethrough"),
                                    if (style.has("colorArgb") && !style.isNull("colorArgb")) style.optInt("colorArgb") else null
                                ))
                            }
                        }
                    }
                    val blocksJson = json.optJSONArray("blocks")
                    val documentBlocks = if (blocksJson != null) buildList {
                        for (index in 0 until blocksJson.length()) {
                            val block = blocksJson.optJSONObject(index) ?: continue
                            val blockStyles = block.optJSONArray("textStyles") ?: JSONArray()
                            val parsedStyles = buildList {
                                for (styleIndex in 0 until blockStyles.length()) {
                                    val style = blockStyles.optJSONObject(styleIndex) ?: continue
                                    val start = style.optInt("start", -1)
                                    val end = style.optInt("end", -1)
                                    if (start >= 0 && end > start) add(
                                        NoteTextStyle(
                                            start, end,
                                            style.optBoolean("bold"),
                                            style.optBoolean("italic"),
                                            style.optBoolean("underline"),
                                            style.optBoolean("strikethrough"),
                                            if (style.has("colorArgb") && !style.isNull("colorArgb")) style.optInt("colorArgb") else null
                                        )
                                    )
                                }
                            }
                            add(DocumentBlock(
                                id = block.optString("id").ifBlank { UUID.randomUUID().toString() },
                                type = if (block.optString("type") == "CHECKLIST") DocumentBlockType.CHECKLIST else DocumentBlockType.PARAGRAPH,
                                text = block.optString("text", ""),
                                checked = block.optBoolean("checked", false),
                                textStyles = parsedStyles
                            ))
                        }
                    } else migrateLegacyDocument(kind, json.optString("body", ""), textStyles, checklist)
                    Note(
                        id = expectedId,
                        title = json.optString("title", ""),
                        body = json.optString("body", ""),
                        textStyles = textStyles,
                        checklist = checklist,
                        blocks = documentBlocks,
                        kind = kind,
                        updatedAt = updatedAt,
                        sortOrder = json.optLong("sortOrder", Long.MAX_VALUE),
                        colorArgb = if (json.has("colorArgb") && !json.isNull("colorArgb")) json.optInt("colorArgb") else null,
                        pinSalt = json.optString("pinSalt").takeIf { it.isNotBlank() },
                        pinHash = json.optString("pinHash").takeIf { it.isNotBlank() },
                        folderId = json.optString("folderId").takeIf { it.isNotBlank() },
                        tags = json.optJSONArray("tags")?.let { array ->
                            buildList { for (index in 0 until array.length()) {
                                val tag = array.optString(index).trim()
                                if (tag.isNotBlank()) add(tag)
                            } }
                        }.orEmpty().distinctBy { normalizeNoteSearchText(it) }
                    ).also { note ->
                        
                        if (legacyRecord || blocksJson == null) runCatching { writeNote(note, file) }
                    }
                }.getOrNull()
            }
        if (notes.any { it.sortOrder != Long.MAX_VALUE }) {
            notes.sortedWith(compareBy<Note> { it.sortOrder }.thenByDescending { it.updatedAt })
        } else {
            notes.sortedByDescending { it.updatedAt }
        }
    }


    @Synchronized
    fun loadFolders(): List<NoteFolder> = StorageGate.withAccess(generation) {
        if (!AtomicFileIO.existsRecoverable(catalogFile)) return@withAccess emptyList()
        runCatching {
            val encrypted = AtomicFileIO.readBytes(catalogFile)
            val text = try {
                crypto.decryptToText(encrypted, Crypto.contextAad("note-folders-catalog", "main"))
            } finally { encrypted.fill(0) }
            val array = JSONObject(text).optJSONArray("folders") ?: JSONArray()
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val id = item.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = item.optString("name").trim().takeIf { it.isNotBlank() } ?: continue
                    add(NoteFolder(id, name, item.optLong("createdAt", 0L)))
                }
            }.distinctBy { it.id }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun createFolder(name: String): NoteFolder = StorageGate.withAccess(generation) {
        val clean = name.trim().take(48)
        require(clean.isNotBlank()) { "Введите название папки." }
        val folders = loadFolders()
        require(folders.none { normalizeNoteSearchText(it.name) == normalizeNoteSearchText(clean) }) {
            "Папка с таким названием уже существует."
        }
        val created = NoteFolder(name = clean)
        saveFolders(folders + created)
        created
    }

    @Synchronized
    fun renameFolder(id: String, name: String) = StorageGate.withAccess(generation) {
        val clean = name.trim().take(48)
        require(clean.isNotBlank()) { "Введите название папки." }
        val folders = loadFolders()
        require(folders.any { it.id == id }) { "Папка не найдена." }
        require(folders.none { it.id != id && normalizeNoteSearchText(it.name) == normalizeNoteSearchText(clean) }) {
            "Папка с таким названием уже существует."
        }
        saveFolders(folders.map { if (it.id == id) it.copy(name = clean) else it })
    }

    @Synchronized
    fun deleteFolder(id: String) = StorageGate.withAccess(generation) {
        val folders = loadFolders()
        require(folders.any { it.id == id }) { "Папка не найдена." }
        loadAll().filter { it.folderId == id }.forEach { save(it.copy(folderId = null)) }
        saveFolders(folders.filterNot { it.id == id })
    }

    @Synchronized
    fun allTags(): List<String> = StorageGate.withAccess(generation) {
        loadAll().filterNot(::isNotePinProtected).flatMap { it.tags }.distinctBy { normalizeNoteSearchText(it) }
            .sortedBy { normalizeNoteSearchText(it) }
    }

    @Synchronized
    fun renameTag(oldName: String, newName: String) = StorageGate.withAccess(generation) {
        val clean = newName.trim().removePrefix("#").take(32)
        require(clean.isNotBlank()) { "Введите название тега." }
        val oldKey = normalizeNoteSearchText(oldName)
        loadAll().filter { note -> note.tags.any { normalizeNoteSearchText(it) == oldKey } }.forEach { note ->
            val updated = note.tags.map { if (normalizeNoteSearchText(it) == oldKey) clean else it }
                .distinctBy { normalizeNoteSearchText(it) }
            save(note.copy(tags = updated))
        }
    }

    @Synchronized
    fun deleteTag(name: String) = StorageGate.withAccess(generation) {
        val key = normalizeNoteSearchText(name)
        loadAll().filter { note -> note.tags.any { normalizeNoteSearchText(it) == key } }.forEach { note ->
            save(note.copy(tags = note.tags.filterNot { normalizeNoteSearchText(it) == key }))
        }
    }

    @Synchronized
    fun moveNotesToFolder(ids: Collection<String>, folderId: String?) = StorageGate.withAccess(generation) {
        if (folderId != null) require(loadFolders().any { it.id == folderId }) { "Папка не найдена." }
        val selected = ids.toSet()
        loadAll().filter { it.id in selected }.forEach { save(it.copy(folderId = folderId)) }
    }

    @Synchronized
    private fun saveFolders(folders: List<NoteFolder>) {
        val json = JSONObject().put("folders", JSONArray().apply {
            folders.forEach { put(JSONObject().put("id", it.id).put("name", it.name).put("createdAt", it.createdAt)) }
        })
        val encrypted = crypto.encrypt(json.toString(), Crypto.contextAad("note-folders-catalog", "main"))
        try { AtomicFileIO.writeBytes(catalogFile, encrypted) } finally { encrypted.fill(0) }
    }

    @Synchronized
    fun save(note: Note) = StorageGate.withAccess(generation) {
        val target = File(dir, "${note.id}.enc")
        val effectiveSortOrder = when {
            note.sortOrder != Long.MAX_VALUE -> note.sortOrder
            target.exists() -> readStoredSortOrder(target) ?: Long.MAX_VALUE
            else -> {
                val existing = loadAll()
                if (existing.any { it.sortOrder != Long.MAX_VALUE }) {
                    (existing.minOfOrNull { it.sortOrder } ?: 0L) - 1L
                } else Long.MAX_VALUE
            }
        }
        writeNote(note.copy(sortOrder = effectiveSortOrder), target)
    }

    
    @Synchronized
    fun reorder(orderedNotes: List<Note>) = StorageGate.withAccess(generation) {
        orderedNotes.forEachIndexed { index, note ->
            writeNote(note.copy(sortOrder = index.toLong()), File(dir, "${note.id}.enc"))
        }
    }

    @Synchronized
    fun delete(id: String) = StorageGate.withAccess(generation) {
        overwriteAndDelete(File(dir, "$id.enc"))
    }

    private fun writeNote(note: Note, target: File) {
        val checklistJson = JSONArray().apply {
            note.checklist.forEach { item ->
                put(
                    JSONObject()
                        .put("id", item.id)
                        .put("text", item.text)
                        .put("checked", item.checked)
                )
            }
        }
        val stylesJson = JSONArray().apply {
            note.textStyles.forEach { style ->
                put(JSONObject().put("start", style.start).put("end", style.end)
                    .put("bold", style.bold).put("italic", style.italic)
                    .put("underline", style.underline).put("strikethrough", style.strikethrough)
                    .put("colorArgb", style.colorArgb))
            }
        }
        val blocksJson = JSONArray().apply {
            note.blocks.forEach { block ->
                val blockStyles = JSONArray().apply {
                    block.textStyles.forEach { style ->
                        put(
                            JSONObject().put("start", style.start).put("end", style.end)
                                .put("bold", style.bold).put("italic", style.italic)
                                .put("underline", style.underline).put("strikethrough", style.strikethrough)
                                .put("colorArgb", style.colorArgb)
                        )
                    }
                }
                put(JSONObject().put("id", block.id).put("type", block.type.name).put("text", block.text)
                    .put("checked", block.checked).put("textStyles", blockStyles))
            }
        }
        val json = JSONObject()
            .put("id", note.id)
            .put("title", note.title)
            .put("body", note.body)
            .put("textStyles", stylesJson)
            .put("checklist", checklistJson)
            .put("blocks", blocksJson)
            .put("kind", note.kind.name)
            .put("updatedAt", note.updatedAt)
            .put("sortOrder", note.sortOrder)
            .put("colorArgb", note.colorArgb)
            .put("pinSalt", note.pinSalt)
            .put("pinHash", note.pinHash)
            .put("folderId", note.folderId)
            .put("tags", JSONArray().apply { note.tags.forEach { put(it) } })
        val encrypted = crypto.encrypt(json.toString(), Crypto.contextAad("note-record", note.id))
        try {
            AtomicFileIO.writeBytes(target, encrypted)
        } finally {
            encrypted.fill(0)
        }
    }

    private fun readStoredSortOrder(file: File): Long? = runCatching {
        val expectedId = file.name.removeSuffix(".enc")
        val encrypted = AtomicFileIO.readBytes(file)
        val jsonText = try {
            crypto.decryptToText(encrypted, Crypto.contextAad("note-record", expectedId))
        } finally {
            encrypted.fill(0)
        }
        val json = JSONObject(jsonText)
        require(json.getString("id") == expectedId) { "Идентификатор заметки не совпадает с именем файла." }
        json.optLong("sortOrder", Long.MAX_VALUE)
    }.getOrNull()

    private fun overwriteAndDelete(file: File) {
        if (!AtomicFileIO.existsRecoverable(file)) return
        runCatching {
            val originalLength = file.length()
            RandomAccessFile(file, "rw").use { stream ->
                stream.seek(0L)
                val zeros = ByteArray(32 * 1024)
                var remaining = originalLength
                while (remaining > 0L) {
                    val count = minOf(zeros.size.toLong(), remaining).toInt()
                    stream.write(zeros, 0, count)
                    remaining -= count.toLong()
                }
                stream.setLength(originalLength)
                stream.fd.sync()
            }
        }
        check(AtomicFileIO.delete(file)) { "Не удалось удалить заметку из хранилища." }
    }
}


internal fun normalizeNoteSearchText(value: String): String = java.text.Normalizer.normalize(
    value.lowercase(java.util.Locale.ROOT).replace('ё', 'е'),
    java.text.Normalizer.Form.NFKC
).trim()
