@file:OptIn(ExperimentalMaterial3Api::class)

package spam.blocker.ui.setting.misc

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import spam.blocker.BuildConfig
import spam.blocker.G
import spam.blocker.R
import spam.blocker.ui.M
import spam.blocker.ui.widgets.FileChooser
import spam.blocker.ui.widgets.GreyLabel
import spam.blocker.ui.widgets.InitFile
import spam.blocker.ui.widgets.MIME_TEXT
import spam.blocker.ui.widgets.PopupDialog
import spam.blocker.ui.widgets.PopupSize
import spam.blocker.ui.widgets.ResIcon
import spam.blocker.ui.widgets.RowVCenter
import spam.blocker.ui.widgets.RowVCenterSpaced
import spam.blocker.ui.widgets.Str
import spam.blocker.ui.widgets.StrokeButton
import spam.blocker.ui.widgets.rememberDrawablePainter
import spam.blocker.util.FileUtils.writeDataToUri

const val REPO = "https://github.com/hdg-agent/RemoveSpammers"
const val UPSTREAM_REPO = "https://github.com/aj3423/SpamBlocker"


@Composable
fun About() {
    val C = G.palette
    val ctx = LocalContext.current
    val uriHandler = LocalUriHandler.current

    val popupTrigger = rememberSaveable { mutableStateOf(false) }

    if (popupTrigger.value) {
        val bgDrawable = remember(ctx) {
            ContextCompat.getDrawable(ctx, R.drawable.ic_launcher_background)
        }
        val fgDrawable = remember(ctx) {
            ContextCompat.getDrawable(ctx, R.drawable.ic_launcher_foreground)
        }

        PopupDialog(
            trigger = popupTrigger,
            popupSize = PopupSize(minWidthDp = 310, maxWidthDp = 480, maxWidthPercentage = 0.92f),
            contentGap = 14,
            content = {
                // Brand Header
                Column(
                    modifier = M.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = M.size(64.dp),
                    ) {
                        Box(
                            modifier = M
                                .fillMaxSize()
                                .clip(RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (bgDrawable != null && fgDrawable != null) {
                                Image(
                                    painter = rememberDrawablePainter(bgDrawable),
                                    contentDescription = null,
                                    modifier = M.fillMaxSize(),
                                )
                                Image(
                                    painter = rememberDrawablePainter(fgDrawable),
                                    contentDescription = Str(R.string.app_name),
                                    modifier = M
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = 1.45f
                                            scaleY = 1.45f
                                        },
                                )
                            } else {
                                ResIcon(
                                    iconId = R.drawable.ic_tile,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = M.size(34.dp),
                                )
                            }
                        }
                    }

                    RowVCenterSpaced(8) {
                        Text(
                            text = Str(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = M.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Text(
                        text = Str(R.string.removespammers_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                // Source Repository Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = M
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { runCatching { uriHandler.openUri(REPO) } },
                ) {
                    RowVCenterSpaced(
                        space = 12,
                        modifier = M
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = M.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Code,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = M.size(18.dp),
                                )
                            }
                        }
                        Column(
                            modifier = M.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = Str(R.string.source_code),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = REPO,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = M.size(18.dp),
                        )
                    }
                }

                // Origin & License Tonal Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = M.fillMaxWidth(),
                ) {
                    Column(
                        modifier = M
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RowVCenter(
                            modifier = M.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            RowVCenterSpaced(
                                space = 8,
                                modifier = M
                                    .weight(1f)
                                    .padding(end = 8.dp),
                            ) {
                                ResIcon(
                                    iconId = R.drawable.ic_tile,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = M.size(16.dp),
                                )
                                Text(
                                    text = Str(R.string.based_on_spamblocker),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = Str(R.string.license_mit),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = M.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }

                        Text(
                            text = Str(R.string.original_author_credit),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        )

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = M
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { runCatching { uriHandler.openUri(UPSTREAM_REPO) } },
                        ) {
                            RowVCenterSpaced(
                                space = 8,
                                modifier = M
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Column(
                                    modifier = M.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = Str(R.string.upstream_project),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = UPSTREAM_REPO,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = M.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        )
    }

    StrokeButton(
        label = Str(R.string.about),
        color = C.infoBlue,
        onClick = {
            popupTrigger.value = true
        },
        onLongClick = {
            FileChooser.popupWrite(
                init = InitFile(
                    filename = "RemoveSpammers.log",
                    mimeType = MIME_TEXT,
                ),
                onResult = { uri ->
                    uri?.let {
                        writeDataToUri(ctx, uri, Logcat.collect().toByteArray())
                    }
                }
            )
        }
    )
}

@Composable
fun VersionSummary() {
    GreyLabel("v${BuildConfig.VERSION_NAME}")
}