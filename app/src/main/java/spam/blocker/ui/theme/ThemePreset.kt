package spam.blocker.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED;

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

enum class ThemePreset {
    SHIELD_TEAL,
    MIDNIGHT_INDIGO,
    EMERALD_GUARD,
    CRIMSON_DEFENSE,
    SLATE_MINIMAL;

    companion object {
        fun fromName(name: String?): ThemePreset =
            entries.firstOrNull { it.name == name } ?: SHIELD_TEAL
    }
}

data class SemanticColors(
    val success: Color,
    val warning: Color,
    val error: Color,
)

object ThemeSchemes {

    fun colorScheme(
        preset: ThemePreset,
        darkTheme: Boolean,
        amoled: Boolean,
    ): ColorScheme {
        val base = when (preset) {
            ThemePreset.SHIELD_TEAL -> if (darkTheme) shieldTealDark() else shieldTealLight()
            ThemePreset.MIDNIGHT_INDIGO -> if (darkTheme) midnightIndigoDark() else midnightIndigoLight()
            ThemePreset.EMERALD_GUARD -> if (darkTheme) emeraldGuardDark() else emeraldGuardLight()
            ThemePreset.CRIMSON_DEFENSE -> if (darkTheme) crimsonDefenseDark() else crimsonDefenseLight()
            ThemePreset.SLATE_MINIMAL -> if (darkTheme) slateMinimalDark() else slateMinimalLight()
        }
        return if (darkTheme && amoled) applyAmoled(base) else base
    }

    fun applyAmoled(scheme: ColorScheme): ColorScheme = scheme.copy(
        background = AmoledBackground,
        surface = AmoledBackground,
        surfaceDim = AmoledBackground,
        surfaceBright = AmoledContainerHigh,
        surfaceContainerLowest = AmoledBackground,
        surfaceContainerLow = AmoledContainerLow,
        surfaceContainer = AmoledContainer,
        surfaceContainerHigh = AmoledContainerHigh,
        surfaceContainerHighest = AmoledContainerHighest,
    )

    fun semanticColors(
        preset: ThemePreset,
        darkTheme: Boolean,
    ): SemanticColors {
        return if (darkTheme) {
            when (preset) {
                ThemePreset.EMERALD_GUARD -> SemanticColors(
                    success = Color(0xFF2EE6A6),
                    warning = Color(0xFFFBBF24),
                    error = Color(0xFFF87171),
                )
                ThemePreset.CRIMSON_DEFENSE -> SemanticColors(
                    success = Color(0xFF34D399),
                    warning = Color(0xFFFBBF24),
                    error = Color(0xFFFF7575),
                )
                else -> SemanticColors(
                    success = Color(0xFF34D399),
                    warning = Color(0xFFFBBF24),
                    error = Color(0xFFF87171),
                )
            }
        } else {
            when (preset) {
                ThemePreset.EMERALD_GUARD -> SemanticColors(
                    success = Color(0xFF0A7D54),
                    warning = Color(0xFFB45309),
                    error = Color(0xFFC62828),
                )
                else -> SemanticColors(
                    success = Color(0xFF0F8A5F),
                    warning = Color(0xFFB45309),
                    error = Color(0xFFC62828),
                )
            }
        }
    }

    fun previewColors(preset: ThemePreset): Triple<Color, Color, Color> = when (preset) {
        ThemePreset.SHIELD_TEAL -> Triple(
            Color(0xFF36D9C4),
            Color(0xFF7FD4E8),
            Color(0xFF0B111B),
        )
        ThemePreset.MIDNIGHT_INDIGO -> Triple(
            Color(0xFF8A9BFF),
            Color(0xFF6AD3F2),
            Color(0xFF0E101D),
        )
        ThemePreset.EMERALD_GUARD -> Triple(
            Color(0xFF00E5A0),
            Color(0xFF76D9B4),
            Color(0xFF0A130F),
        )
        ThemePreset.CRIMSON_DEFENSE -> Triple(
            Color(0xFFFF6B6B),
            Color(0xFFFFAB70),
            Color(0xFF140E10),
        )
        ThemePreset.SLATE_MINIMAL -> Triple(
            Color(0xFFC5CDD8),
            Color(0xFF90A4AE),
            Color(0xFF111316),
        )
    }

    private fun shieldTealDark(): ColorScheme = darkColorScheme(
        primary = ShieldTealDarkPrimary,
        onPrimary = Color(0xFF003731),
        primaryContainer = Color(0xFF005048),
        onPrimaryContainer = Color(0xFF8FF7E6),
        inversePrimary = ShieldTealLightPrimary,
        secondary = Color(0xFF7FD4E8),
        onSecondary = Color(0xFF003640),
        secondaryContainer = Color(0xFF194B59),
        onSecondaryContainer = Color(0xFFBDEEFF),
        tertiary = Color(0xFFA7B8FF),
        onTertiary = Color(0xFF162560),
        tertiaryContainer = Color(0xFF2B3C7A),
        onTertiaryContainer = Color(0xFFDDE3FF),
        background = Color(0xFF0B111B),
        onBackground = Color(0xFFE3E8F0),
        surface = Color(0xFF0B111B),
        onSurface = Color(0xFFE3E8F0),
        surfaceVariant = Color(0xFF1B2433),
        onSurfaceVariant = Color(0xFF9EABC0),
        surfaceTint = ShieldTealDarkPrimary,
        inverseSurface = Color(0xFFE3E8F0),
        inverseOnSurface = Color(0xFF19212D),
        error = Color(0xFFFF7A7A),
        onError = Color(0xFF56000A),
        errorContainer = Color(0xFF7A121C),
        onErrorContainer = Color(0xFFFFDAD8),
        outline = Color(0xFF47556B),
        outlineVariant = Color(0xFF263347),
        scrim = Color(0xFF000000),
        surfaceDim = Color(0xFF080C14),
        surfaceBright = Color(0xFF232F42),
        surfaceContainerLowest = Color(0xFF070B12),
        surfaceContainerLow = Color(0xFF111826),
        surfaceContainer = Color(0xFF162030),
        surfaceContainerHigh = Color(0xFF1D293B),
        surfaceContainerHighest = Color(0xFF253348),
    )

    private fun shieldTealLight(): ColorScheme = lightColorScheme(
        primary = ShieldTealLightPrimary,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFB5F2E7),
        onPrimaryContainer = Color(0xFF00201B),
        inversePrimary = ShieldTealDarkPrimary,
        secondary = Color(0xFF00677C),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFBCEBFF),
        onSecondaryContainer = Color(0xFF001F27),
        tertiary = Color(0xFF4355B9),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFDFE1FF),
        onTertiaryContainer = Color(0xFF07166B),
        background = Color(0xFFF6F9FC),
        onBackground = Color(0xFF101824),
        surface = Color(0xFFF6F9FC),
        onSurface = Color(0xFF101824),
        surfaceVariant = Color(0xFFE1E8F0),
        onSurfaceVariant = Color(0xFF4B596E),
        surfaceTint = ShieldTealLightPrimary,
        inverseSurface = Color(0xFF1F2937),
        inverseOnSurface = Color(0xFFF1F5F9),
        error = Color(0xFFC62828),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        outline = Color(0xFF738297),
        outlineVariant = Color(0xFFC5D2E0),
        scrim = Color(0xFF000000),
        surfaceDim = Color(0xFFD6E0EA),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFEDF3F8),
        surfaceContainer = Color(0xFFE6EEF5),
        surfaceContainerHigh = Color(0xFFDCE6F0),
        surfaceContainerHighest = Color(0xFFD2DEE9),
    )

    private fun midnightIndigoDark(): ColorScheme = darkColorScheme(
        primary = Color(0xFF8A9BFF),
        onPrimary = Color(0xFF0E1B61),
        primaryContainer = Color(0xFF253485),
        onPrimaryContainer = Color(0xFFDDE2FF),
        inversePrimary = Color(0xFF3F51B5),
        secondary = Color(0xFF6AD3F2),
        onSecondary = Color(0xFF003544),
        secondaryContainer = Color(0xFF124D60),
        onSecondaryContainer = Color(0xFFBBEFFF),
        tertiary = Color(0xFFE39BFF),
        onTertiary = Color(0xFF451060),
        tertiaryContainer = Color(0xFF5E247C),
        onTertiaryContainer = Color(0xFFF7D8FF),
        background = Color(0xFF0E101D),
        onBackground = Color(0xFFE5E7F5),
        surface = Color(0xFF0E101D),
        onSurface = Color(0xFFE5E7F5),
        surfaceVariant = Color(0xFF1D2138),
        onSurfaceVariant = Color(0xFFA2A8C7),
        surfaceTint = Color(0xFF8A9BFF),
        inverseSurface = Color(0xFFE5E7F5),
        inverseOnSurface = Color(0xFF1A1D2E),
        error = Color(0xFFFF7A7A),
        onError = Color(0xFF56000A),
        errorContainer = Color(0xFF7A121C),
        onErrorContainer = Color(0xFFFFDAD8),
        outline = Color(0xFF4D5478),
        outlineVariant = Color(0xFF2D3354),
        scrim = Color(0xFF000000),
        surfaceDim = Color(0xFF0A0C16),
        surfaceBright = Color(0xFF262B47),
        surfaceContainerLowest = Color(0xFF090B14),
        surfaceContainerLow = Color(0xFF15182B),
        surfaceContainer = Color(0xFF1B1F35),
        surfaceContainerHigh = Color(0xFF222742),
        surfaceContainerHighest = Color(0xFF2B3151),
    )

    private fun midnightIndigoLight(): ColorScheme = lightColorScheme(
        primary = Color(0xFF3F51B5),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDFE2FF),
        onPrimaryContainer = Color(0xFF091659),
        inversePrimary = Color(0xFF8A9BFF),
        secondary = Color(0xFF006D85),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFC2EEFA),
        onSecondaryContainer = Color(0xFF002029),
        tertiary = Color(0xFF7E2B9B),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFF7D8FF),
        onTertiaryContainer = Color(0xFF2F0043),
        background = Color(0xFFF7F8FD),
        onBackground = Color(0xFF141626),
        surface = Color(0xFFF7F8FD),
        onSurface = Color(0xFF141626),
        surfaceVariant = Color(0xFFE3E6F4),
        onSurfaceVariant = Color(0xFF505673),
        surfaceTint = Color(0xFF3F51B5),
        inverseSurface = Color(0xFF23263B),
        inverseOnSurface = Color(0xFFF2F3FA),
        error = Color(0xFFC62828),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        outline = Color(0xFF787E9C),
        outlineVariant = Color(0xFFCACFE5),
        scrim = Color(0xFF000000),
        surfaceDim = Color(0xFFD9DCEF),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFEEF0FA),
        surfaceContainer = Color(0xFFE7E9F6),
        surfaceContainerHigh = Color(0xFFDFE2F2),
        surfaceContainerHighest = Color(0xFFD6DAED),
    )

    private fun emeraldGuardDark(): ColorScheme = darkColorScheme(
        primary = ShieldEmeraldAccent,
        onPrimary = Color(0xFF003824),
        primaryContainer = Color(0xFF005237),
        onPrimaryContainer = Color(0xFF89FFD0),
        inversePrimary = Color(0xFF006C49),
        secondary = Color(0xFF76D9B4),
        onSecondary = Color(0xFF003828),
        secondaryContainer = Color(0xFF134E3B),
        onSecondaryContainer = Color(0xFFB5F7DC),
        tertiary = Color(0xFF7FB8FF),
        onTertiary = Color(0xFF002F5C),
        tertiaryContainer = Color(0xFF15467B),
        onTertiaryContainer = Color(0xFFD3E6FF),
        background = Color(0xFF0A130F),
        onBackground = Color(0xFFE0EDE7),
        surface = Color(0xFF0A130F),
        onSurface = Color(0xFFE0EDE7),
        surfaceVariant = Color(0xFF172720),
        onSurfaceVariant = Color(0xFF98B5A7),
        surfaceTint = ShieldEmeraldAccent,
        inverseSurface = Color(0xFFE0EDE7),
        inverseOnSurface = Color(0xFF15221C),
        error = Color(0xFFFF7A7A),
        onError = Color(0xFF56000A),
        errorContainer = Color(0xFF7A121C),
        onErrorContainer = Color(0xFFFFDAD8),
        outline = Color(0xFF425D50),
        outlineVariant = Color(0xFF233A2F),
        scrim = Color(0xFF000000),
        surfaceDim = Color(0xFF070E0B),
        surfaceBright = Color(0xFF21372D),
        surfaceContainerLowest = Color(0xFF060C09),
        surfaceContainerLow = Color(0xFF101D17),
        surfaceContainer = Color(0xFF15251E),
        surfaceContainerHigh = Color(0xFF1C3027),
        surfaceContainerHighest = Color(0xFF243C31),
    )

    private fun emeraldGuardLight(): ColorScheme = lightColorScheme(
        primary = Color(0xFF006C49),
        onPrimary = Color.White,
        primaryContainer = Color(0xFF9BF6CD),
        onPrimaryContainer = Color(0xFF002114),
        inversePrimary = ShieldEmeraldAccent,
        secondary = Color(0xFF246A50),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFBFF0DA),
        onSecondaryContainer = Color(0xFF002115),
        tertiary = Color(0xFF255FA8),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD5E4FF),
        onTertiaryContainer = Color(0xFF001B3C),
        background = Color(0xFFF5FAF7),
        onBackground = Color(0xFF101D17),
        surface = Color(0xFFF5FAF7),
        onSurface = Color(0xFF101D17),
        surfaceVariant = Color(0xFFDEECE4),
        onSurfaceVariant = Color(0xFF455D51),
        surfaceTint = Color(0xFF006C49),
        inverseSurface = Color(0xFF1D2B24),
        inverseOnSurface = Color(0xFFECF5F0),
        error = Color(0xFFC62828),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        outline = Color(0xFF6E887B),
        outlineVariant = Color(0xFFC1D6CA),
        scrim = Color(0xFF000000),
        surfaceDim = Color(0xFFD3E4DA),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFECF5F0),
        surfaceContainer = Color(0xFFE4F0E9),
        surfaceContainerHigh = Color(0xFFDAE9E0),
        surfaceContainerHighest = Color(0xFFD0E2D7),
    )

    private fun crimsonDefenseDark(): ColorScheme = darkColorScheme(
        primary = Color(0xFFFF6B6B),
        onPrimary = Color(0xFF58000A),
        primaryContainer = Color(0xFF7D1620),
        onPrimaryContainer = Color(0xFFFFDAD8),
        inversePrimary = Color(0xFFC62828),
        secondary = Color(0xFFFFAB70),
        onSecondary = Color(0xFF4E2300),
        secondaryContainer = Color(0xFF6C360A),
        onSecondaryContainer = Color(0xFFFFDCC4),
        tertiary = Color(0xFFA4B5FF),
        onTertiary = Color(0xFF16245E),
        tertiaryContainer = Color(0xFF2B3B78),
        onTertiaryContainer = Color(0xFFDCE2FF),
        background = Color(0xFF140E10),
        onBackground = Color(0xFFF2E6E8),
        surface = Color(0xFF140E10),
        onSurface = Color(0xFFF2E6E8),
        surfaceVariant = Color(0xFF281C20),
        onSurfaceVariant = Color(0xFFC4AAAF),
        surfaceTint = Color(0xFFFF6B6B),
        inverseSurface = Color(0xFFF2E6E8),
        inverseOnSurface = Color(0xFF261A1D),
        error = Color(0xFFFF7575),
        onError = Color(0xFF56000A),
        errorContainer = Color(0xFF7A121C),
        onErrorContainer = Color(0xFFFFDAD8),
        outline = Color(0xFF664F54),
        outlineVariant = Color(0xFF3E2C30),
        scrim = Color(0xFF000000),
        surfaceDim = Color(0xFF0F0A0B),
        surfaceBright = Color(0xFF38272C),
        surfaceContainerLowest = Color(0xFF0D080A),
        surfaceContainerLow = Color(0xFF1E1417),
        surfaceContainer = Color(0xFF261A1E),
        surfaceContainerHigh = Color(0xFF302126),
        surfaceContainerHighest = Color(0xFF3A282E),
    )

    private fun crimsonDefenseLight(): ColorScheme = lightColorScheme(
        primary = Color(0xFFC62828),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFDAD6),
        onPrimaryContainer = Color(0xFF410002),
        inversePrimary = Color(0xFFFF6B6B),
        secondary = Color(0xFFBF4E14),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFDBCB),
        onSecondaryContainer = Color(0xFF3B1300),
        tertiary = Color(0xFF4A5AC2),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFDFE1FF),
        onTertiaryContainer = Color(0xFF081466),
        background = Color(0xFFFCF7F7),
        onBackground = Color(0xFF211719),
        surface = Color(0xFFFCF7F7),
        onSurface = Color(0xFF211719),
        surfaceVariant = Color(0xFFF0E2E4),
        onSurfaceVariant = Color(0xFF665054),
        surfaceTint = Color(0xFFC62828),
        inverseSurface = Color(0xFF322528),
        inverseOnSurface = Color(0xFFFAEEEE),
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        outline = Color(0xFF8C7377),
        outlineVariant = Color(0xFFE0C8CC),
        scrim = Color(0xFF000000),
        surfaceDim = Color(0xFFEBDCDE),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF7EEEF),
        surfaceContainer = Color(0xFFF2E6E8),
        surfaceContainerHigh = Color(0xFFECDEE0),
        surfaceContainerHighest = Color(0xFFE5D5D8),
    )

    private fun slateMinimalDark(): ColorScheme = darkColorScheme(
        primary = Color(0xFFC5CDD8),
        onPrimary = Color(0xFF1D242E),
        primaryContainer = Color(0xFF323C4B),
        onPrimaryContainer = Color(0xFFE6ECF4),
        inversePrimary = Color(0xFF2F3A48),
        secondary = Color(0xFF90A4AE),
        onSecondary = Color(0xFF1A252C),
        secondaryContainer = Color(0xFF2D3B43),
        onSecondaryContainer = Color(0xFFD6E2E8),
        tertiary = Color(0xFF9EC5FE),
        onTertiary = Color(0xFF0D2B52),
        tertiaryContainer = Color(0xFF214270),
        onTertiaryContainer = Color(0xFFD7E7FF),
        background = Color(0xFF111316),
        onBackground = Color(0xFFE5E8EC),
        surface = Color(0xFF111316),
        onSurface = Color(0xFFE5E8EC),
        surfaceVariant = Color(0xFF20242B),
        onSurfaceVariant = Color(0xFFA2AAB5),
        surfaceTint = Color(0xFFC5CDD8),
        inverseSurface = Color(0xFFE5E8EC),
        inverseOnSurface = Color(0xFF1C2026),
        error = Color(0xFFFF7A7A),
        onError = Color(0xFF56000A),
        errorContainer = Color(0xFF7A121C),
        onErrorContainer = Color(0xFFFFDAD8),
        outline = Color(0xFF4E5561),
        outlineVariant = Color(0xFF2D323A),
        scrim = Color(0xFF000000),
        surfaceDim = Color(0xFF0C0E10),
        surfaceBright = Color(0xFF2A2F38),
        surfaceContainerLowest = Color(0xFF0B0D0F),
        surfaceContainerLow = Color(0xFF181B20),
        surfaceContainer = Color(0xFF1F2329),
        surfaceContainerHigh = Color(0xFF272C33),
        surfaceContainerHighest = Color(0xFF30363F),
    )

    private fun slateMinimalLight(): ColorScheme = lightColorScheme(
        primary = Color(0xFF2F3A48),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDDE3EC),
        onPrimaryContainer = Color(0xFF141C25),
        inversePrimary = Color(0xFFC5CDD8),
        secondary = Color(0xFF526071),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE0E6EE),
        onSecondaryContainer = Color(0xFF1B2430),
        tertiary = Color(0xFF3B629B),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD8E6FC),
        onTertiaryContainer = Color(0xFF0B254B),
        background = Color(0xFFF8F9FA),
        onBackground = Color(0xFF181B20),
        surface = Color(0xFFF8F9FA),
        onSurface = Color(0xFF181B20),
        surfaceVariant = Color(0xFFE5E8ED),
        onSurfaceVariant = Color(0xFF545B66),
        surfaceTint = Color(0xFF2F3A48),
        inverseSurface = Color(0xFF262A31),
        inverseOnSurface = Color(0xFFF3F5F8),
        error = Color(0xFFC62828),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        outline = Color(0xFF7B828E),
        outlineVariant = Color(0xFFCCD1D9),
        scrim = Color(0xFF000000),
        surfaceDim = Color(0xFFDCE0E6),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF0F2F5),
        surfaceContainer = Color(0xFFEAECEF),
        surfaceContainerHigh = Color(0xFFE2E6EB),
        surfaceContainerHighest = Color(0xFFD9DFE6),
    )
}
