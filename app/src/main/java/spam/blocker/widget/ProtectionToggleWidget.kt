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
import androidx.glance.LocalSize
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
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import spam.blocker.R
import spam.blocker.data.ProtectionSnapshot
import spam.blocker.data.StatsRepository

class ProtectionToggleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ProtectionToggleWidget()
}

class ProtectionToggleWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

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
                ProtectionToggleContent(snapshot = snapshot)
            }
        }
    }
}

@Composable
private fun ProtectionToggleContent(snapshot: ProtectionSnapshot) {
    val context = LocalContext.current
    val size = LocalSize.current
    val enabled = snapshot.isGloballyEnabled
    val isWide = size.width >= 210.dp
    val isTall = size.height >= 76.dp

    val statusText = context.getString(
        if (enabled) R.string.protection_active else R.string.protection_paused
    )
    val todayLabel = if (isWide) {
        "${context.getString(R.string.blocked_today)}: ${WidgetFormatter.formatCount(snapshot.stats.blockedToday)}"
    } else {
        "${WidgetFormatter.formatCount(snapshot.stats.blockedToday)} ${context.getString(R.string.widget_today_short)}"
    }

    Row(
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
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier
                .size(38.dp)
                .cornerRadius(12.dp)
                .background(
                    if (enabled) {
                        GlanceTheme.colors.primaryContainer
                    } else {
                        GlanceTheme.colors.surfaceVariant
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_tile),
                contentDescription = context.getString(R.string.app_name),
                modifier = GlanceModifier.size(20.dp),
                colorFilter = ColorFilter.tint(
                    if (enabled) {
                        GlanceTheme.colors.onPrimaryContainer
                    } else {
                        GlanceTheme.colors.onSurfaceVariant
                    }
                ),
            )
        }

        Spacer(modifier = GlanceModifier.width(10.dp))

        Column(
            modifier = GlanceModifier.defaultWeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = statusText,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = todayLabel,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 11.sp,
                ),
                maxLines = 1,
            )
            if (isTall) {
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = context.getString(R.string.widget_tap_toggle),
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = GlanceModifier.width(8.dp))

        Row(
            modifier = GlanceModifier
                .width(48.dp)
                .height(28.dp)
                .cornerRadius(14.dp)
                .background(
                    if (enabled) {
                        GlanceTheme.colors.primary
                    } else {
                        GlanceTheme.colors.surfaceVariant
                    }
                )
                .semantics {
                    contentDescription = context.getString(R.string.widget_tap_toggle)
                }
                .clickable(actionRunCallback<ToggleProtectionAction>())
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (enabled) {
                Spacer(modifier = GlanceModifier.defaultWeight())
                Box(
                    modifier = GlanceModifier
                        .size(20.dp)
                        .cornerRadius(10.dp)
                        .background(GlanceTheme.colors.onPrimary),
                ) {}
            } else {
                Box(
                    modifier = GlanceModifier
                        .size(20.dp)
                        .cornerRadius(10.dp)
                        .background(GlanceTheme.colors.outline),
                ) {}
                Spacer(modifier = GlanceModifier.defaultWeight())
            }
        }
    }
}
