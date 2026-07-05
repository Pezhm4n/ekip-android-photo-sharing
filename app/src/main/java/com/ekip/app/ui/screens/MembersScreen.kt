package com.ekip.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ekip.app.data.model.GroupMember
import com.ekip.app.ui.components.EkipEmptyState
import com.ekip.app.ui.components.SnackbarEffect
import com.ekip.app.ui.components.getAvatarColor
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.ui.viewmodels.MembersViewModel
import com.ekip.app.util.UiState
import com.ekip.app.util.localize
import com.ekip.app.util.rememberSnackbarHostState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MembersView(
    groupId: String,
    groupName: String,
    isPersian: Boolean,
    onBack: () -> Unit,
    maxMembers: Int = 50
) {
    val vm: MembersViewModel = hiltViewModel()
    val snackbarHostState = rememberSnackbarHostState()

    SnackbarEffect(events = vm.events, snackbarHostState = snackbarHostState, isPersian = isPersian)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EkipTheme.colors.background)
    ) {
        TopAppBar(
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = if (isPersian) "بازگشت" else "Back",
                        tint = EkipTheme.colors.t1
                    )
                }
            },
            title = {
                Text(
                    text = if (isPersian) "اعضا" else "Members",
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t1
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = EkipTheme.colors.background
            )
        )

        // Search bar
        OutlinedTextField(
            value = vm.searchQuery,
            onValueChange = { vm.onSearchQueryChanged(it) },
            placeholder = {
                Text(
                    text = if (isPersian) "جستجوی اعضا..." else "Search members...",
                    color = EkipTheme.colors.t3
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = EkipTheme.colors.t3
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = EkipTheme.colors.primary,
                unfocusedBorderColor = EkipTheme.colors.bg3,
                focusedContainerColor = EkipTheme.colors.surface,
                unfocusedContainerColor = EkipTheme.colors.surface
            ),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        // Capacity bar
        val totalMembers = (vm.membersState as? UiState.Success)?.data?.size ?: 0
        val progress = totalMembers.toFloat() / maxMembers
        val isFull = totalMembers >= maxMembers

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isPersian) "$totalMembers از $maxMembers عضو" else "$totalMembers / $maxMembers members",
                    fontSize = 12.sp,
                    color = EkipTheme.colors.t3
                )
                if (isFull) {
                    Text(
                        text = if (isPersian) "ظرفیت پر است" else "Full",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = EkipTheme.colors.error
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = if (isFull) EkipTheme.colors.error else EkipTheme.colors.primary,
                trackColor = EkipTheme.colors.bg3
            )
        }

        when (val membersState = vm.membersState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = EkipTheme.colors.primary)
                }
            }

            is UiState.Success -> {
                val filtered = vm.getFilteredMembers()
                val pending = vm.pendingMembers

                if (filtered.isEmpty() && pending.isEmpty()) {
                    EkipEmptyState(
                        emoji = "🔍",
                        title = if (isPersian) "نتیجه‌ای یافت نشد" else "No results",
                        description = if (isPersian) "عضو دیگری با این نام یافت نشد" else "No members found with this name",
                        isPersian = isPersian
                    )
                } else {
                    val admins = filtered.filter { it.role == "admin" }
                    val regulars = filtered.filter { it.role != "admin" }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Pending Approval section (only for admin, when pending not empty)
                        if (vm.isCurrentUserAdmin && pending.isNotEmpty()) {
                            item {
                                Text(
                                    text = if (isPersian) "در انتظار تایید" else "Pending Approval",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EkipTheme.colors.orange,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                            items(pending, key = { it.userId }) { member ->
                                PendingMemberItem(
                                    member = member,
                                    isPersian = isPersian,
                                    onApprove = { vm.approveMember(member.userId) },
                                    onReject = { vm.rejectMember(member.userId) }
                                )
                            }
                        }

                        if (admins.isNotEmpty()) {
                            item {
                                Text(
                                    text = if (isPersian) "مدیران" else "Admins",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EkipTheme.colors.t2,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                            items(admins, key = { it.userId }) { member ->
                                MemberItem(
                                    member = member,
                                    isCurrentUserAdmin = vm.isCurrentUserAdmin,
                                    isPersian = isPersian,
                                    onRemove = { vm.removeMember(member.userId) },
                                    onMakeAdmin = null
                                )
                            }
                        }

                        if (regulars.isNotEmpty()) {
                            item {
                                Text(
                                    text = if (isPersian) "اعضا" else "Members",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EkipTheme.colors.t2,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                            items(regulars, key = { it.userId }) { member ->
                                MemberItem(
                                    member = member,
                                    isCurrentUserAdmin = vm.isCurrentUserAdmin,
                                    isPersian = isPersian,
                                    onRemove = { vm.removeMember(member.userId) },
                                    onMakeAdmin = { vm.makeAdmin(member.userId) }
                                )
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(80.dp))
                        }
                    }
                }
            }

            is UiState.Error -> {
                EkipEmptyState(
                    emoji = "⚠️",
                    title = if (isPersian) "خطا" else "Error",
                    description = membersState.message,
                    isPersian = isPersian
                )
            }

            is UiState.Empty -> {}
        }
    }
}

@Composable
private fun PendingMemberItem(
    member: GroupMember,
    isPersian: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val displayNameLocalized = member.displayName.localize(isPersian)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(getAvatarColor(displayNameLocalized)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = (displayNameLocalized.take(2)).uppercase(),
                color = EkipTheme.colors.onPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayNameLocalized,
                fontWeight = FontWeight.Medium,
                color = EkipTheme.colors.t1,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (member.username.isNotBlank()) {
                Text(
                    text = "@${member.username}",
                    fontSize = 12.sp,
                    color = EkipTheme.colors.t3,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Approve button
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(EkipTheme.colors.blue)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onApprove
                )
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = if (isPersian) "تایید" else "Approve",
                color = EkipTheme.colors.onPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Reject button
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(EkipTheme.colors.error.copy(alpha = 0.2f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onReject
                )
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = if (isPersian) "رد" else "Reject",
                color = EkipTheme.colors.error,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MemberItem(
    member: GroupMember,
    isCurrentUserAdmin: Boolean,
    isPersian: Boolean,
    onRemove: () -> Unit,
    onMakeAdmin: (() -> Unit)?
) {
    var showMenu by remember { mutableStateOf(false) }
    val displayNameLocalized = member.displayName.localize(isPersian)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(getAvatarColor(displayNameLocalized)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = displayNameLocalized.take(2).uppercase(),
                color = EkipTheme.colors.onPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayNameLocalized,
                fontWeight = FontWeight.Medium,
                color = EkipTheme.colors.t1,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (member.username.isNotBlank()) {
                Text(
                    text = "@${member.username}",
                    fontSize = 12.sp,
                    color = EkipTheme.colors.t3,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (member.role == "admin") {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(EkipTheme.colors.primary.copy(alpha = 0.15f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isPersian) "مدیر" else "Admin",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = EkipTheme.colors.primary
                )
            }
        }

        if (isCurrentUserAdmin && member.role != "admin") {
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Filled.MoreHoriz,
                        contentDescription = if (isPersian) "بیشتر" else "More",
                        tint = EkipTheme.colors.t3
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    if (onMakeAdmin != null) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (isPersian) "ارتقا به مدیر" else "Make Admin",
                                    color = EkipTheme.colors.t1
                                )
                            },
                            onClick = {
                                showMenu = false
                                onMakeAdmin()
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = EkipTheme.colors.t1
                                )
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (isPersian) "حذف از گروه" else "Remove from group",
                                color = EkipTheme.colors.error
                            )
                        },
                        onClick = {
                            showMenu = false
                            onRemove()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.PersonRemove,
                                contentDescription = null,
                                tint = EkipTheme.colors.error
                            )
                        }
                    )
                }
            }
        }
    }
}
