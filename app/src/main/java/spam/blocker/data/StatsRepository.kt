package spam.blocker.data

import android.content.Context
import spam.blocker.R
import spam.blocker.db.CallTable
import spam.blocker.db.ContentRegexTable
import spam.blocker.db.Db
import spam.blocker.db.HistorySummaryRow
import spam.blocker.db.NumberRegexTable
import spam.blocker.db.SmsTable
import spam.blocker.db.SpamTable
import spam.blocker.def.Def
import spam.blocker.domain.EventChannel
import spam.blocker.domain.ProtectionStats
import spam.blocker.domain.ScreeningEvent
import spam.blocker.domain.StatsCalculator
import spam.blocker.service.checker.parseCheckResultFromDb
import spam.blocker.util.spf
import spam.blocker.widget.WidgetUpdater

data class ProtectionSnapshot(
    val isGloballyEnabled: Boolean,
    val isCallEnabled: Boolean,
    val isSmsEnabled: Boolean,
    val isMmsEnabled: Boolean,
    val activeRuleCount: Int,
    val spamDbCount: Int,
    val stats: ProtectionStats,
)

object StatsRepository {
    private const val CACHE_TTL_MS = 500L

    private data class CachedSnapshot(
        val version: Long,
        val loadedAtMs: Long,
        val recentLimit: Int,
        val snapshot: ProtectionSnapshot,
    )

    private val cacheLock = Any()

    @Volatile
    private var cachedSnapshot: CachedSnapshot? = null

    fun invalidateCache() {
        synchronized(cacheLock) {
            cachedSnapshot = null
        }
    }

    fun loadSnapshot(ctx: Context, recentLimit: Int = 6): ProtectionSnapshot {
        val safeRecentLimit = recentLimit.coerceAtLeast(0)
        val version = WidgetUpdater.snapshotVersion.value
        val nowMs = System.currentTimeMillis()

        val cached = cachedSnapshot
        if (cached != null &&
            cached.version == version &&
            nowMs - cached.loadedAtMs <= CACHE_TTL_MS &&
            cached.recentLimit >= safeRecentLimit
        ) {
            return if (cached.recentLimit == safeRecentLimit) {
                cached.snapshot
            } else {
                cached.snapshot.copy(
                    stats = cached.snapshot.stats.copy(
                        recentBlocked = cached.snapshot.stats.recentBlocked.take(safeRecentLimit)
                    )
                )
            }
        }

        val fresh = querySnapshot(ctx, nowMs, safeRecentLimit)
        synchronized(cacheLock) {
            cachedSnapshot = CachedSnapshot(
                version = WidgetUpdater.snapshotVersion.value,
                loadedAtMs = nowMs,
                recentLimit = safeRecentLimit,
                snapshot = fresh,
            )
        }
        return fresh
    }

    private fun querySnapshot(
        ctx: Context,
        nowMs: Long,
        recentLimit: Int,
    ): ProtectionSnapshot {
        val globalPrefs = spf.Global(ctx)
        val callTable = CallTable()
        val smsTable = SmsTable()
        val sinceMs = StatsCalculator.windowStartMillis(nowMs)

        val callWindowRows = runCatching {
            callTable.listSummarySince(ctx, sinceMs)
        }.getOrDefault(emptyList())
        val smsWindowRows = runCatching {
            smsTable.listSummarySince(ctx, sinceMs)
        }.getOrDefault(emptyList())

        val windowEvents = ArrayList<ScreeningEvent>(callWindowRows.size + smsWindowRows.size)
        for (row in callWindowRows) {
            windowEvents.add(row.toScreeningEvent(EventChannel.CALL))
        }
        for (row in smsWindowRows) {
            windowEvents.add(row.toScreeningEvent(EventChannel.SMS))
        }

        val blockedAllTime = runCatching {
            callTable.countBlockedNonTest(ctx) + smsTable.countBlockedNonTest(ctx)
        }.getOrDefault(0)

        val rawByKey: MutableMap<Pair<EventChannel, Long>, HistorySummaryRow>
        val recentCandidates: List<ScreeningEvent>
        if (recentLimit > 0) {
            val recentCalls = runCatching {
                callTable.listRecentBlockedSummary(ctx, recentLimit)
            }.getOrDefault(emptyList())
            val recentSms = runCatching {
                smsTable.listRecentBlockedSummary(ctx, recentLimit)
            }.getOrDefault(emptyList())

            rawByKey = HashMap(recentCalls.size + recentSms.size)
            recentCandidates = ArrayList<ScreeningEvent>(recentCalls.size + recentSms.size).apply {
                for (row in recentCalls) {
                    rawByKey[EventChannel.CALL to row.id] = row
                    add(row.toScreeningEvent(EventChannel.CALL))
                }
                for (row in recentSms) {
                    rawByKey[EventChannel.SMS to row.id] = row
                    add(row.toScreeningEvent(EventChannel.SMS))
                }
            }
        } else {
            rawByKey = mutableMapOf()
            recentCandidates = emptyList()
        }

        val rawStats = StatsCalculator.computeWindowed(
            windowEvents = windowEvents,
            recentBlockedCandidates = recentCandidates,
            blockedAllTime = blockedAllTime,
            nowMs = nowMs,
            recentLimit = recentLimit,
        )

        val resolvedRecent = rawStats.recentBlocked.map { event ->
            val raw = rawByKey[event.channel to event.id]
            val friendlyReason = if (raw != null) {
                resolveReasonLabel(ctx, raw)
            } else {
                event.reason
            }
            event.copy(reason = friendlyReason)
        }

        val activeNumberRules = runCatching {
            NumberRegexTable().count(
                ctx,
                whereClause = "(${Db.COLUMN_FLAGS} & ?) != 0",
                args = arrayOf((Def.FLAG_FOR_CALL or Def.FLAG_FOR_SMS).toString()),
            )
        }.getOrDefault(0)
        val activeContentRules = runCatching {
            ContentRegexTable().count(
                ctx,
                whereClause = "(${Db.COLUMN_FLAGS} & ?) != 0",
                args = arrayOf(Def.FLAG_FOR_SMS.toString()),
            )
        }.getOrDefault(0)
        val spamDbCount = runCatching { SpamTable.count(ctx) }.getOrDefault(0)

        return ProtectionSnapshot(
            isGloballyEnabled = globalPrefs.isGloballyEnabled,
            isCallEnabled = globalPrefs.isCallEnabled,
            isSmsEnabled = globalPrefs.isSmsEnabled,
            isMmsEnabled = globalPrefs.isMmsEnabled,
            activeRuleCount = activeNumberRules + activeContentRules,
            spamDbCount = spamDbCount,
            stats = rawStats.copy(recentBlocked = resolvedRecent),
        )
    }

    private fun HistorySummaryRow.toScreeningEvent(channel: EventChannel): ScreeningEvent {
        return ScreeningEvent(
            id = id,
            channel = channel,
            peer = peer,
            cnap = cnap,
            timestampMs = time,
            isBlocked = Def.isBlocked(result),
            reason = reason,
            isTest = false,
        )
    }

    private fun resolveReasonLabel(ctx: Context, row: HistorySummaryRow): String {
        val parsed = runCatching {
            parseCheckResultFromDb(ctx, row.result, row.reason).resultReasonStr(ctx)
        }.getOrNull()
        if (!parsed.isNullOrBlank()) {
            return parsed
        }
        return fallbackReasonLabel(ctx, row)
    }

    private fun fallbackReasonLabel(ctx: Context, row: HistorySummaryRow): String {
        val resId = when (row.result) {
            Def.RESULT_BLOCKED_BY_NUMBER_REGEX,
            Def.RESULT_ALLOWED_BY_NUMBER_REGEX -> R.string.regex_pattern

            Def.RESULT_BLOCKED_BY_CONTENT_REGEX,
            Def.RESULT_ALLOWED_BY_CONTENT_REGEX -> R.string.content

            Def.RESULT_BLOCKED_BY_CONTACT_GROUP_REGEX,
            Def.RESULT_ALLOWED_BY_CONTACT_GROUP_REGEX -> R.string.contact_group

            Def.RESULT_BLOCKED_BY_CONTACT_REGEX,
            Def.RESULT_ALLOWED_BY_CONTACT_REGEX -> R.string.contact_rule

            Def.RESULT_BLOCKED_BY_CNAP_REGEX,
            Def.RESULT_ALLOWED_BY_CNAP_REGEX -> R.string.caller_name

            Def.RESULT_BLOCKED_BY_GEO_LOCATION_REGEX,
            Def.RESULT_ALLOWED_BY_GEO_LOCATION_REGEX -> R.string.geolocation

            Def.RESULT_BLOCKED_BY_CARRIER_REGEX,
            Def.RESULT_ALLOWED_BY_CARRIER_REGEX -> R.string.carrier

            Def.RESULT_BLOCKED_BY_CONTACT_PREFIX_REGEX,
            Def.RESULT_ALLOWED_BY_CONTACT_PREFIX_REGEX -> R.string.contact_prefix

            Def.RESULT_BLOCKED_BY_DATABASE_PREFIX_REGEX,
            Def.RESULT_ALLOWED_BY_DATABASE_PREFIX_REGEX -> R.string.database_prefix

            Def.RESULT_BLOCKED_BY_API_QUERY,
            Def.RESULT_ALLOWED_BY_API_QUERY -> R.string.query

            Def.RESULT_BLOCKED_BY_STIR,
            Def.RESULT_ALLOWED_BY_STIR -> R.string.stir_attestation

            Def.RESULT_BLOCKED_BY_SPAM_DB -> R.string.database
            Def.RESULT_BLOCKED_BY_NON_CONTACT -> R.string.non_contact
            Def.RESULT_BLOCKED_BY_MEETING_MODE -> R.string.in_meeting
            Def.RESULT_BLOCKED_BY_SMS_BOMB -> R.string.sms_bomb

            Def.RESULT_BLOCKED_BY_NAIVE_BAYES,
            Def.RESULT_ALLOWED_BY_NAIVE_BAYES -> R.string.local_ai

            Def.RESULT_ALLOWED_BY_PUSH_ALERT -> R.string.push_alert
            Def.RESULT_ALLOWED_BY_SMS_ALERT -> R.string.sms_alert
            Def.RESULT_ALLOWED_BY_CONTACT -> R.string.contact
            Def.RESULT_ALLOWED_BY_RECENT_APP -> R.string.recent_apps
            Def.RESULT_ALLOWED_BY_REPEATED -> R.string.repeated_call
            Def.RESULT_ALLOWED_BY_DIALED -> R.string.dialed_number
            Def.RESULT_ALLOWED_BY_ANSWERED -> R.string.answered_number
            Def.RESULT_ALLOWED_BY_OFF_TIME -> R.string.off_time
            Def.RESULT_ALLOWED_BY_EMERGENCY_CALL -> R.string.emergency_call
            Def.RESULT_ALLOWED_BY_EMERGENCY_SITUATION -> R.string.emergency_situation
            Def.RESULT_ALLOWED_BY_DEFAULT -> R.string.passed_by_default
            else -> null
        }
        return if (resId != null) {
            ctx.getString(resId)
        } else {
            row.reason.trim()
        }
    }
}
