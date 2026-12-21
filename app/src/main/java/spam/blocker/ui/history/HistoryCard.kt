package spam.blocker.ui.history

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import spam.blocker.G
import spam.blocker.R
import spam.blocker.db.CallTable
import spam.blocker.db.HistoryRecord
import spam.blocker.db.SmsTable
import spam.blocker.def.Def
import spam.blocker.service.checker.parseCheckResultFromDb
import spam.blocker.ui.M
import spam.blocker.ui.history.HistoryOptions.forceShowSIM
import spam.blocker.ui.history.HistoryOptions.showHistoryCarrier
import spam.blocker.ui.history.HistoryOptions.showHistoryGeoLocation
import spam.blocker.ui.priorityInlineMap
import spam.blocker.ui.widgets.OutlineCard
import spam.blocker.ui.widgets.PopupDialog
import spam.blocker.ui.widgets.PopupSize
import spam.blocker.ui.widgets.ResIcon
import spam.blocker.ui.widgets.ResIcon16
import spam.blocker.ui.widgets.ResIcon18
import spam.blocker.ui.widgets.RowVCenterSpaced
import spam.blocker.ui.widgets.SimCardIcon
import spam.blocker.util.Contacts
import spam.blocker.util.MarkupText
import spam.blocker.util.PermissiveJson
import spam.blocker.util.TimeUtils.FreshnessColor
import spam.blocker.util.TimeUtils.formatTime
import spam.blocker.util.TimeUtils.timeColor
import spam.blocker.util.Util
import androidx.compose.foundation.Image as ComposeImage


private val AvatarSize = 42.dp

@Composable
fun HistoryCard(
    forType: Int,
    record: HistoryRecord,
    indicators: Indicators,
    simCount: Int,
    timeColors: List<FreshnessColor>?,
    modifier: Modifier,
    selected: Boolean = false,
) {
    val C = G.palette
    val ctx = LocalContext.current
    val isBlocked = record.isBlocked()
    val statusBorderColor = if (isBlocked) MaterialTheme.colorScheme.error else C.success

    OutlineCard(
        modifier = M
            .fillMaxWidth()
            .animateContentSize(),
        containerBg = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        borderColor = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        borderWidth = if (selected) 2 else 1,
    ) {
        Column(
            modifier = M
                .fillMaxWidth()
                .then(modifier)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            val appCtx = ctx.applicationContext
            val r = remember(record.result, record.reason) {
                parseCheckResultFromDb(ctx, record.result, record.reason)
            }
            val cachedContactEntry = remember(record.peer) {
                Contacts.cache.peek(record.peer)
            }
            val contact = androidx.compose.runtime.produceState(
                initialValue = cachedContactEntry.second,
                record.peer,
            ) {
                value = if (cachedContactEntry.first) {
                    cachedContactEntry.second
                } else {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        Contacts.cache.findContactByRawNumber(appCtx, record.peer)
                    }
                }
            }.value
            val bmpAvatar = androidx.compose.runtime.produceState(
                initialValue = Contacts.peekAvatar(contact?.iconUri),
                contact?.id,
                contact?.iconUri,
            ) {
                val uri = contact?.iconUri
                if (uri == null) {
                    value = null
                } else {
                    val hit = Contacts.peekAvatar(uri)
                    value = hit ?: kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        contact.loadAvatar(appCtx)
                    }
                }
            }.value

            Row(
                modifier = M.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Circular Avatar (contact photo or monogram/icon in soft tonal circle with status border)
                Box(
                    modifier = M
                        .size(AvatarSize)
                        .clip(CircleShape)
                        .background(
                            when {
                                bmpAvatar != null -> Color.Transparent
                                isBlocked -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                                else -> C.success.copy(alpha = 0.14f)
                            }
                        )
                        .border(1.5.dp, statusBorderColor.copy(alpha = 0.75f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (bmpAvatar != null) {
                        ComposeImage(
                            bitmap = bmpAvatar.asImageBitmap(),
                            contentDescription = contact?.name ?: record.peer,
                            contentScale = ContentScale.Crop,
                            modifier = M.fillMaxSize(),
                        )
                    } else {
                        val monogram = (contact?.name?.takeIf { it.isNotBlank() }
                            ?: record.cnap?.takeIf { it.isNotBlank() })
                            ?.trim()
                            ?.firstOrNull()
                            ?.takeIf { it.isLetter() }
                            ?.uppercaseChar()
                            ?.toString()
                        val tintColor = if (isBlocked) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            C.success
                        }
                        if (monogram != null) {
                            Text(
                                text = monogram,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tintColor,
                            )
                        } else {
                            Icon(
                                imageVector = if (isBlocked) Icons.Rounded.GppBad else Icons.Rounded.Person,
                                contentDescription = null,
                                tint = tintColor,
                                modifier = M.size(20.dp),
                            )
                        }
                    }
                }

                // Right column: Row 1 (Title + SIM/Time/Unread), Row 2 (Geo|Carrier), Row 3 (Status pill + Report/Test)
                Column(
                    modifier = M.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // Row 1: Rule indicator / Contact Name or Peer (+ CNAP) / SIM + Time + Unread dot
                    Row(
                        modifier = M.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (indicators.isNotEmpty()) {
                            IndicatorIcons(indicators)
                        }

                        val displayTitle = buildString {
                            append(contact?.name ?: record.peer)
                            if (!record.cnap.isNullOrEmpty()) {
                                append(" (").append(record.cnap).append(")")
                            }
                        }
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = if (record.expanded) Int.MAX_VALUE else 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = M.weight(1f),
                        )

                        RowVCenterSpaced(4) {
                            if ((simCount >= 2 || forceShowSIM.value) && record.simSlot != null) {
                                SimCardIcon(record.simSlot)
                            }
                            val defaultTimeColor = MaterialTheme.colorScheme.onSurfaceVariant
                            val formattedTimeColor = if (timeColors.isNullOrEmpty()) {
                                defaultTimeColor
                            } else {
                                timeColor(record.time, timeColors) ?: defaultTimeColor
                            }
                            Text(
                                text = formatTime(ctx, record.time),
                                style = MaterialTheme.typography.labelMedium,
                                color = formattedTimeColor,
                                lineHeight = 14.sp,
                                textAlign = TextAlign.End,
                            )
                            if (!record.read) {
                                Box(
                                    modifier = M
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.error)
                                )
                            }
                        }
                    }

                    // Row 2: Geolocation | Carrier (when enabled)
                    val showGeo = showHistoryGeoLocation.value
                    val showCarrier = showHistoryCarrier.value
                    val geoCarrierLabel = androidx.compose.runtime.produceState(
                        initialValue = "",
                        record.peer,
                        showGeo,
                        showCarrier,
                    ) {
                        value = if (!showGeo && !showCarrier) {
                            ""
                        } else {
                            val ioCtx = ctx.applicationContext
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                listOfNotNull(
                                    if (showGeo) {
                                        Util.numberGeoLocation(ioCtx, record.peer)?.takeIf { it.isNotBlank() }
                                    } else null,
                                    if (showCarrier) {
                                        Util.numberCarrier(ioCtx, record.peer)?.takeIf { it.isNotBlank() }
                                    } else null,
                                ).joinToString(" | ")
                            }
                        }
                    }.value
                    if (geoCarrierLabel.isNotEmpty()) {
                        Text(
                            text = geoCarrierLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (record.expanded) 2 else 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Row 3: Status pill (screening log trigger when expanded) + reporting indicator/button + test badge
                    Row(
                        modifier = M.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val pillBg = if (isBlocked) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            C.success.copy(alpha = 0.14f)
                        }
                        val pillContentColor = if (isBlocked) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            C.success
                        }
                        val pillBorderColor = if (isBlocked) {
                            MaterialTheme.colorScheme.error.copy(alpha = if (record.expanded) 0.55f else 0.30f)
                        } else {
                            C.success.copy(alpha = if (record.expanded) 0.55f else 0.30f)
                        }

                        Box(modifier = M.weight(1f)) {
                            if (record.expanded) {
                                val screeningLogTrigger = remember { mutableStateOf(false) }

                                PopupDialog(
                                    trigger = screeningLogTrigger,
                                    popupSize = PopupSize(
                                        maxWidthPercentage = 0.9f,
                                        minWidthDp = 320,
                                        maxWidthDp = 1200,
                                    ),
                                ) {
                                    val fullLog by produceState<String?>(
                                        initialValue = record.fullScreeningLog,
                                        record.id,
                                        record.fullScreeningLog,
                                        forType,
                                    ) {
                                        if (value == null) {
                                            value = withContext(Dispatchers.IO) {
                                                val table = if (forType == Def.ForNumber) CallTable() else SmsTable()
                                                table.getFullScreeningLog(appCtx, record.id)
                                            }
                                        }
                                    }
                                    val annotatedLog = remember(fullLog) {
                                        try {
                                            val t = PermissiveJson.decodeFromString<MarkupText>(
                                                fullLog ?: ""
                                            )
                                            t.toAnnotatedString()
                                        } catch (_: Exception) {
                                            AnnotatedString("")
                                        }
                                    }
                                    Text(
                                        text = annotatedLog,
                                        inlineContent = priorityInlineMap(),
                                    )
                                }

                                Surface(
                                    onClick = { screeningLogTrigger.value = true },
                                    shape = RoundedCornerShape(10.dp),
                                    color = pillBg,
                                    contentColor = pillContentColor,
                                    border = BorderStroke(0.75.dp, pillBorderColor),
                                ) {
                                    RowVCenterSpaced(
                                        space = 4,
                                        modifier = M.padding(horizontal = 8.dp, vertical = 4.dp),
                                    ) {
                                        if (record.anythingWrongScreening) {
                                            ResIcon16(R.drawable.ic_exclamation, color = C.warning)
                                        }
                                        Box(modifier = M.weight(1f, fill = false)) {
                                            r.ResultReason(true)
                                        }
                                        ResIcon(
                                            iconId = R.drawable.ic_log,
                                            color = pillContentColor.copy(alpha = 0.8f),
                                            modifier = M.size(14.dp),
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = pillBg,
                                    contentColor = pillContentColor,
                                    border = BorderStroke(0.5.dp, pillBorderColor),
                                ) {
                                    RowVCenterSpaced(
                                        space = 4,
                                        modifier = M.padding(horizontal = 8.dp, vertical = 3.dp),
                                    ) {
                                        if (record.anythingWrongScreening) {
                                            ResIcon16(R.drawable.ic_exclamation, color = C.warning)
                                        }
                                        r.ResultReason(false)
                                    }
                                }
                            }
                        }

                        // Auto/Manual Report Log
                        if (record.autoReportingLog != null) {
                            val reportLogTrigger = remember { mutableStateOf(false) }
                            val iconColor = if (record.anythingWrongReporting) C.warning else C.success

                            if (record.expanded) {
                                PopupDialog(
                                    trigger = reportLogTrigger,
                                    popupSize = PopupSize(
                                        maxWidthPercentage = 0.9f,
                                        minWidthDp = 320,
                                        maxWidthDp = 1200,
                                    ),
                                ) {
                                    val annotatedLog = remember(record.autoReportingLog) {
                                        try {
                                            val t = PermissiveJson.decodeFromString<MarkupText>(
                                                record.autoReportingLog
                                            )
                                            t.toAnnotatedString()
                                        } catch (_: Exception) {
                                            AnnotatedString("")
                                        }
                                    }
                                    Text(text = annotatedLog)
                                }

                                Surface(
                                    onClick = { reportLogTrigger.value = true },
                                    shape = RoundedCornerShape(10.dp),
                                    color = iconColor.copy(alpha = 0.14f),
                                    border = BorderStroke(0.5.dp, iconColor.copy(alpha = 0.5f)),
                                ) {
                                    Box(modifier = M.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                        ResIcon18(
                                            iconId = R.drawable.ic_upload_to_cloud,
                                            color = iconColor,
                                        )
                                    }
                                }
                            } else {
                                ResIcon18(
                                    iconId = R.drawable.ic_upload_to_cloud,
                                    color = iconColor,
                                )
                            }
                        }

                        // Test Tube indicator
                        if (record.isTest) {
                            ResIcon16(
                                iconId = R.drawable.ic_tube,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            // Report Number / SMS Content
            r.ExpandedContent(forType, record)
        }
    }
}