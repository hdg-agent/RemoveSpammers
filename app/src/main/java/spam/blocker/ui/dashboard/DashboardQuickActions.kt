package spam.blocker.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import spam.blocker.Events
import spam.blocker.R
import spam.blocker.db.SpamTable
import spam.blocker.domain.EventChannel
import spam.blocker.domain.ScreeningEvent
import spam.blocker.ui.M
import spam.blocker.ui.widgets.PopupDialog
import spam.blocker.ui.widgets.PopupSize
import spam.blocker.ui.widgets.RowVCenterSpaced
import spam.blocker.ui.widgets.SnackBar
import spam.blocker.ui.widgets.StrInputBox
import spam.blocker.ui.widgets.StrokeButton
import spam.blocker.util.A
import spam.blocker.widget.WidgetFormatter
import spam.blocker.widget.WidgetUpdater

@Composable
internal fun QuickActionsSection(
    onTestRule: () -> Unit,
    onQuickBlock: () -> Unit,
    onAppearance: () -> Unit,
    onBackup: () -> Unit,
) {
    Column(
        modifier = M.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.quick_actions),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = M.padding(horizontal = 2.dp),
        )

        Row(
            modifier = M
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickActionTile(
                label = stringResource(R.string.action_test_rule),
                iconRes = R.drawable.ic_tube,
                iconVector = null,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = M
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = onTestRule,
            )
            QuickActionTile(
                label = stringResource(R.string.action_quick_block),
                iconRes = R.drawable.ic_db_add,
                iconVector = null,
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                modifier = M
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = onQuickBlock,
            )
            QuickActionTile(
                label = stringResource(R.string.action_appearance),
                iconRes = null,
                iconVector = Icons.Rounded.Palette,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = M
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = onAppearance,
            )
            QuickActionTile(
                label = stringResource(R.string.action_backup),
                iconRes = R.drawable.ic_export,
                iconVector = null,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = M
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = onBackup,
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    iconRes: Int?,
    iconVector: ImageVector?,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = M
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = containerColor,
                modifier = M.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (iconVector != null) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = label,
                            tint = contentColor,
                            modifier = M.size(20.dp),
                        )
                    } else if (iconRes != null) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = label,
                            tint = contentColor,
                            modifier = M.size(20.dp),
                        )
                    }
                }
            }

            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun QuickBlockDialog(
    trigger: MutableState<Boolean>,
    onAdded: () -> Unit,
) {
    val ctx = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var numberInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val invalidNumberMsg = stringResource(R.string.invalid_number)
    val addedMsg = stringResource(R.string.quick_block_added)
    val dismissLabel = stringResource(R.string.dismiss)

    LaunchedEffect(trigger.value) {
        if (trigger.value) {
            numberInput = ""
            errorText = null
        }
    }

    PopupDialog(
        trigger = trigger,
        popupSize = PopupSize(minWidthDp = 300, maxWidthDp = 460, maxWidthPercentage = 0.9f),
        contentGap = 10,
        title = {
            Text(
                text = stringResource(R.string.quick_block_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = M.fillMaxWidth(),
            )
        },
        buttons = {
            StrokeButton(
                label = stringResource(R.string.cancel),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                trigger.value = false
            }
            Spacer(modifier = M.width(8.dp))
            StrokeButton(
                label = stringResource(R.string.save),
                color = MaterialTheme.colorScheme.primary,
            ) {
                val trimmed = numberInput.trim()
                if (trimmed.isEmpty()) {
                    errorText = invalidNumberMsg
                    return@StrokeButton
                }
                coroutineScope.launch {
                    withContext(IO) {
                        if (SpamTable.findByNumber(ctx, trimmed) == null) {
                            SpamTable.add(ctx, trimmed)
                        }
                    }
                    Events.spamDbUpdated.fire()
                    WidgetUpdater.refreshAll(ctx)
                    onAdded()
                    trigger.value = false
                    SnackBar.show(
                        coroutine = coroutineScope,
                        content = "$addedMsg: $trimmed",
                        actionLabel = dismissLabel,
                    ) {
                        SnackBar.dismiss()
                    }
                }
            }
        },
    ) {
        StrInputBox(
            text = numberInput,
            onValueChange = {
                numberInput = it
                errorText = null
            },
            label = {
                Text(
                    text = stringResource(R.string.quick_block_hint),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIconId = R.drawable.ic_call,
            singleLine = true,
            supportingText = errorText?.A(MaterialTheme.colorScheme.error),
        )
    }
}

@Composable
internal fun RecentBlockedCard(
    recentBlocked: List<ScreeningEvent>,
    onSeeAll: () -> Unit,
    onOpenEvent: (ScreeningEvent) -> Unit,
) {
    val nowMs = remember(recentBlocked) { System.currentTimeMillis() }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = M.fillMaxWidth(),
    ) {
        Column(
            modifier = M
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = M.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.recent_blocked),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = M.weight(1f),
                )

                TextButton(onClick = onSeeAll) {
                    Text(
                        text = stringResource(R.string.see_all),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(modifier = M.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        modifier = M.size(16.dp),
                    )
                }
            }

            if (recentBlocked.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = M.fillMaxWidth(),
                ) {
                    Column(
                        modifier = M
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            modifier = M.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = M.size(22.dp),
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.no_blocked_yet),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                Column(
                    modifier = M.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    recentBlocked.forEach { event ->
                        RecentBlockedRow(
                            event = event,
                            nowMs = nowMs,
                            onClick = { onOpenEvent(event) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentBlockedRow(
    event: ScreeningEvent,
    nowMs: Long,
    onClick: () -> Unit,
) {
    val iconRes = if (event.channel == EventChannel.CALL) {
        R.drawable.ic_call
    } else {
        R.drawable.ic_sms
    }
    val displayPeer = remember(event.peer, event.cnap) {
        WidgetFormatter.formatPeer(event.peer, event.cnap)
    }
    val reasonLabel = remember(event.reason) {
        WidgetFormatter.truncateReason(event.reason, maxLen = 28)
    }
    val relTime = remember(event.timestampMs, nowMs) {
        WidgetFormatter.formatRelativeTime(event.timestampMs, nowMs)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = M
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = M
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = M.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = M.size(16.dp),
                    )
                }
            }

            Spacer(modifier = M.width(12.dp))

            Column(
                modifier = M.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = displayPeer,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (reasonLabel.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    ) {
                        Text(
                            text = reasonLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = M.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Spacer(modifier = M.width(10.dp))

            RowVCenterSpaced(4) {
                Text(
                    text = relTime,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = M.size(16.dp),
                )
            }
        }
    }
}
