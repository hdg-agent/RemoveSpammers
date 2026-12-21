package spam.blocker.ui.history

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBoxValue.StartToEnd
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import spam.blocker.R
import spam.blocker.db.HistoryRecord
import spam.blocker.def.Def
import spam.blocker.ui.M
import spam.blocker.ui.history.HistoryOptions.historyTimeColors
import spam.blocker.ui.history.HistoryOptions.showHistoryIndicator
import spam.blocker.ui.history.HistoryOptions.showHistoryTimeColor
import spam.blocker.ui.widgets.BgLaunchApp
import spam.blocker.ui.widgets.LazyScrollbar
import spam.blocker.ui.widgets.LeftDeleteSwipeWrapper
import spam.blocker.ui.widgets.SnackBar
import spam.blocker.ui.widgets.Str
import spam.blocker.ui.widgets.SwipeInfo
import spam.blocker.util.Launcher
import spam.blocker.util.SimUtils
import spam.blocker.widget.WidgetUpdater


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryList(
    lazyState: LazyListState,
    vm: HistoryViewModel,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val undeleteLabel = Str(R.string.undelete)

    val simCount = remember {
        SimUtils.listSimCards(ctx).size
    }

    val showIndicator by remember(showHistoryIndicator.value) {
        mutableStateOf(showHistoryIndicator.value)
    }

    if (vm.records.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = M.size(80.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (vm.forType == Def.ForNumber) {
                                Icons.Rounded.VerifiedUser
                            } else {
                                Icons.Rounded.Sms
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = M.size(36.dp),
                        )
                    }
                }

                Text(
                    text = Str(
                        if (vm.forType == Def.ForNumber) R.string.empty_calls_title
                        else R.string.empty_sms_title
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = Str(
                        if (vm.forType == Def.ForNumber) R.string.empty_calls_desc
                        else R.string.empty_sms_desc
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        return
    }

    LazyScrollbar(state = lazyState, modifier = modifier) {
        IndicatorsWrapper(vm) { indicatorChecker, forceRefreshIndicators ->
            val indicatorDispatcher = remember { Dispatchers.IO.limitedParallelism(1) }
            LazyColumn(
                state = lazyState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 84.dp),
            ) {
                itemsIndexed(items = vm.records, key = { _, it -> it.id }) { _, record ->
                    val indicators = remember(showIndicator) { mutableStateOf(listOf<Indicator>()) }

                    if (showIndicator) {
                        LaunchedEffect(record.id, forceRefreshIndicators) {
                            indicators.value = withContext(indicatorDispatcher) {
                                indicatorChecker(
                                    record.peer,
                                    record.cnap,
                                    record.extraInfo,
                                    record.simSlot
                                )
                            }
                        }
                    }
                    HistoryContextMenuWrapper(vm, record) { contextMenuExpanded ->
                        key(vm.multiSelect.value) {
                            // Swipe <---->
                            LeftDeleteSwipeWrapper(
                                right = if (vm.multiSelect.value) null else SwipeInfo(
                                    veto = true,
                                    background = { BgLaunchApp(StartToEnd) },
                                    onSwipe = {
                                        val idx = vm.records.indexOfFirst { it.id == record.id }
                                        if (idx != -1) {
                                            val rec = vm.records[idx]

                                            // Navigate to the default app, open the conversation to this number.
                                            if (!rec.read) {
                                                vm.launchInViewModel {
                                                    vm.markAsReadAsync(ctx, rec.id)
                                                }
                                            }
                                            when (vm.forType) {
                                                Def.ForNumber -> Launcher.openCallConversation(
                                                    ctx,
                                                    rec.peer
                                                )

                                                Def.ForSms -> Launcher.openSMSConversation(ctx, rec.peer)
                                            }
                                        }
                                    }
                                ),
                                left = if (vm.multiSelect.value) null else SwipeInfo(
                                    onSwipe = {
                                        val idx = vm.records.indexOfFirst { it.id == record.id }
                                        if (idx != -1) {
                                            val rec = vm.records[idx]
                                            val appCtx = ctx.applicationContext
                                            val fullRecord = CompletableDeferred<HistoryRecord>()

                                            // 1. remove from ArrayList
                                            vm.records.removeAt(idx)

                                            // 2. load fullScreeningLog before deleting from db off main thread & refresh home screen widgets
                                            val deleteJob = vm.launchInViewModel {
                                                val restored = try {
                                                    withContext(Dispatchers.IO) {
                                                        val fullLog = rec.fullScreeningLog
                                                            ?: vm.table.getFullScreeningLog(appCtx, rec.id)
                                                        val recordWithLog = if (fullLog != null) {
                                                            rec.copy(fullScreeningLog = fullLog)
                                                        } else {
                                                            rec
                                                        }
                                                        vm.table.deleteById(appCtx, rec.id)
                                                        recordWithLog
                                                    }
                                                } catch (e: Throwable) {
                                                    if (!fullRecord.isCompleted) {
                                                        fullRecord.complete(rec)
                                                    }
                                                    throw e
                                                }
                                                fullRecord.complete(restored)
                                                WidgetUpdater.refreshAll(appCtx)
                                            }

                                            // 3. show snackbar with undo
                                            SnackBar.show(
                                                coroutineScope,
                                                rec.peer,
                                                undeleteLabel,
                                            ) {
                                                vm.launchInViewModel {
                                                    val restored = fullRecord.await()
                                                    vm.records.add(idx.coerceIn(0, vm.records.size), restored)
                                                    withContext(Dispatchers.IO) {
                                                        deleteJob.join()
                                                        vm.table.addWithId(appCtx, restored)
                                                    }
                                                    WidgetUpdater.refreshAll(appCtx)
                                                }
                                            }
                                        }
                                    },
                                )
                            ) {
                                HistoryCard(
                                    forType = vm.forType,
                                    record = if (vm.multiSelect.value && record.expanded) record.copy(expanded = false) else record,
                                    indicators = indicators.value,
                                    simCount = simCount,
                                    timeColors = if (showHistoryTimeColor.value) historyTimeColors else null,
                                    selected = record.id in vm.selectedIds,
                                    modifier = M.combinedClickable(
                                        onClick = {
                                            if (vm.multiSelect.value) {
                                                vm.toggleSelected(record.id)
                                            } else {
                                                vm.launchInViewModel {
                                                    vm.toggleExpandedAsync(ctx, record.id)
                                                }
                                            }
                                        },
                                        onLongClick = {
                                            if (vm.multiSelect.value)
                                                vm.toggleSelected(record.id)
                                            else
                                                contextMenuExpanded.value = true
                                        }
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
