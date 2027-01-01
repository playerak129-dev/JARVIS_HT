package com.jarvis.assistant.agent

import org.junit.Assert.assertEquals
import org.junit.Test

class ActionPolicyTest {
    @Test fun ordinaryLabeledControlsCanBeAutomated() {
        for (label in listOf("Search", "Back", "Open", "Settings", "Next")) {
            assertEquals(label, ActionPolicy.Decision.ALLOW, ActionPolicy.tapDecision(label))
        }
    }

    @Test fun sensitiveControlsRequirePhysicalReview() {
        for (label in listOf("Send", "Button: Send", "Pay now", "Delete", "OK", "Continue", "Allow", "Envoyer", "Peye", "Efase")) {
            assertEquals(label, ActionPolicy.Decision.REQUIRE_PHYSICAL_REVIEW, ActionPolicy.tapDecision(label))
            assertEquals(label, ActionPolicy.Decision.BLOCK, ActionPolicy.coordinateTapDecision(label))
        }
    }

    @Test fun missingLabelsFailClosed() {
        assertEquals(ActionPolicy.Decision.BLOCK, ActionPolicy.tapDecision(""))
        assertEquals(ActionPolicy.Decision.BLOCK, ActionPolicy.coordinateTapDecision(" "))
    }
}
