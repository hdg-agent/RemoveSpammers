package spam.blocker.widget

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.TileService
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import spam.blocker.G
import spam.blocker.service.Tile
import spam.blocker.util.spf

class ToggleProtectionAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val appCtx = context.applicationContext
        val globalPrefs = spf.Global(appCtx)
        val nextEnabled = !globalPrefs.isGloballyEnabled
        globalPrefs.isGloballyEnabled = nextEnabled

        runCatching {
            withContext(Dispatchers.Main.immediate) {
                G.globallyEnabled.value = nextEnabled
            }
        }.onFailure {
            G.globallyEnabled.value = nextEnabled
        }

        runCatching {
            TileService.requestListeningState(
                appCtx,
                ComponentName(appCtx, Tile::class.java),
            )
        }

        WidgetUpdater.refreshAllNow(appCtx)
    }
}
