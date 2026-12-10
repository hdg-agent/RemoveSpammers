package spam.blocker.ui.setting.misc

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import spam.blocker.G
import spam.blocker.R
import spam.blocker.ui.M
import spam.blocker.ui.setting.LabeledRow
import spam.blocker.ui.theme.ThemeMode
import spam.blocker.ui.theme.ThemePreset
import spam.blocker.ui.theme.ThemeSchemes
import spam.blocker.ui.theme.ThemeState
import spam.blocker.ui.theme.resolveCurrentScheme
import spam.blocker.ui.widgets.AnimatedVisibleV
import spam.blocker.ui.widgets.ColorPickerButton
import spam.blocker.ui.widgets.FlowRowSpaced
import spam.blocker.ui.widgets.PopupDialog
import spam.blocker.ui.widgets.PopupSize
import spam.blocker.ui.widgets.RowVCenterSpaced
import spam.blocker.ui.widgets.Str
import spam.blocker.ui.widgets.StrokeButton
import spam.blocker.ui.widgets.SwitchBox

private fun presetLabelId(preset: ThemePreset): Int = when (preset) {
    ThemePreset.SHIELD_TEAL -> R.string.preset_shield_teal
    ThemePreset.MIDNIGHT_INDIGO -> R.string.preset_midnight_indigo
    ThemePreset.EMERALD_GUARD -> R.string.preset_emerald_guard
    ThemePreset.CRIMSON_DEFENSE -> R.string.preset_crimson_defense
    ThemePreset.SLATE_MINIMAL -> R.string.preset_slate_minimal
}

private fun modeLabelAndIcon(mode: ThemeMode): Pair<Int, ImageVector> = when (mode) {
    ThemeMode.SYSTEM -> R.string.theme_system to Icons.Rounded.BrightnessAuto
    ThemeMode.LIGHT -> R.string.theme_light to Icons.Rounded.LightMode
    ThemeMode.DARK -> R.string.theme_dark to Icons.Rounded.DarkMode
    ThemeMode.AMOLED -> R.string.theme_amoled to Icons.Rounded.Contrast
}

@Composable
fun EditThemeDialog(trigger: MutableState<Boolean>) {
    val ctx = LocalContext.current
    ThemeState.ensureLoaded(ctx)

    val (scheme, semantic) = resolveCurrentScheme(ctx)
    val activeMode = ThemeState.mode.value
    val dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dynamicEnabled = dynamicSupported && ThemeState.useDynamicColor.value
    val activePreset = ThemeState.preset.value

    var advancedExpanded by remember { mutableStateOf(false) }

    PopupDialog(
        trigger = trigger,
        popupSize = PopupSize(minWidthDp = 320, maxWidthDp = 520, maxWidthPercentage = 0.92f),
        contentGap = 14,
        title = {
            RowVCenterSpaced(10, modifier = M.fillMaxWidth()) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = M.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = M.size(18.dp),
                        )
                    }
                }
                Text(
                    text = Str(R.string.theme),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    ) {
        // 1. Theme Mode segmented chips
        Column(
            modifier = M.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = Str(R.string.theme_mode),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            FlowRowSpaced(space = 8, vSpace = 8, modifier = M.fillMaxWidth()) {
                ThemeMode.entries.forEach { mode ->
                    val selected = activeMode == mode
                    val (labelId, icon) = modeLabelAndIcon(mode)

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 0.5.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = M
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { ThemeState.setMode(ctx, mode) }
                    ) {
                        RowVCenterSpaced(
                            space = 6,
                            modifier = M.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = M.size(16.dp),
                            )
                            Text(
                                text = Str(labelId),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // 2. Material You Dynamic Color toggle (Android 12+)
        if (dynamicSupported) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = M
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { ThemeState.setDynamicColor(ctx, !dynamicEnabled) }
            ) {
                Row(
                    modifier = M
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = M.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = Str(R.string.dynamic_color),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = Str(R.string.dynamic_color_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = M.width(12.dp))
                    SwitchBox(
                        checked = dynamicEnabled,
                        onCheckedChange = { ThemeState.setDynamicColor(ctx, it) },
                    )
                }
            }
        }

        // 3. Curated Presets visual swatch grid
        Column(
            modifier = M.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = Str(R.string.theme_presets),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val presetRows = ThemePreset.entries.chunked(2)
            Column(
                modifier = M.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presetRows.forEach { rowPresets ->
                    Row(
                        modifier = M.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowPresets.forEach { preset ->
                            val isSelected = !dynamicEnabled && activePreset == preset
                            val (primary, secondary, surfaceBg) = ThemeSchemes.previewColors(preset)

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 0.5.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = M
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        ThemeState.setPreset(ctx, preset)
                                        if (ThemeState.useDynamicColor.value) {
                                            ThemeState.setDynamicColor(ctx, false)
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = M
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    // Tri-color swatch emblem
                                    Box(
                                        modifier = M
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(surfaceBg)
                                            .border(
                                                0.5.dp,
                                                MaterialTheme.colorScheme.outlineVariant,
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = M
                                                .size(12.dp)
                                                .offset(x = (-3).dp, y = (-2).dp)
                                                .clip(CircleShape)
                                                .background(primary)
                                        )
                                        Box(
                                            modifier = M
                                                .size(10.dp)
                                                .offset(x = 4.dp, y = 3.dp)
                                                .clip(CircleShape)
                                                .background(secondary)
                                        )
                                    }

                                    Spacer(modifier = M.width(8.dp))

                                    Text(
                                        text = Str(presetLabelId(preset)),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = M.weight(1f),
                                    )

                                    if (isSelected) {
                                        Spacer(modifier = M.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = M.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (rowPresets.size == 1) {
                            Spacer(modifier = M.weight(1f))
                        }
                    }
                }
            }
        }

        // 4. Collapsible Advanced Colors section
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = M.fillMaxWidth(),
        ) {
            Column(modifier = M.fillMaxWidth()) {
                val chevronRotation by animateFloatAsState(
                    targetValue = if (advancedExpanded) 180f else 0f,
                    label = "advanced_colors_chevron",
                )

                Row(
                    modifier = M
                        .fillMaxWidth()
                        .clickable { advancedExpanded = !advancedExpanded }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = Str(R.string.advanced_colors),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = M.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = M
                            .size(20.dp)
                            .graphicsLayer { rotationZ = chevronRotation },
                    )
                }

                AnimatedVisibleV(advancedExpanded) {
                    Column(modifier = M.fillMaxWidth()) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        Column(
                            modifier = M
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            FlowRowSpaced(space = 8, vSpace = 12) {
                                G.palette.allColors.forEach { color ->
                                    ColorPickerButton(
                                        color = color.state.value,
                                        text = Str(color.labelId),
                                        clearLabel = Str(R.string.reset),
                                        clearColor = color.schemeColor,
                                    ) { newColor ->
                                        if (newColor == null) {
                                            color.reset()
                                        } else {
                                            color.update(newColor)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = M.height(2.dp))

                            Row(
                                modifier = M.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                StrokeButton(
                                    label = Str(R.string.reset_all_colors),
                                    color = MaterialTheme.colorScheme.error,
                                ) {
                                    G.palette.resetAll()
                                    G.palette.syncWithScheme(scheme, semantic)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Theme() {
    LabeledRow(R.string.theme) {
        val trigger = remember { mutableStateOf(false) }
        EditThemeDialog(trigger)

        StrokeButton(
            Str(R.string.customize),
            color = G.palette.infoBlue
        ) {
            trigger.value = true
        }
    }
}