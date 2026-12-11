package spam.blocker.ui.setting

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import spam.blocker.G
import spam.blocker.R
import spam.blocker.def.Def
import spam.blocker.ui.M
import spam.blocker.ui.widgets.AnimatedVisibleV
import spam.blocker.ui.widgets.BalloonQuestionMark
import spam.blocker.ui.widgets.Button
import spam.blocker.ui.widgets.GreenDot
import spam.blocker.ui.widgets.HtmlText
import spam.blocker.ui.widgets.PopupDialog
import spam.blocker.ui.widgets.ResIcon
import spam.blocker.ui.widgets.ResImage
import spam.blocker.ui.widgets.RowVCenterSpaced
import spam.blocker.ui.widgets.Section
import spam.blocker.ui.widgets.Str
import spam.blocker.ui.widgets.StrokeButton
import spam.blocker.ui.widgets.SwitchBox
import spam.blocker.util.Util
import spam.blocker.util.Util.isDefaultSmsAppNotificationEnabled
import spam.blocker.util.spf

@Composable
fun GloballyEnabledSummaryIcons(
    mmsEnabled: Boolean
) {
    val C = G.palette
    ResImage(
        R.drawable.ic_call,
        if (G.callEnabled.value) C.teal200 else C.disabled,
        M.size(20.dp)
    )
    ResImage(
        R.drawable.ic_sms,
        if (G.smsEnabled.value) C.teal200 else C.disabled,
        M.size(20.dp)
    )
    if (G.smsEnabled.value) {
        ResImage(
            R.drawable.ic_mms,
            if (mmsEnabled) C.teal200 else C.disabled,
            M.size(20.dp)
        )
    }
}

@Composable
fun GloballyEnabled() {
    val ctx = LocalContext.current
    val C = G.palette
    val spfSections = spf.SettingSections(ctx)
    val spfGlobal = spf.Global(ctx)

    var collapsed by remember { mutableStateOf(spfGlobal.isCollapsed) }
    fun expand() {
        collapsed = false
        spfGlobal.isCollapsed = false
    }
    fun collapse() {
        collapsed = true
        spfGlobal.isCollapsed = true
    }
    fun toggleCollapse() {
        collapsed = !collapsed
        spfGlobal.isCollapsed = collapsed
    }

    var mmsEnabled by remember { mutableStateOf(ScreeningToggleController.isMmsEffectivelyEnabled(ctx)) }

    val doubleSmsWarningTrigger = remember { mutableStateOf(false) }

    if (doubleSmsWarningTrigger.value) {
        PopupDialog(
            trigger = doubleSmsWarningTrigger,
            icon = { ResIcon(R.drawable.ic_warning, color = Color.Unspecified) },
            buttons = {
                StrokeButton(label = Str(R.string.dismiss), color = C.warning) {
                    spfGlobal.isDoubleSMSWarningDismissed = true
                    doubleSmsWarningTrigger.value = false
                }
                Spacer(modifier = M.width(10.dp))
                StrokeButton(label = Str(R.string.open_settings), color = C.teal200) {
                    doubleSmsWarningTrigger.value = false
                    Util.openDefaultSmsAppNotificationSetting(ctx)
                }
            },
        ) {
            HtmlText(Str(R.string.warning_double_sms))
        }
    }
    // Show warnings `onResume`
    // - double sms notification
    LifecycleResumeEffect(G.smsEnabled.value) {
        mmsEnabled = ScreeningToggleController.isMmsEffectivelyEnabled(ctx)
        if (G.smsEnabled.value) {
            if (Build.VERSION.SDK_INT >= Def.ANDROID_13) {
                if (isDefaultSmsAppNotificationEnabled(ctx) && spfGlobal.isGloballyEnabled && spfGlobal.isSmsEnabled) {
                    if (!spfGlobal.isDoubleSMSWarningDismissed) {
                        doubleSmsWarningTrigger.value = true
                    }
                }
            }
        }
        onPauseOrDispose { }
    }

    Section(
        title = Str(R.string.screening),
        iconId = R.drawable.ic_tile,
        horizontalPadding = 8,
        isCollapsed = remember { mutableStateOf(spfSections.isScreeningSectionCollapsed) },
        onToggle = {
            spfSections.isScreeningSectionCollapsed = it
        },
        contentCollapsed = { GloballyEnabledSummary() }
    ) {
        Column {
            LabeledRow(
                R.string.enable,
                helpTooltip = Str(R.string.help_screening),
                isCollapsed = collapsed,
                toggleCollapse = {
                    toggleCollapse()
                },
                content = {
                    if (G.globallyEnabled.value) {
                        Button(
                            content = {
                                RowVCenterSpaced(4) {
                                    GloballyEnabledSummaryIcons(mmsEnabled)
                                }
                            }
                        ) {
                            toggleCollapse()
                        }
                    }
                    SwitchBox(G.globallyEnabled.value) { enabled ->
                        ScreeningToggleController.setGlobalEnabled(ctx, enabled)
                        if (enabled) {
                            if (!G.callEnabled.value && !G.smsEnabled.value) {
                                expand()
                            }
                        } else {
                            collapse()
                        }
                    }
                }
            )
            AnimatedVisibleV(!collapsed) {
                Column(modifier = M.padding(start = 16.dp)) {
                    LabeledRow(
                        labelId = R.string.call,
                    ) {
                        SwitchBox(checked = G.callEnabled.value, onCheckedChange = { isTurningOn ->
                            ScreeningToggleController.toggleCall(ctx, isTurningOn)
                        })
                    }

                    LabeledRow(
                        labelId = R.string.sms,
                        helpTooltip = Str(R.string.help_enable_for_sms).format(Str(R.string.warning_double_sms))
                    ) {
                        SwitchBox(checked = G.smsEnabled.value, onCheckedChange = { isTurningOn ->
                            ScreeningToggleController.toggleSms(ctx, isTurningOn) {
                                mmsEnabled = ScreeningToggleController.isMmsEffectivelyEnabled(ctx)
                            }
                        })
                    }

                    AnimatedVisibleV(G.smsEnabled.value) {
                        LabeledRow(
                            labelId = R.string.mms,
                            helpTooltip = Str(R.string.help_enable_for_mms),
                        ) {
                            SwitchBox(checked = mmsEnabled, onCheckedChange = { isTurningOn ->
                                ScreeningToggleController.toggleMms(ctx, isTurningOn) {
                                    mmsEnabled = ScreeningToggleController.isMmsEffectivelyEnabled(ctx)
                                }
                            })
                        }
                    }
                    SettingRow(
                        modifier = M.fillMaxWidth()
                    ) {
                        RowVCenterSpaced(
                            space = 4,
                            modifier = M.weight(1f),
                        ) {
                            Column(
                                modifier = M.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                SettingLabel(
                                    labelId = R.string.rcs,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = Str(R.string.rcs_unavailable_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                )
                            }
                            BalloonQuestionMark(Str(R.string.help_rcs_message))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GloballyEnabledSummary() {
    val ctx = LocalContext.current
    val C = G.palette
    G.globallyEnabled
    G.callEnabled
    G.smsEnabled

    val mmsEnabled = ScreeningToggleController.isMmsEffectivelyEnabled(ctx)
    if (G.globallyEnabled.value) {
        RowVCenterSpaced(4) {
            GreenDot()

            GloballyEnabledSummaryIcons(mmsEnabled)
        }
    } else {
        ResImage(
            R.drawable.ic_tile,
            C.disabled,
            M.size(20.dp)
        )
    }
}