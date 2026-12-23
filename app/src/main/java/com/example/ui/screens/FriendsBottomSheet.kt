package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.data.LedgerDoc
import com.example.data.LedgerMemberDoc
import com.example.ui.HisabUiState
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LedgerTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendsBottomSheet(
    state: HisabUiState,
    onDismiss: () -> Unit,
    onSelectLedger: (String) -> Unit,
    onCreateGroup: (String) -> Unit,
    onJoinGroup: (String) -> Unit,
    onLeaveGroup: (LedgerDoc) -> Unit,
    onRemoveMember: (LedgerDoc, LedgerMemberDoc) -> Unit,
    onCopyCode: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    val strings = AppStrings.of(state.lang)
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var newGroupName by remember { mutableStateOf("") }
    var joinCode by remember { mutableStateOf("") }
    val activeLedger = state.userLedgers.firstOrNull { it.id == state.activeLedgerId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = strings.friendsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_friends_sheet")) {
                    Icon(Icons.Outlined.Close, contentDescription = strings.close)
                }
            }

            // Current User Card + Sign Out
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = state.userDisplayName.ifBlank { "Google User" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    TextButton(
                        onClick = onSignOut,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = LedgerTheme.colors.dangerText,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.signOut, color = LedgerTheme.colors.dangerText)
                    }
                }
            }

            // Active Group Card: Owner gets full invite/member controls; Friend gets post-only view
            if (activeLedger != null) {
                val isOwnerOfActive = activeLedger.ownerId == state.currentUserId
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = LedgerTheme.colors.cardSoft,
                    border = BorderStroke(1.5.dp, LedgerTheme.colors.mintBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeLedger.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = if (isOwnerOfActive) {
                                        "${strings.inviteCodeLabel}: ${activeLedger.inviteCode}"
                                    } else {
                                        strings.friendModeBadge
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontFamily = if (isOwnerOfActive) JetBrainsMono else MaterialTheme.typography.titleSmall.fontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            if (isOwnerOfActive) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = LedgerTheme.colors.mintHighlight,
                                ) {
                                    Text(
                                        text = "${activeLedger.memberUids.size}",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontFamily = JetBrainsMono,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }

                        if (!isOwnerOfActive) {
                            Text(
                                text = strings.friendModeDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = { onLeaveGroup(activeLedger) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("leave_group_button"),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, LedgerTheme.colors.dangerText.copy(alpha = 0.5f)),
                            ) {
                                Text(strings.leaveGroup, color = LedgerTheme.colors.dangerText)
                            }
                        } else {

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onCopyCode(activeLedger.inviteCode) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("copy_invite_code"),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.copy, maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    val msg = "Total Hisab group '${activeLedger.name}' join karein!\nInvite Code: ${activeLedger.inviteCode}"
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, msg)
                                    }
                                    context.startActivity(Intent.createChooser(intent, strings.shareInvite))
                                },
                                modifier = Modifier.weight(1.2f).heightIn(min = 48.dp).testTag("share_invite_code"),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.shareInvite, maxLines = 1)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Text(
                            text = "${strings.membersLabel} (${state.activeLedgerMembers.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        state.activeLedgerMembers.forEach { member ->
                            val isOwnerRow = member.role == "owner"
                            val canRemove = activeLedger.ownerId == state.currentUserId && member.userId != state.currentUserId
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = member.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (isOwnerRow) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = LedgerTheme.colors.mintHighlight,
                                        ) {
                                            Text(
                                                text = strings.ownerBadge,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                                if (canRemove) {
                                    IconButton(
                                        onClick = { onRemoveMember(activeLedger, member) },
                                        modifier = Modifier.testTag("remove_member_${member.userId}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PersonRemove,
                                            contentDescription = strings.removeMember,
                                            tint = LedgerTheme.colors.dangerText,
                                        )
                                    }
                                }
                            }
                        }

                        }
                    }
                }
            }

            // Switch Mode / Groups list
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LedgerSelectRow(
                        title = strings.personalMode,
                        subtitle = "Local phone hisab",
                        selected = state.activeLedgerId.isBlank(),
                        onClick = { onSelectLedger("") },
                        testTag = "select_personal_ledger",
                    )
                    state.userLedgers.forEach { ledger ->
                        val isLedgerOwner = ledger.ownerId == state.currentUserId
                        LedgerSelectRow(
                            title = ledger.name,
                            subtitle = if (isLedgerOwner) {
                                "${strings.ownerBadge} • ${strings.inviteCodeLabel}: ${ledger.inviteCode} • ${ledger.memberUids.size}"
                            } else {
                                strings.friendModeBadge
                            },
                            selected = state.activeLedgerId == ledger.id,
                            onClick = { onSelectLedger(ledger.id) },
                            testTag = "select_ledger_${ledger.id}",
                        )
                    }
                }
            }

            // Join Friend Group by Code
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.joinGroup,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedTextField(
                        value = joinCode,
                        onValueChange = { joinCode = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(10) },
                        placeholder = { Text(strings.inviteCodeHint) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono),
                        modifier = Modifier.fillMaxWidth().testTag("join_code_input"),
                    )
                    Button(
                        onClick = {
                            if (joinCode.length >= 6) {
                                onJoinGroup(joinCode)
                                joinCode = ""
                            }
                        },
                        enabled = joinCode.length >= 6 && !state.isCloudBusy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("join_group_button"),
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.joinGroup)
                    }
                }
            }

            // Create New Friend Group
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.createGroup,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedTextField(
                        value = newGroupName,
                        onValueChange = { newGroupName = it.take(60) },
                        placeholder = { Text(strings.groupNameHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("create_group_name_input"),
                    )
                    Button(
                        onClick = {
                            if (newGroupName.isNotBlank()) {
                                onCreateGroup(newGroupName.trim())
                                newGroupName = ""
                            }
                        },
                        enabled = newGroupName.isNotBlank() && !state.isCloudBusy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("create_group_button"),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                        ),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.createGroup)
                    }
                }
            }
            if (state.cloudError != null) {
                Text(
                    text = state.cloudError,
                    style = MaterialTheme.typography.bodySmall,
                    color = LedgerTheme.colors.dangerText,
                )
            }
        }
    }
}

@Composable
private fun LedgerSelectRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) LedgerTheme.colors.mintHighlight else LedgerTheme.colors.cardSoft,
        border = BorderStroke(
            1.dp,
            if (selected) LedgerTheme.colors.mintBorder else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
