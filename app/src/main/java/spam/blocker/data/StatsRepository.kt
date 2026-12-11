package spam.blocker.data

import android.content.Context
import spam.blocker.R
import spam.blocker.db.CallTable
import spam.blocker.db.ContentRegexTable
import spam.blocker.db.HistoryRecord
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
    fun loadSnapshot(ctx: Context, recentLimit: Int = 6): ProtectionSnapshot {
        val globalPrefs = spf.Global(ctx)
        val callRecords = runCatching { CallTable().listRecords(ctx) }.getOrDefault(emptyList())
        val smsRecords = runCatching { SmsTable().listRecords(ctx) }.getOrDefault(emptyList())

        val rawRecordByKey = HashMap<Pair<EventChannel, Long>, HistoryRecord>(
            callRecords.size + smsRecords.size
        )

        val events = ArrayList<ScreeningEvent>(callRecords.size + smsRecords.size)
        for (record in callRecords) {
            if (!record.isTest && record.isBlocked()) {
                rawRecordByKey[EventChannel.CALL to record.id] = record
            }
            events.add(record.toScreeningEvent(EventChannel.CALL))
        }
        for (record in smsRecords) {
            if (!record.isTest && record.isBlocked()) {
                rawRecordByKey[EventChannel.SMS to record.id] = record
            }
            events.add(record.toScreeningEvent(EventChannel.SMS))
        }

        val rawStats = StatsCalculator.compute(
            events = events,
            nowMs = System.currentTimeMillis(),
            recentLimit = recentLimit,
        )

        val resolvedRecent = rawStats.recentBlocked.map { event ->
            val raw = rawRecordByKey[event.channel to event.id]
            val friendlyReason = if (raw != null) {
                resolveReasonLabel(ctx, raw)
            } else {
                event.reason
            }
            event.copy(reason = friendlyReason)
        }

        val activeNumberRules = runCatching {
            NumberRegexTable().listAll(ctx).count { it.isForCall() || it.isForSms() }
        }.getOrDefault(0)
        val activeContentRules = runCatching {
            ContentRegexTable().listAll(ctx).count { it.isForSms() }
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

    private fun HistoryRecord.toScreeningEvent(channel: EventChannel): ScreeningEvent {
        return ScreeningEvent(
            id = id,
            channel = channel,
            peer = peer,
            cnap = cnap,
            timestampMs = time,
            isBlocked = isBlocked(),
            reason = reason,
            isTest = isTest,
        )
    }

    private fun resolveReasonLabel(ctx: Context, record: HistoryRecord): String {
        val parsed = runCatching {
            parseCheckResultFromDb(ctx, record.result, record.reason).resultReasonStr(ctx)
        }.getOrNull()
        if (!parsed.isNullOrBlank()) {
            return parsed
        }
        return fallbackReasonLabel(ctx, record)
    }

    private fun fallbackReasonLabel(ctx: Context, record: HistoryRecord): String {
        val resId = when (record.result) {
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
            record.reason.trim()
        }
    }
}
