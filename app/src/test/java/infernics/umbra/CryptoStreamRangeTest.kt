package infernics.umbra

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.RandomAccessFile

class CryptoStreamRangeTest {
    @Test
    fun randomAccessDecryptsOnlyRequestedChunksEvenWhenSourceProducedShortChunks() {
        val plain = ByteArray(180_000) { index -> (index * 31).toByte() }
        val crypto = Crypto.fromRawKeyBytes(ByteArray(32) { (it + 1).toByte() })
        val aad = Crypto.contextAad("file-data", "test-video")
        val encryptedFile = File.createTempFile("umbra-stream-range-", ".enc")
        try {
            FileOutputStream(encryptedFile).use { output ->
                crypto.encryptStream(ShortReadInputStream(plain, 8_191), output, aad)
            }
            val chunks = RandomAccessFile(encryptedFile, "r").use { input ->
                crypto.buildStreamChunkIndex(input, aad, plain.size.toLong())
            }
            assertTrue(chunks.size > 2)

            val start = 71_234L
            val length = 83_456
            val end = start + length
            val output = ByteArrayOutputStream(length)
            chunks.filter { it.plainStart < end && it.plainStart + it.plainLength > start }.forEach { chunk ->
                val decrypted = RandomAccessFile(encryptedFile, "r").use { input ->
                    crypto.decryptStreamChunk(input, chunk, aad)
                }
                try {
                    val from = (start - chunk.plainStart).coerceAtLeast(0L).toInt()
                    val to = (end - chunk.plainStart).coerceAtMost(chunk.plainLength.toLong()).toInt()
                    output.write(decrypted, from, to - from)
                } finally {
                    decrypted.fill(0)
                }
            }
            assertArrayEquals(plain.copyOfRange(start.toInt(), end.toInt()), output.toByteArray())
        } finally {
            encryptedFile.delete()
            crypto.destroy()
            aad.fill(0)
            plain.fill(0)
        }
    }

    @Test
    fun randomAccessIndexRejectsTamperedAuthenticatedFooter() {
        val plain = ByteArray(90_000) { (it * 7).toByte() }
        val crypto = Crypto.fromRawKeyBytes(ByteArray(32) { (it + 3).toByte() })
        val aad = Crypto.contextAad("file-data", "tampered-video")
        val encryptedFile = File.createTempFile("umbra-stream-footer-", ".enc")
        try {
            FileOutputStream(encryptedFile).use { output -> crypto.encryptStream(ShortReadInputStream(plain, 4093), output, aad) }
            RandomAccessFile(encryptedFile, "rw").use { file ->
                file.seek(file.length() - 1)
                val last = file.readByte().toInt()
                file.seek(file.length() - 1)
                file.writeByte(last xor 0x01)
            }
            val error = runCatching {
                RandomAccessFile(encryptedFile, "r").use { crypto.buildStreamChunkIndex(it, aad, plain.size.toLong()) }
            }.exceptionOrNull()
            assertNotNull("A modified footer must fail authentication", error)
        } finally {
            encryptedFile.delete()
            crypto.destroy()
            aad.fill(0)
            plain.fill(0)
        }
    }

    private class ShortReadInputStream(
        private val data: ByteArray,
        private val maximumRead: Int
    ) : InputStream() {
        private var position = 0
        override fun read(): Int = if (position >= data.size) -1 else data[position++].toInt() and 0xff
        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (position >= data.size) return -1
            val count = minOf(length, maximumRead, data.size - position)
            data.copyInto(buffer, offset, position, position + count)
            position += count
            return count
        }
    }
}
