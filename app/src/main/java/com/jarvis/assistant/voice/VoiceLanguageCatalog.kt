package com.jarvis.assistant.voice

/**
 * Release gate for optional speech-language packs.
 *
 * A language is downloadable only after BOTH recognition and synthesis have been
 * validated together on supported Android ARM64 hardware. Candidate models are
 * deliberately not exposed as installable packages while they are under test.
 */
object VoiceLanguageCatalog {
    enum class Language(val tag: String, val displayName: String) {
        HAITIAN_CREOLE("ht", "Kreyòl ayisyen"),
        FRENCH("fr", "Français"),
    }

    enum class ValidationStatus { IN_TEST, VALIDATED, FAILED }

    data class LanguagePack(
        val language: Language,
        val recognitionStatus: ValidationStatus,
        val synthesisStatus: ValidationStatus,
        /** Set only after exact model versions, hashes, licenses and runtime are frozen. */
        val releaseManifestId: String? = null,
    ) {
        val isDownloadable: Boolean
            get() = recognitionStatus == ValidationStatus.VALIDATED &&
                synthesisStatus == ValidationStatus.VALIDATED &&
                !releaseManifestId.isNullOrBlank()
    }

    /** No pack is certified yet. See docs/VOICE_MODEL_RELEASE_GATE.md before changing status. */
    private val packs = listOf(
        LanguagePack(Language.HAITIAN_CREOLE, ValidationStatus.IN_TEST, ValidationStatus.IN_TEST),
        LanguagePack(Language.FRENCH, ValidationStatus.IN_TEST, ValidationStatus.IN_TEST),
    )

    fun all(): List<LanguagePack> = packs
    fun downloadable(): List<LanguagePack> = packs.filter { it.isDownloadable }

    /** Voice commands are enabled only when a certified pack and its recognizer are both present. */
    fun canUseForCommands(recognizerReady: Boolean): Boolean = recognizerReady && downloadable().isNotEmpty()
    fun downloadable(language: Language): LanguagePack? =
        packs.firstOrNull { it.language == language && it.isDownloadable }
}