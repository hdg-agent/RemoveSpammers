package spam.blocker.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import spam.blocker.R
import spam.blocker.data.ProtectionSnapshot

class ProtectionToggleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ProtectionToggleWidget()
}

class ProtectionToggleWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideSnapshotGlance(context = context, recentLimit = 0) { snapshot ->
            ProtectionToggleContent(snapshot = snapshot)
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
        WidgetShieldBadge(
            enabled = enabled,
            boxSize = 38.dp,
            iconSize = 20.dp,
            cornerRadius = 12.dp,
            contentDescription = context.getString(R.string.app_name),
        )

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

        WidgetToggleSwitch(
            enabled = enabled,
            width = 48.dp,
            height = 28.dp,
            thumbSize = 20.dp,
            horizontalPadding = 4.dp,
            accessibilityLabel = context.getString(R.string.widget_tap_toggle),
        )
    }
}
