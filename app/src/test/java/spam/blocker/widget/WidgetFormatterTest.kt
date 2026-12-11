package spam.blocker.widget

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import spam.blocker.domain.EventChannel
import spam.blocker.domain.ScreeningEvent

class WidgetFormatterTest {

    @Test
    fun formatCountHandlesZeroSmallThousandsAndMillions() {
        assertEquals("0", WidgetFormatter.formatCount(-10))
        assertEquals("0", WidgetFormatter.formatCount(0))
        assertEquals("42", WidgetFormatter.formatCount(42))
        assertEquals("999", WidgetFormatter.formatCount(999))
        assertEquals("1k", WidgetFormatter.formatCount(1_000))
        assertEquals("1.2k", WidgetFormatter.formatCount(1_250))
        assertEquals("10.5k", WidgetFormatter.formatCount(10_500))
        assertEquals("999.9k", WidgetFormatter.formatCount(999_999))
        assertEquals("1M", WidgetFormatter.formatCount(1_000_000))
        assertEquals("2.3M", WidgetFormatter.formatCount(2_350_000))
    }

    @Test
    fun formatPeerHandlesCnapMissingCnapAndBlankPeer() {
        assertEquals(
            "+15551234567 (Scam Likely)",
            WidgetFormatter.formatPeer("+15551234567", "Scam Likely"),
        )
        assertEquals(
            "+15551234567 (Telemarketer)",
            WidgetFormatter.formatPeer("  +15551234567 ", " Telemarketer "),
        )
        assertEquals(
            "+15551234567",
            WidgetFormatter.formatPeer("+15551234567", null),
        )
        assertEquals(
            "+15551234567",
            WidgetFormatter.formatPeer("+15551234567", "   "),
        )
        assertEquals(
            "Caller Name",
            WidgetFormatter.formatPeer("   ", "Caller Name"),
        )
        assertEquals(
            "Private",
            WidgetFormatter.formatPeer("", null),
        )
        assertEquals(
            "Private",
            WidgetFormatter.formatPeer("   ", "   "),
        )
    }

    @Test
    fun formatRelativeTimeHandlesJustNowMinutesHoursAndDays() {
        val nowMs = 1_750_000_000_000L

        assertEquals("Now", WidgetFormatter.formatRelativeTime(nowMs, nowMs))
        assertEquals("Now", WidgetFormatter.formatRelativeTime(nowMs - 59_999L, nowMs))
        assertEquals("Now", WidgetFormatter.formatRelativeTime(nowMs + 10_000L, nowMs))

        assertEquals("1m", WidgetFormatter.formatRelativeTime(nowMs - 60_000L, nowMs))
        assertEquals("45m", WidgetFormatter.formatRelativeTime(nowMs - 45 * 60_000L, nowMs))
        assertEquals("59m", WidgetFormatter.formatRelativeTime(nowMs - 3_599_999L, nowMs))

        assertEquals("1h", WidgetFormatter.formatRelativeTime(nowMs - 3_600_000L, nowMs))
        assertEquals("23h", WidgetFormatter.formatRelativeTime(nowMs - 23 * 3_600_000L, nowMs))

        assertEquals("1d", WidgetFormatter.formatRelativeTime(nowMs - 86_400_000L, nowMs))
        assertEquals("7d", WidgetFormatter.formatRelativeTime(nowMs - 7 * 86_400_000L, nowMs))
    }

    @Test
    fun truncateReasonHandlesShortExactBoundaryAndLongStringsWithEllipsis() {
        assertEquals("Blocked by rule", WidgetFormatter.truncateReason("Blocked by rule", 28))
        assertEquals("Line one Line two", WidgetFormatter.truncateReason("  Line one\nLine two  ", 28))

        val exact28 = "1234567890123456789012345678"
        assertEquals(28, exact28.length)
        assertEquals(exact28, WidgetFormatter.truncateReason(exact28, 28))

        val over29 = "12345678901234567890123456789"
        assertEquals(
            "123456789012345678901234567…",
            WidgetFormatter.truncateReason(over29, 28),
        )
        assertEquals(
            "alpha…",
            WidgetFormatter.truncateReason("alpha beta gamma", 7),
        )

        assertEquals("…", WidgetFormatter.truncateReason("hello", 1))
        assertEquals("", WidgetFormatter.truncateReason("hello", 0))
        assertEquals("", WidgetFormatter.truncateReason("hello", -3))
    }

    @Test
    fun toRecentItemsMapsEventsAndAppliesLimit() {
        val nowMs = 1_750_000_000_000L
        val events = listOf(
            ScreeningEvent(
                id = 10L,
                channel = EventChannel.CALL,
                peer = "+18005550100",
                cnap = "Robo",
                timestampMs = nowMs - 120_000L,
                isBlocked = true,
                reason = "Blocked by long regex pattern",
                isTest = false,
            ),
            ScreeningEvent(
                id = 11L,
                channel = EventChannel.SMS,
                peer = "",
                cnap = null,
                timestampMs = nowMs - 2 * 3_600_000L,
                isBlocked = true,
                reason = "Spam DB",
                isTest = false,
            ),
            ScreeningEvent(
                id = 12L,
                channel = EventChannel.CALL,
                peer = "+18005550199",
                cnap = null,
                timestampMs = nowMs - 86_400_000L,
                isBlocked = true,
                reason = "STIR",
                isTest = false,
            ),
        )

        val items = WidgetFormatter.toRecentItems(
            events = events,
            nowMs = nowMs,
            limit = 2,
            maxReasonLen = 12,
        )

        assertEquals(2, items.size)
        assertEquals(
            WidgetRecentItem(
                id = 10L,
                channel = EventChannel.CALL,
                displayPeer = "+18005550100 (Robo)",
                relativeTime = "2m",
                reasonLabel = "Blocked by…",
            ),
            items[0],
        )
        assertEquals(
            WidgetRecentItem(
                id = 11L,
                channel = EventChannel.SMS,
                displayPeer = "Private",
                relativeTime = "2h",
                reasonLabel = "Spam DB",
            ),
            items[1],
        )

        assertEquals(emptyList<WidgetRecentItem>(), WidgetFormatter.toRecentItems(events, nowMs, limit = 0))
        assertEquals(emptyList<WidgetRecentItem>(), WidgetFormatter.toRecentItems(events, nowMs, limit = -1))
    }
}
