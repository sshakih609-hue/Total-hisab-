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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppLang
import com.example.data.AppStrings
import com.example.data.FullChartSnapshot
import com.example.data.HisabConstants
import com.example.data.PannaFilter
import com.example.data.UnitMode
import com.example.data.formatAmount
import com.example.ui.components.AmountPill
import com.example.ui.components.LedgerCard
import com.example.ui.components.SegmentedToggleRow
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LedgerTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullChartBottomSheet(
    snapshot: FullChartSnapshot,
    lang: AppLang,
    unit: UnitMode,
    onDismiss: () -> Unit,
    onSavePermanently: () -> Unit,
    onDeleteSavedChart: (() -> Unit)? = null,
    onDownloadPng: () -> Unit,
    onShareWhatsApp: () -> Unit,
) {
    val strings = AppStrings.of(lang)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pannaFilter by remember(snapshot) { mutableStateOf(PannaFilter.ALL) }

    val marketName = HisabConstants.marketLabel(snapshot.market, lang)
    val scopeLabel = if (snapshot.sessionScope == "OPEN_CLOSE") {
        strings.openToClose
    } else {
        HisabConstants.sessionLabel(snapshot.sessionScope, lang)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
        ) {
            // Emerald header matching PNG chart style
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(LedgerTheme.colors.heroStart, LedgerTheme.colors.heroEnd),
                        ),
                    )
                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$marketName — $scopeLabel",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = buildString {
                                append(snapshot.dateISO)
                                append(" • ${strings.total}: ${formatAmount(snapshot.lTot, unit)}")
                                if (snapshot.isSavedCopy && snapshot.savedTimeLabel.isNotBlank()) {
                                    append(" • ${strings.savedAt}: ${snapshot.savedTimeLabel}")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 2,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_close_sheet),
                            tint = Color.White,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Protected saved badge OR quick Save button banner
            if (snapshot.isSavedCopy) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = LedgerTheme.colors.mintHighlight,
                    border = BorderStroke(1.dp, LedgerTheme.colors.mintBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkAdded,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${strings.permanentBadge} • ${strings.savedChartNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onSavePermanently,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("save_chart_permanent_button"),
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
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Full stacked chart (1-Ank 10 + Jodi 100 + Panna 220) matching the PNG
            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                // Session breakdown chips (Open / Close / Jodi-Full)
                if (snapshot.sessionScope == "OPEN_CLOSE") {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MiniStatChip(HisabConstants.sessionLabel("ओपन", lang), formatAmount(snapshot.openTotal, unit), Modifier.weight(1f))
                            MiniStatChip(HisabConstants.sessionLabel("क्लोज़", lang), formatAmount(snapshot.closeTotal, unit), Modifier.weight(1f))
                            MiniStatChip(HisabConstants.sessionLabel("जोड़ी/फुल", lang), formatAmount(snapshot.jodiFullTotal, unit), Modifier.weight(1f))
                        }
                    }
                }

                // Section 1: 1-Ank (10)
                item {
                    LedgerCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(strings.chart1Tab, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            AmountPill(formatAmount(snapshot.map1.values.sum(), unit))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HisabConstants.ORD.chunked(5).forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    row.forEach { digit ->
                                        val key = digit.toString()
                                        val amt = snapshot.map1[key] ?: 0
                                        ChartGridCell(
                                            label = key,
                                            valueText = if (amt > 0) amt.toString() else "-",
                                            active = amt > 0,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 2: Jodi (100)
                item {
                    LedgerCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(strings.chart2Tab, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            AmountPill(formatAmount(snapshot.map2.values.sum(), unit))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            for (r in 0..9) {
                                HisabConstants.END.chunked(5).forEach { five ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        five.forEach { end ->
                                            val jodi = "$r$end"
                                            val amt = snapshot.map2[jodi] ?: 0
                                            ChartGridCell(
                                                label = jodi,
                                                valueText = if (amt > 0) amt.toString() else "-",
                                                active = amt > 0,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 3: Panna (220) filter header
                item {
                    LedgerCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(strings.chart3Tab, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            AmountPill(formatAmount(snapshot.map3.values.sum(), unit))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        SegmentedToggleRow(
                            items = listOf(
                                strings.all to (pannaFilter == PannaFilter.ALL),
                                "SP (120)" to (pannaFilter == PannaFilter.SP),
                                "DP (90)" to (pannaFilter == PannaFilter.DP),
                                "TP (10)" to (pannaFilter == PannaFilter.TP),
                            ),
                            onSelect = { idx -> pannaFilter = PannaFilter.entries[idx] },
                            compact = true,
                            tagPrefix = "sheet_panna_filter",
                        )
                    }
                }

                // Panna ank groups
                items(HisabConstants.ORD) { ank ->
                    val list = buildList {
                        if (pannaFilter == PannaFilter.ALL || pannaFilter == PannaFilter.SP) {
                            addAll(HisabConstants.SP[ank].orEmpty())
                        }
                        if (pannaFilter == PannaFilter.ALL || pannaFilter == PannaFilter.DP) {
                            addAll(HisabConstants.DP[ank].orEmpty())
                        }
                        if (pannaFilter == PannaFilter.ALL || pannaFilter == PannaFilter.TP) {
                            addAll(HisabConstants.TP[ank].orEmpty())
                        }
                    }
                    val sectionTotal = list.sumOf { snapshot.map3[it] ?: 0 }

                    LedgerCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${strings.ank} $ank ${strings.panel} (${list.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (sectionTotal > 0) {
                                Text(
                                    text = formatAmount(sectionTotal, unit),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 6.dp),
                            color = MaterialTheme.colorScheme.outline,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            list.chunked(4).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    rowItems.forEach { panna ->
                                        val amt = snapshot.map3[panna] ?: 0
                                        val active = amt > 0
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(7.dp),
                                            color = if (active) LedgerTheme.colors.mintHighlight else LedgerTheme.colors.cardSoft,
                                            border = BorderStroke(
                                                1.dp,
                                                if (active) LedgerTheme.colors.mintBorder else MaterialTheme.colorScheme.outline,
                                            ),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = panna,
                                                    fontFamily = JetBrainsMono,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = if (active) amt.toString() else "",
                                                    fontFamily = JetBrainsMono,
                                                    fontSize = 10.5.sp,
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

                // Bottom summary strip
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(LedgerTheme.colors.heroStart)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = buildString {
                                append("${strings.short1}: ${formatAmount(snapshot.map1.values.sum(), unit)} • ")
                                append("${strings.short2}: ${formatAmount(snapshot.map2.values.sum(), unit)} • ")
                                append("${strings.short3}: ${formatAmount(snapshot.map3.values.sum(), unit)} • ")
                                append("${strings.total}: ${formatAmount(snapshot.lTot, unit)}")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (snapshot.isSavedCopy && onDeleteSavedChart != null) {
                    Button(
                        onClick = onDeleteSavedChart,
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
                Button(
                    onClick = onDownloadPng,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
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
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(strings.whatsappShare, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ChartGridCell(
    label: String,
    valueText: String,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = if (active) LedgerTheme.colors.mintHighlight else LedgerTheme.colors.cardSoft,
        border = BorderStroke(
            1.dp,
            if (active) LedgerTheme.colors.mintBorder else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMono,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = valueText,
                fontFamily = JetBrainsMono,
                fontSize = 10.5.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MiniStatChip(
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
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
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
