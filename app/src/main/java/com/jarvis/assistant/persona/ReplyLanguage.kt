package com.jarvis.assistant.persona

/**
 * Product response-language policy.
 *
 * The legacy preference still contains "en" or "hi" on upgraded installs. It is deliberately not
 * used to select a product response language: JARVIS HT supports Haitian Creole and French only.
 * Until an explicit language selector is added, match the language used by the person and default
 * to Haitian Creole when it is unclear.
 */
object ReplyLanguage {
    fun instruction(legacySpeechLanguage: String): String =
        "Answer in Haitian Creole or French, matching the language used by the user. " +
            "If the user's language is unclear, answer in Haitian Creole. " +
            "Keep the reply natural and concise. Do not switch to English or Hindi. " +
            "If the user asks about text in another language, explain it in Haitian Creole or French."
}
