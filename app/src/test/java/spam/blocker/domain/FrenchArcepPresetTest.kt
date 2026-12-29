package spam.blocker.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FrenchArcepPresetTest {

    private fun matchesAnyCanonicalRule(rawNumber: String): Boolean {
        return FrenchArcepPreset.matchesNumber(FrenchArcepPreset.MAINLAND_PATTERN, rawNumber) ||
            FrenchArcepPreset.matchesNumber(FrenchArcepPreset.OVERSEAS_PATTERN, rawNumber)
    }

    @Test
    fun officialCatalogContainsAll22ArcepCommercialPrefixes() {
        assertEquals(22, FrenchArcepPreset.ALL_PREFIXES.size)

        val nationalPrefixes = FrenchArcepPreset.ALL_PREFIXES.map { it.nationalPrefix }
        assertEquals(nationalPrefixes.distinct().size, nationalPrefixes.size)

        val expectedMainland = setOf(
            "0162", "0163", "0270", "0271", "0377", "0378",
            "0424", "0425", "0568", "0569", "0948", "0949",
        )
        val expectedOverseas2023 = setOf("09475", "09476", "09477", "09478", "09479")
        val expectedOverseas2026 = setOf("05987", "05988", "05989", "02688", "02689")

        assertEquals(
            expectedMainland,
            FrenchArcepPreset.ALL_PREFIXES
                .filter { it.scope == ArcepRuleScope.MAINLAND }
                .map { it.nationalPrefix }
                .toSet(),
        )
        assertEquals(
            expectedOverseas2023,
            FrenchArcepPreset.ALL_PREFIXES
                .filter { it.scope == ArcepRuleScope.OVERSEAS && !it.addedIn2026 }
                .map { it.nationalPrefix }
                .toSet(),
        )
        assertEquals(
            expectedOverseas2026,
            FrenchArcepPreset.ALL_PREFIXES
                .filter { it.scope == ArcepRuleScope.OVERSEAS && it.addedIn2026 }
                .map { it.nationalPrefix }
                .toSet(),
        )
    }

    @Test
    fun canonicalPatternsAreValidAndCompatibleWithNumberOptimizationValidation() {
        for (pattern in FrenchArcepPreset.PRESET_PATTERNS) {
            Regex(pattern)
            assertFalse(pattern.startsWith("0"), "Pattern must not start with 0: $pattern")
            assertFalse(pattern.startsWith("+"), "Pattern must not start with +: $pattern")
            assertFalse(pattern.startsWith("\\+"), "Pattern must not start with \\+: $pattern")
            assertEquals(pattern.trim(), pattern)
        }
    }

    @Test
    fun canonicalPatternsMatchAll22PrefixesAcrossEveryRealWorldFormat() {
        for (prefix in FrenchArcepPreset.ALL_PREFIXES) {
            val suffix = "123456".take(prefix.suffixDigitCount)
            val cc = prefix.territory.countryCode
            val sig = prefix.significantPrefix

            val formats = listOf(
                "${prefix.nationalPrefix}$suffix",
                "${prefix.nationalPrefix} $suffix",
                "${prefix.nationalPrefix}-$suffix",
                "(${prefix.nationalPrefix}) $suffix",
                " ${prefix.nationalPrefix} $suffix",
                "+$cc$sig$suffix",
                "+$cc $sig $suffix",
                "00$cc$sig$suffix",
                "$cc$sig$suffix",
                "+$cc(0)$sig$suffix",
                "+$cc 0$sig$suffix",
                "$sig$suffix",
            )

            for (candidate in formats) {
                assertTrue(
                    matchesAnyCanonicalRule(candidate),
                    "Expected prefix ${prefix.nationalPrefix} (+$cc) to match '$candidate'",
                )
            }
        }
    }

    @Test
    fun canonicalPatternsAvoidForeignAndGeneralInterestFalsePositives() {
        val mustNotMatch = listOf(
            // Foreign numbers previously broken by naive `162.*`, `270.*`, `377.*`, `569.*`, `948.*` rules:
            "+16265551234",     // US California (626)
            "+1 630-555-1234",  // US Illinois (630)
            "+27111234567",     // South Africa Johannesburg (+27 11)
            "+27011234567",     // South Africa (+27 0x)
            "+37793123456",     // Monaco landline (+377)
            "+37761234567",     // Monaco mobile (+377)
            "+3780549123456",   // San Marino landline (+378)
            "+37866123456",     // San Marino mobile (+378)
            "+56912345678",     // Chile mobile (+56 9)
            "+56812345678",     // Chile (+56 8)
            "+94812345678",     // Sri Lanka (+94 8)
            "+94912345678",     // Sri Lanka (+94 9)
            "+59891234567",     // Uruguay mobile (+598 9)
            "+26881234567",     // Eswatini (+268)

            // Normal French numbers (mobile, landline, VoIP):
            "0616212345",
            "+33616212345",
            "0716212345",
            "0142123456",
            "+33142123456",
            "0972123456",
            "+590590123456",
            "+262262123456",

            // ARCEP general-interest ("intérêt général") prefixes (Decision 2025-2215) — must NOT be blocked:
            "0151012345",
            "+33151012345",
            "0281012345",
            "0341012345",
            "0441012345",
            "0541012345",
            "0941012345",
            "0598501234",
            "+590598501234",
            "0598601234",
            "+596598601234",
            "0268701234",
            "+262268701234",
            "0947021234",
            "+594947021234",
            "0508601234",
            "+508508601234",

            // Wrong country code / overseas prefix mismatch:
            "+594947512345",    // +594 (Guyane) paired with 09475 (Guadeloupe)
            "+596598712345",    // +596 (Martinique) paired with 05987 (Guadeloupe)
            "+590268812345",    // +590 paired with 02688 (Mayotte)
            "+33947512345",     // +33 paired with DROM prefix

            // Wrong length or non-numeric:
            "016212345",        // 9 digits national (too short)
            "01621234567",      // 11 digits national (too long)
            "+3316212345",      // too short
            "+331621234567",    // too long
            "094751234",        // too short
            "09475123456",      // too long
            "ARCEP",
            "0162SMS",
            "",
        )

        for (number in mustNotMatch) {
            assertFalse(
                matchesAnyCanonicalRule(number),
                "Expected '$number' NOT to be blocked by French ARCEP preset",
            )
        }
    }

    @Test
    fun backupWith24MainlandRulesReportsPartialCoverageAndCompletesOnlyOverseas() {
        val mainlandLegacyPrefixes = listOf(
            "162", "163", "270", "271", "377", "378",
            "424", "425", "568", "569", "948", "949",
        )
        var nextId = 1L
        val userBackupRules = buildList {
            for (p in mainlandLegacyPrefixes) {
                add(NumberRuleSnapshot(id = nextId++, pattern = "$p.*", patternFlags = 5))
            }
            for (p in mainlandLegacyPrefixes) {
                add(NumberRuleSnapshot(id = nextId++, pattern = "33$p.*", patternFlags = 5))
            }
        }

        val coverage = FrenchArcepPreset.analyzeCoverage(userBackupRules)

        assertEquals(ArcepPresetStatus.PARTIAL, coverage.status)
        assertEquals(12, coverage.coveredCount)
        assertEquals(10, coverage.missingCount)
        assertEquals(22, coverage.totalCount)
        assertFalse(coverage.isFullyCovered)
        assertFalse(coverage.hasAnyPresetRule)
        assertTrue(coverage.coveredPrefixes.all { it.scope == ArcepRuleScope.MAINLAND })
        assertTrue(coverage.missingPrefixes.all { it.scope == ArcepRuleScope.OVERSEAS })

        // Completing should add ONLY the Overseas rule without duplicating the 12 Mainland rules.
        val planned = FrenchArcepPreset.planApply(userBackupRules)
        assertEquals(1, planned.size)
        assertEquals(ArcepRuleScope.OVERSEAS, planned.single().scope)
        assertEquals(FrenchArcepPreset.OVERSEAS_PATTERN, planned.single().pattern)
        assertEquals(0, planned.single().priority)

        // After applying that single rule, coverage reaches 22/22 and planning again is a no-op.
        val afterComplete = userBackupRules + NumberRuleSnapshot(
            id = 100L,
            pattern = planned.single().pattern,
            patternFlags = planned.single().patternFlags,
        )
        val completeCoverage = FrenchArcepPreset.analyzeCoverage(afterComplete)
        assertEquals(ArcepPresetStatus.ACTIVE, completeCoverage.status)
        assertEquals(22, completeCoverage.coveredCount)
        assertTrue(completeCoverage.isFullyCovered)
        assertEquals(listOf(100L), completeCoverage.installedPresetRuleIds)
        assertTrue(FrenchArcepPreset.planApply(afterComplete).isEmpty())

        // Removing the preset deletes ONLY the preset rule (id=100) and keeps all 24 user rules intact.
        assertEquals(listOf(100L), FrenchArcepPreset.planRemove(afterComplete))
    }

    @Test
    fun freshInstallApplyIsIdempotentAndRemoveDeletesOnlyPresetRules() {
        val emptyCoverage = FrenchArcepPreset.analyzeCoverage(emptyList())
        assertEquals(ArcepPresetStatus.NOT_ACTIVE, emptyCoverage.status)
        assertEquals(0, emptyCoverage.coveredCount)
        assertEquals(22, emptyCoverage.missingCount)

        val planned = FrenchArcepPreset.planApply(emptyList())
        assertEquals(2, planned.size)
        assertEquals(listOf(ArcepRuleScope.MAINLAND, ArcepRuleScope.OVERSEAS), planned.map { it.scope })

        val customRule = NumberRuleSnapshot(id = 42L, pattern = "612345678")
        val installedRules = listOf(
            customRule,
            NumberRuleSnapshot(id = 101L, pattern = FrenchArcepPreset.MAINLAND_PATTERN),
            NumberRuleSnapshot(id = 102L, pattern = FrenchArcepPreset.OVERSEAS_PATTERN),
        )

        val fullCoverage = FrenchArcepPreset.analyzeCoverage(installedRules)
        assertEquals(ArcepPresetStatus.ACTIVE, fullCoverage.status)
        assertEquals(22, fullCoverage.coveredCount)
        assertEquals(0, fullCoverage.missingCount)
        assertTrue(fullCoverage.hasMainlandPresetRule)
        assertTrue(fullCoverage.hasOverseasPresetRule)
        assertTrue(FrenchArcepPreset.planApply(installedRules).isEmpty())

        assertEquals(listOf(101L, 102L), FrenchArcepPreset.planRemove(installedRules))
    }

    @Test
    fun coverageIgnoresWhitelistSmsOnlyScheduledSimRestrictedNonPhoneAndInvalidRules() {
        val ineligibleRules = listOf(
            // Whitelist rule matching everything:
            NumberRuleSnapshot(id = 1L, pattern = ".*", isBlacklist = false),
            // SMS-only blacklist rule:
            NumberRuleSnapshot(id = 2L, pattern = ".*", isForCall = false, isForSms = true),
            // Scheduled rule (not 24/7):
            NumberRuleSnapshot(id = 3L, pattern = ".*", hasActiveSchedule = true),
            // SIM-slot restricted rule:
            NumberRuleSnapshot(id = 4L, pattern = ".*", simSlot = 0),
            // Non-PhoneNumber mode (e.g. ContactName = 3):
            NumberRuleSnapshot(id = 5L, pattern = ".*", patternModeType = 3),
            // Invalid regex syntax:
            NumberRuleSnapshot(id = 6L, pattern = "[unclosed"),
            // Single hardcoded number instead of full prefix:
            NumberRuleSnapshot(id = 7L, pattern = "(33)?162123456"),
            // National-only prefix missing international +33 format:
            NumberRuleSnapshot(id = 8L, pattern = "162\\d{6}"),
        )

        val coverage = FrenchArcepPreset.analyzeCoverage(ineligibleRules)
        assertEquals(ArcepPresetStatus.NOT_ACTIVE, coverage.status)
        assertEquals(0, coverage.coveredCount)
        assertEquals(22, coverage.missingCount)
    }

    @Test
    fun oneTimePromptEligibilityRespectsPromptFlagAndCoverage() {
        val empty = FrenchArcepPreset.analyzeCoverage(emptyList())
        val full = FrenchArcepPreset.analyzeCoverage(
            listOf(
                NumberRuleSnapshot(id = 1L, pattern = FrenchArcepPreset.MAINLAND_PATTERN),
                NumberRuleSnapshot(id = 2L, pattern = FrenchArcepPreset.OVERSEAS_PATTERN),
            )
        )
        val partial = FrenchArcepPreset.analyzeCoverage(
            listOf(NumberRuleSnapshot(id = 1L, pattern = FrenchArcepPreset.MAINLAND_PATTERN))
        )

        assertTrue(FrenchArcepPreset.shouldOfferOneTimePrompt(alreadyPrompted = false, coverage = empty))
        assertTrue(FrenchArcepPreset.shouldOfferOneTimePrompt(alreadyPrompted = false, coverage = partial))
        assertFalse(FrenchArcepPreset.shouldOfferOneTimePrompt(alreadyPrompted = false, coverage = full))
        assertFalse(FrenchArcepPreset.shouldOfferOneTimePrompt(alreadyPrompted = true, coverage = empty))
        assertFalse(FrenchArcepPreset.shouldOfferOneTimePrompt(alreadyPrompted = true, coverage = partial))
    }

    @Test
    fun disabledOrModifiedCanonicalPresetRuleIsReactivatedInPlaceWithoutDuplication() {
        val rulesWithDisabledMainland = listOf(
            NumberRuleSnapshot(
                id = 10L,
                pattern = FrenchArcepPreset.MAINLAND_PATTERN,
                isForCall = false,
                isForSms = true,
            ),
            NumberRuleSnapshot(
                id = 11L,
                pattern = FrenchArcepPreset.OVERSEAS_PATTERN,
                hasActiveSchedule = true,
            ),
        )

        val coverage = FrenchArcepPreset.analyzeCoverage(rulesWithDisabledMainland)
        assertEquals(ArcepPresetStatus.NOT_ACTIVE, coverage.status)
        assertEquals(0, coverage.coveredCount)
        assertEquals(22, coverage.missingCount)
        assertTrue(coverage.hasMainlandPresetRule)
        assertTrue(coverage.hasOverseasPresetRule)

        val planned = FrenchArcepPreset.planApply(rulesWithDisabledMainland)
        assertEquals(2, planned.size)
        assertEquals(10L, planned.first { it.scope == ArcepRuleScope.MAINLAND }.existingRuleIdToUpdate)
        assertEquals(11L, planned.first { it.scope == ArcepRuleScope.OVERSEAS }.existingRuleIdToUpdate)

        // Also verify SIM-slot restricted canonical rule triggers in-place reactivation.
        val simRestrictedMainland = listOf(
            NumberRuleSnapshot(
                id = 25L,
                pattern = FrenchArcepPreset.MAINLAND_PATTERN,
                simSlot = 1,
            ),
            NumberRuleSnapshot(
                id = 26L,
                pattern = FrenchArcepPreset.OVERSEAS_PATTERN,
            ),
        )
        val simCoverage = FrenchArcepPreset.analyzeCoverage(simRestrictedMainland)
        assertEquals(ArcepPresetStatus.PARTIAL, simCoverage.status)
        assertEquals(10, simCoverage.coveredCount)
        val simPlan = FrenchArcepPreset.planApply(simRestrictedMainland)
        assertEquals(1, simPlan.size)
        assertEquals(ArcepRuleScope.MAINLAND, simPlan.single().scope)
        assertEquals(25L, simPlan.single().existingRuleIdToUpdate)
    }
}
