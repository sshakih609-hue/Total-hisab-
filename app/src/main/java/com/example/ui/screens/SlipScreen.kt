package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppStrings
import com.example.data.HisabConstants
import com.example.data.SlipFormat
import com.example.data.SlipViewMode
import com.example.ui.HisabUiState
import com.example.ui.components.DropdownSelector
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.LedgerCard
import com.example.ui.components.SegmentedToggleRow
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LedgerTheme
import java.util.Calendar
import java.util.Locale

@Composable
fun SlipScreen(
    state: HisabUiState,
    onSetViewMode: (SlipViewMode) -> Unit,
    onSetFormat: (SlipFormat) -> Unit,
    onSetMarketFilter: (String) -> Unit,
    onSetSessionFilter: (String) -> Unit,
    onSetDateFilter: (String) -> Unit,
    onCopySlip: (String) -> Unit,
    onCopyAll: () -> Unit,
    onOpenFullChart: (market: String, dateISO: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val strings = AppStrings.of(state.lang)
    val marketOptions = listOf("ALL" to strings.allMarkets) +
        HisabConstants.MARKETS.map { it.key to it.label(state.lang) }
    val sessionOptions = listOf("ALL" to strings.allSessions) +
        HisabConstants.SESSIONS.map { it.key to it.label(state.lang) }

    val selectedMarketLabel = if (state.slipMarketFilter == "ALL") strings.allMarkets else HisabConstants.marketLabel(state.slipMarketFilter, state.lang)
    val selectedSessionLabel = if (state.slipSessionFilter == "ALL") strings.allSessions else HisabConstants.sessionLabel(state.slipSessionFilter, state.lang)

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
                        text = strings.slipTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    Button(
                        onClick = onCopyAll,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("copy_all_slips"),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_slip),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.copyAll, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                SegmentedToggleRow(
                    items = listOf(
                        strings.byMarket to (state.slipViewMode == SlipViewMode.MARKET),
                        strings.byMessage to (state.slipViewMode == SlipViewMode.MSG),
                    ),
                    onSelect = { idx ->
                        onSetViewMode(if (idx == 0) SlipViewMode.MARKET else SlipViewMode.MSG)
                    },
                    tagPrefix = "slip_view",
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DropdownSelector(
                        selectedLabel = selectedMarketLabel,
                        options = marketOptions,
                        onSelected = onSetMarketFilter,
                        contentDescription = stringResource(R.string.cd_select_market),
                        modifier = Modifier.weight(1f),
                        testTag = "slip_market_filter",
                    )
                    DropdownSelector(
                        selectedLabel = selectedSessionLabel,
                        options = sessionOptions,
                        onSelected = onSetSessionFilter,
                        contentDescription = stringResource(R.string.cd_select_session),
                        modifier = Modifier.weight(1f),
                        testTag = "slip_session_filter",
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                DateFilterRow(
                    dateISO = state.slipDateFilter,
                    todayISO = state.todayISO,
                    todayLabel = strings.today,
                    allDatesLabel = strings.allDates,
                    onPickDate = {
                        showDatePicker(context, state.slipDateFilter.ifBlank { state.todayISO }, onSetDateFilter)
                    },
                    onToday = { onSetDateFilter(state.todayISO) },
                    onAllDates = { onSetDateFilter("") },
                    tagPrefix = "slip_date",
                )

                Spacer(modifier = Modifier.height(10.dp))

                SegmentedToggleRow(
                    items = listOf(
                        strings.all to (state.slipFormat == SlipFormat.ALL),
                        strings.short1 to (state.slipFormat == SlipFormat.ANK1),
                        strings.short2 to (state.slipFormat == SlipFormat.ANK2),
                        strings.short3 to (state.slipFormat == SlipFormat.ANK3),
                        strings.shortCompact to (state.slipFormat == SlipFormat.COMPACT),
                    ),
                    onSelect = { idx -> onSetFormat(SlipFormat.entries[idx]) },
                    compact = true,
                    tagPrefix = "slip_format",
                )
            }
        }

        if (state.slipCards.isEmpty()) {
            item {
                LedgerCard {
                    EmptyLedgerState(message = strings.noSlips)
                }
            }
        } else {
            items(state.slipCards, key = { it.id }) { card ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = LedgerTheme.colors.cardSoft,
                    border = BorderStroke(1.dp, LedgerTheme.colors.mintBorder),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = card.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = card.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(
                                    onClick = { onOpenFullChart(card.market, card.dateISO) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = LedgerTheme.colors.mintHighlight,
                                        contentColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    border = BorderStroke(1.dp, LedgerTheme.colors.mintBorder),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GridView,
                                        contentDescription = strings.viewChart,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.chart, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                }
                                Button(
                                    onClick = { onCopySlip(card.text) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Text(strings.copy, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                        ) {
                            Text(
                                text = card.text,
                                fontFamily = JetBrainsMono,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DateFilterRow(
    dateISO: String,
    todayISO: String,
    todayLabel: String,
    allDatesLabel: String,
    onPickDate: () -> Unit,
    onToday: () -> Unit,
    onAllDates: () -> Unit,
    tagPrefix: String,
) {
    val isToday = dateISO == todayISO
    val isAll = dateISO.isBlank()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier
                .weight(1.35f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onPickDate)
                .testTag("${tagPrefix}_picker"),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = stringResource(R.string.cd_select_date),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (dateISO.isBlank()) allDatesLabel else dateISO,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = if (dateISO.isBlank()) null else JetBrainsMono,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        QuickChip(
            label = todayLabel,
            selected = isToday,
            onClick = onToday,
            testTag = "${tagPrefix}_today",
        )
        QuickChip(
            label = allDatesLabel,
            selected = isAll,
            onClick = onAllDates,
            testTag = "${tagPrefix}_all",
        )
    }
}

@Composable
private fun QuickChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.secondary else LedgerTheme.colors.cardSoft,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

internal fun showDatePicker(
    context: android.content.Context,
    initialIso: String,
    onSelected: (String) -> Unit,
) {
    val cal = Calendar.getInstance()
    val parts = initialIso.split('-')
    if (parts.size == 3) {
        val y = parts[0].toIntOrNull()
        val m = parts[1].toIntOrNull()
        val d = parts[2].toIntOrNull()
        if (y != null && m != null && d != null) {
            cal.set(y, (m - 1).coerceIn(0, 11), d.coerceIn(1, 31))
        }
    }
    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            onSelected(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth))
        },
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH),
        cal.get(Calendar.DAY_OF_MONTH),
    ).show()
}
