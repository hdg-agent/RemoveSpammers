package spam.blocker.domain

enum class SettingsMode {
    SIMPLE,
    EXPERT,
}

enum class SettingsCategory {
    ALL,
    FILTERS,
    RULES,
    AUTOMATION,
    APP,
}

enum class SettingsSectionId {
    PROTECTION,
    PRESETS,
    ESSENTIAL_FILTERS,
    CALL_BEHAVIOR,
    MY_RULES,
    EXPERT_FILTERS,
    REGEX_RULES,
    ONLINE_APIS,
    AUTOMATION,
    APP_PREFERENCES,
}

/**
 * Pure Kotlin policy governing what Settings sections, categories, and offline-capable
 * workflow/backup items are shown in Simple vs Expert mode.
 */
object SettingsVisibilityPolicy {

    val NETWORK_BACKUP_CATEGORY_NAMES: Set<String> = setOf("APIS", "API_TOKENS")

    fun resolveMode(isExpertMode: Boolean): SettingsMode {
        return if (isExpertMode) SettingsMode.EXPERT else SettingsMode.SIMPLE
    }

    fun showAdvancedControls(mode: SettingsMode): Boolean {
        return mode == SettingsMode.EXPERT
    }

    fun showCategoryFilterBar(mode: SettingsMode): Boolean {
        return mode == SettingsMode.EXPERT
    }

    fun visibleCategories(
        mode: SettingsMode,
        hasNetworkPermission: Boolean = false,
    ): List<SettingsCategory> {
        if (mode == SettingsMode.SIMPLE) {
            return emptyList()
        }
        return SettingsCategory.entries.toList()
    }

    fun visibleSections(
        mode: SettingsMode,
        hasNetworkPermission: Boolean,
    ): Set<SettingsSectionId> {
        return when (mode) {
            SettingsMode.SIMPLE -> setOf(
                SettingsSectionId.PROTECTION,
                SettingsSectionId.PRESETS,
                SettingsSectionId.ESSENTIAL_FILTERS,
                SettingsSectionId.CALL_BEHAVIOR,
                SettingsSectionId.MY_RULES,
                SettingsSectionId.APP_PREFERENCES,
            )

            SettingsMode.EXPERT -> buildSet {
                add(SettingsSectionId.PROTECTION)
                add(SettingsSectionId.PRESETS)
                add(SettingsSectionId.ESSENTIAL_FILTERS)
                add(SettingsSectionId.CALL_BEHAVIOR)
                add(SettingsSectionId.EXPERT_FILTERS)
                add(SettingsSectionId.REGEX_RULES)
                if (hasNetworkPermission) {
                    add(SettingsSectionId.ONLINE_APIS)
                }
                add(SettingsSectionId.AUTOMATION)
                add(SettingsSectionId.APP_PREFERENCES)
            }
        }
    }

    fun shouldShowSection(
        section: SettingsSectionId,
        mode: SettingsMode,
        category: SettingsCategory,
        hasNetworkPermission: Boolean,
    ): Boolean {
        if (section !in visibleSections(mode, hasNetworkPermission)) {
            return false
        }
        if (mode == SettingsMode.SIMPLE || category == SettingsCategory.ALL) {
            return true
        }
        return when (section) {
            SettingsSectionId.PROTECTION,
            SettingsSectionId.PRESETS,
            SettingsSectionId.ESSENTIAL_FILTERS,
            SettingsSectionId.CALL_BEHAVIOR,
            SettingsSectionId.EXPERT_FILTERS -> category == SettingsCategory.FILTERS

            SettingsSectionId.MY_RULES,
            SettingsSectionId.REGEX_RULES -> category == SettingsCategory.RULES

            SettingsSectionId.ONLINE_APIS,
            SettingsSectionId.AUTOMATION -> category == SettingsCategory.AUTOMATION

            SettingsSectionId.APP_PREFERENCES -> category == SettingsCategory.APP
        }
    }

    fun isNetworkFeatureAvailable(
        requiresNetwork: Boolean,
        hasNetworkPermission: Boolean,
    ): Boolean {
        return !requiresNetwork || hasNetworkPermission
    }

    fun isBackupCategoryVisibleForExport(
        categoryName: String,
        hasNetworkPermission: Boolean,
    ): Boolean {
        return hasNetworkPermission || categoryName !in NETWORK_BACKUP_CATEGORY_NAMES
    }
}
