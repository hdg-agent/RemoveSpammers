package spam.blocker.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import spam.blocker.Events
import spam.blocker.G
import spam.blocker.R
import spam.blocker.db.NumberRegexTable
import spam.blocker.db.RegexRule
import spam.blocker.def.Def
import spam.blocker.domain.ArcepCoverageReport
import spam.blocker.domain.ArcepRuleScope
import spam.blocker.domain.FrenchArcepPreset
import spam.blocker.domain.NumberRuleSnapshot
import spam.blocker.ui.setting.regex.RegexMode.ModeType
import spam.blocker.util.TimeSchedule
import spam.blocker.widget.WidgetUpdater

/**
 * Thin Android repository bridging [FrenchArcepPreset] pure domain logic with
 * [NumberRegexTable], [G.NumberRuleVM], and global rule update events.
 */
object FrenchArcepPresetRepository {

    fun toSnapshot(rule: RegexRule): NumberRuleSnapshot {
        val scheduleEnabled = if (rule.schedule.isBlank()) {
            false
        } else {
            runCatching { TimeSchedule.parseFromStr(rule.schedule).enabled }.getOrDefault(false)
        }
        return NumberRuleSnapshot(
            id = rule.id,
            pattern = rule.pattern,
            patternFlags = rule.patternFlags,
            patternModeType = rule.patternModeType,
            isBlacklist = rule.isBlacklist,
            isForCall = rule.isForCall(),
            isForSms = rule.isForSms(),
            hasActiveSchedule = scheduleEnabled,
            simSlot = rule.simSlot,
        )
    }

    fun loadCoverage(ctx: Context): ArcepCoverageReport {
        val rules = runCatching {
            NumberRegexTable().listAll(ctx)
        }.getOrDefault(emptyList())
        return FrenchArcepPreset.analyzeCoverage(rules.map(::toSnapshot))
    }

    /**
     * Idempotently inserts or reactivates any missing canonical French ARCEP rules, then refreshes
     * the ViewModel, global listeners, and home screen widgets without blocking the main thread.
     *
     * @return number of rules newly inserted or reactivated.
     */
    suspend fun applyPreset(ctx: Context): Int {
        val appCtx = ctx.applicationContext
        val mainlandDesc = ctx.getString(R.string.fr_arcep_rule_mainland_desc)
        val overseasDesc = ctx.getString(R.string.fr_arcep_rule_overseas_desc)

        val (changedCount, updatedRules) = withContext(Dispatchers.IO) {
            val table = NumberRegexTable()
            val existingRules = table.listAll(appCtx)
            val existingById = existingRules.associateBy { it.id }
            val existingSnapshots = existingRules.map(::toSnapshot)
            val plannedRules = FrenchArcepPreset.planApply(existingSnapshots)

            plannedRules.forEach { planned ->
                val desc = when (planned.scope) {
                    ArcepRuleScope.MAINLAND -> mainlandDesc
                    ArcepRuleScope.OVERSEAS -> overseasDesc
                }
                val existingId = planned.existingRuleIdToUpdate
                val existing = existingId?.let { existingById[it] }
                if (existing != null) {
                    val reactivated = existing.copy(
                        pattern = planned.pattern,
                        patternFlags = planned.patternFlags,
                        patternModeType = ModeType.PhoneNumber,
                        description = existing.description.ifBlank { desc },
                        isBlacklist = true,
                        flags = Def.FLAG_FOR_CALL or Def.FLAG_FOR_SMS,
                        schedule = "",
                        simSlot = null,
                    )
                    table.updateById(appCtx, existing.id, reactivated)
                } else {
                    val rule = RegexRule(
                        pattern = planned.pattern,
                        patternFlags = planned.patternFlags,
                        patternModeType = ModeType.PhoneNumber,
                        description = desc,
                        priority = planned.priority,
                        isBlacklist = true,
                        flags = Def.FLAG_FOR_CALL or Def.FLAG_FOR_SMS,
                        channel = Def.DEF_SPAM_CHANNEL,
                        schedule = "",
                        blockType = Def.DEF_BLOCK_TYPE,
                        blockTypeConfig = "",
                        simSlot = null,
                    )
                    table.addNew(appCtx, rule)
                }
            }

            val reloaded = if (plannedRules.isNotEmpty()) {
                table.listAll(appCtx)
            } else {
                null
            }
            plannedRules.size to reloaded
        }

        if (changedCount > 0 && updatedRules != null) {
            applyRulesToViewModelAndNotify(appCtx, updatedRules)
        }
        return changedCount
    }

    /**
     * Removes only canonical preset-owned rules from [NumberRegexTable], leaving
     * any user-authored custom rules untouched.
     *
     * @return number of preset rules deleted.
     */
    suspend fun removePreset(ctx: Context): Int {
        val appCtx = ctx.applicationContext
        val (removedCount, updatedRules) = withContext(Dispatchers.IO) {
            val table = NumberRegexTable()
            val existingSnapshots = table.listAll(appCtx).map(::toSnapshot)
            val idsToDelete = FrenchArcepPreset.planRemove(existingSnapshots)

            var deleted = 0
            idsToDelete.forEach { id ->
                deleted += table.deleteById(appCtx, id)
            }
            val reloaded = if (deleted > 0) {
                table.listAll(appCtx)
            } else {
                null
            }
            deleted to reloaded
        }

        if (removedCount > 0 && updatedRules != null) {
            applyRulesToViewModelAndNotify(appCtx, updatedRules)
        }
        return removedCount
    }

    private suspend fun applyRulesToViewModelAndNotify(
        appCtx: Context,
        allRules: List<RegexRule>,
    ) {
        withContext(Dispatchers.Main) {
            val filter = G.NumberRuleVM.filter.value
            val visibleRules = if (filter.isNotEmpty()) {
                allRules.filter {
                    it.pattern.contains(filter) || it.description.contains(filter)
                }
            } else {
                allRules
            }
            G.NumberRuleVM.rules.clear()
            G.NumberRuleVM.rules.addAll(visibleRules)
            Events.regexRuleUpdated.fire()
            WidgetUpdater.refreshAll(appCtx)
        }
    }
}
