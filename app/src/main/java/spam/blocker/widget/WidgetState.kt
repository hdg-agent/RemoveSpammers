package spam.blocker.widget

import spam.blocker.domain.EventChannel
import spam.blocker.domain.ScreeningEvent

data class WidgetRecentItem(
    val id: Long,
    val channel: EventChannel,
    val displayPeer: String,
    val relativeTime: String,
    val reasonLabel: String,
)

object WidgetFormatter {
    fun formatCount(count: Int): String {
        val safe = count.coerceAtLeast(0)
        return when {
            safe < 1_000 -> safe.toString()
            safe < 1_000_000 -> {
                val tenths = safe / 100
                val whole = tenths / 10
                val dec = tenths % 10
                if (dec == 0) "${whole}k" else "${whole}.${dec}k"
            }

            else -> {
                val tenths = safe / 100_000
                val whole = tenths / 10
                val dec = tenths % 10
                if (dec == 0) "${whole}M" else "${whole}.${dec}M"
            }
        }
    }

    fun formatPeer(peer: String, cnap: String?): String {
        val cleanPeer = peer.trim()
        val cleanCnap = cnap?.trim().orEmpty()
        return when {
            cleanPeer.isEmpty() && cleanCnap.isEmpty() -> "Private"
            cleanPeer.isEmpty() -> cleanCnap
            cleanCnap.isEmpty() -> cleanPeer
            else -> "$cleanPeer ($cleanCnap)"
        }
    }

    fun formatRelativeTime(eventTimeMs: Long, nowMs: Long): String {
        val diffMs = (nowMs - eventTimeMs).coerceAtLeast(0L)
        val minutes = diffMs / 60_000L
        val hours = diffMs / 3_600_000L
        val days = diffMs / 86_400_000L
        return when {
            minutes < 1L -> "Now"
            hours < 1L -> "${minutes}m"
            days < 1L -> "${hours}h"
            else -> "${days}d"
        }
    }

    fun truncateReason(reason: String, maxLen: Int = 28): String {
        val cleaned = reason.replace('\n', ' ').trim()
        if (maxLen <= 0) return ""
        if (cleaned.length <= maxLen) return cleaned
        if (maxLen == 1) return "…"
        return cleaned.take(maxLen - 1).trimEnd() + "…"
    }

    fun toRecentItems(
        events: List<ScreeningEvent>,
        nowMs: Long,
        limit: Int = 6,
        maxReasonLen: Int = 28,
    ): List<WidgetRecentItem> {
        return events
            .take(limit.coerceAtLeast(0))
            .map { event ->
                WidgetRecentItem(
                    id = event.id,
                    channel = event.channel,
                    displayPeer = formatPeer(event.peer, event.cnap),
                    relativeTime = formatRelativeTime(event.timestampMs, nowMs),
                    reasonLabel = truncateReason(event.reason, maxReasonLen),
                )
            }
    }
}
