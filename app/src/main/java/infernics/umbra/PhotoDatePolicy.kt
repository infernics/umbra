package infernics.umbra

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone


internal object PhotoDatePolicy {
    fun dayKey(timestampMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): Long {
        val calendar = Calendar.getInstance(timeZone).apply {
            timeInMillis = timestampMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }

    fun groupLabel(timestampMillis: Long): String =
        SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("ru")).format(Date(timestampMillis))

    fun matches(name: String, timestampMillis: Long, rawQuery: String): Boolean {
        val query = normalizeNoteSearchText(rawQuery)
        if (query.isEmpty()) return true
        if (normalizeNoteSearchText(name).contains(query)) return true
        val date = Date(timestampMillis)
        val formats = listOf(
            "dd.MM.yyyy", "d.M.yyyy", "d MMMM yyyy", "d MMM yyyy", "yyyy-MM-dd", "dd.MM"
        )
        return formats.any { pattern ->
            normalizeNoteSearchText(SimpleDateFormat(pattern, Locale.forLanguageTag("ru")).format(date)).contains(query)
        }
    }

    fun matchesFile(name: String, mimeType: String, timestampMillis: Long, rawQuery: String): Boolean {
        val query = normalizeNoteSearchText(rawQuery)
        if (query.isBlank()) return true
        if (matches(name, timestampMillis, rawQuery)) return true
        val extension = name.substringAfterLast('.', "")
        val mime = mimeType.lowercase(Locale.ROOT)
        val kindLabels = buildList {
            when {
                mime.startsWith("image/") -> addAll(listOf("фото", "изображение", "картинка"))
                mime.startsWith("video/") || (!mime.startsWith("audio/") && extension.lowercase(Locale.ROOT) in setOf("mp4", "mkv", "webm", "mov", "m4v")) -> addAll(listOf("видео", "ролик"))
                mime.startsWith("audio/") || extension.lowercase(Locale.ROOT) in setOf("mp3", "aac", "m4a", "wav", "ogg", "flac", "amr", "oga", "opus", "3gp") -> addAll(listOf("аудио", "звук", "запись"))
                extension.lowercase(Locale.ROOT) in setOf("pdf", "txt", "docx", "rtf") -> addAll(listOf("документ", "текст"))
            }
        }
        return normalizeNoteSearchText(extension).contains(query) ||
            normalizeNoteSearchText(mime).contains(query) ||
            kindLabels.any { normalizeNoteSearchText(it).contains(query) }
    }

    
    fun parseExifTimestamp(dateTime: String?, offset: String?): Long? {
        val value = dateTime?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val formatter = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).apply {
            isLenient = false
            if (!offset.isNullOrBlank() && offset.matches(Regex("[+-]\\d{2}:\\d{2}"))) {
                timeZone = TimeZone.getTimeZone("GMT$offset")
            }
        }
        val position = ParsePosition(0)
        val parsed = formatter.parse(value, position) ?: return null
        if (position.index != value.length) return null
        return parsed.time
    }
}
