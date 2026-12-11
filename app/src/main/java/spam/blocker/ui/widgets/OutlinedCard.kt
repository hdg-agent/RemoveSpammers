package spam.blocker.ui.widgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import spam.blocker.G
import spam.blocker.ui.slightDiff

@Composable
fun OutlineCard(
    modifier: Modifier = Modifier,
    containerBg: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    borderWidth: Int = 1,
    content: @Composable () -> Unit,
) {
    val legacyBg = runCatching { G.palette.background }.getOrNull()
    val resolvedBg = if (containerBg == Color.Unspecified || containerBg == legacyBg) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        containerBg
    }

    val legacyBorder = legacyBg?.slightDiff()
    val resolvedBorder = if (
        borderColor == Color.Unspecified ||
        borderColor == legacyBorder ||
        borderColor == resolvedBg.slightDiff()
    ) {
        MaterialTheme.colorScheme.outlineVariant
    } else {
        borderColor
    }

    val effectiveStrokeWidth = if (
        borderWidth == 1 && resolvedBorder == MaterialTheme.colorScheme.outlineVariant
    ) {
        0.75.dp
    } else {
        borderWidth.dp
    }

    OutlinedCard(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = resolvedBg,
        ),
        border = BorderStroke(width = effectiveStrokeWidth, color = resolvedBorder),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        content()
    }
}