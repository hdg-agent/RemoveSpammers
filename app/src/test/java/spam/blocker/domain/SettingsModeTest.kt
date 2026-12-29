package spam.blocker.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SettingsModeTest {

    @Test
    fun resolveModeDefaultsToSimpleWhenExpertDisabled() {
        assertEquals(SettingsMode.SIMPLE, SettingsVisibilityPolicy.resolveMode(false))
        assertEquals(SettingsMode.EXPERT, SettingsVisibilityPolicy.resolveMode(true))
    }

    @Test
    fun simpleModeHidesExpertAndOnlineSectionsAndCategoryBar() {
        assertFalse(SettingsVisibilityPolicy.showAdvancedControls(SettingsMode.SIMPLE))
        assertFalse(SettingsVisibilityPolicy.showCategoryFilterBar(SettingsMode.SIMPLE))
        assertTrue(SettingsVisibilityPolicy.visibleCategories(SettingsMode.SIMPLE, hasNetworkPermission = false).isEmpty())
        assertTrue(SettingsVisibilityPolicy.visibleCategories(SettingsMode.SIMPLE, hasNetworkPermission = true).isEmpty())

        val offlineSections = SettingsVisibilityPolicy.visibleSections(
            mode = SettingsMode.SIMPLE,
            hasNetworkPermission = false,
        )
        assertTrue(SettingsSectionId.PROTECTION in offlineSections)
        assertTrue(SettingsSectionId.PRESETS in offlineSections)
        assertTrue(SettingsSectionId.ESSENTIAL_FILTERS in offlineSections)
        assertTrue(SettingsSectionId.CALL_BEHAVIOR in offlineSections)
        assertTrue(SettingsSectionId.MY_RULES in offlineSections)
        assertTrue(SettingsSectionId.APP_PREFERENCES in offlineSections)

        assertFalse(SettingsSectionId.EXPERT_FILTERS in offlineSections)
        assertFalse(SettingsSectionId.REGEX_RULES in offlineSections)
        assertFalse(SettingsSectionId.AUTOMATION in offlineSections)
        assertFalse(SettingsSectionId.ONLINE_APIS in offlineSections)

        // Even if network permission were present, Simple Mode never exposes Online APIs or Automation.
        val onlineSections = SettingsVisibilityPolicy.visibleSections(
            mode = SettingsMode.SIMPLE,
            hasNetworkPermission = true,
        )
        assertEquals(offlineSections, onlineSections)
    }

    @Test
    fun expertModeOfflineExposesAllLocalPowerFeaturesButNotOnlineApis() {
        assertTrue(SettingsVisibilityPolicy.showAdvancedControls(SettingsMode.EXPERT))
        assertTrue(SettingsVisibilityPolicy.showCategoryFilterBar(SettingsMode.EXPERT))
        assertEquals(
            SettingsCategory.entries.toList(),
            SettingsVisibilityPolicy.visibleCategories(SettingsMode.EXPERT, hasNetworkPermission = false),
        )

        val sections = SettingsVisibilityPolicy.visibleSections(
            mode = SettingsMode.EXPERT,
            hasNetworkPermission = false,
        )
        assertTrue(SettingsSectionId.PROTECTION in sections)
        assertTrue(SettingsSectionId.PRESETS in sections)
        assertTrue(SettingsSectionId.EXPERT_FILTERS in sections)
        assertTrue(SettingsSectionId.REGEX_RULES in sections)
        assertTrue(SettingsSectionId.AUTOMATION in sections)
        assertTrue(SettingsSectionId.APP_PREFERENCES in sections)
        assertFalse(SettingsSectionId.ONLINE_APIS in sections)
    }

    @Test
    fun expertModeWithNetworkExposesOnlineApis() {
        val sections = SettingsVisibilityPolicy.visibleSections(
            mode = SettingsMode.EXPERT,
            hasNetworkPermission = true,
        )
        assertTrue(SettingsSectionId.ONLINE_APIS in sections)
    }

    @Test
    fun categoryFilteringRoutesSectionsAccuratelyInExpertMode() {
        assertTrue(
            SettingsVisibilityPolicy.shouldShowSection(
                section = SettingsSectionId.PRESETS,
                mode = SettingsMode.EXPERT,
                category = SettingsCategory.FILTERS,
                hasNetworkPermission = false,
            )
        )
        assertFalse(
            SettingsVisibilityPolicy.shouldShowSection(
                section = SettingsSectionId.PRESETS,
                mode = SettingsMode.EXPERT,
                category = SettingsCategory.APP,
                hasNetworkPermission = false,
            )
        )
        assertTrue(
            SettingsVisibilityPolicy.shouldShowSection(
                section = SettingsSectionId.REGEX_RULES,
                mode = SettingsMode.EXPERT,
                category = SettingsCategory.RULES,
                hasNetworkPermission = false,
            )
        )
        assertTrue(
            SettingsVisibilityPolicy.shouldShowSection(
                section = SettingsSectionId.AUTOMATION,
                mode = SettingsMode.EXPERT,
                category = SettingsCategory.AUTOMATION,
                hasNetworkPermission = false,
            )
        )
        assertFalse(
            SettingsVisibilityPolicy.shouldShowSection(
                section = SettingsSectionId.ONLINE_APIS,
                mode = SettingsMode.EXPERT,
                category = SettingsCategory.AUTOMATION,
                hasNetworkPermission = false,
            )
        )
        assertTrue(
            SettingsVisibilityPolicy.shouldShowSection(
                section = SettingsSectionId.APP_PREFERENCES,
                mode = SettingsMode.EXPERT,
                category = SettingsCategory.APP,
                hasNetworkPermission = false,
            )
        )
    }

    @Test
    fun networkFeatureAndBackupCategoryGatingRespectZeroNetworkPolicy() {
        assertTrue(SettingsVisibilityPolicy.isNetworkFeatureAvailable(requiresNetwork = false, hasNetworkPermission = false))
        assertFalse(SettingsVisibilityPolicy.isNetworkFeatureAvailable(requiresNetwork = true, hasNetworkPermission = false))
        assertTrue(SettingsVisibilityPolicy.isNetworkFeatureAvailable(requiresNetwork = true, hasNetworkPermission = true))

        assertFalse(SettingsVisibilityPolicy.isBackupCategoryVisibleForExport("APIS", hasNetworkPermission = false))
        assertFalse(SettingsVisibilityPolicy.isBackupCategoryVisibleForExport("API_TOKENS", hasNetworkPermission = false))
        assertTrue(SettingsVisibilityPolicy.isBackupCategoryVisibleForExport("OTHERS", hasNetworkPermission = false))
        assertTrue(SettingsVisibilityPolicy.isBackupCategoryVisibleForExport("REGEX_RULES", hasNetworkPermission = false))
        assertTrue(SettingsVisibilityPolicy.isBackupCategoryVisibleForExport("WORKFLOWS", hasNetworkPermission = false))
        assertTrue(SettingsVisibilityPolicy.isBackupCategoryVisibleForExport("APIS", hasNetworkPermission = true))
        assertTrue(SettingsVisibilityPolicy.isBackupCategoryVisibleForExport("API_TOKENS", hasNetworkPermission = true))
    }
}
