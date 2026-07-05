package com.ekip.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekip.app.data.model.GroupMember
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.util.localize

/**
 * BottomSheet for fine-grained permission control over group members.
 * Admin can toggle invite, album creation, and delete permissions per member.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPermissionsSheet(
    isPersian: Boolean,
    members: List<GroupMember>,
    onToggleInvite: (userId: String, enabled: Boolean) -> Unit,
    onToggleCreateAlbums: (userId: String, enabled: Boolean) -> Unit,
    onToggleDelete: (userId: String, enabled: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = EkipTheme.colors.card,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(EkipTheme.colors.t4)
            )
        },
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(
                text = if (isPersian) "دسترسی‌های اعضا" else "Member Permissions",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = EkipTheme.colors.t1
            )

            Spacer(Modifier.height(16.dp))

            LazyColumn {
                items(
                    items = members.filter { it.role != "creator" },
                    key = { it.userId }
                ) { member ->
                    PermissionRow(
                        member = member,
                        isPersian = isPersian,
                        onToggleInvite = { onToggleInvite(member.userId, it) },
                        onToggleCreateAlbums = { onToggleCreateAlbums(member.userId, it) },
                        onToggleDelete = { onToggleDelete(member.userId, it) }
                    )
                    HorizontalDivider(
                        color = EkipTheme.colors.bg3,
                        thickness = 0.5.dp
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PermissionRow(
    member: GroupMember,
    isPersian: Boolean,
    onToggleInvite: (Boolean) -> Unit,
    onToggleCreateAlbums: (Boolean) -> Unit,
    onToggleDelete: (Boolean) -> Unit
) {
    var inviteChecked by remember { mutableStateOf(member.canInvite) }
    var createChecked by remember { mutableStateOf(member.canCreateAlbums) }
    var deleteChecked by remember { mutableStateOf(member.canDeleteOthers) }

    val displayNameLocalized = member.displayName.localize(isPersian)

    Column(modifier = Modifier.padding(vertical = 12.dp)) {
        // ── User info row ──────────────────────────────────────────────
        Row(verticalAlignment = Alignment.CenterVertically) {
            ColoredAvatar(
                letter = member.avatarLetter ?: "",
                avatarUrl = member.avatarUrl,
                avatarSize = 36.dp
            )

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = displayNameLocalized,
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t1
                )
                Text(
                    text = "@${member.username}",
                    color = EkipTheme.colors.t3,
                    fontSize = 12.sp
                )
            }

            RoleBadge(role = member.role)
        }

        Spacer(Modifier.height(8.dp))

        // ── Permission switches ────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            PermissionSwitch(
                label = if (isPersian) "دعوت" else "Invite",
                checked = inviteChecked,
                onCheckedChange = { inviteChecked = it; onToggleInvite(it) },
                contentDescription = if (isPersian) "اجازه دعوت برای $displayNameLocalized" else "Invite permission for $displayNameLocalized"
            )
            PermissionSwitch(
                label = if (isPersian) "آلبوم" else "Album",
                checked = createChecked,
                onCheckedChange = { createChecked = it; onToggleCreateAlbums(it) },
                contentDescription = if (isPersian) "اجازه ساخت آلبوم برای $displayNameLocalized" else "Album creation permission for $displayNameLocalized"
            )
            PermissionSwitch(
                label = if (isPersian) "حذف" else "Delete",
                checked = deleteChecked,
                onCheckedChange = { deleteChecked = it; onToggleDelete(it) },
                contentDescription = if (isPersian) "اجازه حذف برای $displayNameLocalized" else "Delete permission for $displayNameLocalized"
            )
        }
    }
}

@Composable
private fun PermissionSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    contentDescription: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = EkipTheme.colors.t3
        )
    }
}

@Composable
private fun RoleBadge(role: String) {
    if (role == "admin") {
        Text(
            text = "Admin",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = EkipTheme.colors.blue,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(EkipTheme.colors.blue.copy(alpha = 0.15f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
