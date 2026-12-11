package spam.blocker.ui.setting

import android.content.Context
import spam.blocker.G
import spam.blocker.util.Permission
import spam.blocker.util.PermissionWrapper
import spam.blocker.util.spf
import spam.blocker.widget.WidgetUpdater

object ScreeningToggleController {

    fun isMmsEffectivelyEnabled(ctx: Context): Boolean {
        return G.smsEnabled.value &&
            spf.Global(ctx).isMmsEnabled &&
            Permission.receiveMMS.isGranted &&
            Permission.readSMS.isGranted
    }

    fun setGlobalEnabled(ctx: Context, enabled: Boolean) {
        spf.Global(ctx).isGloballyEnabled = enabled
        G.globallyEnabled.value = enabled
        WidgetUpdater.refreshAll(ctx)
    }

    fun toggleCall(ctx: Context, targetEnabled: Boolean) {
        val spfGlobal = spf.Global(ctx)
        if (targetEnabled) {
            G.permissionChain.ask(
                ctx,
                listOf(PermissionWrapper(Permission.callScreening)),
            ) { granted ->
                if (granted) {
                    spfGlobal.isCallEnabled = true
                    G.callEnabled.value = true
                    WidgetUpdater.refreshAll(ctx)
                }
            }
        } else {
            spfGlobal.isCallEnabled = false
            G.callEnabled.value = false
            WidgetUpdater.refreshAll(ctx)
        }
    }

    fun toggleSms(ctx: Context, targetEnabled: Boolean, onChanged: () -> Unit = {}) {
        val spfGlobal = spf.Global(ctx)
        if (targetEnabled) {
            G.permissionChain.ask(
                ctx,
                listOf(
                    PermissionWrapper(Permission.receiveSMS),
                    // isOptional because some users prefer "Optimized" over "Unrestricted"
                    PermissionWrapper(Permission.batteryUnRestricted, isOptional = true),
                ),
            ) { granted ->
                if (granted) {
                    spfGlobal.isSmsEnabled = true
                    G.smsEnabled.value = true
                    onChanged()
                    WidgetUpdater.refreshAll(ctx)
                }
            }
        } else {
            spfGlobal.isSmsEnabled = false
            G.smsEnabled.value = false
            onChanged()
            WidgetUpdater.refreshAll(ctx)
        }
    }

    fun toggleMms(ctx: Context, targetEnabled: Boolean, onChanged: () -> Unit = {}) {
        val spfGlobal = spf.Global(ctx)
        if (targetEnabled) {
            G.permissionChain.ask(
                ctx,
                listOf(
                    PermissionWrapper(Permission.receiveMMS),
                    PermissionWrapper(Permission.readSMS),
                    PermissionWrapper(Permission.batteryUnRestricted, isOptional = true),
                ),
            ) { granted ->
                if (granted) {
                    spfGlobal.isMmsEnabled = true
                    onChanged()
                    WidgetUpdater.refreshAll(ctx)
                }
            }
        } else {
            spfGlobal.isMmsEnabled = false
            onChanged()
            WidgetUpdater.refreshAll(ctx)
        }
    }
}
