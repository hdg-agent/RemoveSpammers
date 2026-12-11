package spam.blocker.ui.setting.api

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import spam.blocker.G
import spam.blocker.R
import spam.blocker.db.IApi
import spam.blocker.db.ReportApi
import spam.blocker.def.Def
import spam.blocker.ui.M
import spam.blocker.ui.widgets.GreenDot
import spam.blocker.ui.widgets.NonLazyGrid
import spam.blocker.ui.widgets.OutlineCard
import spam.blocker.ui.widgets.ResIcon
import spam.blocker.ui.widgets.RowVCenterSpaced
import spam.blocker.util.spf
import kotlin.math.min


@Composable
fun ApiCard(
    forType: Int,
    api: IApi,
    modifier: Modifier,
) {
    val C = G.palette
    val ctx = LocalContext.current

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
                RowVCenterSpaced(8) {
                    if (api.enabled) {
                        GreenDot()
                    }

                    Text(
                        text = api.summary(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                val domain = api.domain()
                if (api.desc.isNotEmpty() && !domain.isNullOrBlank() && domain != api.desc) {
                    Text(
                        text = domain,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Auto report types icons
                if (api is ReportApi) {
                    Box(modifier = M.padding(top = 2.dp)) {
                        AutoReportIcons(api.autoReportTypes)
                    }
                }
            }

            // [Priority]
            if (forType == Def.ForApiQuery) {
                val priority = spf.ApiQueryOptions(ctx).priority
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = C.priority.copy(alpha = 0.12f),
                ) {
                    RowVCenterSpaced(
                        space = 2,
                        modifier = M.padding(horizontal = 6.dp, vertical = 3.dp),
                    ) {
                        ResIcon(
                            iconId = R.drawable.ic_priority,
                            color = C.priority,
                            modifier = M.size(14.dp),
                        )
                        Text(
                            text = "$priority",
                            color = C.priority,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Action icons
            NonLazyGrid(
                columns = 3,
                itemCount = min(api.actions.size, 6),
            ) {
                Box(modifier = M.padding(2.dp)) {
                    api.actions[it].Icon()
                }
            }
        }
    }
}
