package com.jarvis.assistant

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import javax.crypto.spec.SecretKeySpec

@RunWith(RobolectricTestRunner::class)
class SecretStoreTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val key = SecretKeySpec(ByteArray(32) { (it + 1).toByte() }, "AES")
    private fun store() = SecretStore(context) { key }

    @Before
    fun clearPreferences() {
        context.getSharedPreferences("jarvis", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("jarvis_secrets", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun valuesAreEncryptedAtRestAndCanBeReadBack() {
        val secret = "AIza-test-secret-do-not-store-plaintext"
        store().put("gemini", secret)
        val raw = context.getSharedPreferences("jarvis_secrets", Context.MODE_PRIVATE).getString("gemini", "")
        assertTrue(raw!!.isNotBlank())
        assertFalse(raw.contains(secret))
        assertEquals(secret, store().get("gemini"))
    }

    @Test
    fun wrongKeyDoesNotReturnCiphertextOrPlaintext() {
        store().put("gemini", "secret")
        val wrong = SecretStore(context) { SecretKeySpec(ByteArray(32) { 7 }, "AES") }
        assertEquals("", wrong.get("gemini"))
    }

    @Test
    fun oldProfileKeysAreMigratedOutOfPlaintextJson() {
        val prefs = context.getSharedPreferences("jarvis", Context.MODE_PRIVATE)
        val profile = JSONObject()
            .put("id", "gemini-id")
            .put("name", "Gemini")
            .put("provider", "gemini")
            .put("base", "https://generativelanguage.googleapis.com/v1beta/openai")
            .put("key", "old-gemini-secret")
            .put("model", "auto")
            .put("effort", "medium")
        prefs.edit().putString("profiles", JSONArray().put(profile).toString()).apply()

        val settings = Settings(context, store())
        assertEquals("old-gemini-secret", settings.profiles().single().apiKey)
        assertFalse(prefs.getString("profiles", "").orEmpty().contains("old-gemini-secret"))
        assertEquals("old-gemini-secret", store().get("model:gemini-id"))
    }

    @Test
    fun legacyProviderAndCloudVoiceKeysAreMigrated() {
        val prefs = context.getSharedPreferences("jarvis", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("p.gemini.key", "legacy-provider-secret")
            .putString("p.gemini.model", "auto")
            .putString("tts_gemini_key", "legacy-voice-secret")
            .apply()

        val settings = Settings(context, store())
        assertEquals("legacy-provider-secret", settings.profiles().single().apiKey)
        assertEquals("legacy-voice-secret", settings.cloudVoice("gemini").apiKey)
        assertFalse(prefs.contains("p.gemini.key"))
        assertFalse(prefs.contains("tts_gemini_key"))
    }

    @Test
    fun deletingModelProfileErasesItsEncryptedKey() {
        val settings = Settings(context, store())
        settings.saveProfile(
            ModelProfile(
                id = "delete-me",
                name = "Gemini",
                providerId = "gemini",
                baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
                apiKey = "delete-this-secret",
                model = "auto",
            ),
        )
        assertEquals("delete-this-secret", store().get("model:delete-me"))
        settings.deleteProfile("delete-me")
        assertEquals("", store().get("model:delete-me"))
    }

    @Test
    fun runtimeKeyUsesEncryptedStorage() {
        val settings = Settings(context, store())
        settings.runtimeApiKey = "local-runtime-secret"
        assertEquals("local-runtime-secret", settings.runtimeApiKey)
        assertFalse(context.getSharedPreferences("jarvis", Context.MODE_PRIVATE).contains("runtime_key"))
    }
}
