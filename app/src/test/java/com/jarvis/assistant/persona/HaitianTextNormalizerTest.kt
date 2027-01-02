package com.jarvis.assistant.persona

import org.junit.Assert.assertEquals
import org.junit.Test

class HaitianTextNormalizerTest {
    @Test
    fun recognitionCollapsesWhitespaceWithoutChangingWords() {
        assertEquals(
            "Bonjou, kijan ou ye?",
            HaitianTextNormalizer.normalizeForRecognition("  Bonjou,\n\t kijan   ou ye?  "),
        )
    }

    @Test
    fun routingUsesLocaleIndependentLowercase() {
        assertEquals(
            "ouvri youtube",
            HaitianTextNormalizer.normalizeForRouting("  OUVRI   YouTube  "),
        )
    }

    @Test
    fun speechPreservesNamesUrlsAndPunctuation() {
        val input = "Mwen rele JIMMY. Vizite https://example.com!"
        assertEquals(input, HaitianTextNormalizer.normalizeForSpeech(input))
    }

    @Test
    fun recognitionUsesCanonicalUnicodeComposition() {
        assertEquals(
            "kreyòl",
            HaitianTextNormalizer.normalizeForRecognition("kreyol\u006f\u0300"),
        )
    }

    @Test
    fun emptyInputStaysEmpty() {
        assertEquals("", HaitianTextNormalizer.normalizeForRecognition("  \n  "))
    }
}
