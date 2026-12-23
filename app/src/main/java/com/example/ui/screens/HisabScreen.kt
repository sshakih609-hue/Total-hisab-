package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.R
import com.example.data.AppLang
import com.example.data.AppStrings
import com.example.data.HisabConstants
import com.example.data.UnitMode
import com.example.data.formatAmount
import com.example.ui.HisabUiState
import com.example.ui.components.AmberNotice
import com.example.ui.components.DropdownSelector
import com.example.ui.components.LedgerCard
import com.example.ui.components.LoadingGroupsView
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LedgerTheme

@Composable
fun HisabScreen(
    state: HisabUiState,
    onToggleLang: () -> Unit,
    onToggleUnit: () -> Unit,
    onSelectMarket: (String) -> Unit,
    onSelectSession: (String) -> Unit,
    onInputChange: (String) -> Unit,
    onCalculateSave: () -> Unit,
    onPasteAndSave: () -> Unit,
    onClearBox: () -> Unit,
    onTryExample: () -> Unit,
    onOpenFullChart: () -> Unit,
    onOpenFriends: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = AppStrings.of(state.lang)
    val marketName = HisabConstants.marketLabel(state.lockedMarket, state.lang)
    val sessionName = HisabConstants.sessionLabel(state.lockedSession, state.lang)
    val loadGrand = state.activeLoadingTotal

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Main calculator card
        item {
            LedgerCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeaderTogglePill(
                            label = if (state.lang == AppLang.HI) "EN" else "हिं",
                            icon = Icons.Rounded.Translate,
                            onClick = onToggleLang,
                            contentDescription = stringResource(R.string.cd_toggle_language),
                            testTag = "lang_toggle_button",
                        )
                        HeaderTogglePill(
                            label = if (state.unit == UnitMode.RS) "₹ Rs" else "Pts",
                            onClick = onToggleUnit,
                            contentDescription = stringResource(R.string.cd_toggle_unit),
                            testTag = "unit_toggle_button",
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Active Mode / Friends Group bar
                val activeLedger = state.activeLedger
                val isFriend = state.isFriendMode
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenFriends)
                        .testTag("open_friends_button"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (activeLedger != null) LedgerTheme.colors.mintHighlight else LedgerTheme.colors.cardSoft,
                    border = BorderStroke(
                        1.dp,
                        if (activeLedger != null) LedgerTheme.colors.mintBorder else MaterialTheme.colorScheme.outline,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = strings.friendsTitle,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = when {
                                    isFriend && activeLedger != null -> "${activeLedger.name} • ${strings.friendModeBadge}"
                                    activeLedger != null -> "${activeLedger.name} (${activeLedger.memberUids.size}) • ${strings.inviteCodeLabel}: ${activeLedger.inviteCode}"
                                    else -> strings.personalMode
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = strings.friendsTitle,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                        )
                    }
                }
                if (isFriend) {
                    Spacer(modifier = Modifier.height(6.dp))
                    AmberNotice(text = strings.friendModeDesc)
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Locked Market Box
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = LedgerTheme.colors.cardSoft,
                    border = BorderStroke(1.5.dp, LedgerTheme.colors.mintBorder),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = strings.lock,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DropdownSelector(
                                selectedLabel = marketName,
                                options = HisabConstants.MARKETS.map { it.key to it.dropdownLabel(state.lang) },
                                onSelected = onSelectMarket,
                                contentDescription = stringResource(R.string.cd_select_market),
                                modifier = Modifier.weight(1.35f),
                                testTag = "market_dropdown",
                            )
                            DropdownSelector(
                                selectedLabel = sessionName,
                                options = HisabConstants.SESSIONS.map { it.key to it.dropdownLabel(state.lang) },
                                onSelected = onSelectSession,
                                contentDescription = stringResource(R.string.cd_select_session),
                                modifier = Modifier.weight(1f),
                                testTag = "session_dropdown",
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = LedgerTheme.colors.mintHighlight,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "$marketName • $sessionName",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${state.activeSlips.size} (${strings.total}:${state.totalCount} | ${strings.loading}:${state.loadCount})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Message Input
                OutlinedTextField(
                    value = state.inputText,
                    onValueChange = onInputChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp)
                        .testTag("message_input"),
                    placeholder = {
                        Text(
                            text = strings.placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = LedgerTheme.colors.cardSoft,
                        unfocusedContainerColor = LedgerTheme.colors.cardSoft,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    ),
                )

                // Quick sample chip when input is empty
                AnimatedVisibility(visible = state.inputText.isBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onTryExample)
                                .testTag("try_example_chip"),
                            shape = RoundedCornerShape(999.dp),
                            color = LedgerTheme.colors.mintHighlight,
                            border = BorderStroke(1.dp, LedgerTheme.colors.mintBorder),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = strings.tryExample,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Primary Calculate & Save button
                Button(
                    onClick = onCalculateSave,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("calc_save_button"),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.isFriendMode) strings.postSendButton else strings.calcSave,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Secondary actions: Paste & Clear
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onPasteAndSave,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("paste_save_button"),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentPaste,
                            contentDescription = stringResource(R.string.cd_paste_message),
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(strings.paste, style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onClearBox,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("clear_box_button"),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Clear,
                            contentDescription = stringResource(R.string.cd_clear_box),
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(strings.clearBox, style = MaterialTheme.typography.labelLarge)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2x2 Summary Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SummaryBox(
                        label = strings.sum1Label,
                        value = formatAmount(state.totS1, state.unit),
                        modifier = Modifier.weight(1f),
                    )
                    SummaryBox(
                        label = strings.sum2Label,
                        value = formatAmount(state.totS2, state.unit),
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SummaryBox(
                        label = strings.sum3Label,
                        value = formatAmount(state.totS3, state.unit),
                        modifier = Modifier.weight(1f),
                    )
                    GrandTotalBox(
                        label = if (state.isFriendMode) strings.myTodayTotal else strings.sumGrandLabel,
                        value = formatAmount(state.totGrand, state.unit),
                        modifier = Modifier.weight(1f).testTag("grand_total_box"),
                    )
                }

                if (loadGrand != state.totGrand) {
                    Spacer(modifier = Modifier.height(10.dp))
                    AmberNotice(
                        text = "${strings.total}: ${formatAmount(state.totGrand, state.unit)}  |  ${strings.loading}: ${formatAmount(loadGrand, state.unit)}",
                    )
                }
            }
        }

        // Full Loading card (Owner / Personal mode only — hidden from friends)
        if (!state.isFriendMode) {
            item {
                LedgerCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$marketName $sessionName — ${strings.fullLoading}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Button(
                            onClick = onOpenFullChart,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("open_full_chart_button"),
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GridView,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.fullChart, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LoadingGroupsView(
                        map1 = state.activeMap1,
                        map2 = state.activeMap2,
                        map3 = state.activeMap3,
                        unit = state.unit,
                        strings = strings,
                        emptyMessage = strings.noLoading,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderTogglePill(
    label: String,
    onClick: () -> Unit,
    contentDescription: String,
    testTag: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(999.dp),
        color = LedgerTheme.colors.cardSoft,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun SummaryBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = LedgerTheme.colors.cardSoft,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun GrandTotalBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(LedgerTheme.colors.heroStart, LedgerTheme.colors.heroEnd),
                ),
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}
