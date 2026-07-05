package com.ekip.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ekip.app.data.model.Group
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.ui.viewmodels.HomeViewModel
import com.ekip.app.util.UiState
import com.ekip.app.ui.components.EkipEmptyState
import com.ekip.app.ui.components.GroupCardSkeleton
import com.ekip.app.util.localize

sealed interface GroupGridItem {
    data class GroupItem(val group: Group) : GroupGridItem
    object NewGroupItem : GroupGridItem
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeView(
    isPersian: Boolean,
    currentUserId: String,
    vm: HomeViewModel,
    userDisplayName: String?,
    userAvatarLetter: String?,
    onToggleLanguage: () -> Unit,
    onCreateGroup: () -> Unit,
    onGroupClick: (String) -> Unit,
    onNavigateToExplore: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToProfile: () -> Unit
) {
    val pullToRefreshState = rememberPullToRefreshState()

    val displayName = remember(userDisplayName, isPersian) {
        val name = userDisplayName?.takeIf { it.isNotBlank() }
            ?: if (com.ekip.app.data.remote.DemoData.isDemoMode) {
                com.ekip.app.data.remote.DemoData.currentUser.displayName
            } else {
                null
            }
        name ?: (if (isPersian) "کاربر" else "User")
    }

    val avatarLetter = remember(userAvatarLetter, displayName) {
        val letter = userAvatarLetter?.takeIf { it.isNotBlank() }
            ?: if (com.ekip.app.data.remote.DemoData.isDemoMode) {
                com.ekip.app.data.remote.DemoData.currentUser.avatarLetter
            } else {
                null
            }
        letter ?: (displayName.firstOrNull()?.toString()?.uppercase() ?: "U")
    }

    val groups = if (vm.groupsState is UiState.Success) (vm.groupsState as UiState.Success<List<Group>>).data else emptyList()
    val gridItems = remember(groups) {
        val list = mutableListOf<GroupGridItem>()
        list.addAll(groups.map { GroupGridItem.GroupItem(it) })
        list.add(GroupGridItem.NewGroupItem)
        list.chunked(2)
    }

    LaunchedEffect(currentUserId) {
        if (currentUserId.isNotBlank()) {
            vm.fetchGroups(currentUserId)
            vm.refresh(currentUserId)
        }
    }

    PullToRefreshBox(
        isRefreshing = vm.groupsState is UiState.Loading,
        onRefresh = { vm.refresh(currentUserId) },
        state = pullToRefreshState,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(EkipTheme.colors.background)
                .statusBarsPadding()
        ) {
            // 1. User Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Circle initial avatar
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(EkipTheme.colors.bg3),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = avatarLetter,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = EkipTheme.colors.t1
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = displayName,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = EkipTheme.colors.t1,
                        modifier = Modifier.weight(1f)
                    )

                    // EN / FA Language Toggle capsule
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF0A0A0A))
                            .clickable { onToggleLanguage() }
                            .padding(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (!isPersian) Color.White else Color.Transparent)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "EN",
                                color = if (!isPersian) Color.Black else Color.White.copy(alpha = 0.4f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isPersian) Color.White else Color.Transparent)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "FA",
                                color = if (isPersian) Color.Black else Color.White.copy(alpha = 0.4f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 2. Section Header: My Groups
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isPersian) "گروه‌های من" else "My Groups",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = EkipTheme.colors.t1
                    )

                    // Limits capsule
                    Box(
                        modifier = Modifier
                            .border(0.5.dp, EkipTheme.colors.t3.copy(alpha = 0.4f), RoundedCornerShape(100.dp))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        val currentCount = if (vm.groupsState is UiState.Success) (vm.groupsState as UiState.Success<List<Group>>).data.size else 0
                        Text(
                            text = if (isPersian) "$currentCount / ۱۰ حداکثر" else "$currentCount / 10 max",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EkipTheme.colors.t2
                        )
                    }
                }
            }

            // 3. 2-Column Groups Grid Content
            when (val state = vm.groupsState) {
                is UiState.Loading -> {
                    items(3) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(modifier = Modifier.weight(1f)) { GroupCardSkeleton() }
                            Box(modifier = Modifier.weight(1f)) { GroupCardSkeleton() }
                        }
                    }
                }

                is UiState.Success -> {
                    items(gridItems) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            row.forEach { item ->
                                Box(modifier = Modifier.weight(1f)) {
                                    when (item) {
                                        is GroupGridItem.GroupItem -> {
                                            GroupCard(
                                                group = item.group,
                                                isPersian = isPersian,
                                                onClick = { onGroupClick(item.group.id) }
                                            )
                                        }
                                        is GroupGridItem.NewGroupItem -> {
                                            NewGroupDashedCard(
                                                isPersian = isPersian,
                                                onClick = onCreateGroup
                                            )
                                        }
                                    }
                                }
                            }
                            if (row.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        EkipEmptyState(
                            emoji = "⚠️",
                            title = if (isPersian) "خطا" else "Error",
                            description = state.message,
                            isPersian = isPersian,
                            ctaText = if (isPersian) "تلاش مجدد" else "Retry",
                            onCtaClick = { vm.fetchGroups(currentUserId) }
                        )
                    }
                }

                else -> {
                    item {
                        NewGroupDashedCard(
                            isPersian = isPersian,
                            onClick = onCreateGroup
                        )
                    }
                }
            }

            // 4. Section Header: Recent Activity
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (isPersian) "فعالیت‌های اخیر" else "Recent Activity",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = EkipTheme.colors.t1,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            // 5. Recent Activity List
            when (val actState = vm.recentActivityState) {
                is UiState.Success -> {
                    val photos = actState.data
                    if (photos.isEmpty()) {
                        item {
                            RecentActivityPlaceholder(isPersian = isPersian)
                        }
                    } else {
                        items(photos.take(5)) { photo ->
                            val profile = vm.uploaderProfiles[photo.uploadedBy]
                            val uploaderName = profile?.displayName ?: (if (photo.uploadedBy == "demo-user-123") (if (isPersian) "علی کریمی" else "Ali Karimi") else (if (isPersian) "کاربر" else "User"))
                            val actionText = if (photo.caption.isNotBlank()) {
                                if (isPersian) "عکس جدیدی بارگذاری کرد: «${photo.caption}»" else "uploaded a photo: \"${photo.caption}\""
                            } else {
                                if (isPersian) "عکس جدیدی بارگذاری کرد" else "uploaded a photo"
                            }
                            val timeText = formatRelativeTime(photo.createdAt, isPersian)
                            RecentActivityRow(
                                uploaderName = uploaderName,
                                actionText = actionText,
                                timeText = timeText
                            )
                        }
                    }
                }
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = EkipTheme.colors.primary,
                                strokeWidth = 2.dp
                            )
                        }
                    }
                }
                else -> {
                    item {
                        RecentActivityPlaceholder(isPersian = isPersian)
                    }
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
        colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            // Cover Image with "NEW" indicator capsule
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .background(EkipTheme.colors.bg3),
                contentAlignment = Alignment.Center
            ) {
                if (group.coverUrl != null && group.coverUrl.isNotBlank()) {
                    AsyncImage(
                        model = group.coverUrl,
                        contentDescription = group.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    // Warm elegant gradient fallback
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    listOf(Color(0xFFD4C5B0), Color(0xFFB8A898))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = group.name.localize(isPersian).take(1).uppercase(),
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                // High fidelity "NEW" capsule badge
                if (group.photoCount > 0) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.5f))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF34C759))
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isPersian) "${group.photoCount} جدید" else "${group.photoCount} NEW",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 11.dp)
            ) {
                Text(
                    text = group.name.localize(isPersian).uppercase(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = EkipTheme.colors.t1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Overlapping stacked avatars
                OverlappingAvatars(membersCount = group.memberCount)

                Spacer(modifier = Modifier.height(7.dp))

                val defaultLocation = if (group.name.contains("طبیعت") || group.name.contains("Nature")) {
                    if (isPersian) "کیش" else "Kish"
                } else {
                    if (isPersian) "عمومی" else "General"
                }
                val timeString = formatRelativeTime(group.createdAt, isPersian)

                Text(
                    text = if (timeString.isNotBlank()) "$defaultLocation · $timeString" else defaultLocation,
                    fontSize = 11.sp,
                    color = EkipTheme.colors.t2,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun NewGroupDashedCard(
    isPersian: Boolean,
    onClick: () -> Unit
) {
    val t3Color = EkipTheme.colors.t3

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(230.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val stroke = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                    )
                    drawRoundRect(
                        color = t3Color.copy(alpha = 0.5f),
                        style = stroke,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx())
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .drawBehind {
                            val stroke = Stroke(
                                width = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                            )
                            drawCircle(
                                color = t3Color,
                                style = stroke
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = EkipTheme.colors.t2,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (isPersian) "گروه جدید" else "New Group",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = EkipTheme.colors.t2
                )
            }
        }
    }
}

@Composable
fun OverlappingAvatars(membersCount: Int) {
    val initials = listOf("A", "S", "K", "R")
    val bgColors = listOf(Color(0xFFD4C5B5), Color(0xFFC5D4D0), Color(0xFFD0C8D4), Color(0xFFD4CCC0))
    val textColors = listOf(Color(0xFF7A6050), Color(0xFF507A70), Color(0xFF6A607A), Color(0xFF7A7060))

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        val displayCount = if (membersCount > 4) 4 else membersCount
        for (i in 0 until displayCount) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .offset(x = (-6 * i).dp)
                    .clip(CircleShape)
                    .background(bgColors[i % bgColors.size])
                    .border(1.5.dp, EkipTheme.colors.background, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials[i % initials.size],
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColors[i % textColors.size]
                )
            }
        }
        if (membersCount > 4) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .offset(x = (-6 * 4).dp)
                    .clip(CircleShape)
                    .background(EkipTheme.colors.bg3)
                    .border(1.5.dp, EkipTheme.colors.background, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+${membersCount - 4}",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t2
                )
            }
        }
    }
}

@Composable
private fun RecentActivityRow(
    uploaderName: String,
    actionText: String,
    timeText: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.surface),
        border = BorderStroke(0.5.dp, EkipTheme.colors.t3.copy(alpha = 0.15f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(EkipTheme.colors.bg3),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = uploaderName.firstOrNull()?.toString()?.uppercase() ?: "A",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t1
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = EkipTheme.colors.t1)) {
                            append("$uploaderName ")
                        }
                        append(actionText)
                    },
                    fontSize = 13.sp,
                    color = EkipTheme.colors.t2,
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = timeText,
                    fontSize = 12.sp,
                    color = EkipTheme.colors.t2,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun RecentActivityPlaceholder(isPersian: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isPersian) "فعالیتی یافت نشد" else "No recent activity",
            fontSize = 13.sp,
            color = EkipTheme.colors.t2,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun formatRelativeTime(isoString: String, isPersian: Boolean): String {
    if (isoString.isBlank()) return ""
    try {
        val normalized = isoString.replace(" ", "T").let {
            if (!it.contains("Z") && !it.contains("+") && !it.contains("-", true)) {
                it + "Z"
            } else it
        }
        val instant = java.time.Instant.parse(normalized)
        val now = java.time.Instant.now()
        val duration = java.time.Duration.between(instant, now)
        val seconds = java.lang.Math.abs(duration.seconds)
        return when {
            seconds < 60 -> if (isPersian) "الان" else "just now"
            seconds < 3600 -> {
                val minutes = seconds / 60
                if (isPersian) "$minutes دقیقه پیش" else "${minutes}m ago"
            }
            seconds < 86400 -> {
                val hours = seconds / 3600
                if (isPersian) "$hours ساعت پیش" else "${hours}h ago"
            }
            else -> {
                val days = seconds / 86400
                if (isPersian) "$days روز پیش" else "${days}d ago"
            }
        }
    } catch (e: Exception) {
        return isoString.substringBefore("T").substringBefore(" ")
    }
}
