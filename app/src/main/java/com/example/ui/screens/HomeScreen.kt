package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Group
import com.example.data.remote.SupabaseClient
import com.example.ui.components.EkipEmptyState
import com.example.ui.components.GroupCardSkeleton
import com.example.ui.theme.EkipTheme
import com.example.ui.viewmodels.HomeViewModel
import com.example.util.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeView(
    isPersian: Boolean,
    onCreateGroup: () -> Unit,
    onGroupClick: (String) -> Unit,
    onNavigateToExplore: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToProfile: () -> Unit
) {
    val vm = remember { HomeViewModel() }
    val pullToRefreshState = rememberPullToRefreshState()

    val currentUserId = remember {
        try {
            SupabaseClient.client.auth.currentUserOrNull()?.id ?: ""
        } catch (_: Exception) { "" }
    }

    LaunchedEffect(currentUserId) {
        if (currentUserId.isNotBlank()) {
            vm.fetchGroups(currentUserId)
        }
    }

    PullToRefreshBox(
        isRefreshing = vm.groupsState is UiState.Loading,
        onRefresh = { vm.refresh(currentUserId) },
        state = pullToRefreshState,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(EkipTheme.colors.background)
        ) {
            // Top Bar
            TopAppBar(
                title = {
                    Text(
                        text = if (isPersian) "اکیپ" else "Ekip",
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = EkipTheme.colors.t1
                    )
                },
                actions = {
                    IconButton(onClick = onNavigateToExplore) {
                        Icon(
                            imageVector = Icons.Filled.Explore,
                            contentDescription = if (isPersian) "اکتشاف" else "Explore",
                            tint = EkipTheme.colors.t1,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(onClick = onNavigateToNotifications) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = if (isPersian) "اعلان‌ها" else "Notifications",
                            tint = EkipTheme.colors.t1,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(onClick = onNavigateToProfile) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = if (isPersian) "پروفایل" else "Profile",
                            tint = EkipTheme.colors.t1,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EkipTheme.colors.background
                )
            )

            when (val state = vm.groupsState) {
                is UiState.Loading -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(6) {
                            GroupCardSkeleton()
                        }
                    }
                }

                is UiState.Success -> {
                    val groups = state.data
                    if (groups.isEmpty()) {
                        EkipEmptyState(
                            emoji = "📸",
                            title = if (isPersian) "هنوز گروهی نداری!" else "No groups yet!",
                            description = if (isPersian)
                                "یه گروه بساز و عکس‌هاتو با دوستانت به اشتراک بذار"
                            else
                                "Create a group and share your photos with friends",
                            isPersian = isPersian,
                            ctaText = if (isPersian) "ساخت گروه" else "Create Group",
                            onCtaClick = onCreateGroup
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item {
                                // Recent activity section
                                Text(
                                    text = if (isPersian) "فعالیت‌های اخیر" else "Recent Activity",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EkipTheme.colors.t1,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }

                            items(groups, key = { it.id }) { group ->
                                GroupCard(
                                    group = group,
                                    isPersian = isPersian,
                                    onClick = { onGroupClick(group.id) }
                                )
                            }

                            item {
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }
                    }
                }

                is UiState.Error -> {
                    EkipEmptyState(
                        emoji = "⚠️",
                        title = if (isPersian) "خطا" else "Error",
                        description = state.message,
                        isPersian = isPersian,
                        ctaText = if (isPersian) "تلاش مجدد" else "Retry",
                        onCtaClick = { vm.fetchGroups(currentUserId) }
                    )
                }

                is UiState.Empty -> {
                    EkipEmptyState(
                        emoji = "👋",
                        title = if (isPersian) "خوش آمدید!" else "Welcome!",
                        description = if (isPersian)
                            "برای شروع یک گروه بسازید یا به گروه‌های موجود بپیوندید"
                        else
                            "Create a group or join existing ones to get started",
                        isPersian = isPersian,
                        ctaText = if (isPersian) "ساخت گروه" else "Create Group",
                        onCtaClick = onCreateGroup
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupCard(
    group: Group,
    isPersian: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.surface)
    ) {
        Column {
            // Cover image placeholder
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .background(EkipTheme.colors.bg3),
                contentAlignment = Alignment.Center
            ) {
                if (group.coverPhotoUrl.isNotBlank()) {
                    // Coil image would go here
                    androidx.compose.material3.Text(
                        text = group.name.take(2).uppercase(),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = EkipTheme.colors.t3
                    )
                } else {
                    androidx.compose.material3.Text(
                        text = group.name.take(2).uppercase(),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = EkipTheme.colors.t3
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Text(
                    text = group.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (group.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = group.description,
                        fontSize = 12.sp,
                        color = EkipTheme.colors.t3,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StackedAvatars(
                        profiles = emptyList(), // Would need member data from API
                        avatarSize = 24.dp
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = if (isPersian) "اعضا" else "Members",
                            tint = EkipTheme.colors.t3,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isPersian) {
                                "${group.memberCount} عضو"
                            } else {
                                "${group.memberCount} members"
                            },
                            fontSize = 12.sp,
                            color = EkipTheme.colors.t3
                        )
                    }
                }
            }
        }
    }
}
