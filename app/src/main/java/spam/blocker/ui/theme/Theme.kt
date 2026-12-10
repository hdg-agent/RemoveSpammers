package spam.blocker.ui.theme

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import spam.blocker.G
import spam.blocker.ui.isLight
import spam.blocker.util.spf

object ThemeState {
    val mode: MutableState<ThemeMode> = mutableStateOf(ThemeMode.SYSTEM)
    val useDynamicColor: MutableState<Boolean> = mutableStateOf(true)
    val preset: MutableState<ThemePreset> = mutableStateOf(ThemePreset.SHIELD_TEAL)

    @Volatile
    private var loaded = false

    fun ensureLoaded(ctx: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            runCatching {
                val options = spf.ThemeOptions(ctx)
                mode.value = ThemeMode.fromName(options.themeMode)
                useDynamicColor.value = options.useDynamicColor
                preset.value = ThemePreset.fromName(options.themePreset)
            }
            loaded = true
        }
    }

    fun setMode(ctx: Context, newMode: ThemeMode) {
        mode.value = newMode
        loaded = true
        runCatching { spf.ThemeOptions(ctx).themeMode = newMode.name }
    }

    fun setDynamicColor(ctx: Context, enabled: Boolean) {
        useDynamicColor.value = enabled
        loaded = true
        runCatching { spf.ThemeOptions(ctx).useDynamicColor = enabled }
    }

    fun setPreset(ctx: Context, newPreset: ThemePreset) {
        preset.value = newPreset
        loaded = true
        runCatching { spf.ThemeOptions(ctx).themePreset = newPreset.name }
    }
}

@Composable
fun resolveCurrentScheme(ctx: Context): Pair<ColorScheme, SemanticColors> {
    ThemeState.ensureLoaded(ctx)

    val mode = ThemeState.mode.value
    val useDynamic = ThemeState.useDynamicColor.value
    val preset = ThemeState.preset.value

    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (mode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val amoled = mode == ThemeMode.AMOLED

    val scheme = if (useDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dynamic = if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        if (darkTheme && amoled) ThemeSchemes.applyAmoled(dynamic) else dynamic
    } else {
        ThemeSchemes.colorScheme(preset = preset, darkTheme = darkTheme, amoled = amoled)
    }

    val semantic = ThemeSchemes.semanticColors(preset = preset, darkTheme = darkTheme)
    return scheme to semantic
}

@Composable
fun AppTheme(
    content: @Composable () -> Unit
) {
    val ctx = LocalContext.current
    val (scheme, semantic) = resolveCurrentScheme(ctx)

    runCatching { G.palette.syncWithScheme(scheme, semantic) }

    val bgValue = runCatching { G.palette.background }.getOrNull()
    val isBgCustomized = runCatching {
        G.palette.allColors.firstOrNull { it.key == "background" }?.isCustomized() == true
    }.getOrDefault(false)

    val effectiveScheme = if (isBgCustomized && bgValue != null) {
        scheme.copy(background = bgValue, surface = bgValue)
    } else {
        scheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val isLightBg = effectiveScheme.background.isLight()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = isLightBg
                controller.isAppearanceLightNavigationBars = isLightBg
            }
        }
    }

    MaterialTheme(
        colorScheme = effectiveScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}