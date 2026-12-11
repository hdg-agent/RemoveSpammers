package spam.blocker.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class EventChannel {
    CALL,
    SMS,
}

data class ScreeningEvent(
    val id: Long,
    val channel: EventChannel,
    val peer: String,
    val cnap: String?,
    val timestampMs: Long,
    val isBlocked: Boolean,
    val reason: String,
    val isTest: Boolean,
)

data class DailyBucket(
    val dayOffsetFromToday: Int,
    val epochDay: Long,
    val blockedCalls: Int,
    val blockedSms: Int,
) {
    val totalBlocked: Int
        get() = blockedCalls + blockedSms
}

data class ProtectionStats(
    val blockedToday: Int,
    val blockedCalls7d: Int,
    val blockedSms7d: Int,
    val blockedTotal7d: Int,
    val allowedTotal7d: Int,
    val blockedAllTime: Int,
    val dailyBuckets7d: List<DailyBucket>,
    val recentBlocked: List<ScreeningEvent>,
)

object StatsCalculator {
    private const val WINDOW_DAYS = 7

    fun windowStartMillis(
        nowMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
        return today.minusDays((WINDOW_DAYS - 1).toLong())
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    fun empty(
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): ProtectionStats {
        val todayEpochDay = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate().toEpochDay()
        val buckets = (-(WINDOW_DAYS - 1)..0).map { offset ->
            DailyBucket(
                dayOffsetFromToday = offset,
                epochDay = todayEpochDay + offset,
                blockedCalls = 0,
                blockedSms = 0,
            )
        }
        return ProtectionStats(
            blockedToday = 0,
            blockedCalls7d = 0,
            blockedSms7d = 0,
            blockedTotal7d = 0,
            allowedTotal7d = 0,
            blockedAllTime = 0,
            dailyBuckets7d = buckets,
            recentBlocked = emptyList(),
        )
    }

    fun compute(
        events: List<ScreeningEvent>,
        nowMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        recentLimit: Int = 6,
    ): ProtectionStats {
        val realEvents = events.filter { !it.isTest }
        val blockedAllTime = realEvents.count { it.isBlocked }
        val recentCandidates = realEvents.filter { it.isBlocked }
        return computeWindowed(
            windowEvents = realEvents,
            recentBlockedCandidates = recentCandidates,
            blockedAllTime = blockedAllTime,
            nowMs = nowMs,
            zoneId = zoneId,
            recentLimit = recentLimit,
        )
    }

    fun computeWindowed(
        windowEvents: List<ScreeningEvent>,
        recentBlockedCandidates: List<ScreeningEvent>,
        blockedAllTime: Int,
        nowMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        recentLimit: Int = 6,
    ): ProtectionStats {
        val todayEpochDay = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate().toEpochDay()
        val windowStartEpochDay = todayEpochDay - (WINDOW_DAYS - 1)

        val blockedCallsByDay = HashMap<Long, Int>(WINDOW_DAYS)
        val blockedSmsByDay = HashMap<Long, Int>(WINDOW_DAYS)

        var blockedCalls7d = 0
        var blockedSms7d = 0
        var allowedTotal7d = 0

        for (event in windowEvents) {
            if (event.isTest) continue
            val eventEpochDay = Instant.ofEpochMilli(event.timestampMs)
                .atZone(zoneId)
                .toLocalDate()
                .toEpochDay()

            if (eventEpochDay in windowStartEpochDay..todayEpochDay) {
                if (event.isBlocked) {
                    when (event.channel) {
                        EventChannel.CALL -> {
                            blockedCalls7d++
                            blockedCallsByDay[eventEpochDay] =
                                (blockedCallsByDay[eventEpochDay] ?: 0) + 1
                        }

                        EventChannel.SMS -> {
                            blockedSms7d++
                            blockedSmsByDay[eventEpochDay] =
                                (blockedSmsByDay[eventEpochDay] ?: 0) + 1
                        }
                    }
                } else {
                    allowedTotal7d++
                }
            }
        }

        val dailyBuckets7d = (-(WINDOW_DAYS - 1)..0).map { offset ->
            val epochDay = todayEpochDay + offset
            DailyBucket(
                dayOffsetFromToday = offset,
                epochDay = epochDay,
                blockedCalls = blockedCallsByDay[epochDay] ?: 0,
                blockedSms = blockedSmsByDay[epochDay] ?: 0,
            )
        }

        val blockedToday = dailyBuckets7d.last().totalBlocked
        val blockedTotal7d = blockedCalls7d + blockedSms7d
        val safeRecentLimit = recentLimit.coerceAtLeast(0)
        val recentBlocked = if (safeRecentLimit == 0) {
            emptyList()
        } else {
            recentBlockedCandidates
                .asSequence()
                .filter { !it.isTest && it.isBlocked }
                .sortedWith(
                    compareByDescending<ScreeningEvent> { it.timestampMs }
                        .thenByDescending { it.id }
                )
                .take(safeRecentLimit)
                .toList()
        }

        return ProtectionStats(
            blockedToday = blockedToday,
            blockedCalls7d = blockedCalls7d,
            blockedSms7d = blockedSms7d,
            blockedTotal7d = blockedTotal7d,
            allowedTotal7d = allowedTotal7d,
            blockedAllTime = blockedAllTime.coerceAtLeast(0),
            dailyBuckets7d = dailyBuckets7d,
            recentBlocked = recentBlocked,
        )
    }
}
