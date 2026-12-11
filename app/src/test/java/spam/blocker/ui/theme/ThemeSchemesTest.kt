package spam.blocker.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.abs

class ThemeSchemesTest {

    private fun colorRoles(scheme: androidx.compose.material3.ColorScheme): List<Color> = listOf(
        scheme.primary,
        scheme.onPrimary,
        scheme.primaryContainer,
        scheme.onPrimaryContainer,
        scheme.inversePrimary,
        scheme.secondary,
        scheme.onSecondary,
        scheme.secondaryContainer,
        scheme.onSecondaryContainer,
        scheme.tertiary,
        scheme.onTertiary,
        scheme.tertiaryContainer,
        scheme.onTertiaryContainer,
        scheme.background,
        scheme.onBackground,
        scheme.surface,
        scheme.onSurface,
        scheme.surfaceVariant,
        scheme.onSurfaceVariant,
        scheme.surfaceTint,
        scheme.inverseSurface,
        scheme.inverseOnSurface,
        scheme.error,
        scheme.onError,
        scheme.errorContainer,
        scheme.onErrorContainer,
        scheme.outline,
        scheme.outlineVariant,
        scheme.scrim,
        scheme.surfaceDim,
        scheme.surfaceBright,
        scheme.surfaceContainerLowest,
        scheme.surfaceContainerLow,
        scheme.surfaceContainer,
        scheme.surfaceContainerHigh,
        scheme.surfaceContainerHighest,
    )

    @Test
    fun allFivePresetsGenerateDistinctSchemesInLightDarkAndAmoled() {
        val presets = ThemePreset.entries
        assertEquals(5, presets.size)

        val lightSchemes = presets.map { ThemeSchemes.colorScheme(it, darkTheme = false, amoled = false) }
        val darkSchemes = presets.map { ThemeSchemes.colorScheme(it, darkTheme = true, amoled = false) }
        val amoledSchemes = presets.map { ThemeSchemes.colorScheme(it, darkTheme = true, amoled = true) }

        assertEquals(5, lightSchemes.map(::colorRoles).distinct().size)
        assertEquals(5, lightSchemes.map { it.primary }.distinct().size)

        assertEquals(5, darkSchemes.map(::colorRoles).distinct().size)
        assertEquals(5, darkSchemes.map { it.primary }.distinct().size)

        assertEquals(5, amoledSchemes.map(::colorRoles).distinct().size)
        assertEquals(5, amoledSchemes.map { it.primary }.distinct().size)

        for (i in presets.indices) {
            assertNotEquals(
                colorRoles(lightSchemes[i]),
                colorRoles(darkSchemes[i]),
                "Dark and light should differ for ${presets[i]}",
            )
            assertNotEquals(
                colorRoles(darkSchemes[i]),
                colorRoles(amoledSchemes[i]),
                "AMOLED and dark should differ for ${presets[i]}",
            )
        }
    }

    @Test
    fun amoledSetsPureBlackBackgroundAndSurfaceWhilePreservingAccents() {
        for (preset in ThemePreset.entries) {
            val dark = ThemeSchemes.colorScheme(preset, darkTheme = true, amoled = false)
            val amoled = ThemeSchemes.colorScheme(preset, darkTheme = true, amoled = true)

            assertEquals(Color.Black, amoled.background, "AMOLED background must be pure black for $preset")
            assertEquals(Color.Black, amoled.surface, "AMOLED surface must be pure black for $preset")
            assertEquals(Color.Black, amoled.surfaceDim, "AMOLED surfaceDim must be pure black for $preset")
            assertEquals(Color.Black, amoled.surfaceContainerLowest, "AMOLED surfaceContainerLowest must be pure black for $preset")

            assertEquals(AmoledContainerLow, amoled.surfaceContainerLow)
            assertEquals(AmoledContainer, amoled.surfaceContainer)
            assertEquals(AmoledContainerHigh, amoled.surfaceContainerHigh)
            assertEquals(AmoledContainerHighest, amoled.surfaceContainerHighest)

            assertEquals(dark.primary, amoled.primary)
            assertEquals(dark.onPrimary, amoled.onPrimary)
            assertEquals(dark.secondary, amoled.secondary)
            assertEquals(dark.tertiary, amoled.tertiary)
            assertEquals(dark.error, amoled.error)
        }
    }

    @Test
    fun amoledFlagDoesNotAffectLightMode() {
        for (preset in ThemePreset.entries) {
            val light = ThemeSchemes.colorScheme(preset, darkTheme = false, amoled = false)
            val lightWithAmoled = ThemeSchemes.colorScheme(preset, darkTheme = false, amoled = true)

            assertEquals(colorRoles(light), colorRoles(lightWithAmoled))
            assertNotEquals(Color.Black, lightWithAmoled.background)
        }
    }

    @Test
    fun contrastSanityHoldsAcrossAllPresetsAndModes() {
        val modes = listOf(
            false to false,
            true to false,
            true to true,
        )
        for (preset in ThemePreset.entries) {
            for ((dark, amoled) in modes) {
                val scheme = ThemeSchemes.colorScheme(preset, darkTheme = dark, amoled = amoled)

                assertNotEquals(scheme.background, scheme.onBackground)
                assertNotEquals(scheme.surface, scheme.onSurface)
                assertNotEquals(scheme.primary, scheme.onPrimary)
                assertNotEquals(scheme.secondary, scheme.onSecondary)
                assertNotEquals(scheme.tertiary, scheme.onTertiary)
                assertNotEquals(scheme.error, scheme.onError)
                assertNotEquals(scheme.primaryContainer, scheme.onPrimaryContainer)
                assertNotEquals(scheme.surfaceVariant, scheme.onSurfaceVariant)

                assertTrue(
                    abs(scheme.background.luminance() - scheme.onBackground.luminance()) > 0.4f,
                    "Insufficient background/onBackground luminance delta for $preset (dark=$dark, amoled=$amoled)",
                )
                assertTrue(
                    abs(scheme.surface.luminance() - scheme.onSurface.luminance()) > 0.4f,
                    "Insufficient surface/onSurface luminance delta for $preset (dark=$dark, amoled=$amoled)",
                )
                assertTrue(
                    abs(scheme.primary.luminance() - scheme.onPrimary.luminance()) > 0.25f,
                    "Insufficient primary/onPrimary luminance delta for $preset (dark=$dark, amoled=$amoled)",
                )
            }
        }
    }

    @Test
    fun themeModeFromNameParsesValidNamesAndFallsBackToSystem() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName("SYSTEM"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromName("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromName("DARK"))
        assertEquals(ThemeMode.AMOLED, ThemeMode.fromName("AMOLED"))

        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName(""))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName("dark"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName("Amoled"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName("HIGH_CONTRAST"))
    }

    @Test
    fun themePresetFromNameParsesValidNamesAndFallsBackToShieldTeal() {
        assertEquals(ThemePreset.SHIELD_TEAL, ThemePreset.fromName("SHIELD_TEAL"))
        assertEquals(ThemePreset.MIDNIGHT_INDIGO, ThemePreset.fromName("MIDNIGHT_INDIGO"))
        assertEquals(ThemePreset.EMERALD_GUARD, ThemePreset.fromName("EMERALD_GUARD"))
        assertEquals(ThemePreset.CRIMSON_DEFENSE, ThemePreset.fromName("CRIMSON_DEFENSE"))
        assertEquals(ThemePreset.SLATE_MINIMAL, ThemePreset.fromName("SLATE_MINIMAL"))

        assertEquals(ThemePreset.SHIELD_TEAL, ThemePreset.fromName(null))
        assertEquals(ThemePreset.SHIELD_TEAL, ThemePreset.fromName(""))
        assertEquals(ThemePreset.SHIELD_TEAL, ThemePreset.fromName("shield_teal"))
        assertEquals(ThemePreset.SHIELD_TEAL, ThemePreset.fromName("Emerald_Guard"))
        assertEquals(ThemePreset.SHIELD_TEAL, ThemePreset.fromName("NON_EXISTENT"))
    }

    @Test
    fun semanticAndPreviewColorsAreValidAndDistinct() {
        val previews = ThemePreset.entries.map { ThemeSchemes.previewColors(it) }
        assertEquals(5, previews.distinct().size)

        for (preset in ThemePreset.entries) {
            for (dark in listOf(false, true)) {
                val semantic = ThemeSchemes.semanticColors(preset, darkTheme = dark)
                assertNotEquals(semantic.success, semantic.warning)
                assertNotEquals(semantic.success, semantic.error)
                assertNotEquals(semantic.warning, semantic.error)
                assertEquals(1f, semantic.success.alpha)
                assertEquals(1f, semantic.warning.alpha)
                assertEquals(1f, semantic.error.alpha)
            }
        }
    }
}
