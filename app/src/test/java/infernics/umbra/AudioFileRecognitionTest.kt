package infernics.umbra

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioFileRecognitionTest {
    @Test
    fun recognizesRecorderAacAndMp3ByExtension() {
        assertTrue(VaultFile("1", "Запись.aac", "application/octet-stream", 1, 1).isAudioLike())
        assertTrue(VaultFile("2", "music.MP3", "application/octet-stream", 1, 1).isAudioLike())
    }

    @Test
    fun recognizesAudioMimeTypes() {
        assertTrue(VaultFile("3", "track.bin", "audio/mpeg", 1, 1).isAudioLike())
    }

    @Test
    fun doesNotTreatDocumentsAsAudio() {
        assertFalse(VaultFile("4", "notes.pdf", "application/pdf", 1, 1).isAudioLike())
    }
}
