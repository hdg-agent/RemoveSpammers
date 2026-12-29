package spam.blocker.ui.setting

import android.view.ViewTreeObserver
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import spam.blocker.G
import spam.blocker.R
import spam.blocker.domain.SettingsCategory
import spam.blocker.domain.SettingsMode
import spam.blocker.domain.SettingsSectionId
import spam.blocker.domain.SettingsVisibilityPolicy
import spam.blocker.service.checker.IChecker
import spam.blocker.ui.M
import spam.blocker.ui.setting.api.ApiHeader
import spam.blocker.ui.setting.api.ApiList
import spam.blocker.ui.setting.api.ApiQueryPresets
import spam.blocker.ui.setting.api.ApiReportPresets
import spam.blocker.ui.setting.api.ApiSummary
import spam.blocker.ui.setting.bot.BotHeader
import spam.blocker.ui.setting.bot.BotList
import spam.blocker.ui.setting.bot.BotSummary
import spam.blocker.ui.setting.misc.About
import spam.blocker.ui.setting.misc.BackupRestore
import spam.blocker.ui.setting.misc.FAQ
import spam.blocker.ui.setting.misc.Language
import spam.blocker.ui.setting.misc.Theme
import spam.blocker.ui.setting.misc.VersionSummary
import spam.blocker.ui.setting.quick.Answered
import spam.blocker.ui.setting.quick.AnsweredSummary
import spam.blocker.ui.setting.quick.BlockType
import spam.blocker.ui.setting.quick.BlockTypeSummary
import spam.blocker.ui.setting.quick.CallerID
import spam.blocker.ui.setting.quick.CallerIDSummary
import spam.blocker.ui.setting.quick.Contacts
import spam.blocker.ui.setting.quick.ContactsSummary
import spam.blocker.ui.setting.quick.Dialed
import spam.blocker.ui.setting.quick.DialedSummary
import spam.blocker.ui.setting.quick.EmergencySituation
import spam.blocker.ui.setting.quick.EmergencySituationSummary
import spam.blocker.ui.setting.quick.LocalAI
import spam.blocker.ui.setting.quick.LocalAISummary
import spam.blocker.ui.setting.quick.MeetingMode
import spam.blocker.ui.setting.quick.MeetingModeSummary
import spam.blocker.ui.setting.quick.Notification
import spam.blocker.ui.setting.quick.NotificationSummary
import spam.blocker.ui.setting.quick.OffTime
import spam.blocker.ui.setting.quick.OffTimeSummary
import spam.blocker.ui.setting.quick.RecentApps
import spam.blocker.ui.setting.quick.RecentAppsSummary
import spam.blocker.ui.setting.quick.RepeatedCall
import spam.blocker.ui.setting.quick.RepeatedCallSummary
import spam.blocker.ui.setting.quick.SpamDB
import spam.blocker.ui.setting.quick.SpamDBSummary
import spam.blocker.ui.setting.quick.Stir
import spam.blocker.ui.setting.quick.StirSummary
import spam.blocker.ui.setting.regex.PushAlertHeader
import spam.blocker.ui.setting.regex.PushAlertList
import spam.blocker.ui.setting.regex.PushAlertSummary
import spam.blocker.ui.setting.regex.PushAlertViewModel
import spam.blocker.ui.setting.regex.RegexHeader
import spam.blocker.ui.setting.regex.RegexList
import spam.blocker.ui.setting.regex.RegexSummary
import spam.blocker.ui.setting.regex.RegexViewModel
import spam.blocker.ui.setting.regex.SmsAlert
import spam.blocker.ui.setting.regex.SmsAlertSummary
import spam.blocker.ui.setting.regex.SmsBomb
import spam.blocker.ui.setting.regex.SmsBombSummary
import spam.blocker.ui.thenIf
import spam.blocker.ui.widgets.AnimatedVisibleV
import spam.blocker.ui.widgets.BalloonQuestionMark
import spam.blocker.ui.widgets.FlowRowSpaced
import spam.blocker.ui.widgets.GreyIcon16
import spam.blocker.ui.widgets.NormalColumnScrollbar
import spam.blocker.ui.widgets.ResIcon
import spam.blocker.ui.widgets.RowVCenter
import spam.blocker.ui.widgets.RowVCenterSpaced
import spam.blocker.ui.widgets.SearchBox
import spam.blocker.ui.widgets.Section
import spam.blocker.ui.widgets.Str
import spam.blocker.util.Lambda
import spam.blocker.util.Util
import spam.blocker.util.spf

const val SettingRowMinHeight = 48

private fun SettingsCategory.labelId(): Int = when (this) {
    SettingsCategory.ALL -> R.string.cat_all
    SettingsCategory.FILTERS -> R.string.cat_filters
    SettingsCategory.RULES -> R.string.cat_rules
    SettingsCategory.AUTOMATION -> R.string.cat_automation
    SettingsCategory.APP -> R.string.cat_app
}

@Composable
fun SettingScreen(
    presetSlot: @Composable () -> Unit = {},
) {
    val C = G.palette
    val ctx = LocalContext.current
    val hasNetworkPermission = remember(ctx) { Util.hasInternetPermission(ctx) }

    val spfSections = spf.SettingSections(ctx)
    val spfGlobal = spf.Global(ctx)

    val testingTrigger = rememberSaveable { mutableStateOf(false) }
    TestDialog(testingTrigger)

    var isExpertMode by rememberSaveable { mutableStateOf(spfGlobal.isExpertMode) }
    val settingsMode = SettingsVisibilityPolicy.resolveMode(isExpertMode)
    var selectedCategory by rememberSaveable { mutableStateOf(SettingsCategory.ALL) }

    fun setSettingsMode(mode: SettingsMode) {
        val nextExpert = mode == SettingsMode.EXPERT
        isExpertMode = nextExpert
        spfGlobal.isExpertMode = nextExpert
    }

    val scrollState = rememberScrollState()

    var previousCategory by remember { mutableStateOf(selectedCategory) }
    var previousExpertMode by remember { mutableStateOf(isExpertMode) }
    LaunchedEffect(selectedCategory, isExpertMode) {
        if (previousCategory != selectedCategory || previousExpertMode != isExpertMode) {
            previousCategory = selectedCategory
            previousExpertMode = isExpertMode
            scrollState.scrollTo(0)
        }
    }

    val priorityConflicts = remember { mutableStateListOf<IChecker>() }
    var focusRefreshToken by remember { mutableIntStateOf(0) }
    var testCheckToken by remember { mutableIntStateOf(0) }

    suspend fun refreshConflicts(): List<IChecker> {
        val appCtx = ctx.applicationContext
        val detected = withContext(Dispatchers.IO) {
            if (spf.Global(appCtx).ignorePriorityConflict) {
                emptyList()
            } else {
                detectConflictCheckers(appCtx)
            }
        }
        priorityConflicts.apply {
            clear()
            addAll(detected)
        }
        return detected
    }

    // Detect priority conflicts when recomposed (e.g. on tab switching) or when focus returns
    LaunchedEffect(focusRefreshToken) {
        refreshConflicts()
    }

    // Detect priority conflicts when this screen regains focus (e.g., after closing a popup)
    val view = LocalView.current
    DisposableEffect(view) {
        val listener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            if (hasFocus) {
                focusRefreshToken++
            }
        }

        val observer = view.viewTreeObserver
        observer.addOnWindowFocusChangeListener(listener)

        onDispose {
            if (observer.isAlive) {
                observer.removeOnWindowFocusChangeListener(listener)
            }
        }
    }

    // Detect conflicts when clicking the "Test" button, show a popup warning if there are conflicts.
    val conflictTrigger = remember { mutableStateOf(false) }
    PriorityConflictDialog(trigger = conflictTrigger, conflicts = priorityConflicts)

    // Re-check conflicts off the main thread before opening the test dialog
    LaunchedEffect(testCheckToken) {
        if (testCheckToken > 0) {
            val conflicts = refreshConflicts()
            if (conflicts.isEmpty()) {
                testingTrigger.value = true
                spfGlobal.isTestIconClicked = true
            } else {
                conflictTrigger.value = true
            }
        }
    }

    fun launchRuleTesting() {
        testCheckToken++
    }

    Column(modifier = M.fillMaxSize()) {
        // Material 3 Header Row
        RowVCenter(
            modifier = M
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            RowVCenterSpaced(
                space = 10,
                modifier = M
                    .weight(1f)
                    .padding(end = 8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = M.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        ResIcon(
                            iconId = R.drawable.ic_settings,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = M.size(18.dp),
                        )
                    }
                }
                Text(
                    text = Str(R.string.tab_rules),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Inline Test Rules tonal button
            val hasConflicts = priorityConflicts.isNotEmpty()
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (hasConflicts) {
                    C.warning.copy(alpha = 0.16f)
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
                border = if (hasConflicts) {
                    BorderStroke(0.75.dp, C.warning.copy(alpha = 0.5f))
                } else {
                    null
                },
                modifier = M
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { launchRuleTesting() },
            ) {
                RowVCenterSpaced(
                    space = 6,
                    modifier = M.padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    if (hasConflicts) {
                        Box(
                            modifier = M
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(C.warning)
                        )
                    }
                    ResIcon(
                        iconId = R.drawable.ic_tube,
                        color = if (hasConflicts) {
                            C.warning
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = M.size(16.dp),
                    )
                    Text(
                        text = Str(R.string.action_test_rule),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (hasConflicts) {
                            C.warning
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Simple / Expert Mode Switcher
        SettingsModeSwitcher(
            mode = settingsMode,
            onModeChange = { nextMode -> setSettingsMode(nextMode) },
            modifier = M.padding(horizontal = 16.dp, vertical = 6.dp),
        )

        // Horizontal scrollable Category Filter Chips (Expert Mode only)
        if (SettingsVisibilityPolicy.showCategoryFilterBar(settingsMode)) {
            val visibleCategories = remember(settingsMode, hasNetworkPermission) {
                SettingsVisibilityPolicy.visibleCategories(settingsMode, hasNetworkPermission)
            }
            Row(
                modifier = M
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                visibleCategories.forEach { category ->
                    val selected = selectedCategory == category
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = category },
                        label = {
                            Text(
                                text = Str(category.labelId()),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = M.size(16.dp),
                                )
                            }
                        } else null,
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = Color.Transparent,
                        ),
                    )
                }
            }
        }

        NormalColumnScrollbar(
            state = scrollState,
            modifier = M.weight(1f),
        ) {
            Column(
                modifier = M
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(top = 4.dp)
            ) {
                if (settingsMode == SettingsMode.SIMPLE) {
                    SimpleSettingsContent(
                        presetSlot = presetSlot,
                        onSwitchToExpert = { targetCategory ->
                            setSettingsMode(SettingsMode.EXPERT)
                            selectedCategory = targetCategory
                        },
                    )
                } else {
                    if (SettingsVisibilityPolicy.shouldShowSection(
                            SettingsSectionId.PROTECTION,
                            settingsMode,
                            selectedCategory,
                            hasNetworkPermission,
                        )
                    ) {
                        // global
                        GloballyEnabled()
                    }

                    if (SettingsVisibilityPolicy.shouldShowSection(
                            SettingsSectionId.PRESETS,
                            settingsMode,
                            selectedCategory,
                            hasNetworkPermission,
                        )
                    ) {
                        Box(
                            modifier = M
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            presetSlot()
                        }
                    }

                    if (SettingsVisibilityPolicy.shouldShowSection(
                            SettingsSectionId.EXPERT_FILTERS,
                            settingsMode,
                            selectedCategory,
                            hasNetworkPermission,
                        )
                    ) {
                        // quick settings
                        Section(
                            title = Str(R.string.quick_settings),
                            iconId = R.drawable.ic_filter,
                            horizontalPadding = 8,
                            isCollapsed = remember { mutableStateOf(spfSections.isQuickSettingsCollapsed) },
                            onToggle = {
                                spfSections.isQuickSettingsCollapsed = it
                            },
                            content = {
                                Column {
                                    Contacts()
                                    Stir()
                                    SpamDB()
                                    LocalAI()
                                    RepeatedCall()
                                    Dialed()
                                    Answered()
                                    OffTime()
                                    EmergencySituation()
                                    RecentApps()
                                    MeetingMode()

                                    HorizontalDivider(
                                        thickness = 0.75.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                        modifier = M.padding(vertical = 4.dp),
                                    )

                                    BlockType()
                                    Notification()
                                    CallerID()
                                }
                            },
                            contentCollapsed = {
                                FlowRowSpaced(4) {
                                    ContactsSummary()
                                    StirSummary()
                                    SpamDBSummary()
                                    LocalAISummary()
                                    RepeatedCallSummary()
                                    DialedSummary()
                                    AnsweredSummary()
                                    OffTimeSummary()
                                    EmergencySituationSummary()
                                    RecentAppsSummary()
                                    MeetingModeSummary()

                                    HorizontalDivider(
                                        modifier = M.padding(vertical = 3.dp),
                                        thickness = 0.75.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                    )

                                    BlockTypeSummary()
                                    NotificationSummary()
                                    CallerIDSummary()
                                }
                            }
                        )
                    }

                    if (SettingsVisibilityPolicy.shouldShowSection(
                            SettingsSectionId.REGEX_RULES,
                            settingsMode,
                            selectedCategory,
                            hasNetworkPermission,
                        )
                    ) {
                        Section(
                            title = Str(R.string.regex_settings),
                            iconId = R.drawable.ic_regex,
                            horizontalPadding = 8,
                            isCollapsed = remember { mutableStateOf(spfSections.isRegexSettingsCollapsed) },
                            onToggle = {
                                spfSections.isRegexSettingsCollapsed = it
                            },
                            content = {
                                Column {
                                    // NumberRule / ContentRule / QuickCopy
                                    listOf<RegexViewModel>(
                                        G.NumberRuleVM,
                                        G.ContentRuleVM,
                                        G.QuickCopyRuleVM,
                                    ).forEach { vm ->
                                        vm.reloadOptions(ctx)
                                        LaunchedEffect(true) { vm.reloadDbAndOptions(ctx) }

                                        RegexHeader(vm)
                                        AnimatedVisibleV(!vm.listCollapsed.value) {
                                            Column {
                                                SearchBox(vm.searchEnabled, vm.filter) {
                                                    vm.reloadDb(ctx)
                                                }
                                                RegexList(vm)
                                            }
                                        }
                                    }

                                    // Push Alert
                                    LaunchedEffect(true) { PushAlertViewModel.reloadDbAndOptions(ctx) }
                                    PushAlertHeader()
                                    AnimatedVisibleV(!PushAlertViewModel.listCollapsed.value) {
                                        PushAlertList()
                                    }

                                    // SMS Alert
                                    SmsAlert()

                                    // SMS Bomb
                                    SmsBomb()
                                }
                            },
                            contentCollapsed = {
                                FlowRowSpaced(4) {
                                    RegexSummary(G.NumberRuleVM)
                                    RegexSummary(G.ContentRuleVM)
                                    RegexSummary(G.QuickCopyRuleVM)
                                    PushAlertSummary(PushAlertViewModel)
                                    SmsAlertSummary()
                                    SmsBombSummary()
                                }
                            }
                        )
                    }

                    if (SettingsVisibilityPolicy.shouldShowSection(
                            SettingsSectionId.ONLINE_APIS,
                            settingsMode,
                            selectedCategory,
                            hasNetworkPermission,
                        )
                    ) {
                        // Instant Query
                        Section(
                            title = Str(R.string.instant_query),
                            iconId = R.drawable.ic_find,
                            horizontalPadding = 8,
                            isCollapsed = remember { mutableStateOf(spfSections.isInstantQueryCollapsed) },
                            onToggle = {
                                spfSections.isInstantQueryCollapsed = it
                            },
                            content = {
                                Column {
                                    // Api Query list
                                    LaunchedEffect(true) { G.apiQueryVM.reloadDb(ctx) }
                                    ApiHeader(G.apiQueryVM, ApiQueryPresets)
                                    AnimatedVisibleV(!G.apiQueryVM.listCollapsed.value) {
                                        ApiList(G.apiQueryVM)
                                    }
                                }
                            },
                            contentCollapsed = {
                                ApiSummary(G.apiQueryVM)
                            }
                        )

                        // Report Number
                        Section(
                            title = Str(R.string.report_number),
                            iconId = R.drawable.ic_upload_to_cloud,
                            horizontalPadding = 8,
                            isCollapsed = remember { mutableStateOf(spfSections.isReportNumberCollapsed) },
                            onToggle = {
                                spfSections.isReportNumberCollapsed = it
                            },
                            content = {
                                Column {
                                    // Api Report list
                                    LaunchedEffect(true) { G.apiReportVM.reloadDb(ctx) }
                                    ApiHeader(G.apiReportVM, ApiReportPresets)
                                    AnimatedVisibleV(!G.apiReportVM.listCollapsed.value) {
                                        ApiList(G.apiReportVM)
                                    }
                                }
                            },
                            contentCollapsed = {
                                ApiSummary(G.apiReportVM)
                            }
                        )
                    }

                    if (SettingsVisibilityPolicy.shouldShowSection(
                            SettingsSectionId.AUTOMATION,
                            settingsMode,
                            selectedCategory,
                            hasNetworkPermission,
                        )
                    ) {
                        // Automation
                        Section(
                            title = Str(R.string.automation),
                            iconId = R.drawable.ic_workflow,
                            horizontalPadding = 8,
                            isCollapsed = remember { mutableStateOf(spfSections.isAutomationCollapsed) },
                            content = {
                                Column {
                                    // Bot list
                                    LaunchedEffect(true) { G.botVM.reload(ctx) }
                                    BotHeader(G.botVM)
                                    AnimatedVisibleV(!G.botVM.listCollapsed.value) {
                                        BotList()
                                    }
                                }
                            },
                            contentCollapsed = {
                                BotSummary(G.botVM)
                            },
                            onToggle = {
                                spfSections.isAutomationCollapsed = it
                            }
                        )
                    }

                    if (SettingsVisibilityPolicy.shouldShowSection(
                            SettingsSectionId.APP_PREFERENCES,
                            settingsMode,
                            selectedCategory,
                            hasNetworkPermission,
                        )
                    ) {
                        // Miscellaneous
                        Section(
                            title = Str(R.string.miscellaneous),
                            iconId = R.drawable.ic_settings,
                            horizontalPadding = 8,
                            isCollapsed = remember { mutableStateOf(spfSections.isMiscCollapsed) },
                            onToggle = {
                                spfSections.isMiscCollapsed = it
                            },
                            content = {
                                Column {
                                    Language()
                                    Theme()
                                    BackupRestore()
                                    SettingRow {
                                        RowVCenterSpaced(8) {
                                            FAQ()
                                            About()
                                        }
                                    }
                                }
                            },
                            contentCollapsed = {
                                VersionSummary()
                            }
                        )
                    }

                    Spacer(modifier = M.height(24.dp))
                }
            }
        }
    }
}


@Composable
fun SettingRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    RowVCenter(
        modifier = modifier
            .heightIn(min = SettingRowMinHeight.dp)
            .padding(vertical = 2.dp)
    ) {
        content()
    }
}

@Composable
fun SettingLabel(
    labelId: Int,
    modifier: Modifier = Modifier,
    color: Color? = null,
) {
    Text(
        text = stringResource(id = labelId),
        modifier = modifier,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        color = color ?: MaterialTheme.colorScheme.onSurface,
    )
}

// This is used in SettingScreen
@Composable
fun LabeledRow(
    labelId: Int?,
    modifier: Modifier = Modifier,
    color: Color? = null,

    // Padding indentation for labels in Section Group
    paddingHorizontal: Int = 0,

    // Show the question icon or not
    helpTooltip: String? = null,

    // Show a down arrow to indicate the content below is collapsed
    // - null: it's not collapsable
    // - true/false: if it's collapsed or not
    isCollapsed: Boolean? = false,
    toggleCollapse: Lambda? = null,

    // Items on the right side, e.g.: "New" button
    content: @Composable RowScope.() -> Unit,
) {

    SettingRow(
        modifier = modifier
            .thenIf(toggleCollapse != null) {
                clickable {
                    toggleCollapse?.invoke()
                }
            }
            .padding(horizontal = paddingHorizontal.dp),
    ) {
        RowVCenterSpaced(
            space = 2,
            modifier = M.wrapContentWidth()
        ) {
            // label
            if (labelId != null) {
                SettingLabel(
                    labelId,
                    color = color
                )
            }

            // collapsed indicator
            if (isCollapsed == true) {
                GreyIcon16(
                    iconId = R.drawable.ic_dropdown_arrow,
                )
            }

            // balloon tooltip
            helpTooltip?.let {
                BalloonQuestionMark(it)
            }

            // rest content
            RowVCenter(
                modifier = M.weight(1f),
                horizontalArrangement = Arrangement.End,
            ) {
                content()
            }
        }
    }
}

