package spam.blocker.domain

import java.time.Instant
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

    fun compute(
        events: List<ScreeningEvent>,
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
        var blockedAllTime = 0

        val realEvents = events.filter { !it.isTest }
        for (event in realEvents) {
            val eventEpochDay = Instant.ofEpochMilli(event.timestampMs)
                .atZone(zoneId)
                .toLocalDate()
                .toEpochDay()

            if (event.isBlocked) {
                blockedAllTime++
            }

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
        val recentBlocked = realEvents
            .asSequence()
            .filter { it.isBlocked }
            .sortedWith(
                compareByDescending<ScreeningEvent> { it.timestampMs }
                    .thenByDescending { it.id }
            )
            .take(safeRecentLimit)
            .toList()

        return ProtectionStats(
            blockedToday = blockedToday,
            blockedCalls7d = blockedCalls7d,
            blockedSms7d = blockedSms7d,
            blockedTotal7d = blockedTotal7d,
            allowedTotal7d = allowedTotal7d,
            blockedAllTime = blockedAllTime,
            dailyBuckets7d = dailyBuckets7d,
            recentBlocked = recentBlocked,
        )
    }
}
