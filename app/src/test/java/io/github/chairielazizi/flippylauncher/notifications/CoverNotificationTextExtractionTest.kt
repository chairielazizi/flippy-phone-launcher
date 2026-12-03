package io.github.chairielazizi.flippylauncher.notifications

import org.junit.Assert.assertEquals
import org.junit.Test

class CoverNotificationTextExtractionTest {

    @Test
    fun bigTextExpandsWhileCompactPreviewKeepsSummaryText() {
        val (preview, expanded) = CoverNotificationListenerService.extractNotificationBodyTexts(
            text = "Hey, are we still on for dinner?",
            bigText = "Hey, are we still on for dinner? I booked a table for 7:30 PM near the station.",
            subText = null,
            textLines = null
        )

        assertEquals("Hey, are we still on for dinner?", preview)
        assertEquals(
            "Hey, are we still on for dinner? I booked a table for 7:30 PM near the station.",
            expanded
        )
    }

    @Test
    fun messagingStyleLinesJoinAllMessagesWhenExpanded() {
        val (preview, expanded) = CoverNotificationListenerService.extractNotificationBodyTexts(
            text = null,
            bigText = null,
            subText = null,
            textLines = null,
            messagingLines = listOf("Alice: On my way", "Alice: Be there in 5")
        )

        assertEquals("Alice: Be there in 5", preview)
        assertEquals("Alice: On my way\nAlice: Be there in 5", expanded)
    }

    @Test
    fun inboxStyleTextLinesJoinIntoExpandedBody() {
        val (preview, expanded) = CoverNotificationListenerService.extractNotificationBodyTexts(
            text = "2 new emails",
            bigText = null,
            subText = null,
            textLines = arrayOf("Invoice #1042 ready", "Flight check-in open")
        )

        assertEquals("2 new emails", preview)
        assertEquals("Invoice #1042 ready\nFlight check-in open", expanded)
    }

    @Test
    fun fallsBackToSubTextWhenPrimaryFieldsAreBlank() {
        val (preview, expanded) = CoverNotificationListenerService.extractNotificationBodyTexts(
            text = "   ",
            bigText = null,
            subText = "Synced 2m ago",
            textLines = null
        )

        assertEquals("Synced 2m ago", preview)
        assertEquals("Synced 2m ago", expanded)
    }
}
