package spam.blocker.ui.widgets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import spam.blocker.ui.M
import spam.blocker.ui.isLight
import spam.blocker.util.Lambda

@Composable
fun Fab(
    modifier: Modifier = Modifier,
    visible: Boolean,
    text: String? = null,
    iconId: Int,
    bgColor: Color,
    iconColor: Color = Color.White,
    iconSize: Int = 24,
    onClick: Lambda,
) {
    val resolvedIconColor = if (iconColor == Color.White && bgColor.isLight()) {
        Color(0xFF0B131A)
    } else {
        iconColor
    }
    val shape = RoundedCornerShape(16.dp)
    val elevation = FloatingActionButtonDefaults.elevation(
        defaultElevation = 4.dp,
        pressedElevation = 6.dp,
    )

    AnimatedVisibility(
        modifier = modifier,
        visible = visible,
        enter = scaleIn(initialScale = 0.8f) + fadeIn(),
        exit = scaleOut(targetScale = 0.8f) + fadeOut(),
    ) {
        if (text != null) {
            ExtendedFloatingActionButton(
                onClick = onClick,
                shape = shape,
                containerColor = bgColor,
                contentColor = resolvedIconColor,
                elevation = elevation,
                icon = {
                    Icon(
                        modifier = M.size(iconSize.dp),
                        painter = painterResource(id = iconId),
                        contentDescription = text,
                    )
                },
                text = {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                    )
                },
            )
        } else {
            FloatingActionButton(
                onClick = onClick,
                shape = shape,
                containerColor = bgColor,
                contentColor = resolvedIconColor,
                elevation = elevation,
            ) {
                Icon(
                    modifier = M.size(iconSize.dp),
                    painter = painterResource(id = iconId),
                    contentDescription = "",
                )
            }
        }
    }
}

@Composable
fun FabWrapper(
    fabRow: @Composable BoxScope.(Modifier) -> Unit,
    content: @Composable () -> Unit,
) {
    Box(modifier = M.fillMaxSize()) {
        content()

        fabRow(M.align(Alignment.BottomEnd).padding(bottom = 16.dp, end = 16.dp))
    }
}