package spam.blocker.ui.dashboard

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import spam.blocker.R
import spam.blocker.def.Def
import spam.blocker.domain.DailyBucket
import spam.blocker.domain.ProtectionStats
import spam.blocker.ui.M
import spam.blocker.ui.widgets.RowVCenterSpaced
import spam.blocker.widget.WidgetFormatter
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun MetricsGrid(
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
internal fun Activity7dChartCard(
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
