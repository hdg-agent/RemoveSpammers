package spam.blocker.ui.history

import android.content.Context
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import spam.blocker.db.CallTable
import spam.blocker.db.HistoryRecord
import spam.blocker.db.HistoryTable
import spam.blocker.db.SmsTable
import spam.blocker.def.Def
import spam.blocker.ui.history.HistoryOptions.showHistoryBlocked
import spam.blocker.ui.history.HistoryOptions.showHistoryPassed
import spam.blocker.util.Contacts
import spam.blocker.util.FuzzyFilter
import java.util.concurrent.atomic.AtomicLong

/*
  To simplify the code, this view model is used in GlobalVariables instead of viewModel<...>().
 */
open class HistoryViewModel(
    val forType: Int,
    val table: HistoryTable,
) : ViewModel() {
    val records = mutableStateListOf<HistoryRecord>()
    val searchEnabled = mutableStateOf(false)
    val filter = mutableStateOf("")
    val multiSelect = mutableStateOf(false)
    val selectedIds = mutableStateListOf<Long>()
    val unreadCount by derivedStateOf { records.count { !it.read } }

    private val reloadGeneration = AtomicLong(0L)

    fun toggleSelected(id: Long) {
        if (!selectedIds.remove(id)) selectedIds.add(id)
    }

    fun clearSelection() {
        selectedIds.clear()
        multiSelect.value = false
    }

    fun deleteSelected(ctx: Context) {
        val ids = selectedIds.toList()
        if (ids.isNotEmpty()) {
            val idSet = ids.toHashSet()
            ids.chunked(500).forEach { batch ->
                table.deleteByIds(ctx, batch)
            }
            records.removeAll { it.id in idSet }
        }
        clearSelection()
    }

    suspend fun deleteSelectedAsync(ctx: Context) {
        val appCtx = ctx.applicationContext
        val ids = withContext(Dispatchers.Main.immediate) {
            val snapshot = selectedIds.toList()
            if (snapshot.isNotEmpty()) {
                val idSet = snapshot.toHashSet()
                records.removeAll { it.id in idSet }
            }
            clearSelection()
            snapshot
        }
        if (ids.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                ids.chunked(500).forEach { batch ->
                    table.deleteByIds(appCtx, batch)
                }
            }
        }
    }

    suspend fun clearAllAsync(ctx: Context) {
        val appCtx = ctx.applicationContext
        withContext(Dispatchers.Main.immediate) {
            records.clear()
            clearSelection()
        }
        withContext(Dispatchers.IO) {
            table.clearAll(appCtx)
        }
    }

    fun reload(ctx: Context) {
        val appCtx = ctx.applicationContext
        viewModelScope.launch {
            reloadAsync(appCtx)
        }
    }

    suspend fun reloadAsync(ctx: Context) {
        val generation = reloadGeneration.incrementAndGet()
        val appCtx = ctx.applicationContext
        val showPassed = showHistoryPassed.value
        val showBlocked = showHistoryBlocked.value
        val isSearching = searchEnabled.value
        val currentFilter = filter.value

        val loaded = withContext(Dispatchers.IO) {
            val textFilter = if (isSearching && currentFilter.isNotEmpty()) {
                FuzzyFilter(currentFilter)
            } else {
                null
            }
            table.listRecords(appCtx, withFullLog = false).filter { record ->
                matchesFilterAndVisibility(
                    ctx = appCtx,
                    record = record,
                    showPassed = showPassed,
                    showBlocked = showBlocked,
                    isSearching = isSearching,
                    filter = textFilter,
                )
            }
        }

        withContext(Dispatchers.Main.immediate) {
            if (reloadGeneration.get() != generation) return@withContext
            records.clear()
            records.addAll(loaded)
            val visibleIds = loaded.mapTo(HashSet(loaded.size)) { it.id }
            selectedIds.retainAll(visibleIds)
        }
    }

    fun isVisible(
        ctx: Context,
        record: HistoryRecord,

        // provide this param when calling this function repetitively (for better performance)
        filter: FuzzyFilter ?= null
    ) : Boolean {
        return matchesFilterAndVisibility(
            ctx = ctx,
            record = record,
            showPassed = showHistoryPassed.value,
            showBlocked = showHistoryBlocked.value,
            isSearching = searchEnabled.value,
            filter = filter,
        )
    }

    private fun matchesFilterAndVisibility(
        ctx: Context,
        record: HistoryRecord,
        showPassed: Boolean,
        showBlocked: Boolean,
        isSearching: Boolean,
        filter: FuzzyFilter?,
    ): Boolean {
        // 1. show or not
        val show = (showPassed && record.isNotBlocked()) || (showBlocked && record.isBlocked())
        if (!show)
            return false

        // 2. fuzzy filter by keywords
        return if (!isSearching) { // not filtering
            true
        } else {
            if (filter == null) {
                true
            } else {
                val contactName = Contacts.cache.findContactByRawNumber(ctx, record.peer)?.name ?: ""
                val allText = record.peer + contactName + (record.extraInfo ?: "") + record.reason
                filter.matches(text = allText)
            }
        }
    }

    fun updateRecord(recordId: Long, changes: HistoryRecord.() -> HistoryRecord) {
        val index = records.indexOfFirst { it.id == recordId }
        if (index != -1) {
            records[index] = records[index].let(changes)
        }
    }

    private fun markLoadedRecordsRead() {
        if (records.none { !it.read }) return
        val read = records.map { if (it.read) it else it.copy(read = true) }
        records.apply {
            clear()
            addAll(read)
        }
    }

    fun markAllAsRead(ctx: Context) {
        markLoadedRecordsRead()
        table.markAllAsRead(ctx)
    }

    suspend fun markAllAsReadAsync(ctx: Context) {
        val appCtx = ctx.applicationContext
        withContext(Dispatchers.Main.immediate) {
            markLoadedRecordsRead()
        }
        withContext(Dispatchers.IO) {
            table.markAllAsRead(appCtx)
        }
    }

    suspend fun markAsReadAsync(ctx: Context, recordId: Long) {
        val appCtx = ctx.applicationContext
        val changed = withContext(Dispatchers.Main.immediate) {
            val idx = records.indexOfFirst { it.id == recordId }
            if (idx != -1 && !records[idx].read) {
                records[idx] = records[idx].copy(read = true)
                true
            } else {
                false
            }
        }
        if (changed) {
            withContext(Dispatchers.IO) {
                table.markAsRead(appCtx, recordId)
            }
        }
    }

    suspend fun toggleExpandedAsync(ctx: Context, recordId: Long) {
        val appCtx = ctx.applicationContext
        val action = withContext(Dispatchers.Main.immediate) {
            val idx = records.indexOfFirst { it.id == recordId }
            if (idx == -1) {
                null
            } else {
                val current = records[idx]
                val nextExpanded = !current.expanded
                val needMarkRead = !current.read
                records[idx] = current.copy(
                    read = true,
                    expanded = nextExpanded,
                )
                needMarkRead to nextExpanded
            }
        } ?: return
        withContext(Dispatchers.IO) {
            if (action.first) {
                table.markAsRead(appCtx, recordId)
            }
            table.setExpanded(appCtx, recordId, action.second)
        }
    }

    fun launchInViewModel(block: suspend () -> Unit): Job {
        return viewModelScope.launch {
            block()
        }
    }
}

class CallViewModel : HistoryViewModel(Def.ForNumber, CallTable())

class SmsViewModel : HistoryViewModel(Def.ForSms, SmsTable())
