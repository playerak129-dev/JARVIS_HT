package com.jarvis.assistant.agent

/** Known navigation labels and explicit spoken affirmations for app-generated confirmation prompts. */
object SensitiveActions {
    const val MANUAL = "Please review and complete that action on your phone."
    private val navigationLabels = setOf("search", "back", "home", "menu", "close", "next page", "previous page",
        "खोजें", "वापस", "मेन्यू")

    fun canNavigate(label: String, editable: Boolean): Boolean =
        (editable && !needsConfirmation(label)) || label.trim().lowercase() in navigationLabels

    private val SENSITIVE = Regex(
        """(?<![\p{L}\p{N}])(send|call|dial|post|tweet|publish|share|reply|pay|payment|transfer|withdraw|deposit|refund|place order|buy|purchase|checkout|subscribe|delete|remove|erase|trash|discard|clear|submit|confirm|continue|proceed|agree|accept|done|finish|complete|ok|okay|yes|approve|authorize|grant|allow|enable|disable|turn on|turn off|permission|record|recording|envoyer|envoi|appeler|appel|payer|paiement|transférer|transferer|commander|acheter|supprimer|effacer|retirer|publier|partager|répondre|repondre|confirmer|autoriser|permettre|activer|désactiver|accepter|continuer|terminer|voye|rele|peye|transfere|achte|efase|retire|pibliye|pataje|reponn|konfime|aksepte|pemet|pèmèt|aktive|dezaktive|otorize|kontinye|fini)(?![\p{L}\p{N}])""",
        RegexOption.IGNORE_CASE,
    )

    /** True only for a clear yes. Anything unclear, or containing a no, counts as "not confirmed". */
    fun isYes(answer: String?): Boolean {
        return answer?.trim()?.trimEnd('.', '!', '?')?.lowercase()?.replace(Regex("\\s+"), " ") in affirmative
    }
}
