package spam.blocker.ui.setting.misc

import android.os.Build
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import spam.blocker.R
import spam.blocker.def.Def.ANDROID_13
import spam.blocker.ui.M
import spam.blocker.ui.setting.LabeledRow
import spam.blocker.ui.widgets.ComboBox
import spam.blocker.ui.widgets.ComboDisplayType
import spam.blocker.ui.widgets.LabelItem
import spam.blocker.ui.widgets.ResIcon
import spam.blocker.ui.widgets.Str
import spam.blocker.util.Launcher
import spam.blocker.util.Util
import spam.blocker.util.spf

// list of language codes: https://github.com/championswimmer/android-locales
// non-flag emoji: https://en.wikipedia.org/wiki/Enclosed_Alphanumeric_Supplement

class Lang(
    val code: String, // "de", "en", ...
    val emoji: String? = null, // "🇩🇪", "🇬🇧", ...
    val iconId: Int? = null, // show svg icon if there is no standard emoji for this language.
    val displayName: String? = null,
)

val languages = listOf(
    Lang("ar", null, R.drawable.ic_flag_arabic, "العربية"),
    Lang("ca", null, R.drawable.ic_flag_catalan, "Català"),
    Lang("de", "🇩🇪", displayName = "Deutsch"),
    Lang("en", "🇬🇧", displayName = "English"),
    Lang("es", "🇪🇸", displayName = "Español"),
    Lang("fa", "🇮🇷", displayName = "فارسی"),
    Lang("fr", "🇫🇷", displayName = "Français"),
    Lang("gal", null, R.drawable.ic_flag_galician, "Galego"),
    Lang("in", "🇮🇩", displayName = "Indonesia"),
    Lang("it", "🇮🇹", displayName = "Italiano"),
    Lang("iw", "🇮🇱", displayName = "עברית"),
    Lang("ja", "🇯🇵", displayName = "日本語"),
    Lang("pt-rBR", "🇧🇷", displayName = "Português"),
    Lang("ru", "🇷🇺", displayName = "Русский"),
    Lang("tr", "🇹🇷", displayName = "Türkçe"),
    Lang("uk", "🇺🇦", displayName = "Українська"),
    Lang("zh-rCN", "🇨🇳", displayName = "简体中文"),
    Lang("zh-rTW", "🇹🇼", displayName = "繁體中文"),
)

@Composable
fun LanguagePicker() {
    val ctx = LocalContext.current
    val spf = spf.Global(ctx)

    var currLangCode by remember {
        mutableStateOf(spf.language)
    }

    val items = remember {
        // concat "Follow System" and all languages
        val all = listOf(
            Lang("", ctx.getString(R.string.system))
        ) + languages

        all.map { lang ->
            val text = lang.displayName ?: lang.code
            val label = if (lang.emoji != null) {
                if (text.isEmpty()) lang.emoji else "${lang.emoji}  $text"
            } else {
                text
            }
            LabelItem(
                id = lang.code,
                label = label,
                leadingIcon = if (lang.iconId != null) {
                    { ResIcon(lang.iconId, modifier = M.size(20.dp), color = Color.Unspecified) }
                } else null,
                onClick = {
                    spf.language = lang.code
                    currLangCode = lang.code

                    if (Build.VERSION.SDK_INT >= ANDROID_13) {
                        Util.setLocale(ctx, lang.code)
                    } else {
                        spf.flush() // flush before restarting the process
                        Thread.sleep(300)
                        Launcher.restartProcess(ctx)
                    }
                }
            )
        }
    }

    val selected = remember(currLangCode) {
        items.indexOfFirst {
            it.id == currLangCode
        }
    }

    ComboBox(
        items,
        selected,
        displayType = ComboDisplayType.IconLabel
    )
}

@Composable
fun Language() {
    LabeledRow(
        R.string.language,
        helpTooltip = Str(R.string.help_language),
        content = {
            LanguagePicker()
        }
    )
}