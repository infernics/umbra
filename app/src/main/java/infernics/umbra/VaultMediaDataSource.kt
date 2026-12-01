package infernics.umbra

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DataSource
import java.io.IOException

/**
 * Random-access Media3 source for SNF2 encrypted videos. It indexes encrypted chunk
 * offsets, authenticates the footer, and decrypts only chunks requested by the player.
 * Plaintext exists only in one short-lived in-memory chunk buffer and is wiped on seek
 * and close; no decrypted video file is written to disk.
 */
@UnstableApi
internal class VaultMediaDataSource(
    private val repository: FileVaultRepository,
    private val fileId: String,
    private val expectedSize: Long
) : BaseDataSource(false) {
    private var chunks: List<EncryptedStreamChunk> = emptyList()
    private var currentChunkIndex = -1
    private var currentChunk: ByteArray? = null
    private var currentPosition = 0L
    private var bytesRemaining = 0L
    private var openedUri: Uri? = null
    private var transferIsStarted = false

    override fun getUri(): Uri? = openedUri

    override fun open(dataSpec: DataSpec): Long {
        transferInitializing(dataSpec)
        wipeCurrentChunk()
        if (dataSpec.position !in 0..expectedSize) throw IOException("Недопустимая позиция воспроизведения.")
        try {
            if (chunks.isEmpty()) chunks = repository.buildVideoStreamIndex(fileId)
            val indexedSize = chunks.lastOrNull()?.let { it.plainStart + it.plainLength } ?: 0L
            if (indexedSize != expectedSize) throw IOException("Размер зашифрованного видео не совпадает с метаданными.")
            currentPosition = dataSpec.position
            bytesRemaining = if (dataSpec.length == C.LENGTH_UNSET.toLong()) {
                expectedSize - dataSpec.position
            } else minOf(dataSpec.length, expectedSize - dataSpec.position)
            openedUri = dataSpec.uri
            transferStarted(dataSpec)
            transferIsStarted = true
            return bytesRemaining
        } catch (error: Exception) {
            chunks = emptyList()
            openedUri = null
            if (error is IOException) throw error
            throw IOException("Не удалось подготовить зашифрованный видеопоток.", error)
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT
        val chunk = findChunk(currentPosition)
            ?: throw IOException("Не удалось найти блок видео для текущей позиции.")
        if (currentChunkIndex != chunk.index) {
            wipeCurrentChunk()
            currentChunk = try {
                repository.decryptVideoChunk(fileId, chunk)
            } catch (error: Exception) {
                throw IOException("Не удалось расшифровать блок видео.", error)
            }
            currentChunkIndex = chunk.index
        }
        val plain = currentChunk ?: throw IOException("Блок видео недоступен.")
        val inChunkOffset = (currentPosition - chunk.plainStart).toInt()
        if (inChunkOffset !in 0 until plain.size) throw IOException("Недопустимая позиция внутри блока видео.")
        val count = minOf(length, plain.size - inChunkOffset, bytesRemaining.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
        plain.copyInto(buffer, offset, inChunkOffset, inChunkOffset + count)
        currentPosition += count.toLong()
        bytesRemaining -= count.toLong()
        bytesTransferred(count)
        return count
    }

    override fun close() {
        wipeCurrentChunk()
        openedUri = null
        currentPosition = 0L
        bytesRemaining = 0L
        if (transferIsStarted) {
            transferEnded()
            transferIsStarted = false
        }
    }

    private fun findChunk(position: Long): EncryptedStreamChunk? {
        var low = 0
        var high = chunks.lastIndex
        while (low <= high) {
            val middle = (low + high) ushr 1
            val chunk = chunks[middle]
            when {
                position < chunk.plainStart -> high = middle - 1
                position >= chunk.plainStart + chunk.plainLength -> low = middle + 1
                else -> return chunk
            }
        }
        return null
    }

    private fun wipeCurrentChunk() {
        currentChunk?.fill(0)
        currentChunk = null
        currentChunkIndex = -1
    }

    @UnstableApi
    internal class Factory(
        private val repository: FileVaultRepository,
        private val fileId: String,
        private val expectedSize: Long
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource =
            VaultMediaDataSource(repository, fileId, expectedSize)
    }
}
