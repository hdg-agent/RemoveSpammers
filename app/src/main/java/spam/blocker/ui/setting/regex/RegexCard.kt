package spam.blocker.ui.setting.regex

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import spam.blocker.G
import spam.blocker.R
import spam.blocker.db.RegexRule
import spam.blocker.def.Def
import spam.blocker.def.Def.ForNumber
import spam.blocker.def.Def.ForSms
import spam.blocker.ui.M
import spam.blocker.ui.setting.quick.ChannelIcons
import spam.blocker.ui.setting.regex.RegexMode.ModeType
import spam.blocker.ui.setting.regex.RegexMode.regexModeInlineMap
import spam.blocker.ui.widgets.GreyIcon16
import spam.blocker.ui.widgets.GreyIcon20
import spam.blocker.ui.widgets.OutlineCard
import spam.blocker.ui.widgets.ResIcon
import spam.blocker.ui.widgets.RowVCenterSpaced
import spam.blocker.ui.widgets.SimCardIcon
import spam.blocker.util.hasFlag
import spam.blocker.util.spf

@Composable
fun RegexCard(
    rule: RegexRule,
    forType: Int,
    modifier: Modifier = Modifier,
    containerBg: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
) {
    val C = G.palette
    val ctx = LocalContext.current
    val spf = spf.RegexOptions(ctx)

    OutlineCard(containerBg = containerBg, borderColor = borderColor) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Regex and Description
            Column(
                modifier = M
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                RowVCenterSpaced(4) {
                    if (rule.simSlot != null) {
                        SimCardIcon(rule.simSlot!!)
                    }
                    // Regex
                    Text(
                        text = rule.colorfulRegexStr(
                            ctx = ctx,
                            forType = forType,
                        ),
                        inlineContent = regexModeInlineMap(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        maxLines = spf.maxRegexRows,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Description
                if (rule.description.isNotEmpty()) {
                    Text(
                        text = rule.description,
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        maxLines = spf.maxDescRows,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Indicators
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // [Number, Message] [BlockType] [Call, SMS badge]
                RowVCenterSpaced(space = 6) {
                    if (forType == Def.ForQuickCopy) {
                        RowVCenterSpaced(space = 4) {
                            if (rule.flags.hasFlag(Def.FLAG_FOR_NUMBER))
                                GreyIcon16(iconId = R.drawable.ic_number_sign)
                            if (rule.flags.hasFlag(Def.FLAG_FOR_CONTENT))
                                GreyIcon16(iconId = R.drawable.ic_open_msg)
                        }
                    }
                    if (forType == Def.ForNumber && rule.isBlacklist && rule.isForCall()) {
                        when (rule.blockType) {
                            0 -> GreyIcon20(iconId = R.drawable.ic_call_blocked)
                            1 -> GreyIcon20(iconId = R.drawable.ic_call_miss)
                            2 -> GreyIcon20(iconId = R.drawable.ic_hang)
                        }
                    }
                    // [Call, SMS] grouped pill
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        RowVCenterSpaced(
                            space = 4,
                            modifier = M.padding(horizontal = 6.dp, vertical = 3.dp),
                        ) {
                            if (forType != Def.ForSms) {
                                ResIcon(
                                    iconId = R.drawable.ic_call,
                                    modifier = M.size(16.dp),
                                    color = if (rule.isForCall()) C.teal200 else C.disabled,
                                )
                            }
                            ResIcon(
                                iconId = R.drawable.ic_sms,
                                modifier = M.size(16.dp),
                                color = if (rule.isForSms()) C.teal200 else C.disabled,
                            )
                        }
                    }
                }

                // [NotifyType] [Priority badge]
                RowVCenterSpaced(space = 6) {
                    val forCNAP = forType == ForNumber && rule.patternModeType == ModeType.CallerName
                    val applyToSms = rule.isForSms()

                    val visible = when (forType) {
                        ForNumber -> rule.isBlacklist || (!forCNAP && applyToSms)
                        ForSms -> true
                        else -> false
                    }

                    if (visible) {
                        val ch = G.notificationChannels.find { it.channelId == rule.channel }
                        ChannelIcons(ch?.importance, ch?.mute)
                    }

                    // Priority pill badge
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = C.priority.copy(alpha = 0.12f),
                    ) {
                        RowVCenterSpaced(
                            space = 2,
                            modifier = M.padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            ResIcon(
                                iconId = R.drawable.ic_priority,
                                color = C.priority,
                                modifier = M.size(14.dp),
                            )
                            Text(
                                text = "${rule.priority}",
                                color = C.priority,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}
