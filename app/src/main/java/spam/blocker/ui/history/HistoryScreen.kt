package spam.blocker.ui.history

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import spam.blocker.Events
import spam.blocker.G
import spam.blocker.R
import spam.blocker.db.HistoryRecord
import spam.blocker.db.SpamTable
import spam.blocker.def.Def
import spam.blocker.service.bot.InterceptCall
import spam.blocker.service.bot.InterceptSms
import spam.blocker.ui.M
import spam.blocker.ui.widgets.AnimatedVisibleV
import spam.blocker.ui.widgets.FabWrapper
import spam.blocker.ui.widgets.HtmlText
import spam.blocker.ui.widgets.PopupDialog
import spam.blocker.ui.widgets.RowVCenter
import spam.blocker.ui.widgets.RowVCenterSpaced
import spam.blocker.ui.widgets.SearchBox
import spam.blocker.ui.widgets.Str
import spam.blocker.ui.widgets.StrokeButton
import spam.blocker.util.LockedDebouncer
import spam.blocker.util.TimeUtils.FreshnessColor
import spam.blocker.util.Util
import spam.blocker.util.spf
import spam.blocker.widget.WidgetUpdater

object HistoryOptions {
    val showHistoryIndicator: MutableState<Boolean> = mutableStateOf(false)
    val showHistoryGeoLocation: MutableState<Boolean> = mutableStateOf(false)
    val showHistoryCarrier: MutableState<Boolean> = mutableStateOf(false)
    val forceShowSIM: MutableState<Boolean> = mutableStateOf(false)
    val showHistoryPassed: MutableState<Boolean> = mutableStateOf(false)
    val showHistoryBlocked: MutableState<Boolean> = mutableStateOf(false)
    val showHistoryTimeColor: MutableState<Boolean> = mutableStateOf(false)
    val historyTimeColors: SnapshotStateList<FreshnessColor> = mutableStateListOf()
}

@Composable
fun HistoryScreen(
    vm: HistoryViewModel,
) {
    val C = G.palette
    val ctx = LocalContext.current

    BackHandler(enabled = vm.multiSelect.value) {
        vm.clearSelection()
    }

    // Load history options
    LaunchedEffect(true) {
        val spf = spf.HistoryOptions(ctx)
        HistoryOptions.apply {
            showHistoryIndicator.value = spf.showIndicator
            showHistoryGeoLocation.value = spf.showGeoLocation
            showHistoryCarrier.value = spf.showCarrier
            forceShowSIM.value = spf.forceShowSim
            // these two are loaded at startup for calculating the unread count on bottom bar
//            showHistoryPassed.value = spf.showPassed
//            showHistoryBlocked.value = spf.showBlocked
            showHistoryTimeColor.value = spf.showTimeColor
            historyTimeColors.apply {
                clear()
                addAll(spf.loadTimeColors())
            }
        }
    }

    // Shared dialogs
    val optionsDialogTrigger = remember { mutableStateOf(false) }
    HistoryOptionsDialog(trigger = optionsDialogTrigger, vm = vm)

    val clearAllConfirm = remember { mutableStateOf(false) }
    PopupDialog(
        trigger = clearAllConfirm,
        buttons = {
            StrokeButton(label = Str(R.string.delete), color = C.error) {
                clearAllConfirm.value = false
                clearAllHistoryRecords(ctx, vm)
            }
        }
    ) {
        HtmlText(Str(R.string.confirm_delete_all_records))
    }

    val deleteSelectedConfirm = remember { mutableStateOf(false) }
    PopupDialog(
        trigger = deleteSelectedConfirm,
        buttons = {
            StrokeButton(label = Str(R.string.delete), color = C.error) {
                deleteSelectedConfirm.value = false
                deleteSelectedHistoryRecords(ctx, vm)
            }
        }
    ) {
        Text(stringResource(R.string.confirm_delete_selected_records, vm.selectedIds.size))
    }

    // Hide FAB on scrolling to the last item
    val listState = rememberLazyListState()
    val fabVisible by remember {
        derivedStateOf {
            val lastVisibleIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val lastItemIndex = listState.layoutInfo.totalItemsCount - 1
            lastVisibleIndex < lastItemIndex || listState.firstVisibleItemIndex == 0
        }
    }

    FabWrapper(
        fabRow = { positionModifier ->
            HistoryFabs(
                visible = fabVisible && vm.records.isNotEmpty(),
                vm = vm,
                modifier = positionModifier,
            )
        }
    ) {
        Column(
            modifier = M
                .fillMaxSize()
                .padding(horizontal = 12.dp)
        ) {
            // Header: Normal mode vs Multi-select contextual action bar (WindowInsets zeroed)
            AnimatedContent(
                targetState = vm.multiSelect.value,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "history_header_mode",
            ) { isMultiSelect ->
                if (isMultiSelect) {
                    val selectedIds = vm.selectedIds.toSet()
                    val selectedRecords = vm.records.filter { it.id in selectedIds }
                    val selectedNumbers = selectedRecords.map { it.peer }.distinct()

                    val reportAvailable = androidx.compose.runtime.produceState(
                        initialValue = false,
                        vm.forType,
                        vm.multiSelect.value,
                    ) {
                        val appCtx = ctx.applicationContext
                        value = if (!Util.hasInternetPermission(appCtx)) {
                            false
                        } else {
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                G.apiReportVM.table.listAll(appCtx).any {
                                    it.enabled && when (vm.forType) {
                                        Def.ForNumber -> it.actions.firstOrNull() is InterceptCall
                                        else -> it.actions.firstOrNull() is InterceptSms
                                    }
                                }
                            }
                        }
                    }.value
                    val reportTrigger = remember { mutableStateOf(false) }
                    var reportRecords by remember { mutableStateOf<List<HistoryRecord>>(emptyList()) }
                    if (reportRecords.isNotEmpty()) {
                        BatchReportSpamDialog(
                            trigger = reportTrigger,
                            forType = vm.forType,
                            records = reportRecords,
                        )
                    }

                    var dbRevision by remember { mutableIntStateOf(0) }
                    Events.spamDbUpdated.Listen { dbRevision++ }
                    val allInDb = androidx.compose.runtime.produceState(
                        initialValue = false,
                        selectedNumbers,
                        dbRevision,
                    ) {
                        value = if (selectedNumbers.isEmpty()) {
                            false
                        } else {
                            val appCtx = ctx.applicationContext
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                selectedNumbers.all {
                                    SpamTable.findByNumber(appCtx, it) != null
                                }
                            }
                        }
                    }.value

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = M
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                            .padding(vertical = 6.dp),
                    ) {
                        RowVCenter(
                            modifier = M
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .padding(horizontal = 4.dp),
                        ) {
                            IconButton(onClick = { vm.clearSelection() }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = Str(R.string.cancel),
                                )
                            }

                            Text(
                                text = stringResource(R.string.selected_count_short, vm.selectedIds.size),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = M.weight(1f),
                            )

                            if (reportAvailable) {
                                IconButton(
                                    enabled = selectedRecords.isNotEmpty(),
                                    onClick = {
                                        if (selectedRecords.isNotEmpty()) {
                                            reportRecords = selectedRecords.toList()
                                            reportTrigger.value = true
                                        }
                                    }
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_upload_to_cloud),
                                        contentDescription = Str(
                                            if (vm.forType == Def.ForNumber) R.string.report_number
                                            else R.string.report_sms
                                        ),
                                        modifier = M.size(22.dp),
                                    )
                                }
                            }

                            IconButton(
                                enabled = selectedNumbers.isNotEmpty(),
                                onClick = {
                                    if (selectedNumbers.isNotEmpty()) {
                                        val numbersSnapshot = selectedNumbers.toList()
                                        val removeExisting = allInDb
                                        val appCtx = ctx.applicationContext
                                        vm.launchInViewModel {
                                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                numbersSnapshot.forEach { number ->
                                                    val existing = SpamTable.findByNumber(appCtx, number)
                                                    if (removeExisting) {
                                                        if (existing != null) SpamTable.deleteById(appCtx, existing.id)
                                                    } else if (existing == null) {
                                                        SpamTable.add(appCtx, number)
                                                    }
                                                }
                                            }
                                            dbRevision++
                                            Events.spamDbUpdated.fire()
                                            WidgetUpdater.refreshAll(appCtx)
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (allInDb) R.drawable.ic_db_delete else R.drawable.ic_db_add
                                    ),
                                    contentDescription = Str(
                                        if (allInDb) R.string.remove_from_db else R.string.add_to_db
                                    ),
                                    tint = if (allInDb) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        LocalContentColor.current
                                    },
                                    modifier = M.size(22.dp),
                                )
                            }

                            IconButton(
                                enabled = vm.selectedIds.isNotEmpty(),
                                onClick = {
                                    if (vm.selectedIds.isNotEmpty()) {
                                        deleteSelectedConfirm.value = true
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = Str(R.string.delete),
                                    tint = if (vm.selectedIds.isNotEmpty()) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        LocalContentColor.current.copy(alpha = 0.38f)
                                    },
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        color = Color.Transparent,
                        modifier = M
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                            .padding(top = 6.dp, bottom = 2.dp),
                    ) {
                        RowVCenter(
                            modifier = M
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            RowVCenterSpaced(
                                space = 8,
                                modifier = M.weight(1f),
                            ) {
                                val titleId = if (vm.forType == Def.ForNumber) {
                                    R.string.tab_calls
                                } else {
                                    R.string.tab_sms
                                }
                                Text(
                                    text = Str(titleId),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )

                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        text = "${vm.records.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = M.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    if (vm.searchEnabled.value) {
                                        vm.searchEnabled.value = false
                                        if (vm.filter.value.isNotEmpty()) {
                                            vm.filter.value = ""
                                            vm.launchInViewModel {
                                                vm.reloadAsync(ctx)
                                            }
                                        }
                                    } else {
                                        vm.searchEnabled.value = true
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (vm.searchEnabled.value) {
                                        Icons.Rounded.Close
                                    } else {
                                        Icons.Rounded.Search
                                    },
                                    contentDescription = Str(
                                        if (vm.searchEnabled.value) R.string.cancel else R.string.search
                                    ),
                                    tint = if (vm.searchEnabled.value) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }

                            IconButton(
                                onClick = { optionsDialogTrigger.value = true }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = Str(R.string.setting),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            IconButton(
                                enabled = vm.records.isNotEmpty(),
                                onClick = { clearAllConfirm.value = true }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = Str(R.string.clear),
                                    tint = if (vm.records.isNotEmpty()) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Quick Filter Chip Row
            AnimatedVisibleV(!vm.multiSelect.value) {
                val isAll = HistoryOptions.showHistoryPassed.value && HistoryOptions.showHistoryBlocked.value
                val isBlockedOnly = HistoryOptions.showHistoryBlocked.value && !HistoryOptions.showHistoryPassed.value
                val isAllowedOnly = HistoryOptions.showHistoryPassed.value && !HistoryOptions.showHistoryBlocked.value

                fun applyFilter(showPassed: Boolean, showBlocked: Boolean) {
                    val historySpf = spf.HistoryOptions(ctx)
                    historySpf.showPassed = showPassed
                    historySpf.showBlocked = showBlocked
                    HistoryOptions.showHistoryPassed.value = showPassed
                    HistoryOptions.showHistoryBlocked.value = showBlocked
                }

                Row(
                    modifier = M
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = isAll,
                        onClick = { applyFilter(showPassed = true, showBlocked = true) },
                        label = { Text(Str(R.string.filter_all)) },
                        leadingIcon = if (isAll) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = M.size(FilterChipDefaults.IconSize),
                                )
                            }
                        } else null,
                    )

                    FilterChip(
                        selected = isBlockedOnly,
                        onClick = { applyFilter(showPassed = false, showBlocked = true) },
                        label = { Text(Str(R.string.filter_blocked)) },
                        leadingIcon = if (isBlockedOnly) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = M.size(FilterChipDefaults.IconSize),
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                    )

                    FilterChip(
                        selected = isAllowedOnly,
                        onClick = { applyFilter(showPassed = true, showBlocked = false) },
                        label = { Text(Str(R.string.filter_allowed)) },
                        leadingIcon = if (isAllowedOnly) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = M.size(FilterChipDefaults.IconSize),
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = C.success.copy(alpha = 0.16f),
                            selectedLabelColor = C.success,
                            selectedLeadingIconColor = C.success,
                        ),
                    )
                }
            }

            // Smooth SearchBox
            if (!vm.multiSelect.value) {
                // Use a Debouncer here as there could be LOTS of history records.
                val debouncer = remember { LockedDebouncer() }
                SearchBox(vm.searchEnabled, vm.filter) {
                    debouncer.debounce {
                        vm.reloadAsync(ctx)
                    }
                }
            }

            Box(modifier = M.weight(1f).fillMaxWidth()) {
                HistoryList(
                    lazyState = listState,
                    vm = vm,
                )
            }
        }
    }
}
