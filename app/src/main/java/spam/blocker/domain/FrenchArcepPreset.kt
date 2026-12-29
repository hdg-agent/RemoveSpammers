package spam.blocker.domain

import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException

/**
 * Rule scope grouping for the official French ARCEP commercial telemarketing
 * ("numéros polyvalents vérifiés") preset.
 */
enum class ArcepRuleScope {
    MAINLAND,
    OVERSEAS,
}

/**
 * Territories covered by ARCEP Decisions n° 2022-1583 (effective Jan 1, 2023)
 * and n° 2025-2215 (effective Jan 1, 2026) for commercial telemarketing prefixes.
 */
enum class ArcepTerritory(
    val countryCode: String,
    val scope: ArcepRuleScope,
) {
    MAINLAND(countryCode = "33", scope = ArcepRuleScope.MAINLAND),
    GUADELOUPE_ST_MARTIN_ST_BARTHELEMY(countryCode = "590", scope = ArcepRuleScope.OVERSEAS),
    GUYANE(countryCode = "594", scope = ArcepRuleScope.OVERSEAS),
    MARTINIQUE(countryCode = "596", scope = ArcepRuleScope.OVERSEAS),
    REUNION_MAYOTTE(countryCode = "262", scope = ArcepRuleScope.OVERSEAS),
}

/**
 * A single official French ARCEP commercial telemarketing prefix.
 */
data class ArcepPrefix(
    val nationalPrefix: String,
    val territory: ArcepTerritory,
    val addedIn2026: Boolean = false,
) {
    /** Prefix without leading national trunk '0' (e.g. "0162" -> "162", "09475" -> "9475"). */
    val significantPrefix: String
        get() = nationalPrefix.removePrefix("0")

    /** Number of subscriber digits following [nationalPrefix] in a 10-digit French number. */
    val suffixDigitCount: Int
        get() = 10 - nationalPrefix.length

    val scope: ArcepRuleScope
        get() = territory.scope
}

enum class ArcepPresetStatus {
    NOT_ACTIVE,
    PARTIAL,
    ACTIVE,
}

/**
 * Pure-Kotlin projection of a NumberRegexTable rule, free of Android dependencies
 * so coverage and matching logic remain fast to test on the JVM.
 */
data class NumberRuleSnapshot(
    val id: Long,
    val pattern: String,
    val patternFlags: Int = 0,
    val patternModeType: Int = FrenchArcepPreset.MODE_PHONE_NUMBER,
    val isBlacklist: Boolean = true,
    val isForCall: Boolean = true,
    val isForSms: Boolean = true,
    val hasActiveSchedule: Boolean = false,
    val simSlot: Int? = null,
)

data class ArcepCoverageReport(
    val coveredPrefixes: List<ArcepPrefix>,
    val missingPrefixes: List<ArcepPrefix>,
    val installedPresetRuleIds: List<Long>,
    val hasMainlandPresetRule: Boolean,
    val hasOverseasPresetRule: Boolean,
) {
    val totalCount: Int
        get() = coveredPrefixes.size + missingPrefixes.size

    val coveredCount: Int
        get() = coveredPrefixes.size

    val missingCount: Int
        get() = missingPrefixes.size

    val isFullyCovered: Boolean
        get() = missingPrefixes.isEmpty() && coveredPrefixes.isNotEmpty()

    val hasAnyPresetRule: Boolean
        get() = installedPresetRuleIds.isNotEmpty()

    val status: ArcepPresetStatus
        get() = when {
            missingPrefixes.isEmpty() && coveredPrefixes.isNotEmpty() -> ArcepPresetStatus.ACTIVE
            coveredPrefixes.isNotEmpty() -> ArcepPresetStatus.PARTIAL
            else -> ArcepPresetStatus.NOT_ACTIVE
        }
}

data class PlannedPresetRule(
    val scope: ArcepRuleScope,
    val pattern: String,
    val patternFlags: Int = 0,
    val priority: Int = 0,
    val existingRuleIdToUpdate: Long? = null,
)

/**
 * Pure-Kotlin definitions, coverage analysis, and idempotent apply/remove planner for
 * official French ARCEP commercial telemarketing prefixes ("numéros polyvalents vérifiés").
 *
 * Includes all 22 official commercial prefixes:
 * - 12 Mainland France (+33) prefixes from Decision n° 2022-1583
 * - 5 Overseas (DROM-COM) prefixes from Decision n° 2022-1583
 * - 5 Overseas (DROM-COM) prefixes added by Decision n° 2025-2215 (effective Jan 1, 2026)
 *
 * Intentionally excludes ARCEP civic "intérêt général" prefixes (01510, 02810, 03410, 04410,
 * 05410, 09410, 059850-059864, 026870-026879, 094700-094709, 050860).
 */
object FrenchArcepPreset {
    // Flag bitmasks mirrored from Def.kt to keep domain/ free of Android/db imports.
    const val MODE_PHONE_NUMBER = 0
    const val FLAG_REGEX_CASE_SENSITIVE = 1 shl 4
    const val FLAG_REGEX_RAW_NUMBER = 1 shl 10
    const val FLAG_REGEX_IGNORE_CC = 1 shl 13

    const val DEFAULT_RULE_PRIORITY = 0

    val ALL_PREFIXES: List<ArcepPrefix> = listOf(
        // Mainland France (+33) — Decision 2022-1583
        ArcepPrefix("0162", ArcepTerritory.MAINLAND),
        ArcepPrefix("0163", ArcepTerritory.MAINLAND),
        ArcepPrefix("0270", ArcepTerritory.MAINLAND),
        ArcepPrefix("0271", ArcepTerritory.MAINLAND),
        ArcepPrefix("0377", ArcepTerritory.MAINLAND),
        ArcepPrefix("0378", ArcepTerritory.MAINLAND),
        ArcepPrefix("0424", ArcepTerritory.MAINLAND),
        ArcepPrefix("0425", ArcepTerritory.MAINLAND),
        ArcepPrefix("0568", ArcepTerritory.MAINLAND),
        ArcepPrefix("0569", ArcepTerritory.MAINLAND),
        ArcepPrefix("0948", ArcepTerritory.MAINLAND),
        ArcepPrefix("0949", ArcepTerritory.MAINLAND),

        // Guadeloupe, Saint-Martin, Saint-Barthélemy (+590)
        ArcepPrefix("09475", ArcepTerritory.GUADELOUPE_ST_MARTIN_ST_BARTHELEMY, addedIn2026 = false),
        ArcepPrefix("05987", ArcepTerritory.GUADELOUPE_ST_MARTIN_ST_BARTHELEMY, addedIn2026 = true),

        // Guyane (+594)
        ArcepPrefix("09476", ArcepTerritory.GUYANE, addedIn2026 = false),
        ArcepPrefix("05988", ArcepTerritory.GUYANE, addedIn2026 = true),

        // Martinique (+596)
        ArcepPrefix("09477", ArcepTerritory.MARTINIQUE, addedIn2026 = false),
        ArcepPrefix("05989", ArcepTerritory.MARTINIQUE, addedIn2026 = true),

        // La Réunion & Mayotte (+262)
        ArcepPrefix("09478", ArcepTerritory.REUNION_MAYOTTE, addedIn2026 = false),
        ArcepPrefix("09479", ArcepTerritory.REUNION_MAYOTTE, addedIn2026 = false),
        ArcepPrefix("02688", ArcepTerritory.REUNION_MAYOTTE, addedIn2026 = true),
        ArcepPrefix("02689", ArcepTerritory.REUNION_MAYOTTE, addedIn2026 = true),
    )

    /**
     * Exact-length normalized pattern for all 12 Mainland France (+33) ARCEP prefixes.
     * Matches after Util.clearNumber(): 9-10 national digits (0 optionally preserved if input
     * started with '(' or space) or 11-12 digits (+33 / 0033 / +33(0)).
     */
    const val MAINLAND_PATTERN =
        "(33)?0?(162|163|270|271|377|378|424|425|568|569|948|949)\\d{6}"

    /**
     * Exact-length normalized pattern for all 10 Overseas (DROM-COM) ARCEP prefixes
     * paired with their exact ITU country codes (+590, +594, +596, +262).
     */
    const val OVERSEAS_PATTERN =
        "((590)?0?(9475|5987)|(594)?0?(9476|5988)|(596)?0?(9477|5989)|(262)?0?(9478|9479|2688|2689))\\d{5}"

    val PRESET_PATTERNS: Set<String> = setOf(MAINLAND_PATTERN, OVERSEAS_PATTERN)

    val PREFIXES_BY_TERRITORY: Map<ArcepTerritory, List<ArcepPrefix>> =
        ALL_PREFIXES.groupBy { it.territory }

    private val NON_ALPHA_PATTERN = Regex("^[0-9\\s+\\-()]*$")
    private val INTL_CC_PATTERN = Pattern.compile(
        "^([17]|2[07]|3[0123469]|4[013456789]|5[12345678]|6[0123456]|8[1246]|9[0123458]|\\d{3})\\d*?(\\d{4,6})$"
    )

    private const val PROBE_SUFFIX_A = "123456"
    private const val PROBE_SUFFIX_B = "876543"

    /**
     * Pure-Kotlin mirror of [spam.blocker.util.Util.clearNumber] for JVM testing and coverage checks.
     */
    fun clearNumber(number: String): String {
        if (!NON_ALPHA_PATTERN.matches(number)) {
            return number
        }
        return number
            .trimStart('0')
            .replace("-", "")
            .replace("+", "")
            .replace(" ", "")
            .replace("(", "")
            .replace(")", "")
    }

    /**
     * Pure-Kotlin mirror of `String.applyRegexFlags` + `String.regexMatchesNumber` for PhoneNumber rules.
     */
    fun matchesNumber(
        pattern: String,
        rawNumber: String,
        patternFlags: Int = 0,
    ): Boolean {
        var num = if ((patternFlags and FLAG_REGEX_IGNORE_CC) != 0 && rawNumber.startsWith("+")) {
            val withoutPlus = rawNumber.substring(1)
            val matcher = INTL_CC_PATTERN.matcher(withoutPlus)
            if (matcher.find()) {
                val cc = matcher.group(1)
                if (cc != null) withoutPlus.substring(cc.length) else rawNumber
            } else {
                rawNumber
            }
        } else {
            rawNumber
        }

        if ((patternFlags and FLAG_REGEX_RAW_NUMBER) == 0) {
            num = clearNumber(num)
        }

        val options = buildSet {
            if ((patternFlags and FLAG_REGEX_CASE_SENSITIVE) == 0) {
                add(RegexOption.IGNORE_CASE)
            }
            add(RegexOption.MULTILINE)
            add(RegexOption.DOT_MATCHES_ALL)
        }

        return try {
            pattern.toRegex(options).matches(num)
        } catch (_: PatternSyntaxException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    /**
     * Canonical national + international probe numbers verifying that a rule set covers
     * the full prefix range (and not just a single hardcoded phone number).
     */
    fun probeNumbersFor(prefix: ArcepPrefix): List<String> {
        val suffixA = PROBE_SUFFIX_A.take(prefix.suffixDigitCount)
        val suffixB = PROBE_SUFFIX_B.take(prefix.suffixDigitCount)
        val cc = prefix.territory.countryCode
        return listOf(
            "${prefix.nationalPrefix}$suffixA",
            "${prefix.nationalPrefix}$suffixB",
            "+$cc${prefix.significantPrefix}$suffixA",
            "+$cc${prefix.significantPrefix}$suffixB",
        )
    }

    fun isPresetRule(
        rule: NumberRuleSnapshot,
        scope: ArcepRuleScope? = null,
    ): Boolean {
        if (rule.patternModeType != MODE_PHONE_NUMBER || !rule.isBlacklist) {
            return false
        }
        return when (scope) {
            null -> rule.pattern in PRESET_PATTERNS
            ArcepRuleScope.MAINLAND -> rule.pattern == MAINLAND_PATTERN
            ArcepRuleScope.OVERSEAS -> rule.pattern == OVERSEAS_PATTERN
        }
    }

    /**
     * Evaluates which of the 22 official ARCEP prefixes are already unconditionally blocked
     * for incoming calls (in both national and international formats) by [rules].
     */
    fun analyzeCoverage(rules: List<NumberRuleSnapshot>): ArcepCoverageReport {
        val eligibleRules = rules.filter { rule ->
            rule.patternModeType == MODE_PHONE_NUMBER &&
                rule.isBlacklist &&
                rule.isForCall &&
                !rule.hasActiveSchedule &&
                rule.simSlot == null
        }

        val covered = mutableListOf<ArcepPrefix>()
        val missing = mutableListOf<ArcepPrefix>()

        for (prefix in ALL_PREFIXES) {
            val probes = probeNumbersFor(prefix)
            val isCovered = probes.all { probe ->
                eligibleRules.any { rule ->
                    matchesNumber(
                        pattern = rule.pattern,
                        rawNumber = probe,
                        patternFlags = rule.patternFlags,
                    )
                }
            }
            if (isCovered) {
                covered += prefix
            } else {
                missing += prefix
            }
        }

        val installedPresetIds = rules
            .filter { isPresetRule(it) }
            .map { it.id }

        return ArcepCoverageReport(
            coveredPrefixes = covered,
            missingPrefixes = missing,
            installedPresetRuleIds = installedPresetIds,
            hasMainlandPresetRule = rules.any { isPresetRule(it, ArcepRuleScope.MAINLAND) },
            hasOverseasPresetRule = rules.any { isPresetRule(it, ArcepRuleScope.OVERSEAS) },
        )
    }

    /**
     * Computes the minimal, idempotent list of canonical preset rules to insert or reactivate
     * to reach 22/22 coverage.
     * - Returns both Mainland and Overseas on a clean install.
     * - Returns only Overseas if the user already covers all 12 Mainland prefixes via custom rules.
     * - If a canonical preset rule already exists but was edited to be ineligible (e.g., Call
     *   disabled, time-scheduled, or SIM-restricted), plans an in-place reactivation via
     *   [PlannedPresetRule.existingRuleIdToUpdate] instead of creating a duplicate row.
     * - Returns emptyList() when already fully covered.
     */
    fun planApply(rules: List<NumberRuleSnapshot>): List<PlannedPresetRule> {
        val coverage = analyzeCoverage(rules)
        val missingScopes = coverage.missingPrefixes.map { it.scope }.toSet()
        val planned = mutableListOf<PlannedPresetRule>()

        if (ArcepRuleScope.MAINLAND in missingScopes) {
            val existing = rules.firstOrNull { isPresetRule(it, ArcepRuleScope.MAINLAND) }
            planned += PlannedPresetRule(
                scope = ArcepRuleScope.MAINLAND,
                pattern = MAINLAND_PATTERN,
                patternFlags = 0,
                priority = DEFAULT_RULE_PRIORITY,
                existingRuleIdToUpdate = existing?.id,
            )
        }
        if (ArcepRuleScope.OVERSEAS in missingScopes) {
            val existing = rules.firstOrNull { isPresetRule(it, ArcepRuleScope.OVERSEAS) }
            planned += PlannedPresetRule(
                scope = ArcepRuleScope.OVERSEAS,
                pattern = OVERSEAS_PATTERN,
                patternFlags = 0,
                priority = DEFAULT_RULE_PRIORITY,
                existingRuleIdToUpdate = existing?.id,
            )
        }
        return planned
    }

    /**
     * Returns only the IDs of canonical preset-owned rules to delete when disabling the preset.
     * Never returns IDs belonging to user-authored custom rules.
     */
    fun planRemove(rules: List<NumberRuleSnapshot>): List<Long> {
        return rules
            .filter { isPresetRule(it) }
            .map { it.id }
    }

    /**
     * Determines whether the one-time opt-in French ARCEP popup should be offered.
     */
    fun shouldOfferOneTimePrompt(
        alreadyPrompted: Boolean,
        coverage: ArcepCoverageReport,
    ): Boolean {
        return !alreadyPrompted && !coverage.isFullyCovered
    }
}
