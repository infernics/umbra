package infernics.umbra

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultFileTypeTest {
    @Test
    fun recognizesSupportedDocumentFormats() {
        listOf("pdf", "txt", "docx", "rtf").forEach { extension ->
            assertTrue(extension, VaultFile("id", "file.$extension", "application/octet-stream", 10, 0).isDocumentLike())
        }
    }

    @Test
    fun recognizesVideoByMimeTypeAndExtension() {
        assertTrue(VaultFile("id", "clip.mp4", "application/octet-stream", 10, 0).isVideoLike())
        assertTrue(VaultFile("id", "clip", "video/webm", 10, 0).isVideoLike())
        assertFalse(VaultFile("id", "voice.mp3", "audio/mpeg", 10, 0).isVideoLike())
        assertFalse(VaultFile("id", "voice.3gp", "audio/3gpp", 10, 0).isVideoLike())
        assertTrue(VaultFile("id", "voice.3gp", "audio/3gpp", 10, 0).isAudioLike())
    }

    @Test
    fun unsupportedOfficeFormatsAreNotMistakenForSupportedDocuments() {
        assertFalse(VaultFile("id", "sheet.xlsx", "application/octet-stream", 10, 0).isDocumentLike())
        assertFalse(VaultFile("id", "slides.pptx", "application/octet-stream", 10, 0).isDocumentLike())
    }
}
