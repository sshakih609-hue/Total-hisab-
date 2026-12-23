package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLang
import com.example.data.AppStrings
import com.example.data.DailyMarketGroup
import com.example.data.HisabConstants
import com.example.data.HistoryViewMode
import com.example.data.SavedChartRecord
import com.example.data.SlipRecord
import com.example.data.UnitMode
import com.example.data.formatAmount
import com.example.ui.HisabUiState
import com.example.ui.components.AmberNotice
import com.example.ui.components.AmountPill
import com.example.ui.components.DropdownSelector
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.LedgerCard
import com.example.ui.components.LoadingGroupsView
import com.example.ui.components.MessageSlipCard
import com.example.ui.components.SegmentedToggleRow
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LedgerTheme

@Composable
fun HistoryScreen(
    state: HisabUiState,
    onSetViewMode: (HistoryViewMode) -> Unit,
    onSetMarketFilter: (String) -> Unit,
    onSetDateFilter: (String) -> Unit,
    onRequestClearTodayMarket: () -> Unit,
    onOpenDayDetails: (DailyMarketGroup) -> Unit,
    onOpenDayChart: (DailyMarketGroup) -> Unit,
    onRequestDeleteDay: (DailyMarketGroup) -> Unit,
    onOpenSavedChart: (SavedChartRecord) -> Unit,
    onRequestDeleteSavedChart: (SavedChartRecord) -> Unit,
    onOpenControl: () -> Unit,
    onLockSlip: (SlipRecord) -> Unit,
    onCopySlip: (SlipRecord) -> Unit,
    onRequestDeleteSlip: (SlipRecord) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val strings = AppStrings.of(state.lang)
    val marketOptions = listOf("ALL" to strings.allMarkets) +
        HisabConstants.MARKETS.map { it.key to it.label(state.lang) }
    val selectedMarketLabel = if (state.historyMarketFilter == "ALL") {
        strings.allMarkets
    } else {
        HisabConstants.marketLabel(state.historyMarketFilter, state.lang)
    }

    val bannerSubtitle = when (state.historyViewMode) {
        HistoryViewMode.DAILY -> "${state.dailyGroups.size} ${strings.marketDays} (${state.historyFilteredSlips.size} ${strings.msgWord})"
        HistoryViewMode.SLIPS -> "${state.historyFilteredSlips.size} ${strings.msgWord}"
        HistoryViewMode.SAVED_CHARTS -> "${state.filteredSavedCharts.size} ${strings.savedCharts}"
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            LedgerCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.historyTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    Button(
                        onClick = onRequestClearTodayMarket,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("clear_today_market"),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LedgerTheme.colors.dangerBg,
                            contentColor = LedgerTheme.colors.dangerText,
                        ),
                        border = BorderStroke(1.dp, LedgerTheme.colors.dangerBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(strings.clearMarket, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                SegmentedToggleRow(
                    items = listOf(
                        strings.fullDayMarket to (state.historyViewMode == HistoryViewMode.DAILY),
                        strings.eachSlip to (state.historyViewMode == HistoryViewMode.SLIPS),
                        strings.savedCharts to (state.historyViewMode == HistoryViewMode.SAVED_CHARTS),
                    ),
                    onSelect = { idx ->
                        onSetViewMode(HistoryViewMode.entries[idx])
                    },
                    compact = true,
                    tagPrefix = "hist_view",
                )

                Spacer(modifier = Modifier.height(10.dp))

                DropdownSelector(
                    selectedLabel = selectedMarketLabel,
                    options = marketOptions,
                    onSelected = onSetMarketFilter,
                    contentDescription = stringResource(R.string.cd_select_market),
                    testTag = "history_market_filter",
                )

                Spacer(modifier = Modifier.height(8.dp))

                DateFilterRow(
                    dateISO = state.historyDateFilter,
                    todayISO = state.todayISO,
                    todayLabel = strings.today,
                    allDatesLabel = strings.allDates,
                    onPickDate = {
                        showDatePicker(context, state.historyDateFilter.ifBlank { state.todayISO }, onSetDateFilter)
                    },
                    onToday = { onSetDateFilter(state.todayISO) },
                    onAllDates = { onSetDateFilter("") },
                    tagPrefix = "hist_date",
                )

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(LedgerTheme.colors.heroStart, LedgerTheme.colors.heroEnd),
                            ),
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.selectedTotal,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                            Text(
                                text = bannerSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f),
                            )
                        }
                        Text(
                            text = formatAmount(state.historyTotal, state.unit),
                            style = MaterialTheme.typography.headlineSmall,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }
            }
        }

        when (state.historyViewMode) {
            HistoryViewMode.DAILY -> {
                if (state.dailyGroups.isEmpty()) {
                    item {
                        LedgerCard {
                            EmptyLedgerState(message = strings.noDayRecord)
                        }
                    }
                } else {
                    items(state.dailyGroups, key = { it.key }) { group ->
                        DailyMarketCard(
                            group = group,
                            lang = state.lang,
                            unit = state.unit,
                            onOpenChart = { onOpenDayChart(group) },
                            onOpenDetails = { onOpenDayDetails(group) },
                            onDelete = { onRequestDeleteDay(group) },
                        )
                    }
                }
            }
            HistoryViewMode.SLIPS -> {
                if (state.historyFilteredSlips.isEmpty()) {
                    item {
                        LedgerCard {
                            EmptyLedgerState(message = strings.noRecords)
                        }
                    }
                } else {
                    items(state.historyFilteredSlips, key = { it.id }) { slip ->
                        MessageSlipCard(
                            slip = slip,
                            lang = state.lang,
                            unit = state.unit,
                            strings = strings,
                            showMarket = true,
                            showLockAction = true,
                            onOpenControl = onOpenControl,
                            onCopy = { onCopySlip(slip) },
                            onDelete = { onRequestDeleteSlip(slip) },
                            onLock = { onLockSlip(slip) },
                        )
                    }
                }
            }
            HistoryViewMode.SAVED_CHARTS -> {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = LedgerTheme.colors.mintHighlight,
                        border = BorderStroke(1.dp, LedgerTheme.colors.mintBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BookmarkAdded,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = strings.savedChartNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                if (state.filteredSavedCharts.isEmpty()) {
                    item {
                        LedgerCard {
                            EmptyLedgerState(message = strings.noSavedCharts)
                        }
                    }
                } else {
                    items(state.filteredSavedCharts, key = { "sc_${it.id}" }) { saved ->
                        SavedChartCard(
                            saved = saved,
                            lang = state.lang,
                            unit = state.unit,
                            onViewChart = { onOpenSavedChart(saved) },
                            onDelete = { onRequestDeleteSavedChart(saved) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyMarketCard(
    group: DailyMarketGroup,
    lang: AppLang,
    unit: UnitMode,
    onOpenChart: () -> Unit,
    onOpenDetails: () -> Unit,
    onDelete: () -> Unit,
) {
    val strings = AppStrings.of(lang)
    val marketName = HisabConstants.marketLabel(group.market, lang)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, LedgerTheme.colors.mintBorder),
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = marketName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "${group.dateISO} • ${group.slips.size} ${strings.msgWord}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AmountPill(text = formatAmount(group.total, unit))
            }

            Spacer(modifier = Modifier.height(10.dp))
            SessionChipsRow(group = group, lang = lang, unit = unit)

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(LedgerTheme.colors.cardSoft)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("${strings.short1}: ${formatAmount(group.s1, unit)}", style = MaterialTheme.typography.labelSmall)
                Text("${strings.short2}: ${formatAmount(group.s2, unit)}", style = MaterialTheme.typography.labelSmall)
                Text("${strings.short3}: ${formatAmount(group.s3, unit)}", style = MaterialTheme.typography.labelSmall)
            }

            if (group.lTot != group.total) {
                Spacer(modifier = Modifier.height(8.dp))
                AmberNotice(
                    text = "${strings.loading}: ${formatAmount(group.lTot, unit)} (${group.loadCount}) • ${strings.total}: ${group.totalCount}",
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Button(
                    onClick = onOpenChart,
                    modifier = Modifier.weight(1.1f).heightIn(min = 48.dp).testTag("open_day_chart_${group.key}"),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.chart, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                Button(
                    onClick = onOpenDetails,
                    modifier = Modifier.weight(1.15f).heightIn(min = 48.dp).testTag("open_day_${group.key}"),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LedgerTheme.colors.mintHighlight,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                    border = BorderStroke(1.dp, LedgerTheme.colors.mintBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    Text(strings.fullDetails, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onDelete,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LedgerTheme.colors.dangerBg,
                        contentColor = LedgerTheme.colors.dangerText,
                    ),
                    border = BorderStroke(1.dp, LedgerTheme.colors.dangerBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_slip),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedChartCard(
    saved: SavedChartRecord,
    lang: AppLang,
    unit: UnitMode,
    onViewChart: () -> Unit,
    onDelete: () -> Unit,
) {
    val strings = AppStrings.of(lang)
    val marketName = HisabConstants.marketLabel(saved.market, lang)
    val scopeLabel = if (saved.sessionScope == "OPEN_CLOSE") {
        strings.openToClose
    } else {
        HisabConstants.sessionLabel(saved.sessionScope, lang)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkAdded,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "$marketName • $scopeLabel",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        text = buildString {
                            append(saved.dateISO)
                            if (saved.savedTimeLabel.isNotBlank()) {
                                append(" • ${strings.savedAt}: ${saved.savedTimeLabel}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AmountPill(text = formatAmount(saved.lTot, unit))
            }

            if (saved.sessionScope == "OPEN_CLOSE") {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SessionStatChip(HisabConstants.sessionLabel("ओपन", lang), formatAmount(saved.openTotal, unit), Modifier.weight(1f))
                    SessionStatChip(HisabConstants.sessionLabel("क्लोज़", lang), formatAmount(saved.closeTotal, unit), Modifier.weight(1f))
                    SessionStatChip(HisabConstants.sessionLabel("जोड़ी/फुल", lang), formatAmount(saved.jodiFullTotal, unit), Modifier.weight(1f))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(LedgerTheme.colors.cardSoft)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("${strings.short1}: ${formatAmount(saved.s1, unit)}", style = MaterialTheme.typography.labelSmall)
                Text("${strings.short2}: ${formatAmount(saved.s2, unit)}", style = MaterialTheme.typography.labelSmall)
                Text("${strings.short3}: ${formatAmount(saved.s3, unit)}", style = MaterialTheme.typography.labelSmall)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onViewChart,
                    modifier = Modifier.weight(1.5f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.viewChart, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                Button(
                    onClick = onDelete,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LedgerTheme.colors.dangerBg,
                        contentColor = LedgerTheme.colors.dangerText,
                    ),
                    border = BorderStroke(1.dp, LedgerTheme.colors.dangerBorder),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_slip),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.delete, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SessionChipsRow(
    group: DailyMarketGroup,
    lang: AppLang,
    unit: UnitMode,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SessionStatChip(
            label = HisabConstants.sessionLabel("ओपन", lang),
            value = formatAmount(group.openTotal, unit),
            modifier = Modifier.weight(1f),
        )
        SessionStatChip(
            label = HisabConstants.sessionLabel("क्लोज़", lang),
            value = formatAmount(group.closeTotal, unit),
            modifier = Modifier.weight(1f),
        )
        SessionStatChip(
            label = HisabConstants.sessionLabel("जोड़ी/फुल", lang),
            value = formatAmount(group.jodiFullTotal, unit),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SessionStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = LedgerTheme.colors.mintHighlight,
        border = BorderStroke(1.dp, LedgerTheme.colors.mintBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDetailsBottomSheet(
    group: DailyMarketGroup,
    lang: AppLang,
    unit: UnitMode,
    onDismiss: () -> Unit,
    onOpenFullChart: () -> Unit,
    onSaveChartPermanently: () -> Unit,
    onDownloadChart: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onOpenControl: () -> Unit,
    onCopySlip: (SlipRecord) -> Unit,
    onRequestDeleteSlip: (SlipRecord) -> Unit,
) {
    val strings = AppStrings.of(lang)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val marketName = HisabConstants.marketLabel(group.market, lang)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$marketName • ${strings.fullDay}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "${group.dateISO} • ${strings.total} ${formatAmount(group.total, unit)} • ${strings.loading} ${formatAmount(group.lTot, unit)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outline,
            )

            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                item {
                    SessionChipsRow(group = group, lang = lang, unit = unit)
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(LedgerTheme.colors.cardSoft)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("${strings.short1}: ${formatAmount(group.s1, unit)}", style = MaterialTheme.typography.labelMedium)
                        Text("${strings.short2}: ${formatAmount(group.s2, unit)}", style = MaterialTheme.typography.labelMedium)
                        Text("${strings.short3}: ${formatAmount(group.s3, unit)}", style = MaterialTheme.typography.labelMedium)
                    }
                }
                item {
                    LoadingGroupsView(
                        map1 = group.map1,
                        map2 = group.map2,
                        map3 = group.map3,
                        unit = unit,
                        strings = strings,
                        emptyMessage = strings.noLoading,
                    )
                }
                item {
                    Text(
                        text = "${strings.messages} (${group.slips.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                items(group.slips, key = { it.id }) { slip ->
                    MessageSlipCard(
                        slip = slip,
                        lang = lang,
                        unit = unit,
                        strings = strings,
                        showMarket = false,
                        showLockAction = false,
                        onOpenControl = onOpenControl,
                        onCopy = { onCopySlip(slip) },
                        onDelete = { onRequestDeleteSlip(slip) },
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onOpenFullChart,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LedgerTheme.colors.mintHighlight,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                    border = BorderStroke(1.dp, LedgerTheme.colors.mintBorder),
                ) {
                    Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.viewChart, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                Button(
                    onClick = onSaveChartPermanently,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                ) {
                    Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.saveChart, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onDownloadChart,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(strings.downloadChart, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onShareWhatsApp,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LedgerTheme.colors.whatsapp,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(strings.whatsappShare, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
