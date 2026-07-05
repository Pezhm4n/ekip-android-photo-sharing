package com.ekip.app.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.localization.Strings
import com.ekip.app.localization.localizedString
import com.ekip.app.R

@Composable
fun CreateGroupSheet(
    isPersian: Boolean,
    groupName: String,
    onGroupNameChange: (String) -> Unit,
    isPublic: Boolean,
    onToggleVisibility: (Boolean) -> Unit,
    onCreateGroup: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(Strings.createGroupBtn.get(isPersian), fontSize = 24.sp, fontWeight = FontWeight.Black, color = EkipTheme.colors.t1, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Text(Strings.createGroupDesc.get(isPersian), fontSize = 13.sp, color = EkipTheme.colors.t2, modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = TextAlign.Center)
        
        Spacer(modifier = Modifier.height(18.dp))
        
        // Visibility Option Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(EkipTheme.colors.card)
                .border(1.dp, EkipTheme.colors.sep, RoundedCornerShape(12.dp))
                .clickable { onToggleVisibility(!isPublic) }
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (isPublic) "🌐" else "🔒", fontSize = 18.sp)
                Column {
                    Text(Strings.publicAccess.get(isPersian), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = EkipTheme.colors.t1)
                    Text(
                        if (isPublic) Strings.publicAccessDesc.get(isPersian) else Strings.privateAccessDesc.get(isPersian),
                        fontSize = 11.sp,
                        color = EkipTheme.colors.t3
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(if (isPublic) EkipTheme.colors.fill else EkipTheme.colors.bg2)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isPublic) Strings.public.get(isPersian) else Strings.private.get(isPersian),
                    color = if (isPublic) EkipTheme.colors.fillText else EkipTheme.colors.t2,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp
                )
            }
        }
        
        Spacer(modifier = Modifier.height(14.dp))
        
        // Group Name input
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(EkipTheme.colors.bg2)
                .padding(16.dp)
        ) {
            BasicTextField(
                value = groupName,
                onValueChange = onGroupNameChange,
                textStyle = TextStyle(color = EkipTheme.colors.t1, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
                decorationBox = { innerTextField ->
                    if (groupName.isEmpty()) {
                        Text(Strings.enterGroupName.get(isPersian), color = EkipTheme.colors.t4)
                    }
                    innerTextField()
                }
            )
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Button(
            onClick = onCreateGroup,
            colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.fill),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp),
            enabled = groupName.isNotEmpty()
        ) {
            Text(Strings.createGroupBtn.get(isPersian), color = EkipTheme.colors.fillText, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun VisibilitySheet(isPersian: Boolean, onSelectMembers: () -> Unit, onDismiss: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = localizedString(R.string.visibility_title, isPersian),
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            color = EkipTheme.colors.t1,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Divider(color = EkipTheme.colors.sep, modifier = Modifier.padding(vertical = 12.dp))
        OptionRow(
            title = localizedString(R.string.all_group_members_title, isPersian),
            desc = localizedString(R.string.all_group_members_desc, isPersian),
            isSelected = true,
            onClick = {}
        )
        Divider(color = EkipTheme.colors.sep)
        OptionRow(
            title = localizedString(R.string.select_members_title, isPersian),
            desc = localizedString(R.string.select_members_desc, isPersian),
            isSelected = false,
            onClick = onSelectMembers
        )
        Divider(color = EkipTheme.colors.sep)
        OptionRow(
            title = localizedString(R.string.only_me_title, isPersian),
            desc = localizedString(R.string.only_me_desc, isPersian),
            isSelected = false,
            onClick = {}
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.bg2),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(Strings.cancel.get(isPersian), color = EkipTheme.colors.t1, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun OptionRow(title: String, desc: String, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = EkipTheme.colors.t1)
            Text(desc, fontSize = 13.sp, color = EkipTheme.colors.t3, modifier = Modifier.padding(top = 2.dp))
        }
        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(EkipTheme.colors.fill),
                contentAlignment = Alignment.Center
            ) {
                Text("✓", color = EkipTheme.colors.fillText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun SelectMembersSheet(isPersian: Boolean, selectedCount: Int, onSelectAll: () -> Unit, onDismiss: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(Strings.selectGroupMembers.get(isPersian), fontSize = 22.sp, fontWeight = FontWeight.Black, color = EkipTheme.colors.t1, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = String.format(localizedString(R.string.selected_count_format, isPersian), selectedCount),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = EkipTheme.colors.t2
            )
            Text(
                text = localizedString(R.string.select_all_btn, isPersian),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = EkipTheme.colors.blue,
                modifier = Modifier.clickable { onSelectAll() }
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.fill),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(
                text = String.format(localizedString(R.string.done_selected_format, isPersian), selectedCount),
                color = EkipTheme.colors.fillText,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun QuickActionsSheet(
    isPersian: Boolean,
    onCreateGroup: () -> Unit,
    onUpload: () -> Unit,
    onScanQR: () -> Unit,
    onInvite: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = localizedString(R.string.quick_actions_title, isPersian),
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            color = EkipTheme.colors.t1,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            textAlign = TextAlign.Center
        )
        Divider(color = EkipTheme.colors.sep)
        
        QuickActionItem(
            title = localizedString(R.string.action_create_group, isPersian),
            desc = localizedString(R.string.action_create_group_desc, isPersian),
            onClick = onCreateGroup
        )
        Divider(color = EkipTheme.colors.sep)
        
        QuickActionItem(
            title = localizedString(R.string.action_upload_photos, isPersian),
            desc = localizedString(R.string.action_upload_photos_desc, isPersian),
            onClick = onUpload
        )
        Divider(color = EkipTheme.colors.sep)
        
        QuickActionItem(
            title = localizedString(R.string.action_scan_qr, isPersian),
            desc = localizedString(R.string.action_scan_qr_desc, isPersian),
            onClick = onScanQR
        )
        Divider(color = EkipTheme.colors.sep)
        
        QuickActionItem(
            title = localizedString(R.string.action_invite_friends, isPersian),
            desc = localizedString(R.string.action_invite_friends_desc, isPersian),
            onClick = onInvite
        )
        Spacer(modifier = Modifier.height(6.dp))
        
        Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.bg2),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(
                text = Strings.cancel.get(isPersian),
                color = EkipTheme.colors.t1,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun QuickActionItem(title: String, desc: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = EkipTheme.colors.t1)
            Text(desc, fontSize = 12.sp, color = EkipTheme.colors.t3, modifier = Modifier.padding(top = 2.dp))
        }
        Text("›", fontSize = 18.sp, color = EkipTheme.colors.t3)
    }
}

@Composable
fun EditPhotoSheet(isPersian: Boolean, onDismiss: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = localizedString(R.string.edit_photo_title, isPersian),
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            color = EkipTheme.colors.t1,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Divider(color = EkipTheme.colors.sep)
        QuickActionItem(
            title = localizedString(R.string.edit_caption_permissions, isPersian),
            desc = localizedString(R.string.owner_only_desc, isPersian),
            onClick = onDismiss
        )
        Divider(color = EkipTheme.colors.sep)
        QuickActionItem(
            title = localizedString(R.string.sheet_collaborative_edit, isPersian),
            desc = localizedString(R.string.sheet_collaborative_edit_desc, isPersian),
            onClick = onDismiss
        )
        Divider(color = EkipTheme.colors.sep)
        QuickActionItem(
            title = localizedString(R.string.delete_photo_title, isPersian),
            desc = localizedString(R.string.delete_photo_desc, isPersian),
            onClick = onDismiss
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.bg2),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(Strings.cancel.get(isPersian), color = EkipTheme.colors.t1, fontWeight = FontWeight.Bold)
        }
    }
}
