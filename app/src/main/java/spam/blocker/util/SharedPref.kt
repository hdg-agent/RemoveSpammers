package spam.blocker.util

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.edit
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import spam.blocker.R
import spam.blocker.db.Notification.CHANNEL_HIGH
import spam.blocker.db.Notification.CHANNEL_HIGH_MUTED
import spam.blocker.db.Notification.CHANNEL_LOW
import spam.blocker.def.Def
import spam.blocker.def.Def.DEFAULT_HANG_UP_DELAY
import spam.blocker.ui.setting.api.PhoneBlock
import spam.blocker.ui.setting.quick.Bayes
import spam.blocker.ui.setting.quick.DefaultCallerIdBgColor
import spam.blocker.ui.setting.quick.DefaultCallerIdTemplate
import spam.blocker.ui.theme.Black1E1E1E
import spam.blocker.ui.theme.ColdGrey
import spam.blocker.ui.theme.DarkOrange
import spam.blocker.ui.theme.Emerald
import spam.blocker.ui.theme.LightMagenta
import spam.blocker.ui.theme.MayaBlue
import spam.blocker.ui.theme.Salmon
import spam.blocker.ui.theme.SemanticColors
import spam.blocker.ui.theme.SilverGrey
import spam.blocker.ui.theme.SkyBlue
import spam.blocker.ui.theme.Teal200
import spam.blocker.ui.theme.ThemeMode
import spam.blocker.ui.theme.ThemePreset
import spam.blocker.util.TimeUtils.FreshnessColor
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

class spf { // for namespace only

    open class SharedPref(ctx: Context) {
        val prefs: SharedPreferences = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        companion object {
            private const val PREFS_NAME = "settings"
        }

        fun str(
            key: String,
            defaultValue: String = ""
        ) : ReadWriteProperty<Any?, String> = object : ReadWriteProperty<Any?, String> {
            override fun getValue(thisRef: Any?, property: KProperty<*>): String {
                return prefs.getString(key, defaultValue) ?: defaultValue
            }
            override fun setValue(thisRef: Any?, property: KProperty<*>, value: String) {
                prefs.edit { putString(key, value) }
            }
        }

        fun int(
            key: String,
            defaultValue: Int = 0
        ) : ReadWriteProperty<Any?, Int> = object : ReadWriteProperty<Any?, Int> {
            override fun getValue(thisRef: Any?, property: KProperty<*>): Int {
                return prefs.getInt(key, defaultValue)
            }
            override fun setValue(thisRef: Any?, property: KProperty<*>, value: Int) {
                prefs.edit { putInt(key, value) }
            }
        }

        fun long(
            key: String,
            defaultValue: Long = 0
        ) : ReadWriteProperty<Any?, Long> = object : ReadWriteProperty<Any?, Long> {
            override fun getValue(thisRef: Any?, property: KProperty<*>): Long {
                return prefs.getLong(key, defaultValue)
            }
            override fun setValue(thisRef: Any?, property: KProperty<*>, value: Long) {
                prefs.edit { putLong(key, value) }
            }
        }

        fun float(
            key: String,
            defaultValue: Float = 0.0f
        ) : ReadWriteProperty<Any?, Float> = object : ReadWriteProperty<Any?, Float> {
            override fun getValue(thisRef: Any?, property: KProperty<*>): Float {
                return prefs.getFloat(key, defaultValue)
            }
            override fun setValue(thisRef: Any?, property: KProperty<*>, value: Float) {
                prefs.edit { putFloat(key, value) }
            }
        }

        fun bool(
            key: String,
            defaultValue: Boolean = false
        ) : ReadWriteProperty<Any?, Boolean> = object : ReadWriteProperty<Any?, Boolean> {
            override fun getValue(thisRef: Any?, property: KProperty<*>): Boolean {
                return prefs.getBoolean(key, defaultValue)
            }
            override fun setValue(thisRef: Any?, property: KProperty<*>, value: Boolean) {
                prefs.edit { putBoolean(key, value) }
            }
        }

        // Write nothing, wait for all async operations to complete.
        // Use this before restarting the app process.
        fun flush() {
            // Simulate flush by calling commit() on a new editor
            prefs.edit(commit = true) {
            }
        }

        fun clear() {
            prefs.edit() {
                clear()
            }
        }
    }

    // This class is instantiated once and cached in GlobalVariables.kt, it holds all colors used by the app.
    class Palette(ctx: Context) : SharedPref(ctx) {
        var allColors = listOf<Delegate>()

        inner class Delegate(
            val key: String,
            val default: Color,
            val labelId: Int,
        )  {
            var schemeColor: Color = default
                private set

            val state: MutableState<Color> = mutableStateOf(
                Color(prefs.getInt("color_$key", default.toArgb()))
            )

            // These two functions for the `by` keyword
            operator fun getValue(thisRef: Any?, property: KProperty<*>): Color {
                return state.value
            }
            operator fun setValue(thisRef: Any?, property: KProperty<*>, value: Color) {
                update(value)
            }

            fun isCustomized(): Boolean = prefs.contains("color_$key")

            fun update(newColor: Color) {
                state.value = newColor
                prefs.edit { putInt("color_$key", newColor.toArgb()) }
            }

            fun applySchemeColor(color: Color) {
                schemeColor = color
                if (!isCustomized() && state.value != color) {
                    state.value = color
                }
            }

            fun reset() {
                prefs.edit { remove("color_$key") }
                state.value = schemeColor
            }
        }

        fun color(
            key: String,
            default: Color,
            labelId: Int
        ) : Delegate {
            val d = Delegate(key, default, labelId)
            allColors += d // add each Delegate to the list 
            return d
        }

        private val textGreyDelegate = color("text", SilverGrey, R.string.normal_text)
        private val infoBlueDelegate = color("info", SkyBlue, R.string.info_feature)
        private val warningDelegate = color("warning", DarkOrange, R.string.warning)
        private val successDelegate = color("success", Emerald, R.string.success_allow)
        private val errorDelegate = color("error", Salmon, R.string.error_block)

        private val priorityDelegate = color("priority", LightMagenta, R.string.priority)
        private val regexFlagsDelegate = color("regexFlags", Color.Magenta, R.string.regex_flags)

        private val teal200Delegate = color("enabled", Teal200, R.string.enable)
        private val disabledDelegate = color("disabled", ColdGrey, R.string.disable)

        private val backgroundDelegate = color("background", Black1E1E1E, R.string.background)

        var textGrey by textGreyDelegate
        var infoBlue by infoBlueDelegate
        var warning by warningDelegate
        var success by successDelegate
        var error by errorDelegate

        var priority by priorityDelegate
        var regexFlags by regexFlagsDelegate

        var teal200 by teal200Delegate
        var disabled by disabledDelegate

        var background by backgroundDelegate

        fun syncWithScheme(scheme: ColorScheme, semantic: SemanticColors) {
            backgroundDelegate.applySchemeColor(scheme.background)
            textGreyDelegate.applySchemeColor(scheme.onSurface)
            infoBlueDelegate.applySchemeColor(scheme.primary)
            teal200Delegate.applySchemeColor(scheme.primary)
            disabledDelegate.applySchemeColor(scheme.onSurfaceVariant.copy(alpha = 0.6f))
            successDelegate.applySchemeColor(semantic.success)
            warningDelegate.applySchemeColor(semantic.warning)
            errorDelegate.applySchemeColor(semantic.error)
            priorityDelegate.applySchemeColor(scheme.tertiary)
            regexFlagsDelegate.applySchemeColor(scheme.secondary)
        }

        fun resetAll() {
            prefs.edit {
                allColors.forEach { remove("color_${it.key}") }
            }
            allColors.forEach { it.reset() }
        }
    }

    class ThemeOptions(ctx: Context) : SharedPref(ctx) {
        var themeMode by str("theme_mode", ThemeMode.SYSTEM.name)
        var useDynamicColor by bool("theme_dynamic_color", true)
        var themePreset by str("theme_preset", ThemePreset.SHIELD_TEAL.name)
    }

    class Temporary(ctx: Context) : SharedPref(ctx) {
        // For answer + hang up
        var lastCallToBlock by str("last_number_to_block")
        var lastCallTime by long("last_called_time")
        var hangUpDelay by int("last_number_to_block_delay", DEFAULT_HANG_UP_DELAY)

        var ringtone by str("ringtone")

        var encryptBackup by bool("encrypt_backup")
        var backupKey by str("backup_key")
    }

    class Global(ctx: Context) : SharedPref(ctx) {
        var isGloballyEnabled by bool("globally_enable")
        var isCollapsed by bool("global_enable_collapsed", true)
        var isCallEnabled by bool("call_enable")
        var isSmsEnabled by bool("sms_enable")
        var isMmsEnabled by bool("mms_enable")

        var language by str("language")

        var isTestIconClicked by bool("testing_icon_clicked")

        // ---- Settings below will not be backed up ----
        var activeTab by str("active_tab", "setting")

        var hasPromptedForRunningInWorkProfile by bool("warn_running_in_work_profile_once")
        var isDoubleSMSWarningDismissed by bool("warn_double_sms")
        var ignorePriorityConflict by bool("ignore_priority_conflict")
        var isExpertMode by bool("expert_mode", false)
    }

    class SettingSections(ctx: Context) : SharedPref(ctx) {
        var isScreeningSectionCollapsed by bool("screening_section_collapsed")
        var isQuickSettingsCollapsed by bool("quick_settings_collapsed")
        var isRegexSettingsCollapsed by bool("regex_settings_collapsed")
        var isInstantQueryCollapsed by bool("instant_query_collapsed")
        var isReportNumberCollapsed by bool("report_number_collapsed")
        var isAutomationCollapsed by bool("automation_collapsed")
        var isMiscCollapsed by bool("miscellaneous_collapsed")
    }

    class EmergencySituation(ctx: Context) : SharedPref(ctx) {
        var isEnabled by bool("emergency_enabled")
        var isCollapsed by bool("emergency_collapsed")
        var priority by int("emergency_priority", Int.MAX_VALUE)

        var duration by int("emergency_duration", 120/*Min*/)

        var extraNumbers by str("emergency_extra_numbers")
        fun getExtraNumbers() : List<String> {
            return extraNumbers.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }
        fun setExtraNumbers(numbers: List<String>) {
            extraNumbers = numbers.joinToString(",")
        }

        var timestamp by long("emergency_last_timestamp")
    }

    class RegexOptions(ctx: Context) : SharedPref(ctx) {
        var isNumberCollapsed by bool("number_rule_collapsed")
        var isContentCollapsed by bool("content_rule_collapsed")
        var isQuickCopyCollapsed by bool("quick_copy_rule_collapsed")

        var maxNoneScrollRows by int("rule_list_max_none_scroll_rows", 10)
        var maxRegexRows by int("rule_max_regex_rows", 3)
        var maxDescRows by int("rule_max_description_rows", 2)
        var ruleListHeightPercentage by int("rule_list_height_percentage", 60)
        var textboxLimit by int("rule_textbox_max_char_limit", 10000)
    }

    class BotOptions(ctx: Context) : SharedPref(ctx) {
        var isListCollapsed by bool("bot_list_collapsed")

        fun key(tileIndex: Int): String {
            return "custom_tile_enabled_$tileIndex"
        }
        fun isDynamicTileEnabled(tileIndex: Int): Boolean {
            return prefs.getBoolean(key(tileIndex), false)
        }
        fun setDynamicTileEnabled(tileIndex: Int, enabled: Boolean) {
            prefs.edit { putBoolean(key(tileIndex), enabled) }
        }
    }
    class ApiQueryOptions(ctx: Context) : SharedPref(ctx) {
        var isListCollapsed by bool("api_query_list_collapsed")
        var priority by int("api_query_priority", -1)
    }
    class ApiReportOptions(ctx: Context) : SharedPref(ctx) {
        var isListCollapsed by bool("api_report_list_collapsed")
    }

    class HistoryOptions(ctx: Context) : SharedPref(ctx) {
        var showPassed by bool("show_passed", true)
        var showBlocked by bool("show_blocked", true)
        var showIndicator by bool("show_indicator")
        var showGeoLocation by bool("show_geo_location", true)
        var showCarrier by bool("show_carrier", false)
        var forceShowSim by bool("force_show_sim")

        var isLoggingEnabled by bool("history_logging_enabled", true)
        var isExpiryEnabled by bool("history_expiry_enabled")
        var ttl by int("history_ttl_days", 14) // 14 days

        var isLogSmsContentEnabled by bool("log_sms_content", true)
        var initialSmsRowCount by int("initial_sms_row_count", 2)

        var searchOnlineUrl by str("search_online_url", "https://google.com/search?q={raw_number}")

        var showTimeColor by bool("show_time_color", true)
        var timeColors by str(
            "time_colors",
            Json.encodeToString(listOf(
                FreshnessColor("10min", Color.Green.toArgb()),
                FreshnessColor("today", MayaBlue.toArgb()),
            ))
        )
        fun loadTimeColors() : List<FreshnessColor> {
            return try {
                Json.decodeFromString<List<FreshnessColor>>(timeColors)
            } catch (_: Exception) {
                listOf()
            }
        }
        fun saveTimeColors(list: List<FreshnessColor>) {
            val sorted = list.sorted()
            timeColors = Json.encodeToString(sorted)
        }
    }

    class Stir(ctx: Context) : SharedPref(ctx) {
        var isEnabled by bool("stir_enabled")
        var isIncludeUnverified by bool("stir_include_unverified")
        var priority by int("stir_strict_priority")
    }

    class SpamDB(ctx: Context) : SharedPref(ctx) {
        var isEnabled by bool("spam_db_enabled")
        var isExpiryEnabled by bool("spam_db_expiry_enabled")
        var priority by int("spam_db_priority")
        var ttl by int("spam_db_ttl_days", 180) // 180 days
    }
    class NaiveBayes(ctx: Context) : SharedPref(ctx) {
        var isEnabled by bool("naive_bayes_enabled")
        var priorityHam by int("naive_bayes_ham_priority", Bayes.Default_Priority_Ham)
        var prioritySpam by int("naive_bayes_spam_priority", Bayes.Default_Priority_Spam)
        var threshold by float("naive_bayes_threshold", Bayes.Default_Threshold)
    }

    class Contact(ctx: Context) : SharedPref(ctx) {
        var isEnabled by bool("contacts_permitted")
        var isStrict by bool("contacts_exclusive")
        var lenientPriority by int("contacts_lenient_priority", 10)
        var strictPriority by int("contacts_strict_priority")
    }
    class RepeatedCall(ctx: Context) : SharedPref(ctx) {
        var isEnabled by bool("permit_repeated")
        var isSmsEnabled by bool("permit_repeated_by_sms", true)

        var times by int("repeated_times", 1)
        var maxInterval by int("repeated_in_x_min", 5)
        var minInterval by int("repeated_min_interval", 0)
    }

    class Dialed(ctx: Context) : SharedPref(ctx) {
        var isEnabled by bool("permit_dialed")
        var isSmsEnabled by bool("permit_dialed_by_sms", true)
        var always by bool("permit_dialed_always", false)
        var days by int("dialed_in_x_day", 7)
    }

    class Answered(ctx: Context) : SharedPref(ctx) {
        var isEnabled by bool("permit_answered")
        var isWarningAcknowledged by bool("answered_warning_acknowledged")
        var minDuration by int("answered_min_duration", 15)
        var days by int("answered_in_x_day", 7)
    }

    class OffTime(ctx: Context) : SharedPref(ctx) {
        var isEnabled by bool("off_time")

        var startHour by int("off_time_start_hour")
        var endHour by int("off_time_end_hour")

        var startMin by int("off_time_start_min")
        var endMin by int("off_time_end_min")
    }

    class BlockType(ctx: Context) : SharedPref(ctx) {
        var type by int("block_type", Def.DEF_BLOCK_TYPE)
        var delay by str("block_type_config")
    }

    class Notification(ctx: Context) : SharedPref(ctx) {
        var spamCallChannelId by str("channel_spam_call", CHANNEL_LOW)
        var spamSmsChannelId by str("channel_spam_sms", CHANNEL_LOW)
        var validSmsChannelId by str("channel_valid_sms", CHANNEL_HIGH)
        var smsChatChannelId by str("channel_active_sms_chat", CHANNEL_HIGH_MUTED)
    }

    class CallerID(ctx: Context) : SharedPref(ctx) {
        var isEnabled by bool("caller_id")
        var x by int("caller_id_window_x")
        var y by int("caller_id_window_y")
        var bgColor by int("caller_id_bg_color", DefaultCallerIdBgColor)
        var template by str("caller_id_template", DefaultCallerIdTemplate)
    }

    @Serializable
    data class RecentAppInfo(
        var pkgName: String,
        var duration: Int? = null
    ) {
        override fun toString(): String {
            return if (duration == null) {
                pkgName
            } else {
                "$pkgName@$duration"
            }
        }
        companion object {
            fun fromString(str: String) : RecentAppInfo {
                val parts = str.split("@")
                return RecentAppInfo(
                    pkgName = parts[0],
                    duration = parts.getOrNull(1)?.toIntOrNull()
                )
            }
        }
    }
    class RecentApps(ctx: Context) : SharedPref(ctx) {
        var appList by str("recent_apps")

        fun getList(): List<RecentAppInfo> {
            // pkg.a,pkg.b@20,pkg.c
            val s = appList

            if (s == "")
                return listOf()

            return s.split(",").map {
                RecentAppInfo.fromString(it)
            }
        }
        fun setList(list: List<RecentAppInfo>) {
            appList = list.joinToString(",") {
                it.toString()
            }
        }
        fun addPackage(pkgToAdd: String) {
            val l = getList().toMutableList()
            l.add(RecentAppInfo(pkgToAdd, null))
            setList(l)
        }
        fun removePackage(pkgToRemove: String) {
            val l = getList().toMutableList()
            val index = l.indexOfFirst {
                it.pkgName == pkgToRemove
            }
            if (index != -1) {
                l.removeAt(index)
            }
            setList(l)
        }

        var inXMin by int("recent_app_in_x_min", 5)
    }

    /*
    Each item is: package name followed by a list of banned foreground service names, which
     is separated by a ;
    E.g.:
     com.pkg.A
     com.pkg.B@fgServiceName1;fgServiceName2

    They will be concatenated into a string with separator, and saved in the shared pref.
    E.g.:
     com.pkg.A,com.pkg.B@fgServiceName1;fgServiceName2
     */
    @Serializable
    data class MeetingAppInfo(
        var pkgName: String,
        var exclusions: List<String> = listOf()
    ) {
        override fun toString(): String {
            return if (exclusions.isEmpty()) {
                pkgName
            } else {
                "$pkgName@${exclusions.joinToString(";")}"
            }
        }
        companion object {
            fun fromString(str: String) : MeetingAppInfo {
                return if (!str.contains("@"))
                    MeetingAppInfo(
                        pkgName = str,
                    )
                else
                    MeetingAppInfo(
                        pkgName = str.substringBefore("@"),
                        exclusions = str.substringAfter("@").split(";").filter { it.isNotEmpty() }
                    )
            }
        }
    }
    class MeetingMode(ctx: Context) : SharedPref(ctx) {
        var appList by str("meeting_apps")

        fun getList(): List<MeetingAppInfo> {
            val s = appList

            if (s == "")
                return listOf()

            val x = s.split(",").map {
                MeetingAppInfo.fromString(it)
            }
            return x
        }
        fun setList(list: List<MeetingAppInfo>) {
            val x = list.joinToString(",") {
                it.toString()
            }
            appList = x
        }
        fun addPackage(pkgToAdd: String) {
            val l = getList().toMutableList()
            l.add(MeetingAppInfo(pkgToAdd))
            setList(l)
        }
        fun removePackage(pkgToRemove: String) {
            val l = getList().toMutableList()
            val index = l.indexOfFirst {
                it.pkgName == pkgToRemove
            }
            if (index != -1) {
                l.removeAt(index)
            }
            setList(l)
        }

        var priority by int("meeting_mode_priority", 20)
    }

    class SmsAlert(ctx: Context) : SharedPref(ctx) {
        var isEnabled by bool("call_alert_enabled")
        var isCollapsed by bool("call_alert_collapsed")
        var duration by int("call_alert_duration", 90)
        var regexStr by str("call_alert_regex_str")
        var regexFlags by int("call_alert_regex_flags", Def.DefaultRegexFlags)
        var timestamp by long("call_alert_timestamp", 0)
    }

    class PushAlert(ctx: Context) : SharedPref(ctx) {
        var isCollapsed by bool("push_alert_collapsed")
        var pkgName by str("push_alert_pkg_name")
        var body by str("push_alert_body")
        var expireTime by long("push_alert_expire_time")
    }

    class SmsBomb(ctx: Context) : SharedPref(ctx) {
        var isEnabled by bool("sms_bomb_enabled")
        var isCollapsed by bool("sms_bomb_collapsed")
        var interval by int("sms_bomb_interval", 30)
        var regexStr by str("sms_bomb_regex_str")
        var regexFlags by int("sms_bomb_regex_flags", Def.DefaultRegexFlags)
        var timestamp by long("sms_bomb_timestamp")
        var isLockScreenProtectionEnabled by bool("sms_bomb_lockscreen_protection_enabled", true)
    }

    class OAuth(ctx: Context) : SharedPref(ctx) {
        var phoneBlockToken by str(PhoneBlock.spfTokenKey)
    }

    class Presets(ctx: Context) : SharedPref(ctx) {
        var hasPromptedFrenchArcep by bool("preset_french_arcep_prompted")
    }
}
