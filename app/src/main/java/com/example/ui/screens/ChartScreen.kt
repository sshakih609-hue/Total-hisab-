package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppStrings
import com.example.data.ChartScope
import com.example.data.ChartTab
import com.example.data.HisabConstants
import com.example.data.PannaFilter
import com.example.data.formatAmount
import com.example.ui.HisabUiState
import com.example.ui.components.AmountPill
import com.example.ui.components.LedgerCard
import com.example.ui.components.SegmentedToggleRow
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LedgerTheme

@Composable
fun ChartScreen(
    state: HisabUiState,
    onSelectChartScope: (ChartScope) -> Unit,
    onSelectChartTab: (ChartTab) -> Unit,
    onSelectPannaFilter: (PannaFilter) -> Unit,
    onSaveChartPermanently: () -> Unit,
    onDownloadPng: () -> Unit,
    onShareWhatsApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = AppStrings.of(state.lang)
    val marketName = HisabConstants.marketLabel(state.lockedMarket, state.lang)
    val scopeName = if (state.chartScope == ChartScope.OPEN_CLOSE) {
        strings.openToClose
    } else {
        HisabConstants.sessionLabel(state.lockedSession, state.lang)
    }
    val loadTotal = state.chartLoadingTotal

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
                        text = "$marketName $scopeName ${strings.chart}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    AmountPill(text = formatAmount(loadTotal, state.unit))
                }

                Spacer(modifier = Modifier.height(10.dp))

                SegmentedToggleRow(
                    items = listOf(
                        HisabConstants.sessionLabel(state.lockedSession, state.lang) to (state.chartScope == ChartScope.SESSION),
                        strings.openToClose to (state.chartScope == ChartScope.OPEN_CLOSE),
                    ),
                    onSelect = { idx ->
                        onSelectChartScope(if (idx == 0) ChartScope.SESSION else ChartScope.OPEN_CLOSE)
                    },
                    tagPrefix = "chart_scope",
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onSaveChartPermanently,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("chart_save_permanent"),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.saveChart,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onDownloadPng,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("chart_download_png"),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = stringResource(R.string.cd_download_chart),
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = strings.downloadChart,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Button(
                        onClick = onShareWhatsApp,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("chart_share_wa"),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LedgerTheme.colors.whatsapp,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.cd_share_whatsapp),
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = strings.whatsappShare,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                SegmentedToggleRow(
                    items = listOf(
                        strings.chart1Tab to (state.chartTab == ChartTab.ANK1),
                        strings.chart2Tab to (state.chartTab == ChartTab.JODI),
                        strings.chart3Tab to (state.chartTab == ChartTab.PANNA),
                    ),
                    onSelect = { idx ->
                        onSelectChartTab(ChartTab.entries[idx])
                    },
                    tagPrefix = "chart_tab",
                )

                if (state.chartTab == ChartTab.PANNA) {
                    Spacer(modifier = Modifier.height(10.dp))
                    SegmentedToggleRow(
                        items = listOf(
                            strings.all to (state.pannaFilter == PannaFilter.ALL),
                            "SP (120)" to (state.pannaFilter == PannaFilter.SP),
                            "DP (90)" to (state.pannaFilter == PannaFilter.DP),
                            "TP (10)" to (state.pannaFilter == PannaFilter.TP),
                        ),
                        onSelect = { idx ->
                            onSelectPannaFilter(PannaFilter.entries[idx])
                        },
                        compact = true,
                        tagPrefix = "panna_filter",
                    )
                }
            }
        }

        when (state.chartTab) {
            ChartTab.ANK1 -> {
                item {
                    LedgerCard {
                        val rows = HisabConstants.END.chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            rows.forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    pair.forEach { digit ->
                                        val value = state.chartMap1[digit] ?: 0
                                        val active = value > 0
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(11.dp),
                                            color = if (active) LedgerTheme.colors.mintHighlight else LedgerTheme.colors.cardSoft,
                                            border = BorderStroke(
                                                1.dp,
                                                if (active) LedgerTheme.colors.mintBorder else MaterialTheme.colorScheme.outline,
                                            ),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = "${strings.ank} $digit",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = if (active) formatAmount(value, state.unit) else "-",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontFamily = JetBrainsMono,
                                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ChartTab.JODI -> {
                item {
                    LedgerCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (r in 0..9) {
                                val rows = HisabConstants.END.chunked(5)
                                rows.forEach { five ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        five.forEach { end ->
                                            val jodi = "$r$end"
                                            val value = state.chartMap2[jodi] ?: 0
                                            val active = value > 0
                                            Surface(
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(9.dp),
                                                color = if (active) LedgerTheme.colors.mintHighlight else LedgerTheme.colors.cardSoft,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (active) LedgerTheme.colors.mintBorder else MaterialTheme.colorScheme.outline,
                                                ),
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 3.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                ) {
                                                    Text(
                                                        text = jodi,
                                                        fontFamily = JetBrainsMono,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    Text(
                                                        text = if (active) value.toString() else "-",
                                                        fontFamily = JetBrainsMono,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ChartTab.PANNA -> {
                items(HisabConstants.ORD) { ank ->
                    val list = buildList {
                        if (state.pannaFilter == PannaFilter.ALL || state.pannaFilter == PannaFilter.SP) {
                            addAll(HisabConstants.SP[ank].orEmpty())
                        }
                        if (state.pannaFilter == PannaFilter.ALL || state.pannaFilter == PannaFilter.DP) {
                            addAll(HisabConstants.DP[ank].orEmpty())
                        }
                        if (state.pannaFilter == PannaFilter.ALL || state.pannaFilter == PannaFilter.TP) {
                            addAll(HisabConstants.TP[ank].orEmpty())
                        }
                    }
                    val sectionTotal = list.sumOf { state.chartMap3[it] ?: 0 }

                    LedgerCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${strings.ank} $ank ${strings.panel} (${list.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (sectionTotal > 0) {
                                AmountPill(text = formatAmount(sectionTotal, state.unit))
                            }
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.outline,
                        )
                        val rows = list.chunked(4)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    rowItems.forEach { panna ->
                                        val value = state.chartMap3[panna] ?: 0
                                        val active = value > 0
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (active) LedgerTheme.colors.mintHighlight else LedgerTheme.colors.cardSoft,
                                            border = BorderStroke(
                                                1.dp,
                                                if (active) LedgerTheme.colors.mintBorder else MaterialTheme.colorScheme.outline,
                                            ),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = panna,
                                                    fontFamily = JetBrainsMono,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = if (active) value.toString() else "",
                                                    fontFamily = JetBrainsMono,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                    }
                                    repeat(4 - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
