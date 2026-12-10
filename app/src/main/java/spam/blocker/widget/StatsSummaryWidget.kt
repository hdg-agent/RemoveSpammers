package spam.blocker.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import spam.blocker.R
import spam.blocker.data.ProtectionSnapshot
import spam.blocker.data.StatsRepository
import spam.blocker.def.Def

class StatsSummaryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StatsSummaryWidget()
}

class StatsSummaryWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initialVersion = WidgetUpdater.snapshotVersion.value
        val initialSnapshot = withContext(Dispatchers.IO) {
            StatsRepository.loadSnapshot(context, recentLimit = 0)
        }

        provideContent {
            val version by WidgetUpdater.snapshotVersion.collectAsState()
            var loadedVersion by remember { mutableLongStateOf(initialVersion) }
            val snapshot by produceState(initialValue = initialSnapshot, key1 = version) {
                if (version != loadedVersion) {
                    value = withContext(Dispatchers.IO) {
                        StatsRepository.loadSnapshot(context, recentLimit = 0)
                    }
                    loadedVersion = version
                }
            }

            GlanceTheme {
                StatsSummaryContent(snapshot = snapshot)
            }
        }
    }
}

@Composable
private fun StatsSummaryContent(snapshot: ProtectionSnapshot) {
    val context = LocalContext.current
    val enabled = snapshot.isGloballyEnabled

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(24.dp)
            .clickable(
                WidgetLaunchIntent.actionStartActivity(
                    context,
                    WidgetLaunchIntent.TAB_DASHBOARD,
                )
            )
            .padding(14.dp),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = GlanceModifier
                    .size(28.dp)
                    .cornerRadius(9.dp)
                    .background(GlanceTheme.colors.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_tile),
                    contentDescription = context.getString(R.string.app_name),
                    modifier = GlanceModifier.size(16.dp),
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimaryContainer),
                )
            }

            Spacer(modifier = GlanceModifier.width(8.dp))

            Text(
                text = context.getString(R.string.app_name),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                ),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1,
            )

            Spacer(modifier = GlanceModifier.width(8.dp))

            Row(
                modifier = GlanceModifier
                    .cornerRadius(14.dp)
                    .background(
                        if (enabled) {
                            GlanceTheme.colors.primaryContainer
                        } else {
                            GlanceTheme.colors.surfaceVariant
                        }
                    )
                    .clickable(actionRunCallback<ToggleProtectionAction>())
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(7.dp)
                        .cornerRadius(4.dp)
                        .background(
                            if (enabled) {
                                GlanceTheme.colors.primary
                            } else {
                                GlanceTheme.colors.outline
                            }
                        ),
                ) {}
                Spacer(modifier = GlanceModifier.width(5.dp))
                Text(
                    text = context.getString(
                        if (enabled) R.string.protection_active else R.string.protection_paused
                    ),
                    style = TextStyle(
                        color = if (enabled) {
                            GlanceTheme.colors.onPrimaryContainer
                        } else {
                            GlanceTheme.colors.onSurfaceVariant
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MetricTile(
                value = WidgetFormatter.formatCount(snapshot.stats.blockedToday),
                label = context.getString(R.string.widget_today_short),
                iconRes = null,
                containerColor = GlanceTheme.colors.secondaryContainer,
                contentColor = GlanceTheme.colors.onSecondaryContainer,
                labelColor = GlanceTheme.colors.onSecondaryContainer,
                action = WidgetLaunchIntent.actionStartActivity(
                    context,
                    WidgetLaunchIntent.TAB_DASHBOARD,
                ),
                modifier = GlanceModifier
                    .defaultWeight()
                    .fillMaxHeight(),
            )

            Spacer(modifier = GlanceModifier.width(8.dp))

            MetricTile(
                value = WidgetFormatter.formatCount(snapshot.stats.blockedCalls7d),
                label = context.getString(R.string.widget_calls_short),
                iconRes = R.drawable.ic_call,
                containerColor = GlanceTheme.colors.surfaceVariant,
                contentColor = GlanceTheme.colors.onSurface,
                labelColor = GlanceTheme.colors.onSurfaceVariant,
                action = WidgetLaunchIntent.actionStartActivity(
                    context,
                    Def.CALL_TAB_ROUTE,
                ),
                modifier = GlanceModifier
                    .defaultWeight()
                    .fillMaxHeight(),
            )

            Spacer(modifier = GlanceModifier.width(8.dp))

            MetricTile(
                value = WidgetFormatter.formatCount(snapshot.stats.blockedSms7d),
                label = context.getString(R.string.widget_sms_short),
                iconRes = R.drawable.ic_sms,
                containerColor = GlanceTheme.colors.surfaceVariant,
                contentColor = GlanceTheme.colors.onSurface,
                labelColor = GlanceTheme.colors.onSurfaceVariant,
                action = WidgetLaunchIntent.actionStartActivity(
                    context,
                    Def.SMS_TAB_ROUTE,
                ),
                modifier = GlanceModifier
                    .defaultWeight()
                    .fillMaxHeight(),
            )
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${context.getString(R.string.active_rules)}: ${WidgetFormatter.formatCount(snapshot.activeRuleCount)}",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 11.sp,
                ),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(
                text = "${context.getString(R.string.spam_db_entries)}: ${WidgetFormatter.formatCount(snapshot.spamDbCount)}",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 11.sp,
                    textAlign = TextAlign.End,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MetricTile(
    value: String,
    label: String,
    iconRes: Int?,
    containerColor: ColorProvider,
    contentColor: ColorProvider,
    labelColor: ColorProvider,
    action: Action,
    modifier: GlanceModifier,
) {
    Column(
        modifier = modifier
            .cornerRadius(16.dp)
            .background(containerColor)
            .clickable(action)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = value,
            style = TextStyle(
                color = contentColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (iconRes != null) {
                Image(
                    provider = ImageProvider(iconRes),
                    contentDescription = null,
                    modifier = GlanceModifier.size(11.dp),
                    colorFilter = ColorFilter.tint(labelColor),
                )
                Spacer(modifier = GlanceModifier.width(3.dp))
            }
            Text(
                text = label,
                style = TextStyle(
                    color = labelColor,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1,
            )
        }
    }
}
