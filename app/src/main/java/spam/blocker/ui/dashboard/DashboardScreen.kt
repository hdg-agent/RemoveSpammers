package spam.blocker.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.withContext
import spam.blocker.Events
import spam.blocker.G
import spam.blocker.R
import spam.blocker.data.ProtectionSnapshot
import spam.blocker.data.StatsRepository
import spam.blocker.def.Def
import spam.blocker.domain.EventChannel
import spam.blocker.domain.StatsCalculator
import spam.blocker.ui.M
import spam.blocker.ui.setting.ScreeningToggleController
import spam.blocker.ui.setting.TestDialog
import spam.blocker.ui.setting.misc.EditThemeDialog
import spam.blocker.ui.widgets.NormalColumnScrollbar
import spam.blocker.widget.WidgetFormatter

private const val RECENT_BLOCKED_LIMIT = 4

@Composable
fun DashboardScreen(
    onNavigateTab: (String) -> Unit,
) {
    val ctx = LocalContext.current

    var refreshTick by remember { mutableIntStateOf(0) }
    var snapshot by remember { mutableStateOf<ProtectionSnapshot?>(null) }
    var mmsEnabled by remember { mutableStateOf(ScreeningToggleController.isMmsEffectivelyEnabled(ctx)) }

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
        mmsEnabled = ScreeningToggleController.isMmsEffectivelyEnabled(ctx)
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

    val stats = snapshot?.stats ?: remember { StatsCalculator.empty() }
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
                    ScreeningToggleController.setGlobalEnabled(ctx, nextEnabled)
                },
                onToggleCall = {
                    ScreeningToggleController.toggleCall(ctx, !G.callEnabled.value)
                },
                onToggleSms = {
                    ScreeningToggleController.toggleSms(ctx, !G.smsEnabled.value) {
                        mmsEnabled = ScreeningToggleController.isMmsEffectivelyEnabled(ctx)
                    }
                },
                onToggleMms = {
                    ScreeningToggleController.toggleMms(ctx, !mmsEnabled) {
                        mmsEnabled = ScreeningToggleController.isMmsEffectivelyEnabled(ctx)
                        refreshTick++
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
