package spam.blocker.ui.widgets

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import spam.blocker.ui.M
import spam.blocker.util.Lambda1

data class RadioItem(
    val text: String,
    val color: Color = Color.Unspecified
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RadioGroup(
    items: List<RadioItem>,
    selectedIndex: Int,
    onSelect: Lambda1<Int>,
) {
    FlowRowSpaced(8) {
        items.forEachIndexed { idx, item ->
            val isSelected = idx == selectedIndex
            val activeColor = if (item.color != Color.Unspecified) {
                item.color
            } else {
                MaterialTheme.colorScheme.primary
            }
            val textColor = if (item.color != Color.Unspecified) {
                item.color
            } else {
                MaterialTheme.colorScheme.onSurface
            }

            RowVCenter(
                M
                    .clip(RoundedCornerShape(10.dp))
                    .selectable(
                        // make the text also clickable
                        selected = isSelected,
                        onClick = {
                            onSelect(idx)
                        },
                    )
                    .padding(end = 6.dp, top = 2.dp, bottom = 2.dp),
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = null,
                    modifier = M
                        .scale(0.75f)
                        .width(24.dp) // reduce the gap between RadioButton and Text
                        .height(14.dp),
                    colors = RadioButtonDefaults.colors(
                        selectedColor = activeColor,
                        unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                )
                Text(
                    text = item.text,
                    color = textColor,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}