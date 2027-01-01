package com.jarvis.assistant.agent

/**
 * Central fail-closed decision for UI taps.
 *
 * The model may navigate clearly labeled ordinary controls. Sensitive controls require a real
 * physical user tap in the accessibility service. Missing labels are blocked because their effect
 * cannot be classified reliably.
 */
object ActionPolicy {
    enum class Decision { ALLOW, REQUIRE_PHYSICAL_REVIEW, BLOCK }

    fun tapDecision(label: String): Decision = when {
        label.isBlank() -> Decision.BLOCK
        SensitiveActions.needsConfirmation(label) -> Decision.REQUIRE_PHYSICAL_REVIEW
        else -> Decision.ALLOW
    }

    /** Raw coordinates cannot safely request a physical review of the exact target. */
    fun coordinateTapDecision(label: String): Decision = when (tapDecision(label)) {
        Decision.ALLOW -> Decision.ALLOW
        Decision.REQUIRE_PHYSICAL_REVIEW, Decision.BLOCK -> Decision.BLOCK
    }
}
