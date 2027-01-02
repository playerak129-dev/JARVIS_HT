package com.jarvis.assistant.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceLanguageCatalogTest {
    @Test
    fun voiceCommandsRequireBothAReadyRecognizerAndACertifiedPack() {
        assertFalse(VoiceLanguageCatalog.canUseForCommands(recognizerReady = true))
        assertFalse(VoiceLanguageCatalog.canUseForCommands(recognizerReady = false))
    }

    @Test
    fun onlyHaitianCreoleAndFrenchAreInScope() {
        assertEquals(setOf("ht", "fr"), VoiceLanguageCatalog.all().map { it.language.tag }.toSet())
    }

    @Test
    fun noUnvalidatedLanguagePackIsDownloadable() {
        assertTrue(VoiceLanguageCatalog.downloadable().isEmpty())
        assertNull(VoiceLanguageCatalog.downloadable(VoiceLanguageCatalog.Language.HAITIAN_CREOLE))
        assertNull(VoiceLanguageCatalog.downloadable(VoiceLanguageCatalog.Language.FRENCH))
    }

    @Test
    fun aPackNeedsBothValidatedEnginesAndAReleaseManifest() {
        val valid = VoiceLanguageCatalog.LanguagePack(
            language = VoiceLanguageCatalog.Language.HAITIAN_CREOLE,
            recognitionStatus = VoiceLanguageCatalog.ValidationStatus.VALIDATED,
            synthesisStatus = VoiceLanguageCatalog.ValidationStatus.VALIDATED,
            releaseManifestId = "ht-v1",
        )
        assertTrue(valid.isDownloadable)
        assertFalse(valid.copy(releaseManifestId = null).isDownloadable)
        assertFalse(valid.copy(synthesisStatus = VoiceLanguageCatalog.ValidationStatus.IN_TEST).isDownloadable)
        assertFalse(valid.copy(synthesisStatus = VoiceLanguageCatalog.ValidationStatus.FAILED).isDownloadable)
    }
}