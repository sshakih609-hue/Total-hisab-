package com.example.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppLang
import com.example.data.HisabConstants
import com.example.data.LocalizedStrings
import com.example.data.SlipRecord
import com.example.data.UnitMode
import com.example.data.formatAmount
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LedgerTheme

@Composable
fun LedgerCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 0.dp,
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
fun AmountPill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = LedgerTheme.colors.mintHighlight,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun SegmentedToggleRow(
    items: List<Pair<String, Boolean>>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    tagPrefix: String = "seg",
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
    ) {
        items.forEachIndexed { index, (label, selected) ->
            val bg = if (selected) MaterialTheme.colorScheme.primary else LedgerTheme.colors.segmentTrack
            val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onSelect(index) }
                    .testTag("${tagPrefix}_$index"),
                shape = RoundedCornerShape(999.dp),
                color = bg,
                border = BorderStroke(1.dp, border),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = if (compact) 4.dp else 8.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = label,
                        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
                        color = fg,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun DropdownSelector(
    selectedLabel: String,
    options: List<Pair<String, String>>,
    onSelected: (String) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    testTag: String = "dropdown_selector",
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = true }
                .testTag(testTag),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { (key, label) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (label == selectedLabel) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelected(key)
                    },
                )
            }
        }
    }
}

@Composable
fun AmberNotice(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = LedgerTheme.colors.amberBg,
        border = BorderStroke(1.dp, LedgerTheme.colors.amberBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = LedgerTheme.colors.amberText,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = LedgerTheme.colors.amberText,
            )
        }
    }
}

@Composable
fun EmptyLedgerState(
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.Inbox,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 22.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(LedgerTheme.colors.mintHighlight),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = stringResource(R.string.cd_empty_chart),
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun LoadingGroupsView(
    map1: Map<String, Int>,
    map2: Map<String, Int>,
    map3: Map<String, Int>,
    unit: UnitMode,
    strings: LocalizedStrings,
    emptyMessage: String,
    modifier: Modifier = Modifier,
) {
    val groups = listOf(
        Triple(strings.short1, map1, map1.values.sum()),
        Triple(strings.short2, map2, map2.values.sum()),
        Triple(strings.short3, map3, map3.values.sum()),
    ).filter { it.second.isNotEmpty() }

    if (groups.isEmpty()) {
        EmptyLedgerState(message = emptyMessage, modifier = modifier)
        return
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        groups.forEach { (title, data, sum) ->
            val sorted = data.entries.sortedByDescending { it.value }
            val maxVal = sorted.firstOrNull()?.value ?: 0
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = LedgerTheme.colors.cardSoft,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$title (${sorted.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = formatAmount(sum, unit),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 6.dp),
                        color = MaterialTheme.colorScheme.outline,
                    )
                    val rows = sorted.chunked(3)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                rowItems.forEach { entry ->
                                    val isTop = entry.value == maxVal
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (isTop) LedgerTheme.colors.mintHighlight else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isTop) LedgerTheme.colors.mintBorder else MaterialTheme.colorScheme.outline,
                                        ),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = entry.key,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontFamily = JetBrainsMono,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                            )
                                            Text(
                                                text = formatAmount(entry.value, unit),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMono,
                                                color = MaterialTheme.colorScheme.secondary,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                                repeat(3 - rowItems.size) {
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

@Composable
fun MessageSlipCard(
    slip: SlipRecord,
    lang: AppLang,
    unit: UnitMode,
    strings: LocalizedStrings,
    showMarket: Boolean,
    showLockAction: Boolean,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    onOpenControl: (() -> Unit)? = null,
    onLock: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val bothOff = !slip.inTotal && !slip.inLoading
    val statusNote = when {
        !slip.inTotal && slip.inLoading -> strings.onlyLoadingNote
        slip.inTotal && !slip.inLoading -> strings.onlyTotalNote
        bothOff -> strings.bothOffNote
        else -> null
    }
    val sessLabel = HisabConstants.sessionLabel(slip.session.ifBlank { "ओपन" }, lang)
    val marketLabel = HisabConstants.marketLabel(slip.market, lang)
    val title = if (showMarket) "$marketLabel • $sessLabel" else "$sessLabel • ${slip.timeStr}"
    val meta = if (showMarket) {
        "${slip.dateISO} • ${slip.timeStr}"
    } else {
        "${strings.short1}: ${formatAmount(slip.s1, unit)} | ${strings.short2}: ${formatAmount(slip.s2, unit)} | ${strings.short3}: ${formatAmount(slip.s3, unit)}"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (bothOff) 0.75f else 1f),
        shape = RoundedCornerShape(16.dp),
        color = LedgerTheme.colors.cardSoft,
        border = BorderStroke(
            width = 1.dp,
            color = if (bothOff) LedgerTheme.colors.amberBorder else MaterialTheme.colorScheme.outline,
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
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val authorSuffix = if (slip.authorName.isNotBlank()) " • ${strings.postedBy} ${slip.authorName}" else ""
                    Text(
                        text = meta + authorSuffix,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AmountPill(text = formatAmount(slip.total, unit))
            }

            if (showMarket) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "${strings.short1}: ${formatAmount(slip.s1, unit)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        "${strings.short2}: ${formatAmount(slip.s2, unit)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        "${strings.short3}: ${formatAmount(slip.s3, unit)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            if (slip.rawText.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = slip.rawText,
                        fontFamily = JetBrainsMono,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (statusNote != null) {
                Spacer(modifier = Modifier.height(8.dp))
                AmberNotice(
                    text = statusNote,
                    modifier = if (onOpenControl != null) {
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenControl)
                    } else {
                        Modifier
                    },
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (showLockAction && onLock != null) {
                    Button(
                        onClick = onLock,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("lock_slip_${slip.id}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LedgerTheme.colors.mintHighlight,
                            contentColor = MaterialTheme.colorScheme.primary,
                        ),
                        border = BorderStroke(1.dp, LedgerTheme.colors.mintBorder),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = stringResource(R.string.cd_lock_market),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.lockAction, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onCopy,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("copy_slip_${slip.id}"),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_slip),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.copy, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                Button(
                    onClick = onDelete,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("delete_slip_${slip.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LedgerTheme.colors.dangerBg,
                        contentColor = LedgerTheme.colors.dangerText,
                    ),
                    border = BorderStroke(1.dp, LedgerTheme.colors.dangerBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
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
