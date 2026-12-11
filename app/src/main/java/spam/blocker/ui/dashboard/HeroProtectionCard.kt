package spam.blocker.ui.dashboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import spam.blocker.R
import spam.blocker.ui.M
import spam.blocker.ui.widgets.FlowRowSpaced

@Composable
internal fun HeroProtectionCard(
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
