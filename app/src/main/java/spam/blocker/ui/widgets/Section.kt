package spam.blocker.ui.widgets

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import spam.blocker.G
import spam.blocker.ui.M

@Composable
fun Section(
    title: String?,
    titleColor: Color = Color.Unspecified,
    horizontalPadding: Int = 0,
    bgColor: Color = Color.Unspecified,
    isCollapsed: MutableState<Boolean>? = null, // null == non-foldable, e.g. sections in api dialogs
    onToggle: ((Boolean) -> Unit)? = null,
    contentCollapsed: (@Composable () -> Unit)? = null,
    iconId: Int? = null,
    content: @Composable () -> Unit,
) {
    val containerColor = if (bgColor == Color.Unspecified || runCatching { bgColor == G.palette.background }.getOrDefault(false)) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        bgColor
    }
    val resolvedTitleColor = if (titleColor == Color.Unspecified) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        titleColor
    }

    Surface(
        modifier = M
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = M.fillMaxWidth()) {
            if (title != null) {
                val collapsed = isCollapsed?.value == true
                val chevronRotation by animateFloatAsState(
                    targetValue = if (collapsed) 0f else 180f,
                    label = "section_chevron",
                )

                RowVCenterSpaced(
                    space = 8,
                    modifier = M
                        .fillMaxWidth()
                        .let {
                            if (isCollapsed != null) {
                                it.clickable {
                                    isCollapsed.value = !isCollapsed.value
                                    onToggle?.invoke(isCollapsed.value)
                                }
                            } else it
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    if (iconId != null) {
                        ResIcon(
                            iconId = iconId,
                            color = resolvedTitleColor,
                            modifier = M.size(18.dp),
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = resolvedTitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = M.weight(1f),
                    )
                    if (isCollapsed != null) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = M
                                .size(20.dp)
                                .graphicsLayer { rotationZ = chevronRotation },
                        )
                    }
                }
            }

            // Show expanded content
            AnimatedVisibleV(isCollapsed?.value != true) {
                Column(modifier = M.fillMaxWidth()) {
                    if (title != null) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        )
                    }
                    Box(
                        modifier = M
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        content()
                    }
                }
            }

            // Show folded summary
            if (isCollapsed != null && contentCollapsed != null) {
                AnimatedVisibleV(isCollapsed.value) {
                    Column(
                        modifier = M
                            .fillMaxWidth()
                            .clickable {
                                isCollapsed.value = !isCollapsed.value
                                onToggle?.invoke(isCollapsed.value)
                            }
                            .padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
                    ) {
                        contentCollapsed()
                    }
                }
            }
        }
    }
}