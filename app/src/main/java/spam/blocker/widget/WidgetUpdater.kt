package spam.blocker.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

object WidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    internal val snapshotVersion = MutableStateFlow(0L)

    suspend fun refreshAllNow(ctx: Context) {
        val appCtx = ctx.applicationContext
        snapshotVersion.value += 1L
        runCatching { ProtectionToggleWidget().updateAll(appCtx) }
        runCatching { StatsSummaryWidget().updateAll(appCtx) }
        runCatching { RecentBlockedWidget().updateAll(appCtx) }
    }

    fun refreshAll(ctx: Context) {
        val appCtx = ctx.applicationContext
        scope.launch {
            refreshAllNow(appCtx)
        }
    }

    fun refreshAllBlocking(ctx: Context) {
        val appCtx = ctx.applicationContext
        runBlocking {
            refreshAllNow(appCtx)
        }
    }
}
