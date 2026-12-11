package spam.blocker.ui.setting.bot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import spam.blocker.db.Bot
import spam.blocker.ui.M
import spam.blocker.ui.widgets.NonLazyGrid
import spam.blocker.ui.widgets.OutlineCard
import spam.blocker.ui.widgets.RowVCenterSpaced

@Composable
fun BotCard(
    bot: Bot,
    modifier: Modifier,
) {
    OutlineCard(
        containerBg = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        RowVCenterSpaced(
            space = 12,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Column(
                modifier = M.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Desc
                Text(
                    text = bot.desc,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                // Trigger summary
                CompositionLocalProvider(
                    LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    bot.trigger.Summary(showIcon = true)
                }
            }

            // Action icons
            NonLazyGrid(
                columns = 3,
                itemCount = bot.actions.size,
            ) {
                Box(modifier = M.padding(2.dp)) {
                    bot.actions[it].Icon()
                }
            }
        }
    }
}
