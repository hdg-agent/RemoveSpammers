package spam.blocker.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import spam.blocker.R
import spam.blocker.data.ProtectionSnapshot
import spam.blocker.data.StatsRepository

internal suspend fun GlanceAppWidget.provideSnapshotGlance(
    context: Context,
    recentLimit: Int,
    content: @Composable (ProtectionSnapshot) -> Unit,
) {
    val initialVersion = WidgetUpdater.snapshotVersion.value
    val initialSnapshot = withContext(Dispatchers.IO) {
        StatsRepository.loadSnapshot(context, recentLimit = recentLimit)
    }

    provideContent {
        val version by WidgetUpdater.snapshotVersion.collectAsState()
        var loadedVersion by remember { mutableLongStateOf(initialVersion) }
        val snapshot by produceState(initialValue = initialSnapshot, key1 = version) {
            if (version != loadedVersion) {
                value = withContext(Dispatchers.IO) {
                    StatsRepository.loadSnapshot(context, recentLimit = recentLimit)
                }
                loadedVersion = version
            }
        }

        GlanceTheme {
            content(snapshot)
        }
    }
}

@Composable
internal fun WidgetShieldBadge(
    enabled: Boolean,
    boxSize: Dp,
    iconSize: Dp,
    cornerRadius: Dp,
    contentDescription: String,
) {
    Box(
        modifier = GlanceModifier
            .size(boxSize)
            .cornerRadius(cornerRadius)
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
            contentDescription = contentDescription,
            modifier = GlanceModifier.size(iconSize),
            colorFilter = ColorFilter.tint(
                if (enabled) {
                    GlanceTheme.colors.onPrimaryContainer
                } else {
                    GlanceTheme.colors.onSurfaceVariant
                }
            ),
        )
    }
}

@Composable
internal fun WidgetToggleSwitch(
    enabled: Boolean,
    width: Dp,
    height: Dp,
    thumbSize: Dp,
    horizontalPadding: Dp,
    accessibilityLabel: String,
) {
    val corner = height / 2
    val thumbCorner = thumbSize / 2
    Row(
        modifier = GlanceModifier
            .width(width)
            .height(height)
            .cornerRadius(corner)
            .background(
                if (enabled) {
                    GlanceTheme.colors.primary
                } else {
                    GlanceTheme.colors.surfaceVariant
                }
            )
            .semantics {
                contentDescription = accessibilityLabel
            }
            .clickable(actionRunCallback<ToggleProtectionAction>())
            .padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (enabled) {
            Spacer(modifier = GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier
                    .size(thumbSize)
                    .cornerRadius(thumbCorner)
                    .background(GlanceTheme.colors.onPrimary),
            ) {}
        } else {
            Box(
                modifier = GlanceModifier
                    .size(thumbSize)
                    .cornerRadius(thumbCorner)
                    .background(GlanceTheme.colors.outline),
            ) {}
            Spacer(modifier = GlanceModifier.defaultWeight())
        }
    }
}
