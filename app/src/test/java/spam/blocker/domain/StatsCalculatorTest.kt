package spam.blocker.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class StatsCalculatorTest {

    private fun event(
        id: Long,
        channel: EventChannel = EventChannel.CALL,
        peer: String = "+15550000001",
        cnap: String? = null,
        timestampMs: Long,
        isBlocked: Boolean = true,
        reason: String = "Blocked",
        isTest: Boolean = false,
    ) = ScreeningEvent(
        id = id,
        channel = channel,
        peer = peer,
        cnap = cnap,
        timestampMs = timestampMs,
        isBlocked = isBlocked,
        reason = reason,
        isTest = isTest,
    )

    @Test
    fun emptyEventListReturnsZeroMetricsAndSevenOrderedBuckets() {
        val nowMs = Instant.parse("2026-06-15T12:00:00Z").toEpochMilli()
        val zone = ZoneOffset.UTC
        val todayEpochDay = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate().toEpochDay()

        val stats = StatsCalculator.compute(
            events = emptyList(),
            nowMs = nowMs,
            zoneId = zone,
        )

        assertEquals(0, stats.blockedToday)
        assertEquals(0, stats.blockedCalls7d)
        assertEquals(0, stats.blockedSms7d)
        assertEquals(0, stats.blockedTotal7d)
        assertEquals(0, stats.allowedTotal7d)
        assertEquals(0, stats.blockedAllTime)
        assertTrue(stats.recentBlocked.isEmpty())

        assertEquals(7, stats.dailyBuckets7d.size)
        assertEquals((-6..0).toList(), stats.dailyBuckets7d.map { it.dayOffsetFromToday })
        assertEquals(
            ((todayEpochDay - 6)..todayEpochDay).toList(),
            stats.dailyBuckets7d.map { it.epochDay },
        )
        assertTrue(stats.dailyBuckets7d.all {
            it.blockedCalls == 0 && it.blockedSms == 0 && it.totalBlocked == 0
        })
    }

    @Test
    fun mixedAllowedAndBlockedCallsAndSmsAreAggregatedCorrectly() {
        val nowMs = Instant.parse("2026-06-15T15:00:00Z").toEpochMilli()
        val events = listOf(
            event(1L, EventChannel.CALL, timestampMs = Instant.parse("2026-06-15T10:00:00Z").toEpochMilli(), isBlocked = true),
            event(2L, EventChannel.SMS, timestampMs = Instant.parse("2026-06-15T09:00:00Z").toEpochMilli(), isBlocked = true),
            event(3L, EventChannel.SMS, timestampMs = Instant.parse("2026-06-15T08:00:00Z").toEpochMilli(), isBlocked = true),
            event(4L, EventChannel.SMS, timestampMs = Instant.parse("2026-06-14T20:00:00Z").toEpochMilli(), isBlocked = true),
            event(5L, EventChannel.CALL, timestampMs = Instant.parse("2026-06-12T12:00:00Z").toEpochMilli(), isBlocked = true),
            event(6L, EventChannel.CALL, timestampMs = Instant.parse("2026-06-15T11:00:00Z").toEpochMilli(), isBlocked = false),
            event(7L, EventChannel.SMS, timestampMs = Instant.parse("2026-06-13T12:00:00Z").toEpochMilli(), isBlocked = false),
            event(8L, EventChannel.CALL, timestampMs = Instant.parse("2026-06-10T12:00:00Z").toEpochMilli(), isBlocked = false),
        )

        val stats = StatsCalculator.compute(
            events = events,
            nowMs = nowMs,
            zoneId = ZoneOffset.UTC,
        )

        assertEquals(3, stats.blockedToday)
        assertEquals(2, stats.blockedCalls7d)
        assertEquals(3, stats.blockedSms7d)
        assertEquals(5, stats.blockedTotal7d)
        assertEquals(3, stats.allowedTotal7d)
        assertEquals(5, stats.blockedAllTime)

        val byOffset = stats.dailyBuckets7d.associateBy { it.dayOffsetFromToday }
        assertEquals(1, byOffset[0]?.blockedCalls)
        assertEquals(2, byOffset[0]?.blockedSms)
        assertEquals(3, byOffset[0]?.totalBlocked)
        assertEquals(0, byOffset[-1]?.blockedCalls)
        assertEquals(1, byOffset[-1]?.blockedSms)
        assertEquals(1, byOffset[-3]?.blockedCalls)
        assertEquals(0, byOffset[-3]?.blockedSms)
        assertEquals(0, byOffset[-6]?.totalBlocked)
    }

    @Test
    fun testEventsAreExcludedFromAllMetricsAndRecentList() {
        val nowMs = Instant.parse("2026-06-15T12:00:00Z").toEpochMilli()
        val events = listOf(
            event(1L, EventChannel.CALL, timestampMs = Instant.parse("2026-06-15T11:00:00Z").toEpochMilli(), isBlocked = true, isTest = true),
            event(2L, EventChannel.SMS, timestampMs = Instant.parse("2026-06-14T11:00:00Z").toEpochMilli(), isBlocked = true, isTest = true),
            event(3L, EventChannel.CALL, timestampMs = Instant.parse("2026-06-15T10:00:00Z").toEpochMilli(), isBlocked = false, isTest = true),
            event(4L, EventChannel.SMS, timestampMs = Instant.parse("2026-05-01T10:00:00Z").toEpochMilli(), isBlocked = true, isTest = true),
            event(5L, EventChannel.CALL, timestampMs = Instant.parse("2026-06-15T09:00:00Z").toEpochMilli(), isBlocked = true, isTest = false),
            event(6L, EventChannel.SMS, timestampMs = Instant.parse("2026-06-15T08:00:00Z").toEpochMilli(), isBlocked = false, isTest = false),
        )

        val stats = StatsCalculator.compute(
            events = events,
            nowMs = nowMs,
            zoneId = ZoneOffset.UTC,
        )

        assertEquals(1, stats.blockedToday)
        assertEquals(1, stats.blockedCalls7d)
        assertEquals(0, stats.blockedSms7d)
        assertEquals(1, stats.blockedTotal7d)
        assertEquals(1, stats.allowedTotal7d)
        assertEquals(1, stats.blockedAllTime)
        assertEquals(listOf(5L), stats.recentBlocked.map { it.id })
        assertEquals(1, stats.dailyBuckets7d.sumOf { it.totalBlocked })
    }

    @Test
    fun dailyBucketsOrderingRespectsMidnightAndTimezoneBoundaries() {
        val nyZone = ZoneId.of("America/New_York") // UTC-4 in June (EDT)
        val tokyoZone = ZoneId.of("Asia/Tokyo") // UTC+9
        // 2026-06-15T03:00:00Z is 2026-06-14T23:00:00-04:00 in New York,
        // and 2026-06-15T12:00:00+09:00 in Tokyo.
        val nowMs = Instant.parse("2026-06-15T03:00:00Z").toEpochMilli()

        val events = listOf(
            // NY: 2026-06-14T22:30-04:00 -> offset 0 (today in NY)
            event(1L, EventChannel.CALL, timestampMs = Instant.parse("2026-06-15T02:30:00Z").toEpochMilli()),
            // NY: 2026-06-13T23:30-04:00 -> offset -1
            event(2L, EventChannel.SMS, timestampMs = Instant.parse("2026-06-14T03:30:00Z").toEpochMilli()),
            // NY: 2026-06-08T00:00-04:00 -> offset -6 (earliest in 7d window)
            event(3L, EventChannel.CALL, timestampMs = Instant.parse("2026-06-08T04:00:00Z").toEpochMilli()),
            // NY: 2026-06-07T23:59:59-04:00 -> offset -7 (outside 7d window)
            event(4L, EventChannel.SMS, timestampMs = Instant.parse("2026-06-08T03:59:59Z").toEpochMilli()),
        )

        val nyStats = StatsCalculator.compute(events = events, nowMs = nowMs, zoneId = nyZone)

        assertEquals((-6..0).toList(), nyStats.dailyBuckets7d.map { it.dayOffsetFromToday })
        val expectedTodayNy = Instant.ofEpochMilli(nowMs).atZone(nyZone).toLocalDate().toEpochDay()
        assertEquals(
            ((expectedTodayNy - 6)..expectedTodayNy).toList(),
            nyStats.dailyBuckets7d.map { it.epochDay },
        )
        assertEquals(1, nyStats.blockedToday)
        assertEquals(2, nyStats.blockedCalls7d)
        assertEquals(1, nyStats.blockedSms7d)
        assertEquals(3, nyStats.blockedTotal7d)
        assertEquals(4, nyStats.blockedAllTime)
        assertEquals(1, nyStats.dailyBuckets7d[0].blockedCalls) // -6
        assertEquals(1, nyStats.dailyBuckets7d[5].blockedSms)   // -1
        assertEquals(1, nyStats.dailyBuckets7d[6].blockedCalls) //  0

        // Under Tokyo (June 15), 2026-06-08T04:00Z is 2026-06-08T13:00+09:00 (offset -7 -> excluded from 7d)
        // and 2026-06-14T15:30Z is 2026-06-15T00:30+09:00 (today in Tokyo, yesterday in UTC).
        val boundaryEvent = listOf(
            event(10L, EventChannel.CALL, timestampMs = Instant.parse("2026-06-14T15:30:00Z").toEpochMilli()),
        )
        val tokyoStats = StatsCalculator.compute(events = boundaryEvent, nowMs = nowMs, zoneId = tokyoZone)
        val utcStats = StatsCalculator.compute(events = boundaryEvent, nowMs = nowMs, zoneId = ZoneOffset.UTC)

        assertEquals(1, tokyoStats.blockedToday)
        assertEquals(0, utcStats.blockedToday)
        assertEquals(1, utcStats.dailyBuckets7d.first { it.dayOffsetFromToday == -1 }.blockedCalls)
    }

    @Test
    fun eventsOlderThanSevenDaysAreCountedInBlockedAllTimeOnly() {
        val nowMs = Instant.parse("2026-06-15T12:00:00Z").toEpochMilli()
        val events = listOf(
            event(1L, EventChannel.CALL, timestampMs = Instant.parse("2026-06-08T23:59:59Z").toEpochMilli(), isBlocked = true),
            event(2L, EventChannel.SMS, timestampMs = Instant.parse("2026-05-01T12:00:00Z").toEpochMilli(), isBlocked = true),
            event(3L, EventChannel.CALL, timestampMs = Instant.parse("2026-05-10T12:00:00Z").toEpochMilli(), isBlocked = false),
            event(4L, EventChannel.SMS, timestampMs = Instant.parse("2026-06-15T10:00:00Z").toEpochMilli(), isBlocked = true),
        )

        val stats = StatsCalculator.compute(
            events = events,
            nowMs = nowMs,
            zoneId = ZoneOffset.UTC,
        )

        assertEquals(1, stats.blockedToday)
        assertEquals(0, stats.blockedCalls7d)
        assertEquals(1, stats.blockedSms7d)
        assertEquals(1, stats.blockedTotal7d)
        assertEquals(0, stats.allowedTotal7d)
        assertEquals(3, stats.blockedAllTime)
        assertEquals(1, stats.dailyBuckets7d.sumOf { it.totalBlocked })
    }

    @Test
    fun recentBlockedIsSortedDescendingByTimestampAndIdAndCappedByRecentLimit() {
        val nowMs = Instant.parse("2026-06-15T12:00:00Z").toEpochMilli()
        val tOld = Instant.parse("2026-06-01T10:00:00Z").toEpochMilli()
        val tMid = Instant.parse("2026-06-14T10:00:00Z").toEpochMilli()
        val tLatest = Instant.parse("2026-06-15T11:00:00Z").toEpochMilli()

        val events = listOf(
            event(1L, EventChannel.CALL, timestampMs = tOld, isBlocked = true),
            event(2L, EventChannel.SMS, timestampMs = tLatest, isBlocked = true),
            event(3L, EventChannel.CALL, timestampMs = tLatest + 1_000L, isBlocked = false),
            event(9L, EventChannel.CALL, timestampMs = tLatest, isBlocked = true),
            event(4L, EventChannel.SMS, timestampMs = tMid, isBlocked = true),
            event(5L, EventChannel.CALL, timestampMs = tMid - 1_000L, isBlocked = true),
        )

        val capped = StatsCalculator.compute(
            events = events,
            nowMs = nowMs,
            zoneId = ZoneOffset.UTC,
            recentLimit = 3,
        )
        assertEquals(listOf(9L, 2L, 4L), capped.recentBlocked.map { it.id })

        val zeroLimit = StatsCalculator.compute(
            events = events,
            nowMs = nowMs,
            zoneId = ZoneOffset.UTC,
            recentLimit = 0,
        )
        assertTrue(zeroLimit.recentBlocked.isEmpty())

        val negativeLimit = StatsCalculator.compute(
            events = events,
            nowMs = nowMs,
            zoneId = ZoneOffset.UTC,
            recentLimit = -5,
        )
        assertTrue(negativeLimit.recentBlocked.isEmpty())
    }

    @Test
    fun futureEventsAfterTodayAreExcludedFromSevenDayWindow() {
        val nowMs = Instant.parse("2026-06-15T12:00:00Z").toEpochMilli()
        val tomorrowMs = Instant.parse("2026-06-16T01:00:00Z").toEpochMilli()

        val stats = StatsCalculator.compute(
            events = listOf(
                event(1L, EventChannel.CALL, timestampMs = tomorrowMs, isBlocked = true),
            ),
            nowMs = nowMs,
            zoneId = ZoneOffset.UTC,
        )

        assertEquals(0, stats.blockedToday)
        assertEquals(0, stats.blockedCalls7d)
        assertEquals(0, stats.blockedTotal7d)
        assertEquals(1, stats.blockedAllTime)
        assertEquals(listOf(1L), stats.recentBlocked.map { it.id })
    }

    @Test
    fun windowStartMillisReturnsLocalMidnightSixDaysBeforeTodayAcrossTimeZones() {
        val utcNow = Instant.parse("2026-06-15T18:45:30Z").toEpochMilli()
        assertEquals(
            Instant.parse("2026-06-09T00:00:00Z").toEpochMilli(),
            StatsCalculator.windowStartMillis(utcNow, ZoneOffset.UTC),
        )

        val nyZone = ZoneId.of("America/New_York")
        // 2026-06-15T03:00Z is 2026-06-14T23:00-04:00 in New York; 6 days prior is 2026-06-08T00:00-04:00.
        val nyNow = Instant.parse("2026-06-15T03:00:00Z").toEpochMilli()
        assertEquals(
            Instant.parse("2026-06-08T04:00:00Z").toEpochMilli(),
            StatsCalculator.windowStartMillis(nyNow, nyZone),
        )

        // Across Europe/Paris spring DST transition (2026-03-29):
        // 2026-03-31 (CEST, UTC+2) -> 6 days before is 2026-03-25 (CET, UTC+1 -> 2026-03-24T23:00Z).
        val parisZone = ZoneId.of("Europe/Paris")
        val parisNow = Instant.parse("2026-03-31T10:00:00Z").toEpochMilli()
        assertEquals(
            LocalDate.of(2026, 3, 25).atStartOfDay(parisZone).toInstant().toEpochMilli(),
            StatsCalculator.windowStartMillis(parisNow, parisZone),
        )
        assertEquals(
            Instant.parse("2026-03-24T23:00:00Z").toEpochMilli(),
            StatsCalculator.windowStartMillis(parisNow, parisZone),
        )
    }

    @Test
    fun emptySnapshotReturnsZeroMetricsAndSevenOrderedBuckets() {
        val nyZone = ZoneId.of("America/New_York")
        val nowMs = Instant.parse("2026-06-15T03:00:00Z").toEpochMilli()
        val expectedTodayEpochDay = Instant.ofEpochMilli(nowMs).atZone(nyZone).toLocalDate().toEpochDay()

        val emptyStats = StatsCalculator.empty(nowMs = nowMs, zoneId = nyZone)

        assertEquals(0, emptyStats.blockedToday)
        assertEquals(0, emptyStats.blockedCalls7d)
        assertEquals(0, emptyStats.blockedSms7d)
        assertEquals(0, emptyStats.blockedTotal7d)
        assertEquals(0, emptyStats.allowedTotal7d)
        assertEquals(0, emptyStats.blockedAllTime)
        assertTrue(emptyStats.recentBlocked.isEmpty())
        assertEquals(7, emptyStats.dailyBuckets7d.size)
        assertEquals((-6..0).toList(), emptyStats.dailyBuckets7d.map { it.dayOffsetFromToday })
        assertEquals(
            ((expectedTodayEpochDay - 6)..expectedTodayEpochDay).toList(),
            emptyStats.dailyBuckets7d.map { it.epochDay },
        )
        assertTrue(emptyStats.dailyBuckets7d.all {
            it.blockedCalls == 0 && it.blockedSms == 0 && it.totalBlocked == 0
        })
    }

    @Test
    fun computeWindowedMatchesComputeAndClampsNegativeAllTimeCount() {
        val nowMs = Instant.parse("2026-06-15T12:00:00Z").toEpochMilli()
        val tLatest = Instant.parse("2026-06-15T11:00:00Z").toEpochMilli()
        val events = listOf(
            event(1L, EventChannel.CALL, timestampMs = Instant.parse("2026-05-01T10:00:00Z").toEpochMilli(), isBlocked = true),
            event(2L, EventChannel.SMS, timestampMs = Instant.parse("2026-06-08T23:59:59Z").toEpochMilli(), isBlocked = true),
            event(3L, EventChannel.CALL, timestampMs = Instant.parse("2026-06-10T09:00:00Z").toEpochMilli(), isBlocked = false),
            event(4L, EventChannel.SMS, timestampMs = Instant.parse("2026-06-14T18:00:00Z").toEpochMilli(), isBlocked = true),
            event(11L, EventChannel.CALL, timestampMs = tLatest, isBlocked = true),
            event(12L, EventChannel.SMS, timestampMs = tLatest, isBlocked = true),
            event(13L, EventChannel.CALL, timestampMs = tLatest, isBlocked = true, isTest = true),
            event(14L, EventChannel.CALL, timestampMs = Instant.parse("2026-06-16T01:00:00Z").toEpochMilli(), isBlocked = true),
        )

        val expected = StatsCalculator.compute(
            events = events,
            nowMs = nowMs,
            zoneId = ZoneOffset.UTC,
            recentLimit = 3,
        )

        val sinceMs = StatsCalculator.windowStartMillis(nowMs, ZoneOffset.UTC)
        val actual = StatsCalculator.computeWindowed(
            windowEvents = events.filter { !it.isTest && it.timestampMs >= sinceMs },
            recentBlockedCandidates = events.filter { !it.isTest && it.isBlocked },
            blockedAllTime = events.count { !it.isTest && it.isBlocked },
            nowMs = nowMs,
            zoneId = ZoneOffset.UTC,
            recentLimit = 3,
        )

        assertEquals(expected, actual)

        val clamped = StatsCalculator.computeWindowed(
            windowEvents = emptyList(),
            recentBlockedCandidates = emptyList(),
            blockedAllTime = -10,
            nowMs = nowMs,
            zoneId = ZoneOffset.UTC,
        )
        assertEquals(0, clamped.blockedAllTime)
    }
}
