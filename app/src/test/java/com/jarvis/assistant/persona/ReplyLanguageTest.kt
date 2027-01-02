package com.jarvis.assistant.persona

import com.jarvis.assistant.service.JarvisService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplyLanguageTest {

    @Test
    fun productRepliesAreLimitedToCreoleAndFrench() {
        val instruction = ReplyLanguage.instruction("en")
        assertTrue(instruction.contains("Haitian Creole or French"))
        assertTrue(instruction.contains("answer in Haitian Creole"))
        assertTrue(instruction.contains("Do not switch to English or Hindi"))
    }

    @Test
    fun legacyEnglishAndHindiPreferencesCannotForceEnglishReplies() {
        assertEquals(ReplyLanguage.instruction("en"), ReplyLanguage.instruction("hi"))
        assertEquals(ReplyLanguage.instruction("en"), ReplyLanguage.instruction("ht"))
        assertEquals(ReplyLanguage.instruction("en"), ReplyLanguage.instruction("fr"))
    }

    @Test
    fun chatPromptUsesTheNewProductLanguagePolicy() {
        val prompt = JarvisService.chatPrompt("en")
        assertTrue(prompt.contains("Haitian Creole or French"))
        assertTrue(prompt.contains("Do not switch to English or Hindi"))
    }
}
