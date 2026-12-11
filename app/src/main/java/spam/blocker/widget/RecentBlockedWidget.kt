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
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import spam.blocker.R
import spam.blocker.data.ProtectionSnapshot
import spam.blocker.data.StatsRepository
import spam.blocker.def.Def
import spam.blocker.domain.EventChannel

class RecentBlockedWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RecentBlockedWidget()
}

class RecentBlockedWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initialVersion = WidgetUpdater.snapshotVersion.value
        val initialSnapshot = withContext(Dispatchers.IO) {
            StatsRepository.loadSnapshot(context, recentLimit = MAX_RECENT_ITEMS)
        }

        provideContent {
            val version by WidgetUpdater.snapshotVersion.collectAsState()
            var loadedVersion by remember { mutableLongStateOf(initialVersion) }
            val snapshot by produceState(initialValue = initialSnapshot, key1 = version) {
                if (version != loadedVersion) {
                    value = withContext(Dispatchers.IO) {
                        StatsRepository.loadSnapshot(context, recentLimit = MAX_RECENT_ITEMS)
                    }
                    loadedVersion = version
                }
            }

            GlanceTheme {
                RecentBlockedContent(snapshot = snapshot)
            }
        }
    }

    companion object {
        private const val MAX_RECENT_ITEMS = 6
    }
}

@Composable
private fun RecentBlockedContent(snapshot: ProtectionSnapshot) {
    val context = LocalContext.current
    val enabled = snapshot.isGloballyEnabled
    val recentItems = WidgetFormatter.toRecentItems(
        events = snapshot.stats.recentBlocked,
        nowMs = System.currentTimeMillis(),
        limit = 6,
    )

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
                text = context.getString(R.string.recent_blocked),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                ),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1,
            )

            Spacer(modifier = GlanceModifier.width(6.dp))

            Box(
                modifier = GlanceModifier
                    .cornerRadius(12.dp)
                    .background(GlanceTheme.colors.tertiaryContainer)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${WidgetFormatter.formatCount(snapshot.stats.blockedToday)} ${context.getString(R.string.widget_today_short)}",
                    style = TextStyle(
                        color = GlanceTheme.colors.onTertiaryContainer,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }

            Spacer(modifier = GlanceModifier.width(6.dp))

            Row(
                modifier = GlanceModifier
                    .width(42.dp)
                    .height(24.dp)
                    .cornerRadius(12.dp)
                    .background(
                        if (enabled) {
                            GlanceTheme.colors.primary
                        } else {
                            GlanceTheme.colors.surfaceVariant
                        }
                    )
                    .semantics {
                        contentDescription = context.getString(
                            if (enabled) R.string.protection_active else R.string.protection_paused
                        )
                    }
                    .clickable(actionRunCallback<ToggleProtectionAction>())
                    .padding(horizontal = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (enabled) {
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    Box(
                        modifier = GlanceModifier
                            .size(18.dp)
                            .cornerRadius(9.dp)
                            .background(GlanceTheme.colors.onPrimary),
                    ) {}
                } else {
                    Box(
                        modifier = GlanceModifier
                            .size(18.dp)
                            .cornerRadius(9.dp)
                            .background(GlanceTheme.colors.outline),
                    ) {}
                    Spacer(modifier = GlanceModifier.defaultWeight())
                }
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        if (recentItems.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .cornerRadius(16.dp)
                    .background(GlanceTheme.colors.surfaceVariant)
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_tile),
                        contentDescription = null,
                        modifier = GlanceModifier.size(28.dp),
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
                    )
                    Spacer(modifier = GlanceModifier.height(6.dp))
                    Text(
                        text = context.getString(R.string.widget_no_recent),
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                        ),
                        maxLines = 2,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight(),
            ) {
                items(
                    items = recentItems,
                    itemId = { item ->
                        (item.id shl 1) or if (item.channel == EventChannel.CALL) 0L else 1L
                    },
                ) { item ->
                    RecentBlockedRow(context = context, item = item)
                }
            }
        }
    }
}

@Composable
private fun RecentBlockedRow(
    context: Context,
    item: WidgetRecentItem,
) {
    val tabRoute = if (item.channel == EventChannel.CALL) {
        Def.CALL_TAB_ROUTE
    } else {
        Def.SMS_TAB_ROUTE
    }
    val iconRes = if (item.channel == EventChannel.CALL) {
        R.drawable.ic_call
    } else {
        R.drawable.ic_sms
    }

    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(bottom = 6.dp),
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .cornerRadius(14.dp)
                .background(GlanceTheme.colors.surfaceVariant)
                .clickable(WidgetLaunchIntent.actionStartActivity(context, tabRoute))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = GlanceModifier
                    .size(28.dp)
                    .cornerRadius(9.dp)
                    .background(GlanceTheme.colors.errorContainer),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(iconRes),
                    contentDescription = null,
                    modifier = GlanceModifier.size(14.dp),
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.onErrorContainer),
                )
            }

            Spacer(modifier = GlanceModifier.width(10.dp))

            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = item.displayPeer,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
                if (item.reasonLabel.isNotEmpty()) {
                    Text(
                        text = item.reasonLabel,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 11.sp,
                        ),
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = GlanceModifier.width(8.dp))

            Text(
                text = item.relativeTime,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
        }
    }
}
