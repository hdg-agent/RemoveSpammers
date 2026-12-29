package spam.blocker.ui.setting.preset

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import spam.blocker.Events
import spam.blocker.G
import spam.blocker.R
import spam.blocker.data.FrenchArcepPresetRepository
import spam.blocker.domain.ArcepCoverageReport
import spam.blocker.domain.ArcepPrefix
import spam.blocker.domain.ArcepPresetStatus
import spam.blocker.domain.ArcepTerritory
import spam.blocker.domain.FrenchArcepPreset
import spam.blocker.ui.M
import spam.blocker.ui.widgets.FlowRowSpaced
import spam.blocker.ui.widgets.PopupDialog
import spam.blocker.ui.widgets.PopupSize
import spam.blocker.ui.widgets.RowVCenterSpaced
import spam.blocker.ui.widgets.SnackBar
import spam.blocker.util.Util
import spam.blocker.util.spf

private fun territoryLabelRes(territory: ArcepTerritory): Int = when (territory) {
    ArcepTerritory.MAINLAND -> R.string.fr_arcep_section_mainland
    ArcepTerritory.GUADELOUPE_ST_MARTIN_ST_BARTHELEMY -> R.string.fr_arcep_section_guadeloupe
    ArcepTerritory.GUYANE -> R.string.fr_arcep_section_guyane
    ArcepTerritory.MARTINIQUE -> R.string.fr_arcep_section_martinique
    ArcepTerritory.REUNION_MAYOTTE -> R.string.fr_arcep_section_reunion_mayotte
}

/**
 * One-time opt-in Material 3 popup offered on startup when the user has not been prompted yet
 * and does not already cover all 22 official French ARCEP telemarketing prefixes.
 */
@Composable
fun FrenchArcepPromptDialog() {
    val ctx = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val trigger = remember { mutableStateOf(false) }
    var coverage by remember { mutableStateOf<ArcepCoverageReport?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val presetPrefs = spf.Presets(ctx)
        if (presetPrefs.hasPromptedFrenchArcep) {
            return@LaunchedEffect
        }
        // Let the work-profile warning take priority on first launch if applicable.
        val workProfileWarningPending =
            Util.isRunningInWorkProfile(ctx) && !spf.Global(ctx).hasPromptedForRunningInWorkProfile
        if (workProfileWarningPending) {
            return@LaunchedEffect
        }

        val loaded = withContext(Dispatchers.IO) {
            FrenchArcepPresetRepository.loadCoverage(ctx)
        }
        if (FrenchArcepPreset.shouldOfferOneTimePrompt(alreadyPrompted = false, coverage = loaded)) {
            coverage = loaded
            trigger.value = true
        } else if (loaded.isFullyCovered) {
            presetPrefs.hasPromptedFrenchArcep = true
        }
    }

    val currentCoverage = coverage ?: return

    val snackbarEnabled = stringResource(R.string.fr_arcep_snackbar_enabled)
    val snackbarCompleted = stringResource(R.string.fr_arcep_snackbar_completed)
    val dismissLabel = stringResource(R.string.dismiss)

    fun markPromptedAndClose() {
        spf.Presets(ctx).hasPromptedFrenchArcep = true
        trigger.value = false
    }

    PopupDialog(
        trigger = trigger,
        manuallyDismissable = !isBusy,
        onDismiss = {
            if (!isBusy) {
                spf.Presets(ctx).hasPromptedFrenchArcep = true
            }
        },
        popupSize = PopupSize(minWidthDp = 310, maxWidthDp = 500, maxWidthPercentage = 0.92f),
        contentGap = 12,
        title = {
            RowVCenterSpaced(10, modifier = M.fillMaxWidth()) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = M.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = M.size(20.dp),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.fr_arcep_prompt_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = M.weight(1f),
                )
            }
        },
        buttons = {
            TextButton(
                enabled = !isBusy,
                onClick = { markPromptedAndClose() },
            ) {
                Text(text = stringResource(R.string.fr_arcep_action_not_now))
            }
            Spacer(modifier = M.width(6.dp))
            Button(
                enabled = !isBusy,
                onClick = {
                    isBusy = true
                    coroutineScope.launch {
                        val wasPartial = currentCoverage.status == ArcepPresetStatus.PARTIAL
                        val changed = FrenchArcepPresetRepository.applyPreset(ctx)
                        spf.Presets(ctx).hasPromptedFrenchArcep = true
                        isBusy = false
                        trigger.value = false
                        if (changed > 0) {
                            SnackBar.show(
                                coroutine = coroutineScope,
                                content = if (wasPartial) snackbarCompleted else snackbarEnabled,
                                actionLabel = dismissLabel,
                                onAction = { SnackBar.dismiss() },
                            )
                        }
                    }
                },
            ) {
                Text(
                    text = stringResource(
                        if (currentCoverage.status == ArcepPresetStatus.PARTIAL) {
                            R.string.fr_arcep_action_complete
                        } else {
                            R.string.fr_arcep_action_activate
                        }
                    )
                )
            }
        },
    ) {
        Text(
            text = stringResource(R.string.fr_arcep_prompt_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = M.fillMaxWidth(),
        )

        if (currentCoverage.status == ArcepPresetStatus.PARTIAL) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                modifier = M.fillMaxWidth(),
            ) {
                Column(
                    modifier = M.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(
                            R.string.fr_arcep_prompt_partial_banner,
                            currentCoverage.coveredCount,
                            currentCoverage.totalCount,
                            currentCoverage.missingCount,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    FlowRowSpaced(space = 6, vSpace = 6, modifier = M.fillMaxWidth()) {
                        currentCoverage.missingPrefixes.forEach { prefix ->
                            PrefixChip(
                                prefix = prefix,
                                isCovered = false,
                            )
                        }
                    }
                }
            }
        } else {
            TerritoryPrefixOverview(
                coveredSet = emptySet(),
                showCheckmarks = false,
            )
        }

        InfoBanner(
            text = stringResource(R.string.fr_arcep_safe_note),
        )

        Text(
            text = stringResource(R.string.fr_arcep_decisions_footnote),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            modifier = M.fillMaxWidth(),
        )
    }
}

/**
 * Reusable Material 3 Settings card allowing the user to activate, inspect, complete
 * missing prefixes, or disable the French ARCEP telemarketing protection at any time.
 */
@Composable
fun FrenchArcepPresetCard(
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var refreshTick by remember { mutableIntStateOf(0) }
    var coverage by remember { mutableStateOf<ArcepCoverageReport?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    val detailTrigger = rememberSaveable { mutableStateOf(false) }

    Events.regexRuleUpdated.Listen { refreshTick++ }
    Events.configImported.Listen { refreshTick++ }

    LifecycleResumeEffect(Unit) {
        refreshTick++
        onPauseOrDispose { }
    }

    val ruleListSnapshot = G.NumberRuleVM.rules.toList()
    LaunchedEffect(refreshTick, ruleListSnapshot) {
        coverage = withContext(Dispatchers.IO) {
            FrenchArcepPresetRepository.loadCoverage(ctx)
        }
    }

    val currentCoverage = coverage
    val status = currentCoverage?.status ?: ArcepPresetStatus.NOT_ACTIVE

    val snackbarEnabled = stringResource(R.string.fr_arcep_snackbar_enabled)
    val snackbarCompleted = stringResource(R.string.fr_arcep_snackbar_completed)
    val dismissLabel = stringResource(R.string.dismiss)

    if (currentCoverage != null) {
        FrenchArcepPresetDialog(
            trigger = detailTrigger,
            coverage = currentCoverage,
            snackbarScope = coroutineScope,
            onChanged = { refreshTick++ },
        )
    }

    val iconContainerColor = when (status) {
        ArcepPresetStatus.ACTIVE -> MaterialTheme.colorScheme.primaryContainer
        ArcepPresetStatus.PARTIAL -> MaterialTheme.colorScheme.tertiaryContainer
        ArcepPresetStatus.NOT_ACTIVE -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val iconTintColor = when (status) {
        ArcepPresetStatus.ACTIVE -> MaterialTheme.colorScheme.onPrimaryContainer
        ArcepPresetStatus.PARTIAL -> MaterialTheme.colorScheme.onTertiaryContainer
        ArcepPresetStatus.NOT_ACTIVE -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val statusPillBg = when (status) {
        ArcepPresetStatus.ACTIVE -> MaterialTheme.colorScheme.primaryContainer
        ArcepPresetStatus.PARTIAL -> MaterialTheme.colorScheme.tertiaryContainer
        ArcepPresetStatus.NOT_ACTIVE -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val statusPillFg = when (status) {
        ArcepPresetStatus.ACTIVE -> MaterialTheme.colorScheme.onPrimaryContainer
        ArcepPresetStatus.PARTIAL -> MaterialTheme.colorScheme.onTertiaryContainer
        ArcepPresetStatus.NOT_ACTIVE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusLabel = when (status) {
        ArcepPresetStatus.ACTIVE -> stringResource(R.string.fr_arcep_status_active)
        ArcepPresetStatus.PARTIAL -> stringResource(R.string.fr_arcep_status_partial)
        ArcepPresetStatus.NOT_ACTIVE -> stringResource(R.string.fr_arcep_status_off)
    }

    val subtitle = when {
        currentCoverage == null || status == ArcepPresetStatus.NOT_ACTIVE ->
            stringResource(R.string.fr_arcep_card_subtitle_off)
        status == ArcepPresetStatus.PARTIAL ->
            stringResource(
                R.string.fr_arcep_card_subtitle_partial,
                currentCoverage.coveredCount,
                currentCoverage.totalCount,
                currentCoverage.missingCount,
            )
        else ->
            stringResource(R.string.fr_arcep_card_subtitle_active)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = currentCoverage != null) {
                detailTrigger.value = true
            },
    ) {
        Row(
            modifier = M
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = iconContainerColor,
                modifier = M.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (status == ArcepPresetStatus.ACTIVE) {
                            Icons.Rounded.VerifiedUser
                        } else {
                            Icons.Rounded.Shield
                        },
                        contentDescription = null,
                        tint = iconTintColor,
                        modifier = M.size(22.dp),
                    )
                }
            }

            Column(
                modifier = M.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.fr_arcep_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = M.weight(1f, fill = false),
                    )
                    Surface(
                        shape = CircleShape,
                        color = statusPillBg,
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = statusPillFg,
                            maxLines = 1,
                            modifier = M.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (currentCoverage != null && status != ArcepPresetStatus.ACTIVE) {
                FilledTonalButton(
                    enabled = !isBusy,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    onClick = {
                        isBusy = true
                        coroutineScope.launch {
                            val wasPartial = status == ArcepPresetStatus.PARTIAL
                            val changed = FrenchArcepPresetRepository.applyPreset(ctx)
                            spf.Presets(ctx).hasPromptedFrenchArcep = true
                            refreshTick++
                            isBusy = false
                            if (changed > 0) {
                                SnackBar.show(
                                    coroutine = coroutineScope,
                                    content = if (wasPartial) snackbarCompleted else snackbarEnabled,
                                    actionLabel = dismissLabel,
                                    onAction = { SnackBar.dismiss() },
                                )
                            }
                        }
                    },
                ) {
                    Text(
                        text = stringResource(
                            if (status == ArcepPresetStatus.PARTIAL) {
                                R.string.fr_arcep_action_complete
                            } else {
                                R.string.fr_arcep_action_activate
                            }
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = M.size(20.dp),
                )
            }
        }
    }
}

/**
 * Full breakdown and management dialog for the French ARCEP telemarketing preset.
 */
@Composable
fun FrenchArcepPresetDialog(
    trigger: MutableState<Boolean>,
    coverage: ArcepCoverageReport,
    onChanged: () -> Unit,
    snackbarScope: CoroutineScope = rememberCoroutineScope(),
) {
    val ctx = LocalContext.current
    var isBusy by remember { mutableStateOf(false) }

    val coveredSet = remember(coverage) { coverage.coveredPrefixes.toSet() }
    val screeningPaused = !G.globallyEnabled.value || !G.callEnabled.value

    val snackbarEnabled = stringResource(R.string.fr_arcep_snackbar_enabled)
    val snackbarCompleted = stringResource(R.string.fr_arcep_snackbar_completed)
    val snackbarDisabled = stringResource(R.string.fr_arcep_snackbar_disabled)
    val dismissLabel = stringResource(R.string.dismiss)

    PopupDialog(
        trigger = trigger,
        manuallyDismissable = !isBusy,
        popupSize = PopupSize(minWidthDp = 310, maxWidthDp = 520, maxWidthPercentage = 0.92f),
        contentGap = 12,
        title = {
            RowVCenterSpaced(10, modifier = M.fillMaxWidth()) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = M.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = M.size(19.dp),
                        )
                    }
                }
                Column(modifier = M.weight(1f)) {
                    Text(
                        text = stringResource(R.string.fr_arcep_card_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${coverage.coveredCount}/${coverage.totalCount}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        buttons = {
            if (coverage.hasAnyPresetRule) {
                TextButton(
                    enabled = !isBusy,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    onClick = {
                        isBusy = true
                        snackbarScope.launch {
                            val removed = FrenchArcepPresetRepository.removePreset(ctx)
                            onChanged()
                            isBusy = false
                            trigger.value = false
                            if (removed > 0) {
                                SnackBar.show(
                                    coroutine = snackbarScope,
                                    content = snackbarDisabled,
                                    actionLabel = dismissLabel,
                                    onAction = { SnackBar.dismiss() },
                                )
                            }
                        }
                    },
                ) {
                    Text(text = stringResource(R.string.fr_arcep_action_disable))
                }
            } else {
                TextButton(
                    enabled = !isBusy,
                    onClick = { trigger.value = false },
                ) {
                    Text(text = stringResource(R.string.fr_arcep_action_close))
                }
            }

            if (!coverage.isFullyCovered) {
                Spacer(modifier = M.width(6.dp))
                Button(
                    enabled = !isBusy,
                    onClick = {
                        isBusy = true
                        snackbarScope.launch {
                            val wasPartial = coverage.status == ArcepPresetStatus.PARTIAL
                            val changed = FrenchArcepPresetRepository.applyPreset(ctx)
                            spf.Presets(ctx).hasPromptedFrenchArcep = true
                            onChanged()
                            isBusy = false
                            trigger.value = false
                            if (changed > 0) {
                                SnackBar.show(
                                    coroutine = snackbarScope,
                                    content = if (wasPartial) snackbarCompleted else snackbarEnabled,
                                    actionLabel = dismissLabel,
                                    onAction = { SnackBar.dismiss() },
                                )
                            }
                        }
                    },
                ) {
                    Text(
                        text = stringResource(
                            if (coverage.status == ArcepPresetStatus.PARTIAL) {
                                R.string.fr_arcep_action_complete
                            } else {
                                R.string.fr_arcep_action_activate
                            }
                        )
                    )
                }
            } else if (coverage.hasAnyPresetRule) {
                Spacer(modifier = M.width(6.dp))
                FilledTonalButton(
                    enabled = !isBusy,
                    onClick = { trigger.value = false },
                ) {
                    Text(text = stringResource(R.string.fr_arcep_action_close))
                }
            }
        },
    ) {
        Text(
            text = stringResource(R.string.fr_arcep_prompt_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = M.fillMaxWidth(),
        )

        if (screeningPaused) {
            InfoBanner(
                text = stringResource(R.string.fr_arcep_screening_paused_note),
                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }

        if (coverage.isFullyCovered && !coverage.hasAnyPresetRule) {
            InfoBanner(
                text = stringResource(R.string.fr_arcep_custom_rules_only_note),
            )
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )

        TerritoryPrefixOverview(
            coveredSet = coveredSet,
            showCheckmarks = true,
        )

        InfoBanner(
            text = stringResource(R.string.fr_arcep_safe_note),
        )

        Text(
            text = stringResource(R.string.fr_arcep_decisions_footnote),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            modifier = M.fillMaxWidth(),
        )
    }
}

@Composable
private fun TerritoryPrefixOverview(
    coveredSet: Set<ArcepPrefix>,
    showCheckmarks: Boolean,
) {
    Column(
        modifier = M.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ArcepTerritory.entries.forEach { territory ->
            val prefixes = FrenchArcepPreset.PREFIXES_BY_TERRITORY[territory].orEmpty()
            Column(
                modifier = M.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(territoryLabelRes(territory)),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FlowRowSpaced(space = 6, vSpace = 6, modifier = M.fillMaxWidth()) {
                    prefixes.forEach { prefix ->
                        PrefixChip(
                            prefix = prefix,
                            isCovered = showCheckmarks && prefix in coveredSet,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrefixChip(
    prefix: ArcepPrefix,
    isCovered: Boolean,
) {
    val bgColor = if (isCovered) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val fgColor = if (isCovered) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderColor = if (isCovered) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = BorderStroke(0.5.dp, borderColor),
    ) {
        Row(
            modifier = M.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (isCovered) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = M.size(13.dp),
                )
            }
            Text(
                text = prefix.nationalPrefix,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = fgColor,
            )
            if (prefix.addedIn2026) {
                Text(
                    text = stringResource(R.string.fr_arcep_badge_new_2026),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

@Composable
private fun InfoBanner(
    text: String,
    containerColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = M.fillMaxWidth(),
    ) {
        Row(
            modifier = M.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = contentColor,
                modifier = M
                    .padding(top = 1.dp)
                    .size(16.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor,
                modifier = M.weight(1f),
            )
        }
    }
}
