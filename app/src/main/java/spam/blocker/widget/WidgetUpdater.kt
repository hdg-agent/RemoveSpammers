package spam.blocker.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import spam.blocker.data.StatsRepository

object WidgetUpdater {
    private const val REFRESH_DEBOUNCE_MS = 120L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshLock = Any()
    private var pendingJob: Job? = null

    internal val snapshotVersion = MutableStateFlow(0L)

    suspend fun refreshAllNow(ctx: Context) {
        val appCtx = ctx.applicationContext
        StatsRepository.invalidateCache()
        snapshotVersion.update { it + 1L }
        coroutineScope {
            launch { runCatching { ProtectionToggleWidget().updateAll(appCtx) } }
            launch { runCatching { StatsSummaryWidget().updateAll(appCtx) } }
            launch { runCatching { RecentBlockedWidget().updateAll(appCtx) } }
        }
    }

    fun refreshAll(ctx: Context) {
        val appCtx = ctx.applicationContext
        synchronized(refreshLock) {
            pendingJob?.cancel()
            pendingJob = scope.launch {
                delay(REFRESH_DEBOUNCE_MS)
                refreshAllNow(appCtx)
            }
        }
    }
}
