package spam.blocker.ui.widgets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import spam.blocker.G
import spam.blocker.ui.contrastColor
import spam.blocker.util.Lambda1


@Composable
fun CheckBox(
    checked: Boolean,
    onCheckChange: Lambda1<Boolean>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: (@Composable () -> Unit)? = null,
) {
    val accent = G.palette.teal200
    RowVCenterSpaced(
        space = 4,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                enabled = enabled,
                onClick = {
                    onCheckChange(!checked)
                }
            )
            .padding(end = 4.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = CheckboxDefaults.colors(
                checkedColor = accent,
                checkmarkColor = accent.contrastColor(),
                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledCheckedColor = G.palette.disabled,
                disabledUncheckedColor = G.palette.disabled,
            ),
        )
        label?.let {
            label()
        }
    }
}
