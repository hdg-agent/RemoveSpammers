package spam.blocker.util

import android.media.AudioManager
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import spam.blocker.def.Def

class CoreLogicUnitTest {

    @Test
    fun defIsBlockedAndIsNotBlockedCoverBoundariesAndKnownResults() {
        assertFalse(Def.isBlocked(-1))
        assertFalse(Def.isBlocked(0))
        assertFalse(Def.isBlocked(9))
        assertTrue(Def.isBlocked(10))
        assertTrue(Def.isBlocked(50))
        assertTrue(Def.isBlocked(99))
        assertFalse(Def.isBlocked(100))

        assertTrue(Def.isNotBlocked(9))
        assertFalse(Def.isNotBlocked(10))
        assertFalse(Def.isNotBlocked(99))
        assertTrue(Def.isNotBlocked(100))

        val blockedResults = listOf(
            Def.RESULT_BLOCKED_BY_NUMBER_REGEX,
            Def.RESULT_BLOCKED_BY_CONTENT_REGEX,
            Def.RESULT_BLOCKED_BY_NON_CONTACT,
            Def.RESULT_BLOCKED_BY_STIR,
            Def.RESULT_BLOCKED_BY_SPAM_DB,
            Def.RESULT_BLOCKED_BY_API_QUERY,
            Def.RESULT_BLOCKED_BY_SMS_BOMB,
            Def.RESULT_BLOCKED_BY_NAIVE_BAYES,
        )
        for (res in blockedResults) {
            assertTrue(Def.isBlocked(res), "Expected $res to be blocked")
            assertFalse(Def.isNotBlocked(res), "Expected $res not to be allowed")
        }

        val allowedResults = listOf(
            Def.RESULT_ALLOWED_BY_DEFAULT,
            Def.RESULT_ALLOWED_BY_NUMBER_REGEX,
            Def.RESULT_ALLOWED_BY_CONTACT,
            Def.RESULT_ALLOWED_BY_EMERGENCY_CALL,
            Def.RESULT_ALLOWED_BY_STIR,
            Def.RESULT_ALLOWED_BY_API_QUERY,
            Def.RESULT_ALLOWED_BY_NAIVE_BAYES,
        )
        for (res in allowedResults) {
            assertFalse(Def.isBlocked(res), "Expected $res not to be blocked")
            assertTrue(Def.isNotBlocked(res), "Expected $res to be allowed")
        }
    }

    @Test
    fun formulaEvaluatesArithmeticComparisonsAndBooleanPrecedence() {
        assertTrue(Formula.evaluate("1 + 2 * 3 = 7"))
        assertTrue(Formula.evaluate("(1 + 2) * 3 = 9"))
        assertTrue(Formula.evaluate("10 - 3 - 2 = 5"))
        assertTrue(Formula.evaluate("12 / 3 * 2 = 8"))

        assertTrue(Formula.evaluate("5 > 3 & 2 < 4"))
        assertFalse(Formula.evaluate("5 > 3 & 2 > 4"))
        assertTrue(Formula.evaluate("10 >= 10 & 10 <= 10"))
        assertFalse(Formula.evaluate("10 > 10 | 10 < 10"))

        // '&' binds tighter than '|': (0 & 1) | 1 == 1
        assertTrue(Formula.evaluate("0 & 1 | 1"))
        assertFalse(Formula.evaluate("0 & (1 | 1)"))
    }

    @Test
    fun formulaSupportsUnaryOperatorsPercentagesDecimalsAndZeroDivisionGuard() {
        assertTrue(Formula.evaluate("-5 < 0"))
        assertTrue(Formula.evaluate("+3 = 3"))
        assertTrue(Formula.evaluate("--4 = 4"))

        assertTrue(Formula.evaluate("50% = 0.5"))
        assertTrue(Formula.evaluate("100% * 2 = 2"))
        assertTrue(Formula.evaluate("0.1 + 0.2 = 0.3"))

        // Division by zero preserves numerator: N / 0 -> N
        assertTrue(Formula.evaluate("10 / 0 = 10"))
        assertFalse(Formula.evaluate("0 / 0"))
        assertFalse(Formula.evaluate("0"))
        assertTrue(Formula.evaluate("42"))
    }

    @Test
    fun formulaReturnsFalseOnMalformedExpressions() {
        val malformed = listOf(
            "",
            "   ",
            "(",
            "(1 + 2",
            "1 + ",
            "abc",
            "1 2",
            "1..2",
            "= 1",
        )
        for (expr in malformed) {
            assertFalse(Formula.evaluate(expr), "Expected '$expr' to evaluate safely to false")
        }
    }

    @Test
    fun fuzzyFilterMatchesCaseInsensitivelyAcrossWordsAndNewlines() {
        val filter = FuzzyFilter("spam call")
        assertTrue(filter.matches("Incoming Spam Call"))
        assertTrue(filter.matches("SPAMMER called yesterday"))
        assertTrue(filter.matches("prefix spam\ncall suffix"))

        assertFalse(filter.matches("call spam"))
        assertFalse(filter.matches("legitimate notification"))

        val emptyFilter = FuzzyFilter("")
        assertTrue(emptyFilter.matches(""))
        assertTrue(emptyFilter.matches("anything\nacross lines"))
    }

    @Test
    fun fuzzyFilterHandlesInvalidRegexSafely() {
        assertFalse(FuzzyFilter("[unclosed").matches("anything"))
        assertFalse(FuzzyFilter("(unclosed").matches("anything"))
    }

    @Test
    fun flagBitmaskHelpersCheckSetAddAndRemove() {
        val initial = 0
        assertFalse(initial.hasFlag(Def.FLAG_FOR_CALL))
        assertFalse(initial.hasFlag(Def.FLAG_FOR_SMS))

        val withCall = initial.addFlag(Def.FLAG_FOR_CALL)
        assertTrue(withCall.hasFlag(Def.FLAG_FOR_CALL))
        assertFalse(withCall.hasFlag(Def.FLAG_FOR_SMS))

        val withBoth = withCall.setFlag(Def.FLAG_FOR_SMS, true)
        assertTrue(withBoth.hasFlag(Def.FLAG_FOR_CALL))
        assertTrue(withBoth.hasFlag(Def.FLAG_FOR_SMS))
        assertTrue(withBoth.hasFlag(Def.FLAG_FOR_CALL or Def.FLAG_FOR_SMS))
        assertFalse(withCall.hasFlag(Def.FLAG_FOR_CALL or Def.FLAG_FOR_SMS))

        val onlySms = withBoth.setFlag(Def.FLAG_FOR_CALL, false)
        assertFalse(onlySms.hasFlag(Def.FLAG_FOR_CALL))
        assertTrue(onlySms.hasFlag(Def.FLAG_FOR_SMS))

        assertEquals(0, onlySms.removeFlag(Def.FLAG_FOR_SMS))
    }

    @Test
    fun flagRegexHelpersExtractEnabledFlagsAndFormatStrings() {
        assertEquals(emptyList<Int>(), 0.enabledRegexFlags())
        assertEquals("", 0.enabledRegexFlagsStr())

        assertEquals(
            listOf(Def.FLAG_REGEX_CASE_SENSITIVE),
            Def.FLAG_REGEX_CASE_SENSITIVE.enabledRegexFlags(),
        )
        assertEquals("I", Def.FLAG_REGEX_CASE_SENSITIVE.enabledRegexFlagsStr())

        val allFlags = Def.FLAG_REGEX_CASE_SENSITIVE or
            Def.FLAG_REGEX_RAW_NUMBER or
            Def.FLAG_REGEX_IGNORE_CC
        assertEquals(
            listOf(
                Def.FLAG_REGEX_CASE_SENSITIVE,
                Def.FLAG_REGEX_RAW_NUMBER,
                Def.FLAG_REGEX_IGNORE_CC,
            ),
            allFlags.enabledRegexFlags(),
        )
        assertEquals("I®🌐", allFlags.enabledRegexFlagsStr())

        assertEquals(
            "®",
            listOf(Def.FLAG_REGEX_RAW_NUMBER, 1 shl 29).toRegexFlagsStr(),
        )
    }

    @Test
    fun isAudioModeInCallMatchesCellularAndVoipModesOnly() {
        assertTrue(Util.isAudioModeInCall(AudioManager.MODE_IN_CALL))
        assertTrue(Util.isAudioModeInCall(AudioManager.MODE_IN_COMMUNICATION))

        assertFalse(Util.isAudioModeInCall(AudioManager.MODE_NORMAL))
        assertFalse(Util.isAudioModeInCall(AudioManager.MODE_RINGTONE))
        assertFalse(Util.isAudioModeInCall(AudioManager.MODE_CALL_SCREENING))
        assertFalse(Util.isAudioModeInCall(null))
    }

    @Test
    fun resolveInCallStateShortCircuitsOnAudioModeWithoutPermissionOrTelecomQuery() {
        var telecomQueried = false
        val queryTelecom = {
            telecomQueried = true
            false
        }

        assertTrue(
            Util.resolveInCallState(
                audioMode = AudioManager.MODE_IN_CALL,
                hasPhoneStatePermission = false,
                queryTelecomInCall = queryTelecom,
            ),
        )
        assertTrue(
            Util.resolveInCallState(
                audioMode = AudioManager.MODE_IN_COMMUNICATION,
                hasPhoneStatePermission = false,
                queryTelecomInCall = queryTelecom,
            ),
        )
        assertFalse(telecomQueried, "AudioManager fast-path should not query TelecomManager")
    }

    @Test
    fun resolveInCallStateGatesTelecomOnPermissionAndHandlesExceptions() {
        var telecomQueried = false
        assertFalse(
            Util.resolveInCallState(
                audioMode = AudioManager.MODE_NORMAL,
                hasPhoneStatePermission = false,
                queryTelecomInCall = {
                    telecomQueried = true
                    true
                },
            ),
        )
        assertFalse(telecomQueried, "TelecomManager must not be queried without phoneState permission")

        assertTrue(
            Util.resolveInCallState(
                audioMode = AudioManager.MODE_NORMAL,
                hasPhoneStatePermission = true,
                queryTelecomInCall = { true },
            ),
        )
        assertFalse(
            Util.resolveInCallState(
                audioMode = null,
                hasPhoneStatePermission = true,
                queryTelecomInCall = { false },
            ),
        )

        var securityCaught = false
        assertFalse(
            Util.resolveInCallState(
                audioMode = AudioManager.MODE_RINGTONE,
                hasPhoneStatePermission = true,
                queryTelecomInCall = { throw SecurityException("restricted") },
                onSecurityException = { securityCaught = true },
            ),
        )
        assertTrue(securityCaught)

        var errorCaught = false
        assertFalse(
            Util.resolveInCallState(
                audioMode = AudioManager.MODE_NORMAL,
                hasPhoneStatePermission = true,
                queryTelecomInCall = { throw IllegalStateException("service unavailable") },
                onError = { errorCaught = true },
            ),
        )
        assertTrue(errorCaught)
    }
}
