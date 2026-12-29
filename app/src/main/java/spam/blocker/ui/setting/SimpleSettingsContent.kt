package spam.blocker.ui.setting

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Rule
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.PhoneDisabled
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.withContext
import spam.blocker.BuildConfig
import spam.blocker.Events
import spam.blocker.G
import spam.blocker.R
import spam.blocker.db.ContentRegexTable
import spam.blocker.db.NumberRegexTable
import spam.blocker.db.SpamTable
import spam.blocker.def.Def
import spam.blocker.def.Def.DEFAULT_HANG_UP_DELAY
import spam.blocker.domain.SettingsCategory
import spam.blocker.domain.SettingsMode
import spam.blocker.ui.M
import spam.blocker.ui.setting.misc.About
import spam.blocker.ui.setting.misc.EditThemeDialog
import spam.blocker.ui.setting.misc.ExportButton
import spam.blocker.ui.setting.misc.ImportButton
import spam.blocker.ui.setting.misc.LanguagePicker
import spam.blocker.ui.setting.quick.ConfigHangUp
import spam.blocker.ui.setting.quick.NotificationConfigDialog
import spam.blocker.ui.setting.quick.SpamDBDialog
import spam.blocker.ui.thenIf
import spam.blocker.ui.widgets.AnimatedVisibleV
import spam.blocker.ui.widgets.ColumnSpaced
import spam.blocker.ui.widgets.ComboBox
import spam.blocker.ui.widgets.DurationButton
import spam.blocker.ui.widgets.FlowRowSpaced
import spam.blocker.ui.widgets.GreyIcon20
import spam.blocker.ui.widgets.LabelItem
import spam.blocker.ui.widgets.NumberInputBox
import spam.blocker.ui.widgets.PluralStr
import spam.blocker.ui.widgets.PopupDialog
import spam.blocker.ui.widgets.RowVCenterSpaced
import spam.blocker.ui.widgets.Str
import spam.blocker.ui.widgets.StrokeButton
import spam.blocker.ui.widgets.SwitchBox
import spam.blocker.ui.widgets.TimeRangePicker
import spam.blocker.util.Permission
import spam.blocker.util.PermissionWrapper
import spam.blocker.util.TimeUtils.timeRangeStr
import spam.blocker.util.spf
import java.text.NumberFormat

@Composable
internal fun SettingsModeSwitcher(
    mode: SettingsMode,
    onModeChange: (SettingsMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = M
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ModePill(
                label = Str(R.string.settings_mode_simple),
                icon = Icons.Rounded.Shield,
                selected = mode == SettingsMode.SIMPLE,
                modifier = M.weight(1f),
                onClick = { onModeChange(SettingsMode.SIMPLE) },
            )
            ModePill(
                label = Str(R.string.settings_mode_expert),
                icon = Icons.Rounded.Tune,
                selected = mode == SettingsMode.EXPERT,
                modifier = M.weight(1f),
                onClick = { onModeChange(SettingsMode.EXPERT) },
            )
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        },
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = M
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.Check else icon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = M.size(16.dp),
            )
            Spacer(modifier = M.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun SimpleSettingsContent(
    presetSlot: @Composable () -> Unit,
    onSwitchToExpert: (SettingsCategory) -> Unit,
) {
    val ctx = LocalContext.current

    var refreshTick by remember { mutableIntStateOf(0) }
    var spamDbCount by remember { mutableIntStateOf(0) }
    var numberRuleCount by remember { mutableIntStateOf(0) }
    var contentRuleCount by remember { mutableIntStateOf(0) }

    Events.spamDbUpdated.Listen { refreshTick++ }
    Events.regexRuleUpdated.Listen { refreshTick++ }
    Events.configImported.Listen { refreshTick++ }

    LifecycleResumeEffect(Unit) {
        refreshTick++
        onPauseOrDispose { }
    }

    LaunchedEffect(refreshTick) {
        val appCtx = ctx.applicationContext
        val counts = withContext(IO) {
            Triple(
                SpamTable.count(appCtx),
                NumberRegexTable().count(appCtx),
                ContentRegexTable().count(appCtx),
            )
        }
        spamDbCount = counts.first
        numberRuleCount = counts.second
        contentRuleCount = counts.third
    }

    Column(
        modifier = M
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Protection & Channels
        SimpleProtectionCard()

        // 2. Quick Protection Presets integration slot (e.g. French ARCEP telemarketing card)
        presetSlot()

        // 3. Essential Filters
        SimpleSettingsCard(title = Str(R.string.settings_section_essentials)) {
            SimpleContactsRows()
            SimpleRowDivider()
            SimpleRepeatedCallRow()
            SimpleRowDivider()
            SimpleDialedRow()
            SimpleRowDivider()
            SimpleOffTimeRow()
            SimpleRowDivider()
            SimpleSpamDbRow(total = spamDbCount)
            SimpleRowDivider()
            SimpleCustomRulesRow(
                numberRuleCount = numberRuleCount,
                contentRuleCount = contentRuleCount,
                onManageClick = { onSwitchToExpert(SettingsCategory.RULES) },
            )
        }

        // 4. Calls & Alerts
        SimpleSettingsCard(title = Str(R.string.settings_section_calls_alerts)) {
            SimpleBlockTypeRow()
            SimpleRowDivider()
            SimpleNotificationRow()
        }

        // 5. App & Backup
        SimpleSettingsCard(title = Str(R.string.settings_section_app_data)) {
            SimpleAppearanceRow()
            SimpleRowDivider()
            SimpleLanguageRow()
            SimpleRowDivider()
            SimpleBackupRow()
            SimpleRowDivider()
            SimpleAboutRow()
        }

        // 6. Expert Mode opt-in footer card
        SimpleExpertModeCard(
            onEnableExpert = { onSwitchToExpert(SettingsCategory.ALL) },
        )

        Spacer(modifier = M.height(20.dp))
    }
}

@Composable
private fun SimpleSettingsCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = M.fillMaxWidth(),
    ) {
        Column(modifier = M.fillMaxWidth()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = M.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
            )
            Column(
                modifier = M
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                content()
            }
            Spacer(modifier = M.height(6.dp))
        }
    }
}

@Composable
private fun SimpleRowDivider() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        modifier = M.padding(vertical = 2.dp, horizontal = 4.dp),
    )
}

@Composable
private fun SimpleSettingRow(
    title: String,
    subtitle: String,
    iconVector: ImageVector? = null,
    iconRes: Int? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    iconBg: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
    indented: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = M
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .thenIf(onClick != null) { clickable { onClick?.invoke() } }
            .padding(
                start = if (indented) 24.dp else 4.dp,
                end = 4.dp,
                top = 10.dp,
                bottom = 10.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconVector != null || iconRes != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = iconBg,
                modifier = M.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (iconVector != null) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = M.size(18.dp),
                        )
                    } else if (iconRes != null) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = iconTint,
                            modifier = M.size(18.dp),
                        )
                    }
                }
            }
            Spacer(modifier = M.width(12.dp))
        }

        Column(
            modifier = M
                .weight(1f)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        RowVCenterSpaced(6) {
            trailing()
        }
    }
}

@Composable
private fun SimpleProtectionCard() {
    val ctx = LocalContext.current
    val isGloballyEnabled = G.globallyEnabled.value
    val isCallEnabled = G.callEnabled.value
    val isSmsEnabled = G.smsEnabled.value
    var isMmsEnabled by remember { mutableStateOf(ScreeningToggleController.isMmsEffectivelyEnabled(ctx)) }

    LifecycleResumeEffect(isSmsEnabled) {
        isMmsEnabled = ScreeningToggleController.isMmsEffectivelyEnabled(ctx)
        onPauseOrDispose { }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (isGloballyEnabled) 1.dp else 0.5.dp,
            color = if (isGloballyEnabled) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = M.fillMaxWidth(),
    ) {
        Column(
            modifier = M
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = M.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isGloballyEnabled) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    modifier = M.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_tile),
                            contentDescription = null,
                            tint = if (isGloballyEnabled) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = M.size(20.dp),
                        )
                    }
                }

                Spacer(modifier = M.width(12.dp))

                Column(
                    modifier = M
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = Str(
                            if (isGloballyEnabled) R.string.protection_active else R.string.protection_paused
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = Str(
                            if (isGloballyEnabled) R.string.protection_status_desc_on else R.string.protection_status_desc_off
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                SwitchBox(checked = isGloballyEnabled) { next ->
                    ScreeningToggleController.setGlobalEnabled(ctx, next)
                }
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )

            FlowRowSpaced(space = 8, vSpace = 6, modifier = M.fillMaxWidth()) {
                SimpleChannelChip(
                    selected = isCallEnabled,
                    enabled = true,
                    iconRes = R.drawable.ic_call,
                    label = Str(R.string.call),
                    onClick = { ScreeningToggleController.toggleCall(ctx, !isCallEnabled) },
                )
                SimpleChannelChip(
                    selected = isSmsEnabled,
                    enabled = true,
                    iconRes = R.drawable.ic_sms,
                    label = Str(R.string.sms),
                    onClick = {
                        ScreeningToggleController.toggleSms(ctx, !isSmsEnabled) {
                            isMmsEnabled = ScreeningToggleController.isMmsEffectivelyEnabled(ctx)
                        }
                    },
                )
                SimpleChannelChip(
                    selected = isMmsEnabled,
                    enabled = isSmsEnabled,
                    iconRes = R.drawable.ic_mms,
                    label = Str(R.string.mms),
                    onClick = {
                        ScreeningToggleController.toggleMms(ctx, !isMmsEnabled) {
                            isMmsEnabled = ScreeningToggleController.isMmsEffectivelyEnabled(ctx)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun SimpleChannelChip(
    selected: Boolean,
    enabled: Boolean,
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = M.size(FilterChipDefaults.IconSize),
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    )
}

@Composable
private fun SimpleContactsRows() {
    val ctx = LocalContext.current
    val spfContact = spf.Contact(ctx)

    var isEnabled by remember(Permission.contacts.isGranted) {
        mutableStateOf(spfContact.isEnabled && Permission.contacts.isGranted)
    }
    var isStrict by remember { mutableStateOf(spfContact.isStrict) }

    SimpleSettingRow(
        title = Str(R.string.settings_contacts_title),
        subtitle = Str(R.string.settings_contacts_desc),
        iconVector = Icons.Rounded.Contacts,
        iconTint = G.palette.success,
        iconBg = G.palette.success.copy(alpha = 0.14f),
    ) {
        SwitchBox(checked = isEnabled) { isTurningOn ->
            if (isTurningOn) {
                G.permissionChain.ask(
                    ctx,
                    listOf(PermissionWrapper(Permission.contacts))
                ) { granted ->
                    if (granted) {
                        spfContact.isEnabled = true
                        isEnabled = true
                    }
                }
            } else {
                spfContact.isEnabled = false
                isEnabled = false
            }
        }
    }

    AnimatedVisibleV(isEnabled) {
        SimpleSettingRow(
            title = Str(R.string.settings_block_unknown_title),
            subtitle = Str(R.string.settings_block_unknown_desc),
            iconVector = Icons.Rounded.PersonOff,
            iconTint = MaterialTheme.colorScheme.error,
            iconBg = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
            indented = true,
        ) {
            SwitchBox(checked = isStrict) { isTurningOn ->
                spfContact.isStrict = isTurningOn
                isStrict = isTurningOn
            }
        }
    }
}

@Composable
private fun SimpleRepeatedCallRow() {
    val ctx = LocalContext.current
    val C = G.palette
    val spfRepeated = spf.RepeatedCall(ctx)

    var isEnabled by remember(Permission.callLog.isGranted) {
        mutableStateOf(spfRepeated.isEnabled && Permission.callLog.isGranted)
    }
    var smsEnabled by remember(Permission.readSMS.isGranted) {
        mutableStateOf(spfRepeated.isSmsEnabled && Permission.readSMS.isGranted)
    }
    var times by remember { mutableIntStateOf(spfRepeated.times) }
    var inXMin by remember { mutableIntStateOf(spfRepeated.maxInterval) }

    val popupTrigger = rememberSaveable { mutableStateOf(false) }

    PopupDialog(trigger = popupTrigger) {
        ColumnSpaced(space = 10, modifier = M.widthIn(max = 280.dp)) {
            NumberInputBox(
                intValue = inXMin,
                onValueChange = { newValue, hasError ->
                    if (!hasError && newValue != null) {
                        inXMin = newValue
                        spfRepeated.maxInterval = newValue
                    }
                },
                labelId = R.string.max_interval_min,
                leadingIconId = R.drawable.ic_duration,
            )
            NumberInputBox(
                intValue = times,
                onValueChange = { newValue, hasError ->
                    if (!hasError && newValue != null) {
                        times = newValue
                        spfRepeated.times = newValue
                    }
                },
                labelId = R.string.repeat_times,
                leadingIconId = R.drawable.ic_repeat,
            )
            LabeledRow(R.string.include_sms) {
                SwitchBox(smsEnabled) { isTurningOn ->
                    if (isTurningOn) {
                        G.permissionChain.ask(
                            ctx,
                            listOf(PermissionWrapper(Permission.readSMS))
                        ) { granted ->
                            if (granted) {
                                spfRepeated.isSmsEnabled = true
                                smsEnabled = true
                            }
                        }
                    } else {
                        spfRepeated.isSmsEnabled = false
                        smsEnabled = false
                    }
                }
            }
        }
    }

    SimpleSettingRow(
        title = Str(R.string.settings_repeated_title),
        subtitle = Str(R.string.settings_repeated_desc),
        iconVector = Icons.Rounded.Repeat,
        onClick = if (isEnabled) { { popupTrigger.value = true } } else null,
    ) {
        if (isEnabled && Permission.callLog.isGranted) {
            val label = if (times == 1) {
                "$inXMin ${Str(R.string.min)}"
            } else {
                "$times / $inXMin ${Str(R.string.min)}"
            }
            StrokeButton(label = label, color = C.textGrey) {
                popupTrigger.value = true
            }
        }
        SwitchBox(checked = isEnabled) { isTurningOn ->
            if (isTurningOn) {
                G.permissionChain.ask(
                    ctx,
                    listOf(
                        PermissionWrapper(Permission.callLog),
                        PermissionWrapper(Permission.phoneState, isOptional = true),
                    )
                ) { granted ->
                    if (granted) {
                        spfRepeated.isEnabled = true
                        isEnabled = true
                    }
                }
            } else {
                spfRepeated.isEnabled = false
                isEnabled = false
            }
        }
    }
}

@Composable
private fun SimpleDialedRow() {
    val ctx = LocalContext.current
    val C = G.palette
    val spfDialed = spf.Dialed(ctx)

    var isEnabled by remember(Permission.callLog.isGranted) {
        mutableStateOf(spfDialed.isEnabled && Permission.callLog.isGranted)
    }
    var smsEnabled by remember(Permission.readSMS.isGranted) {
        mutableStateOf(spfDialed.isSmsEnabled && Permission.readSMS.isGranted)
    }
    var always by remember { mutableStateOf(spfDialed.always) }
    var inXDay by remember { mutableIntStateOf(spfDialed.days) }

    val popupTrigger = rememberSaveable { mutableStateOf(false) }

    PopupDialog(trigger = popupTrigger) {
        LabeledRow(R.string.time_range) {
            DurationButton(
                alwaysEnabled = always,
                alwaysLabelId = R.string.all_time,
                onEnableChange = { isOn ->
                    spfDialed.always = isOn
                    always = isOn
                },
                duration = inXDay,
                onDurationChange = { newValue, hasError ->
                    if (!hasError && newValue != null) {
                        inXDay = newValue
                        spfDialed.days = newValue
                    }
                },
                durationLabelId = R.string.within_days,
            )
        }
        LabeledRow(R.string.include_sms) {
            SwitchBox(smsEnabled) { isTurningOn ->
                if (isTurningOn) {
                    G.permissionChain.ask(
                        ctx,
                        listOf(PermissionWrapper(Permission.readSMS))
                    ) { granted ->
                        if (granted) {
                            spfDialed.isSmsEnabled = true
                            smsEnabled = true
                        }
                    }
                } else {
                    spfDialed.isSmsEnabled = false
                    smsEnabled = false
                }
            }
        }
    }

    SimpleSettingRow(
        title = Str(R.string.settings_dialed_title),
        subtitle = Str(R.string.settings_dialed_desc),
        iconRes = R.drawable.ic_call_out,
        onClick = if (isEnabled) { { popupTrigger.value = true } } else null,
    ) {
        if (isEnabled && Permission.callLog.isGranted) {
            val label = if (!always) PluralStr(inXDay, R.plurals.days) else Str(R.string.all_time)
            StrokeButton(label = label, color = C.textGrey) {
                popupTrigger.value = true
            }
        }
        SwitchBox(checked = isEnabled) { isTurningOn ->
            if (isTurningOn) {
                G.permissionChain.ask(
                    ctx,
                    listOf(
                        PermissionWrapper(Permission.callLog),
                        PermissionWrapper(Permission.phoneState, isOptional = true),
                    )
                ) { granted ->
                    if (granted) {
                        spfDialed.isEnabled = true
                        isEnabled = true
                    }
                }
            } else {
                spfDialed.isEnabled = false
                isEnabled = false
            }
        }
    }
}

@Composable
private fun SimpleOffTimeRow() {
    val ctx = LocalContext.current
    val C = G.palette
    val spfOffTime = spf.OffTime(ctx)

    var isEnabled by remember { mutableStateOf(spfOffTime.isEnabled) }
    var sHour by remember { mutableIntStateOf(spfOffTime.startHour) }
    var sMin by remember { mutableIntStateOf(spfOffTime.startMin) }
    var eHour by remember { mutableIntStateOf(spfOffTime.endHour) }
    var eMin by remember { mutableIntStateOf(spfOffTime.endMin) }

    val popupTrigger = rememberSaveable { mutableStateOf(false) }

    if (popupTrigger.value) {
        TimeRangePicker(
            trigger = popupTrigger,
            sHour, sMin, eHour, eMin,
        ) { sH, sM, eH, eM ->
            spfOffTime.startHour = sH
            spfOffTime.startMin = sM
            spfOffTime.endHour = eH
            spfOffTime.endMin = eM
            sHour = sH
            sMin = sM
            eHour = eH
            eMin = eM
        }
    }

    SimpleSettingRow(
        title = Str(R.string.settings_offtime_title),
        subtitle = Str(R.string.settings_offtime_desc),
        iconVector = Icons.Rounded.Bedtime,
        onClick = if (isEnabled) { { popupTrigger.value = true } } else null,
    ) {
        if (isEnabled) {
            StrokeButton(
                label = timeRangeStr(ctx, sHour, sMin, eHour, eMin),
                color = C.textGrey,
            ) {
                popupTrigger.value = true
            }
        }
        SwitchBox(checked = isEnabled) { isTurningOn ->
            spfOffTime.isEnabled = isTurningOn
            isEnabled = isTurningOn
        }
    }
}

@Composable
private fun SimpleSpamDbRow(total: Int) {
    val ctx = LocalContext.current
    val C = G.palette
    val spfSpamDb = spf.SpamDB(ctx)

    var isEnabled by remember { mutableStateOf(spfSpamDb.isEnabled) }
    val popupTrigger = rememberSaveable { mutableStateOf(false) }

    SpamDBDialog(
        trigger = popupTrigger,
        showPriority = false,
        initialTotal = total,
    )

    val formattedCount = remember(total) { NumberFormat.getInstance().format(total) }
    val subtitle = if (total > 0) {
        "${Str(R.string.settings_spamdb_desc)} · ${stringResource(R.string.settings_spamdb_count, formattedCount)}"
    } else {
        Str(R.string.settings_spamdb_desc)
    }

    SimpleSettingRow(
        title = Str(R.string.settings_spamdb_title),
        subtitle = subtitle,
        iconVector = Icons.Rounded.Block,
        iconTint = MaterialTheme.colorScheme.error,
        iconBg = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
        onClick = if (isEnabled) { { popupTrigger.value = true } } else null,
    ) {
        if (isEnabled) {
            StrokeButton(
                label = Str(R.string.settings_manage),
                color = C.error,
            ) {
                popupTrigger.value = true
            }
        }
        SwitchBox(checked = isEnabled) { isTurningOn ->
            spfSpamDb.isEnabled = isTurningOn
            isEnabled = isTurningOn
        }
    }
}

@Composable
private fun SimpleCustomRulesRow(
    numberRuleCount: Int,
    contentRuleCount: Int,
    onManageClick: () -> Unit,
) {
    SimpleSettingRow(
        title = Str(R.string.settings_custom_rules_title),
        subtitle = stringResource(
            R.string.settings_custom_rules_summary,
            numberRuleCount,
            contentRuleCount,
        ),
        iconVector = Icons.AutoMirrored.Rounded.Rule,
        onClick = onManageClick,
    ) {
        StrokeButton(
            label = Str(R.string.settings_manage),
            color = G.palette.infoBlue,
        ) {
            onManageClick()
        }
    }
}

@Composable
private fun SimpleBlockTypeRow() {
    val ctx = LocalContext.current
    val C = G.palette
    val spfBlockType = spf.BlockType(ctx)

    val selected = remember { mutableIntStateOf(spfBlockType.type) }
    val labels = stringArrayResource(R.array.block_type_list)
    val options = remember(labels) {
        val icons = listOf(
            R.drawable.ic_call_blocked,
            R.drawable.ic_call_miss,
            R.drawable.ic_hang,
        )
        labels.mapIndexed { index, label ->
            LabelItem(
                label = label,
                leadingIcon = { GreyIcon20(icons[index]) },
                onClick = {
                    when (index) {
                        0, 1 -> {
                            spfBlockType.type = index
                            selected.intValue = index
                        }

                        2 -> {
                            G.permissionChain.ask(
                                ctx,
                                listOf(
                                    PermissionWrapper(Permission.phoneState),
                                    PermissionWrapper(Permission.callLog),
                                    PermissionWrapper(Permission.answerCalls),
                                )
                            ) { granted ->
                                if (granted) {
                                    spfBlockType.type = index
                                    selected.intValue = index
                                } else {
                                    selected.intValue = spfBlockType.type
                                }
                            }
                        }
                    }
                }
            )
        }
    }

    SimpleSettingRow(
        title = Str(R.string.settings_block_type_title),
        subtitle = Str(R.string.settings_block_type_desc),
        iconVector = Icons.Rounded.PhoneDisabled,
    ) {
        if (selected.intValue == Def.BLOCK_TYPE_ANSWER_AND_HANGUP) {
            val delay = remember {
                mutableIntStateOf(spfBlockType.delay.toIntOrNull() ?: DEFAULT_HANG_UP_DELAY)
            }
            LaunchedEffect(delay.intValue) {
                spfBlockType.delay = delay.intValue.toString()
            }
            val delayPopupTrigger = rememberSaveable { mutableStateOf(false) }
            ConfigHangUp(delayPopupTrigger, delay)

            StrokeButton(
                label = "${delay.intValue} ${Str(R.string.seconds_short)}",
                color = C.textGrey,
            ) {
                delayPopupTrigger.value = true
            }
        }
        ComboBox(options, selected.intValue)
    }
}

@Composable
private fun SimpleNotificationRow() {
    val configTrigger = rememberSaveable { mutableStateOf(false) }
    NotificationConfigDialog(trigger = configTrigger)

    SimpleSettingRow(
        title = Str(R.string.settings_notifications_title),
        subtitle = Str(R.string.settings_notifications_desc),
        iconVector = Icons.Rounded.Notifications,
        onClick = { configTrigger.value = true },
    ) {
        StrokeButton(
            label = Str(R.string.settings_configure),
            color = G.palette.infoBlue,
        ) {
            configTrigger.value = true
        }
    }
}

@Composable
private fun SimpleAppearanceRow() {
    val themeTrigger = rememberSaveable { mutableStateOf(false) }
    EditThemeDialog(themeTrigger)

    SimpleSettingRow(
        title = Str(R.string.theme),
        subtitle = Str(R.string.settings_appearance_desc),
        iconVector = Icons.Rounded.Palette,
        iconTint = MaterialTheme.colorScheme.tertiary,
        iconBg = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
        onClick = { themeTrigger.value = true },
    ) {
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = M.size(20.dp),
        )
    }
}

@Composable
private fun SimpleLanguageRow() {
    SimpleSettingRow(
        title = Str(R.string.language),
        subtitle = Str(R.string.settings_language_desc),
        iconVector = Icons.Rounded.Translate,
    ) {
        LanguagePicker()
    }
}

@Composable
private fun SimpleBackupRow() {
    Column(
        modifier = M
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = M.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                modifier = M.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Backup,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = M.size(18.dp),
                    )
                }
            }
            Spacer(modifier = M.width(12.dp))
            Column(
                modifier = M.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = Str(R.string.backup),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = Str(R.string.settings_backup_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        FlowRowSpaced(
            space = 8,
            vSpace = 8,
            modifier = M.padding(start = 46.dp),
        ) {
            ExportButton()
            ImportButton()
        }
    }
}

@Composable
private fun SimpleAboutRow() {
    SimpleSettingRow(
        title = Str(R.string.about),
        subtitle = "v${BuildConfig.VERSION_NAME} · ${Str(R.string.settings_about_desc)}",
        iconVector = Icons.Rounded.Info,
    ) {
        About()
    }
}

@Composable
private fun SimpleExpertModeCard(
    onEnableExpert: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.38f),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = M
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onEnableExpert),
    ) {
        Row(
            modifier = M
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = M.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = M.size(20.dp),
                    )
                }
            }
            Spacer(modifier = M.width(12.dp))
            Column(
                modifier = M
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = Str(R.string.settings_expert_card_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = Str(R.string.settings_expert_card_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            SwitchBox(checked = false) { checked ->
                if (checked) {
                    onEnableExpert()
                }
            }
        }
    }
}
