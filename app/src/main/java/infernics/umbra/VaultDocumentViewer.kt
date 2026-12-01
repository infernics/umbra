package infernics.umbra

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Xml
import androidx.compose.foundation.Image
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.AudioAttributes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.nio.charset.Charset
import java.util.zip.ZipFile

@Composable
internal fun VaultDocumentViewerDialog(
    item: VaultFile,
    repository: FileVaultRepository,
    onDismiss: () -> Unit
) {
    var temporaryFile by remember(item.id) { mutableStateOf<File?>(null) }
    var loading by remember(item.id) { mutableStateOf(true) }
    var error by remember(item.id) { mutableStateOf<String?>(null) }
    var documentText by remember(item.id) { mutableStateOf<String?>(null) }
    var pdfPage by remember(item.id) { mutableStateOf(0) }
    var pdfPageCount by remember(item.id) { mutableStateOf(0) }
    var pdfBitmap by remember(item.id) { mutableStateOf<Bitmap?>(null) }
    var zoom by remember(item.id) { mutableStateOf(1f) }
    val pdfVerticalScroll = rememberScrollState()
    val pdfHorizontalScroll = rememberScrollState()
    val density = LocalDensity.current.density
    val extension = item.name.substringAfterLast('.', "").lowercase()

    LaunchedEffect(item.id, repository) {
        loading = true
        error = null
        val result = withContext(Dispatchers.IO) { runCatching { repository.prepareDocumentFile(item.id) } }
        result.onSuccess { temporaryFile = it }.onFailure { error = it.message ?: "Не удалось открыть документ." }
        loading = false
    }

    DisposableEffect(temporaryFile) {
        val file = temporaryFile
        onDispose {
            if (file != null) kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                runCatching { repository.deletePlaybackFile(file) }
            }
        }
    }

    LaunchedEffect(temporaryFile, extension) {
        val file = temporaryFile ?: return@LaunchedEffect
        if (extension == "pdf") return@LaunchedEffect
        loading = true
        val result = withContext(Dispatchers.IO) { runCatching { readDocumentText(file, extension) } }
        result.onSuccess { documentText = it }.onFailure { error = it.message ?: "Не удалось прочитать документ." }
        loading = false
    }

    LaunchedEffect(temporaryFile, pdfPage, extension) {
        val file = temporaryFile ?: return@LaunchedEffect
        if (extension != "pdf") return@LaunchedEffect
        loading = true
        val result = withContext(Dispatchers.IO) { runCatching { renderPdfPage(file, pdfPage) } }
        result.onSuccess { (count, bitmap) -> pdfPageCount = count; pdfBitmap = bitmap; loading = false }
            .onFailure { error = it.message ?: "Не удалось отобразить страницу PDF."; loading = false }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(Modifier.fillMaxSize().padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(item.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 2)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Закрыть") }
                }
                if (extension == "pdf" && pdfPageCount > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                        IconButton(onClick = { pdfPage = (pdfPage - 1).coerceAtLeast(0) }, enabled = pdfPage > 0) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "Предыдущая страница")
                        }
                        Text("${pdfPage + 1} / $pdfPageCount", style = MaterialTheme.typography.labelLarge)
                        IconButton(onClick = { pdfPage = (pdfPage + 1).coerceAtMost(pdfPageCount - 1) }, enabled = pdfPage + 1 < pdfPageCount) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Следующая страница")
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { zoom = (zoom - 0.15f).coerceAtLeast(0.55f) }) { Icon(Icons.Default.Remove, contentDescription = "Уменьшить") }
                        IconButton(onClick = { zoom = (zoom + 0.15f).coerceAtMost(2.5f) }) { Icon(Icons.Default.Add, contentDescription = "Увеличить") }
                    }
                }
                Box(Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                    when {
                        loading -> CircularProgressIndicator()
                        error != null -> Text(error!!, color = MaterialTheme.colorScheme.error)
                        extension == "pdf" && pdfBitmap != null -> Box(
                            Modifier.fillMaxSize().verticalScroll(pdfVerticalScroll).horizontalScroll(pdfHorizontalScroll),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = pdfBitmap!!.asImageBitmap(),
                                contentDescription = item.name,
                                modifier = Modifier
                                    .size((pdfBitmap!!.width / density * zoom).dp, (pdfBitmap!!.height / density * zoom).dp),
                                contentScale = ContentScale.FillBounds
                            )
                        }
                        documentText != null -> SelectionContainer {
                            Text(
                                documentText!!,
                                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = if (extension == "txt") FontFamily.Monospace else FontFamily.Default
                            )
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
internal fun VaultVideoPlayerDialog(
    item: VaultFile,
    repository: FileVaultRepository,
    onPositionSaved: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var showSpeedMenu by remember(item.id) { mutableStateOf(false) }
    var playbackSpeed by remember(item.id) { mutableStateOf(1f) }
    var playbackError by remember(item.id) { mutableStateOf<String?>(null) }
    val player = remember(item.id, repository) {
        val factory = VaultMediaDataSource.Factory(repository, item.id, item.sizeBytes)
        val mediaSourceFactory = DefaultMediaSourceFactory(factory)
        ExoPlayer.Builder(context).setMediaSourceFactory(mediaSourceFactory).build().apply {
            setMediaItem(MediaItem.Builder().setUri("umbra-vault://${item.id}").setMimeType(item.mimeType).build())
            if (item.playbackPositionMs > 0L) seekTo(item.playbackPositionMs)
            setAudioAttributes(AudioAttributes.DEFAULT, true)
            playWhenReady = true
            prepare()
        }
    }
    fun currentSavedPosition(): Long = if (player.playbackState == androidx.media3.common.Player.STATE_ENDED) 0L
        else player.currentPosition.coerceAtLeast(0L)
    fun savePlayerPosition() {
        val position = currentSavedPosition()
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            val result = runCatching { repository.updatePlaybackPosition(item.id, position) }
            if (result.isSuccess) withContext(Dispatchers.Main) { onPositionSaved(position) }
        }
    }
    fun closePlayer() {
        onPositionSaved(currentSavedPosition())
        onDismiss()
    }
    LaunchedEffect(player) {
        while (true) {
            delay(5_000L)
            val position = if (player.playbackState == androidx.media3.common.Player.STATE_ENDED) 0L
                else player.currentPosition.coerceAtLeast(0L)
            val result = withContext(Dispatchers.IO) { runCatching { repository.updatePlaybackPosition(item.id, position) } }
            if (result.isSuccess) onPositionSaved(position)
        }
    }
    DisposableEffect(player) {
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                playbackError = "Не удалось воспроизвести видео. Возможно, кодек не поддерживается устройством."
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener); savePlayerPosition(); player.release() }
    }
    Dialog(onDismissRequest = ::closePlayer, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            color = androidx.compose.ui.graphics.Color.Black,
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(item.name, color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.weight(1f), maxLines = 1)
                    Box {
                        TextButton(onClick = { showSpeedMenu = true }) { Text("${playbackSpeed}×", color = androidx.compose.ui.graphics.Color.White) }
                        DropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }) {
                            listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { speed ->
                                DropdownMenuItem(text = { Text("${speed}×") }, onClick = {
                                    playbackSpeed = speed
                                    player.setPlaybackSpeed(speed)
                                    showSpeedMenu = false
                                })
                            }
                        }
                    }
                    IconButton(onClick = ::closePlayer) { Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = androidx.compose.ui.graphics.Color.White) }
                }
                Box(Modifier.fillMaxSize().weight(1f)) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { viewContext -> PlayerView(viewContext).apply { this.player = player; useController = true } },
                        update = { it.player = player }
                    )
                    playbackError?.let { error ->
                        Text(error, modifier = Modifier.align(Alignment.Center).padding(24.dp), color = androidx.compose.ui.graphics.Color.White)
                    }
                }
            }
        }
    }
}

private fun readDocumentText(file: File, extension: String): String {
    require(file.length() <= 8L * 1024L * 1024L) { "Документ слишком большой для текстового просмотра (лимит 8 МБ)." }
    return when (extension) {
        "txt" -> file.readText(Charsets.UTF_8).removePrefix("\uFEFF")
        "docx" -> readDocxText(file)
        "rtf" -> decodeRtf(file.readText(Charset.forName("ISO-8859-1")))
        else -> error("Формат документа не поддерживается.")
    }
}

private fun renderPdfPage(file: File, pageIndex: Int): Pair<Int, Bitmap> {
    val renderer = PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY))
    val result = renderer.use { activeRenderer ->
        require(activeRenderer.pageCount > 0) { "PDF не содержит страниц." }
        val count = activeRenderer.pageCount
        val index = pageIndex.coerceIn(0, count - 1)
        activeRenderer.openPage(index).use { page ->
            val scale = minOf(1600f / page.width, 2000f / page.height, 2.5f).coerceAtLeast(0.5f)
            val bitmap = Bitmap.createBitmap((page.width * scale).toInt().coerceAtLeast(1), (page.height * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            count to bitmap
        }
    }
    return result
}

private fun readDocxText(file: File): String {
    ZipFile(file).use { zip ->
        val entry = zip.getEntry("word/document.xml") ?: error("В DOCX не найден основной текст документа.")
        zip.getInputStream(entry).use { input ->
            val parser = Xml.newPullParser()
            require(entry.size in 0..(8L * 1024L * 1024L)) { "DOCX содержит слишком большой XML-раздел." }
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
            parser.setInput(input, "UTF-8")
            val output = StringBuilder()
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    when (parser.name) {
                        "p" -> if (output.isNotEmpty() && output.last() != '\n') output.append('\n')
                        "t" -> {
                            output.append(parser.nextText())
                            require(output.length <= 2_000_000) { "Текст документа превышает допустимый объём." }
                        }
                        "tab" -> output.append('\t')
                        "br" -> output.append('\n')
                    }
                }
                event = parser.next()
            }
            return output.toString().trimEnd()
        }
    }
}

private fun decodeRtf(source: String): String {
    val codePage = Regex("\\\\ansicpg(\\d+)").find(source)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1252
    val ansiCharset = runCatching { Charset.forName("windows-$codePage") }.getOrElse { Charset.forName("windows-1252") }
    val text = source.replace("\\{", "\u0001").replace("\\}", "\u0002").replace("\\\\", "\u0003")
    val out = StringBuilder(text.length)
    val groupStack = ArrayDeque<Boolean>()
    var skippedDestinationDepth = 0
    var unicodeFallbackCount = 1
    var fallbackCharactersToSkip = 0
    var index = 0

    while (index < text.length) {
        val ch = text[index]
        when (ch) {
            '{' -> {
                val prefix = text.substring(index + 1, minOf(text.length, index + 40))
                val ignored = prefix.startsWith("\\*") || Regex("^\\\\(fonttbl|colortbl|stylesheet|info|pict|object|header|footer|filetbl|listtable|listoverridetable|generator)\\b").containsMatchIn(prefix)
                groupStack.addLast(ignored)
                if (ignored) skippedDestinationDepth++
                index++
            }
            '}' -> {
                if (groupStack.isNotEmpty() && groupStack.removeLast()) skippedDestinationDepth = (skippedDestinationDepth - 1).coerceAtLeast(0)
                index++
            }
            '\\' -> {
                index++
                if (index >= text.length) break
                val next = text[index]
                when {
                    next == '\'' && index + 2 < text.length -> {
                        if (skippedDestinationDepth == 0) {
                            runCatching { out.append(byteArrayOf(text.substring(index + 1, index + 3).toInt(16).toByte()).toString(ansiCharset)) }
                        }
                        index += 3
                    }
                    next.isLetter() -> {
                        val wordStart = index
                        while (index < text.length && text[index].isLetter()) index++
                        val word = text.substring(wordStart, index)
                        val numberStart = index
                        if (index < text.length && (text[index] == '-' || text[index].isDigit())) {
                            if (text[index] == '-') index++
                            while (index < text.length && text[index].isDigit()) index++
                        }
                        val number = text.substring(numberStart, index).toIntOrNull()
                        if (index < text.length && text[index] == ' ') index++
                        if (skippedDestinationDepth == 0) {
                            when (word) {
                                "par", "line" -> out.append('\n')
                                "tab" -> out.append('\t')
                                "uc" -> unicodeFallbackCount = (number ?: 1).coerceIn(0, 16)
                                "u" -> number?.let {
                                    out.append(it.toChar())
                                    fallbackCharactersToSkip = unicodeFallbackCount
                                }
                            }
                        }
                    }
                    else -> {
                        if (skippedDestinationDepth == 0) {
                            when (next) {
                                '~' -> out.append(' ')
                                '-' -> out.append('\u00AD')
                                '_' -> out.append('\u2011')
                                else -> if (next in "{}\\") out.append(next)
                            }
                        }
                        index++
                    }
                }
            }
            else -> {
                if (skippedDestinationDepth == 0) {
                    if (fallbackCharactersToSkip > 0) fallbackCharactersToSkip--
                    else if (ch !in "\r\n") {
                        when (ch) {
                            '\u0001' -> out.append('{')
                            '\u0002' -> out.append('}')
                            '\u0003' -> out.append('\\')
                            else -> if (ch.code > 127) out.append(byteArrayOf(ch.code.toByte()).toString(ansiCharset)) else out.append(ch)
                        }
                    }
                }
                index++
            }
        }
    }
    return out.toString().trim()
}
