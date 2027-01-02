package com.jarvis.assistant.persona

import java.text.Normalizer
import java.util.Locale

/**
 * Deterministic text cleanup for Haitian Creole speech pipelines.
 *
 * This deliberately does not translate, rewrite spelling, expand numbers, or infer intent.
 * Recognition, routing, and speech have different requirements, so callers choose the
 * narrow operation they need.
 */
object HaitianTextNormalizer {
    /** Canonical Unicode form plus stable whitespace, preserving words and punctuation. */
    fun normalizeForRecognition(text: String): String =
        collapseWhitespace(Normalizer.normalize(text, Normalizer.Form.NFC))

    /** Recognition text prepared for exact command matching. */
    fun normalizeForRouting(text: String): String =
        normalizeForRecognition(text).lowercase(Locale.ROOT)

    /** Text prepared for speech without changing names, URLs, or technical terms. */
    fun normalizeForSpeech(text: String): String =
        normalizeForRecognition(text)

    private fun collapseWhitespace(text: String): String =
        text.trim().replace(Regex("\\s+"), " ")
}
