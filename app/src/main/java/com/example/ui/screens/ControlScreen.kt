package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppStrings
import com.example.data.ControlStatusFilter
import com.example.data.HisabConstants
import com.example.data.SlipRecord
import com.example.data.formatAmount
import com.example.ui.HisabUiState
import com.example.ui.components.AmberNotice
import com.example.ui.components.AmountPill
import com.example.ui.components.DropdownSelector
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.LedgerCard
import com.example.ui.components.SegmentedToggleRow
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LedgerTheme

@Composable
fun ControlScreen(
    state: HisabUiState,
    onSetMarketFilter: (String) -> Unit,
    onSetSessionFilter: (String) -> Unit,
    onSetDateFilter: (String) -> Unit,
    onSetStatusFilter: (ControlStatusFilter) -> Unit,
    onToggleTotal: (SlipRecord) -> Unit,
    onToggleLoading: (SlipRecord) -> Unit,
    onAllTotalOn: () -> Unit,
    onAllLoadOn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val strings = AppStrings.of(state.lang)
    val marketOptions = listOf("ALL" to strings.allMarkets) +
        HisabConstants.MARKETS.map { it.key to it.label(state.lang) }
    val sessionOptions = listOf("ALL" to strings.allSessions) +
        HisabConstants.SESSIONS.map { it.key to it.label(state.lang) }

    val selectedMarketLabel = if (state.controlMarketFilter == "ALL") {
        strings.allMarkets
    } else {
        HisabConstants.marketLabel(state.controlMarketFilter, state.lang)
    }
    val selectedSessionLabel = if (state.controlSessionFilter == "ALL") {
        strings.allSessions
    } else {
        HisabConstants.sessionLabel(state.controlSessionFilter, state.lang)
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(LedgerTheme.colors.mintHighlight),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.controlTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.controlSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Total vs Loading live summary banner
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
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.total} ON (${state.controlTotalOnCount})",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                            Text(
                                text = formatAmount(state.controlTotalSum, state.unit),
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End,
                        ) {
                            Text(
                                text = "${strings.loading} ON (${state.controlLoadOnCount})",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                            Text(
                                text = formatAmount(state.controlLoadingSum, state.unit),
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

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
                        testTag = "control_market_filter",
                    )
                    DropdownSelector(
                        selectedLabel = selectedSessionLabel,
                        options = sessionOptions,
                        onSelected = onSetSessionFilter,
                        contentDescription = stringResource(R.string.cd_select_session),
                        modifier = Modifier.weight(1f),
                        testTag = "control_session_filter",
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                DateFilterRow(
                    dateISO = state.controlDateFilter,
                    todayISO = state.todayISO,
                    todayLabel = strings.today,
                    allDatesLabel = strings.allDates,
                    onPickDate = {
                        showDatePicker(context, state.controlDateFilter.ifBlank { state.todayISO }, onSetDateFilter)
                    },
                    onToday = { onSetDateFilter(state.todayISO) },
                    onAllDates = { onSetDateFilter("") },
                    tagPrefix = "control_date",
                )

                Spacer(modifier = Modifier.height(10.dp))

                SegmentedToggleRow(
                    items = listOf(
                        strings.all to (state.controlStatusFilter == ControlStatusFilter.ALL),
                        strings.filterTotalOff to (state.controlStatusFilter == ControlStatusFilter.TOTAL_OFF),
                        strings.filterLoadOff to (state.controlStatusFilter == ControlStatusFilter.LOAD_OFF),
                        strings.filterBothOff to (state.controlStatusFilter == ControlStatusFilter.BOTH_OFF),
                    ),
                    onSelect = { idx -> onSetStatusFilter(ControlStatusFilter.entries[idx]) },
                    compact = true,
                    tagPrefix = "control_status",
                )

                if (state.controlSlips.isNotEmpty() && state.controlExcludedCount > 0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onAllTotalOn,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("bulk_total_on"),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, LedgerTheme.colors.mintBorder),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        ) {
                            Text(strings.allOnTotal, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        Button(
                            onClick = onAllLoadOn,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("bulk_load_on"),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LedgerTheme.colors.mintHighlight,
                                contentColor = MaterialTheme.colorScheme.primary,
                            ),
                            border = BorderStroke(1.dp, LedgerTheme.colors.mintBorder),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        ) {
                            Text(strings.allOnLoad, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
            }
        }

        if (state.controlSlips.isEmpty()) {
            item {
                LedgerCard {
                    EmptyLedgerState(message = strings.noControlSlips, icon = Icons.Outlined.Tune)
                }
            }
        } else {
            items(state.controlSlips, key = { it.id }) { slip ->
                ControlSlipRowCard(
                    slip = slip,
                    state = state,
                    onToggleTotal = { onToggleTotal(slip) },
                    onToggleLoading = { onToggleLoading(slip) },
                )
            }
        }
    }
}

@Composable
private fun ControlSlipRowCard(
    slip: SlipRecord,
    state: HisabUiState,
    onToggleTotal: () -> Unit,
    onToggleLoading: () -> Unit,
) {
    val strings = AppStrings.of(state.lang)
    val bothOff = !slip.inTotal && !slip.inLoading
    val marketName = HisabConstants.marketLabel(slip.market, state.lang)
    val sessionName = HisabConstants.sessionLabel(slip.session.ifBlank { "ओपन" }, state.lang)
    val statusNote = when {
        !slip.inTotal && slip.inLoading -> strings.onlyLoadingNote
        slip.inTotal && !slip.inLoading -> strings.onlyTotalNote
        bothOff -> strings.bothOffNote
        else -> null
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (bothOff) 0.78f else 1f),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (bothOff) LedgerTheme.colors.amberBorder else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "$marketName • $sessionName",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "${slip.dateISO} • ${slip.timeStr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AmountPill(text = formatAmount(slip.total, state.unit))
            }

            if (slip.rawText.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(LedgerTheme.colors.cardSoft)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = slip.rawText,
                        fontFamily = JetBrainsMono,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (statusNote != null) {
                Spacer(modifier = Modifier.height(8.dp))
                AmberNotice(text = statusNote)
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SwitchControlTile(
                    label = if (slip.inTotal) strings.totalOn else strings.totalOff,
                    checked = slip.inTotal,
                    onToggle = onToggleTotal,
                    modifier = Modifier.weight(1f).testTag("control_total_${slip.id}"),
                )
                SwitchControlTile(
                    label = if (slip.inLoading) strings.loadOn else strings.loadOff,
                    checked = slip.inLoading,
                    onToggle = onToggleLoading,
                    modifier = Modifier.weight(1f).testTag("control_load_${slip.id}"),
                )
            }
        }
    }
}

@Composable
private fun SwitchControlTile(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (checked) LedgerTheme.colors.mintHighlight else LedgerTheme.colors.amberBg
    val border = if (checked) LedgerTheme.colors.mintBorder else LedgerTheme.colors.amberBorder
    val fg = if (checked) MaterialTheme.colorScheme.primary else LedgerTheme.colors.amberText

    Surface(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Outlined.RemoveCircleOutline,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = LedgerTheme.colors.amberBorder,
                ),
            )
        }
    }
}
