package spam.blocker.ui.dashboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import spam.blocker.Events
import spam.blocker.G
import spam.blocker.R
import spam.blocker.data.ProtectionSnapshot
import spam.blocker.data.StatsRepository
import spam.blocker.db.SpamTable
import spam.blocker.def.Def
import spam.blocker.domain.DailyBucket
import spam.blocker.domain.EventChannel
import spam.blocker.domain.ProtectionStats
import spam.blocker.domain.ScreeningEvent
import spam.blocker.ui.M
import spam.blocker.ui.setting.TestDialog
import spam.blocker.ui.setting.misc.EditThemeDialog
import spam.blocker.ui.widgets.FlowRowSpaced
import spam.blocker.ui.widgets.NormalColumnScrollbar
import spam.blocker.ui.widgets.PopupDialog
import spam.blocker.ui.widgets.PopupSize
import spam.blocker.ui.widgets.RowVCenterSpaced
import spam.blocker.ui.widgets.SnackBar
import spam.blocker.ui.widgets.StrInputBox
import spam.blocker.ui.widgets.StrokeButton
import spam.blocker.util.A
import spam.blocker.util.Permission
import spam.blocker.util.PermissionWrapper
import spam.blocker.util.spf
import spam.blocker.widget.WidgetFormatter
import spam.blocker.widget.WidgetUpdater
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val CHART_DAYS = 7
private const val RECENT_BLOCKED_LIMIT = 4

@Composable
fun DashboardScreen(
    onNavigateTab: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val spfGlobal = remember(ctx) { spf.Global(ctx) }

    var refreshTick by remember { mutableIntStateOf(0) }
    var snapshot by remember { mutableStateOf<ProtectionSnapshot?>(null) }

    fun checkMmsState(): Boolean {
        return G.smsEnabled.value &&
            spfGlobal.isMmsEnabled &&
            Permission.receiveMMS.isGranted &&
            Permission.readSMS.isGranted
    }

    var mmsEnabled by remember { mutableStateOf(checkMmsState()) }

    Events.onNewCall.Listen { refreshTick++ }
    Events.onNewSMS.Listen { refreshTick++ }
    Events.historyUpdated.Listen { refreshTick++ }
    Events.spamDbUpdated.Listen { refreshTick++ }
    Events.regexRuleUpdated.Listen { refreshTick++ }
    Events.configImported.Listen { refreshTick++ }

    LifecycleResumeEffect(Unit) {
        refreshTick++
        onPauseOrDispose { }
    }

    LaunchedEffect(
        refreshTick,
        G.globallyEnabled.value,
        G.callEnabled.value,
        G.smsEnabled.value,
    ) {
        mmsEnabled = checkMmsState()
        snapshot = withContext(IO) {
            StatsRepository.loadSnapshot(ctx, recentLimit = RECENT_BLOCKED_LIMIT)
        }
    }

    val testDialogTrigger = rememberSaveable { mutableStateOf(false) }
    val themeDialogTrigger = rememberSaveable { mutableStateOf(false) }
    val quickBlockTrigger = rememberSaveable { mutableStateOf(false) }

    TestDialog(testDialogTrigger)
    EditThemeDialog(themeDialogTrigger)
    QuickBlockDialog(
        trigger = quickBlockTrigger,
        onAdded = { refreshTick++ },
    )

    val stats = snapshot?.stats ?: remember { emptyProtectionStats() }
    val activeRuleCount = snapshot?.activeRuleCount ?: 0
    val spamDbCount = snapshot?.spamDbCount ?: 0
    val scrollState = rememberScrollState()

    NormalColumnScrollbar(state = scrollState) {
        Column(
            modifier = M
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            DashboardHeader(blockedAllTime = stats.blockedAllTime)

            HeroProtectionCard(
                isGloballyEnabled = G.globallyEnabled.value,
                isCallEnabled = G.callEnabled.value,
                isSmsEnabled = G.smsEnabled.value,
                isMmsEnabled = mmsEnabled,
                onToggleGlobal = { nextEnabled ->
                    spfGlobal.isGloballyEnabled = nextEnabled
                    G.globallyEnabled.value = nextEnabled
                    WidgetUpdater.refreshAll(ctx)
                },
                onToggleCall = {
                    val turningOn = !G.callEnabled.value
                    if (turningOn) {
                        G.permissionChain.ask(
                            ctx,
                            listOf(PermissionWrapper(Permission.callScreening)),
                        ) { granted ->
                            if (granted) {
                                spfGlobal.isCallEnabled = true
                                G.callEnabled.value = true
                                WidgetUpdater.refreshAll(ctx)
                            }
                        }
                    } else {
                        spfGlobal.isCallEnabled = false
                        G.callEnabled.value = false
                        WidgetUpdater.refreshAll(ctx)
                    }
                },
                onToggleSms = {
                    val turningOn = !G.smsEnabled.value
                    if (turningOn) {
                        G.permissionChain.ask(
                            ctx,
                            listOf(
                                PermissionWrapper(Permission.receiveSMS),
                                PermissionWrapper(Permission.batteryUnRestricted, isOptional = true),
                            ),
                        ) { granted ->
                            if (granted) {
                                spfGlobal.isSmsEnabled = true
                                G.smsEnabled.value = true
                                mmsEnabled = checkMmsState()
                                WidgetUpdater.refreshAll(ctx)
                            }
                        }
                    } else {
                        spfGlobal.isSmsEnabled = false
                        G.smsEnabled.value = false
                        mmsEnabled = checkMmsState()
                        WidgetUpdater.refreshAll(ctx)
                    }
                },
                onToggleMms = {
                    val turningOn = !mmsEnabled
                    if (turningOn) {
                        G.permissionChain.ask(
                            ctx,
                            listOf(
                                PermissionWrapper(Permission.receiveMMS),
                                PermissionWrapper(Permission.readSMS),
                                PermissionWrapper(Permission.batteryUnRestricted, isOptional = true),
                            ),
                        ) { granted ->
                            if (granted) {
                                spfGlobal.isMmsEnabled = true
                                mmsEnabled = checkMmsState()
                                refreshTick++
                                WidgetUpdater.refreshAll(ctx)
                            }
                        }
                    } else {
                        spfGlobal.isMmsEnabled = false
                        mmsEnabled = checkMmsState()
                        refreshTick++
                        WidgetUpdater.refreshAll(ctx)
                    }
                },
            )

            MetricsGrid(
                stats = stats,
                activeRuleCount = activeRuleCount,
                spamDbCount = spamDbCount,
                onNavigateTab = onNavigateTab,
            )

            Activity7dChartCard(
                buckets = stats.dailyBuckets7d,
                isLoaded = snapshot != null,
            )

            QuickActionsSection(
                onTestRule = { testDialogTrigger.value = true },
                onQuickBlock = { quickBlockTrigger.value = true },
                onAppearance = { themeDialogTrigger.value = true },
                onBackup = { onNavigateTab(Def.SETTING_TAB_ROUTE) },
            )

            RecentBlockedCard(
                recentBlocked = stats.recentBlocked.take(RECENT_BLOCKED_LIMIT),
                onSeeAll = {
                    val targetRoute = if (stats.recentBlocked.firstOrNull()?.channel == EventChannel.SMS) {
                        Def.SMS_TAB_ROUTE
                    } else {
                        Def.CALL_TAB_ROUTE
                    }
                    onNavigateTab(targetRoute)
                },
                onOpenEvent = { event ->
                    val targetRoute = if (event.channel == EventChannel.CALL) {
                        Def.CALL_TAB_ROUTE
                    } else {
                        Def.SMS_TAB_ROUTE
                    }
                    onNavigateTab(targetRoute)
                },
            )

            Spacer(modifier = M.height(8.dp))
        }
    }
}

@Composable
private fun DashboardHeader(blockedAllTime: Int) {
    Row(
        modifier = M
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = M.size(32.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_tile),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = M.size(18.dp),
                )
            }
        }

        Spacer(modifier = M.width(10.dp))

        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = M.weight(1f),
        )

        if (blockedAllTime > 0) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Text(
                    text = "${WidgetFormatter.formatCount(blockedAllTime)} ${stringResource(R.string.filter_blocked)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = M.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun HeroProtectionCard(
    isGloballyEnabled: Boolean,
    isCallEnabled: Boolean,
    isSmsEnabled: Boolean,
    isMmsEnabled: Boolean,
    onToggleGlobal: (Boolean) -> Unit,
    onToggleCall: () -> Unit,
    onToggleSms: () -> Unit,
    onToggleMms: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val gradientAlpha by animateFloatAsState(
        targetValue = if (isGloballyEnabled) 1f else 0f,
        animationSpec = tween(durationMillis = 320),
        label = "hero_gradient_alpha",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isGloballyEnabled) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(durationMillis = 300),
        label = "hero_border_color",
    )
    val badgeBg by animateColorAsState(
        targetValue = if (isGloballyEnabled) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = tween(durationMillis = 300),
        label = "hero_badge_bg",
    )
    val badgeTint by animateColorAsState(
        targetValue = if (isGloballyEnabled) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 300),
        label = "hero_badge_tint",
    )

    val gradientBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f * gradientAlpha),
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f * gradientAlpha),
            Color.Transparent,
        )
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = if (isGloballyEnabled) 2.dp else 0.dp,
        border = BorderStroke(1.dp, borderColor),
        modifier = M.fillMaxWidth(),
    ) {
        Column(
            modifier = M
                .fillMaxWidth()
                .background(gradientBrush)
                .padding(18.dp),
        ) {
            Row(
                modifier = M.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = badgeBg,
                    modifier = M.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_tile),
                            contentDescription = null,
                            tint = badgeTint,
                            modifier = M.size(24.dp),
                        )
                    }
                }

                Spacer(modifier = M.width(14.dp))

                Column(
                    modifier = M.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (isGloballyEnabled) R.string.protection_active else R.string.protection_paused
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(
                            if (isGloballyEnabled) {
                                R.string.protection_status_desc_on
                            } else {
                                R.string.protection_status_desc_off
                            }
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = M.width(12.dp))

                Switch(
                    checked = isGloballyEnabled,
                    onCheckedChange = { next ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleGlobal(next)
                    },
                    thumbContent = {
                        Icon(
                            imageVector = if (isGloballyEnabled) Icons.Rounded.Check else Icons.Rounded.Pause,
                            contentDescription = null,
                            modifier = M.size(SwitchDefaults.IconSize),
                        )
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        checkedIconColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            }

            Spacer(modifier = M.height(14.dp))

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )

            Spacer(modifier = M.height(10.dp))

            FlowRowSpaced(space = 8, vSpace = 6, modifier = M.fillMaxWidth()) {
                ChannelFilterChip(
                    selected = isCallEnabled,
                    enabled = true,
                    iconRes = R.drawable.ic_call,
                    label = stringResource(R.string.call),
                    onClick = onToggleCall,
                )
                ChannelFilterChip(
                    selected = isSmsEnabled,
                    enabled = true,
                    iconRes = R.drawable.ic_sms,
                    label = stringResource(R.string.sms),
                    onClick = onToggleSms,
                )
                ChannelFilterChip(
                    selected = isMmsEnabled,
                    enabled = isSmsEnabled,
                    iconRes = R.drawable.ic_mms,
                    label = stringResource(R.string.mms),
                    onClick = onToggleMms,
                )
            }
        }
    }
}

@Composable
private fun ChannelFilterChip(
    selected: Boolean,
    enabled: Boolean,
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = M.size(FilterChipDefaults.IconSize),
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    )
}

@Composable
private fun MetricsGrid(
    stats: ProtectionStats,
    activeRuleCount: Int,
    spamDbCount: Int,
    onNavigateTab: (String) -> Unit,
) {
    Column(
        modifier = M.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = M
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricCard(
                value = WidgetFormatter.formatCount(stats.blockedToday),
                label = stringResource(R.string.blocked_today),
                subLabel = "${stringResource(R.string.blocked_7d)}: ${WidgetFormatter.formatCount(stats.blockedTotal7d)}",
                iconRes = R.drawable.ic_tile,
                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = M
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = null,
            )
            MetricCard(
                value = WidgetFormatter.formatCount(stats.blockedCalls7d),
                label = stringResource(R.string.blocked_calls),
                subLabel = stringResource(R.string.activity_7d),
                iconRes = R.drawable.ic_call,
                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.primary,
                modifier = M
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { onNavigateTab(Def.CALL_TAB_ROUTE) },
            )
        }

        Row(
            modifier = M
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricCard(
                value = WidgetFormatter.formatCount(stats.blockedSms7d),
                label = stringResource(R.string.blocked_sms),
                subLabel = stringResource(R.string.activity_7d),
                iconRes = R.drawable.ic_sms,
                iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = M
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { onNavigateTab(Def.SMS_TAB_ROUTE) },
            )
            MetricCard(
                value = WidgetFormatter.formatCount(activeRuleCount),
                label = stringResource(R.string.active_rules),
                subLabel = "${WidgetFormatter.formatCount(spamDbCount)} ${stringResource(R.string.spam_db_entries)}",
                iconRes = R.drawable.ic_regex,
                iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = M
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { onNavigateTab(Def.SETTING_TAB_ROUTE) },
            )
        }
    }
}

@Composable
private fun MetricCard(
    value: String,
    label: String,
    subLabel: String,
    iconRes: Int,
    iconContainer: Color,
    iconTint: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)?,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
    ) {
        Column(
            modifier = M
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = M.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = iconContainer,
                    modifier = M.size(32.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = iconTint,
                            modifier = M.size(17.dp),
                        )
                    }
                }
                if (onClick != null) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = M.size(18.dp),
                    )
                }
            }

            Spacer(modifier = M.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun Activity7dChartCard(
    buckets: List<DailyBucket>,
    isLoaded: Boolean,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val emptyBarColor = MaterialTheme.colorScheme.surfaceContainerHighest

    val locales = LocalConfiguration.current.locales
    val locale = if (locales.isEmpty) null else locales[0]
    val dayFormatter = remember(locale) {
        if (locale != null) {
            DateTimeFormatter.ofPattern("EE", locale)
        } else {
            DateTimeFormatter.ofPattern("EE")
        }
    }
    val maxTotal = remember(buckets) {
        (buckets.maxOfOrNull { it.totalBlocked } ?: 0).coerceAtLeast(1)
    }

    val chartProgress by animateFloatAsState(
        targetValue = if (isLoaded) 1f else 0f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "activity_chart_progress",
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = M.fillMaxWidth(),
    ) {
        Column(
            modifier = M
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = M.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.activity_7d),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = M.weight(1f),
                )

                RowVCenterSpaced(10) {
                    ChartLegendItem(color = primaryColor, label = stringResource(R.string.call))
                    ChartLegendItem(color = tertiaryColor, label = stringResource(R.string.sms))
                }
            }

            // Daily total counts row aligned 1:1 with bars
            Row(modifier = M.fillMaxWidth()) {
                buckets.forEach { bucket ->
                    val hasBlocks = bucket.totalBlocked > 0
                    Box(
                        modifier = M.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = WidgetFormatter.formatCount(bucket.totalBlocked),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (hasBlocks) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (hasBlocks) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            },
                            maxLines = 1,
                        )
                    }
                }
            }

            // Stacked bar Canvas
            Canvas(
                modifier = M
                    .fillMaxWidth()
                    .height(116.dp),
            ) {
                val count = buckets.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.44f).coerceIn(12.dp.toPx(), 26.dp.toPx())
                val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                val splitCorner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                val bottomY = size.height - 2.dp.toPx()
                val usableHeight = (bottomY - 4.dp.toPx()).coerceAtLeast(1f)
                val minVisibleH = 6.dp.toPx()
                val emptyH = 4.dp.toPx()
                val segmentGap = 2.dp.toPx()

                // Subtle reference lines (baseline + mid)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, bottomY),
                    end = Offset(size.width, bottomY),
                    strokeWidth = 1.dp.toPx(),
                )
                drawLine(
                    color = gridColor.copy(alpha = 0.25f),
                    start = Offset(0f, bottomY - usableHeight * 0.5f),
                    end = Offset(size.width, bottomY - usableHeight * 0.5f),
                    strokeWidth = 0.75.dp.toPx(),
                )

                buckets.forEachIndexed { index, bucket ->
                    val cx = (index + 0.5f) * slotWidth
                    val left = cx - barWidth / 2f

                    if (bucket.totalBlocked <= 0) {
                        drawRoundRect(
                            color = emptyBarColor,
                            topLeft = Offset(left, bottomY - emptyH),
                            size = Size(barWidth, emptyH),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                        )
                    } else {
                        val rawTotalH = (bucket.totalBlocked.toFloat() / maxTotal.toFloat()) * usableHeight
                        val animatedTotalH = rawTotalH.coerceAtLeast(minVisibleH) * chartProgress
                        if (animatedTotalH <= 0.5f) return@forEachIndexed

                        when {
                            bucket.blockedCalls > 0 && bucket.blockedSms > 0 -> {
                                val effectiveGap = segmentGap.coerceAtMost(animatedTotalH * 0.2f)
                                val available = (animatedTotalH - effectiveGap).coerceAtLeast(1f)
                                val callRatio = bucket.blockedCalls.toFloat() / bucket.totalBlocked.toFloat()
                                val callH = (available * callRatio).coerceIn(3.dp.toPx(), available - 3.dp.toPx())
                                val smsH = (available - callH).coerceAtLeast(2.dp.toPx())

                                val callTop = bottomY - callH
                                val smsTop = callTop - effectiveGap - smsH

                                drawRoundRect(
                                    color = primaryColor,
                                    topLeft = Offset(left, callTop),
                                    size = Size(barWidth, callH),
                                    cornerRadius = splitCorner,
                                )
                                drawRoundRect(
                                    color = tertiaryColor,
                                    topLeft = Offset(left, smsTop),
                                    size = Size(barWidth, smsH),
                                    cornerRadius = splitCorner,
                                )
                            }

                            bucket.blockedCalls > 0 -> {
                                drawRoundRect(
                                    color = primaryColor,
                                    topLeft = Offset(left, bottomY - animatedTotalH),
                                    size = Size(barWidth, animatedTotalH),
                                    cornerRadius = corner,
                                )
                            }

                            else -> {
                                drawRoundRect(
                                    color = tertiaryColor,
                                    topLeft = Offset(left, bottomY - animatedTotalH),
                                    size = Size(barWidth, animatedTotalH),
                                    cornerRadius = corner,
                                )
                            }
                        }
                    }
                }
            }

            // Weekday abbreviations row
            Row(modifier = M.fillMaxWidth()) {
                buckets.forEach { bucket ->
                    val isToday = bucket.dayOffsetFromToday == 0
                    val dayText = remember(bucket.epochDay, dayFormatter) {
                        LocalDate.ofEpochDay(bucket.epochDay)
                            .format(dayFormatter)
                            .trimEnd('.')
                    }
                    Box(
                        modifier = M.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isToday) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                Color.Transparent
                            },
                        ) {
                            Text(
                                text = dayText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                color = if (isToday) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                modifier = M.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    RowVCenterSpaced(5) {
        Box(
            modifier = M
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun QuickActionsSection(
    onTestRule: () -> Unit,
    onQuickBlock: () -> Unit,
    onAppearance: () -> Unit,
    onBackup: () -> Unit,
) {
    Column(
        modifier = M.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.quick_actions),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = M.padding(horizontal = 2.dp),
        )

        Row(
            modifier = M
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickActionTile(
                label = stringResource(R.string.action_test_rule),
                iconRes = R.drawable.ic_tube,
                iconVector = null,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = M
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = onTestRule,
            )
            QuickActionTile(
                label = stringResource(R.string.action_quick_block),
                iconRes = R.drawable.ic_db_add,
                iconVector = null,
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                modifier = M
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = onQuickBlock,
            )
            QuickActionTile(
                label = stringResource(R.string.action_appearance),
                iconRes = null,
                iconVector = Icons.Rounded.Palette,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = M
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = onAppearance,
            )
            QuickActionTile(
                label = stringResource(R.string.action_backup),
                iconRes = R.drawable.ic_export,
                iconVector = null,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = M
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = onBackup,
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    iconRes: Int?,
    iconVector: ImageVector?,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = M
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = containerColor,
                modifier = M.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (iconVector != null) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = label,
                            tint = contentColor,
                            modifier = M.size(20.dp),
                        )
                    } else if (iconRes != null) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = label,
                            tint = contentColor,
                            modifier = M.size(20.dp),
                        )
                    }
                }
            }

            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickBlockDialog(
    trigger: MutableState<Boolean>,
    onAdded: () -> Unit,
) {
    val ctx = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var numberInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val invalidNumberMsg = stringResource(R.string.invalid_number)
    val addedMsg = stringResource(R.string.quick_block_added)
    val dismissLabel = stringResource(R.string.dismiss)

    LaunchedEffect(trigger.value) {
        if (trigger.value) {
            numberInput = ""
            errorText = null
        }
    }

    PopupDialog(
        trigger = trigger,
        popupSize = PopupSize(minWidthDp = 300, maxWidthDp = 460, maxWidthPercentage = 0.9f),
        contentGap = 10,
        title = {
            Text(
                text = stringResource(R.string.quick_block_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = M.fillMaxWidth(),
            )
        },
        buttons = {
            StrokeButton(
                label = stringResource(R.string.cancel),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                trigger.value = false
            }
            Spacer(modifier = M.width(8.dp))
            StrokeButton(
                label = stringResource(R.string.save),
                color = MaterialTheme.colorScheme.primary,
            ) {
                val trimmed = numberInput.trim()
                if (trimmed.isEmpty()) {
                    errorText = invalidNumberMsg
                    return@StrokeButton
                }
                coroutineScope.launch {
                    withContext(IO) {
                        if (SpamTable.findByNumber(ctx, trimmed) == null) {
                            SpamTable.add(ctx, trimmed)
                        }
                    }
                    Events.spamDbUpdated.fire()
                    WidgetUpdater.refreshAll(ctx)
                    onAdded()
                    trigger.value = false
                    SnackBar.show(
                        coroutine = coroutineScope,
                        content = "$addedMsg: $trimmed",
                        actionLabel = dismissLabel,
                    ) {
                        SnackBar.dismiss()
                    }
                }
            }
        },
    ) {
        StrInputBox(
            text = numberInput,
            onValueChange = {
                numberInput = it
                errorText = null
            },
            label = {
                Text(
                    text = stringResource(R.string.quick_block_hint),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIconId = R.drawable.ic_call,
            singleLine = true,
            supportingText = errorText?.A(MaterialTheme.colorScheme.error),
        )
    }
}

@Composable
private fun RecentBlockedCard(
    recentBlocked: List<ScreeningEvent>,
    onSeeAll: () -> Unit,
    onOpenEvent: (ScreeningEvent) -> Unit,
) {
    val nowMs = remember(recentBlocked) { System.currentTimeMillis() }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = M.fillMaxWidth(),
    ) {
        Column(
            modifier = M
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = M.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.recent_blocked),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = M.weight(1f),
                )

                TextButton(onClick = onSeeAll) {
                    Text(
                        text = stringResource(R.string.see_all),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(modifier = M.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        modifier = M.size(16.dp),
                    )
                }
            }

            if (recentBlocked.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = M.fillMaxWidth(),
                ) {
                    Column(
                        modifier = M
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            modifier = M.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = M.size(22.dp),
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.no_blocked_yet),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                Column(
                    modifier = M.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    recentBlocked.forEach { event ->
                        RecentBlockedRow(
                            event = event,
                            nowMs = nowMs,
                            onClick = { onOpenEvent(event) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentBlockedRow(
    event: ScreeningEvent,
    nowMs: Long,
    onClick: () -> Unit,
) {
    val iconRes = if (event.channel == EventChannel.CALL) {
        R.drawable.ic_call
    } else {
        R.drawable.ic_sms
    }
    val displayPeer = remember(event.peer, event.cnap) {
        WidgetFormatter.formatPeer(event.peer, event.cnap)
    }
    val reasonLabel = remember(event.reason) {
        WidgetFormatter.truncateReason(event.reason, maxLen = 28)
    }
    val relTime = remember(event.timestampMs, nowMs) {
        WidgetFormatter.formatRelativeTime(event.timestampMs, nowMs)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = M
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = M
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = M.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = M.size(16.dp),
                    )
                }
            }

            Spacer(modifier = M.width(12.dp))

            Column(
                modifier = M.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = displayPeer,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (reasonLabel.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    ) {
                        Text(
                            text = reasonLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = M.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Spacer(modifier = M.width(10.dp))

            RowVCenterSpaced(4) {
                Text(
                    text = relTime,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = M.size(16.dp),
                )
            }
        }
    }
}

private fun emptyProtectionStats(): ProtectionStats {
    val todayEpochDay = LocalDate.now().toEpochDay()
    val buckets = (-(CHART_DAYS - 1)..0).map { offset ->
        DailyBucket(
            dayOffsetFromToday = offset,
            epochDay = todayEpochDay + offset,
            blockedCalls = 0,
            blockedSms = 0,
        )
    }
    return ProtectionStats(
        blockedToday = 0,
        blockedCalls7d = 0,
        blockedSms7d = 0,
        blockedTotal7d = 0,
        allowedTotal7d = 0,
        blockedAllTime = 0,
        dailyBuckets7d = buckets,
        recentBlocked = emptyList(),
    )
}
