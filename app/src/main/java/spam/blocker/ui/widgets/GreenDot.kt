package spam.blocker.ui.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import spam.blocker.G

// The green dot in BotCard and ApiCard, indicating the bot is scheduled or the api is enabled.
@Composable
fun GreenDot() {
    val activeColor = G.palette.success
    Canvas(
        modifier = Modifier.size(8.dp)
    ) {
        drawCircle(
            color = activeColor.copy(alpha = 0.25f),
            radius = size.minDimension / 2f,
        )
        drawCircle(
            color = activeColor,
            radius = size.minDimension * 0.34f,
        )
    }
}
