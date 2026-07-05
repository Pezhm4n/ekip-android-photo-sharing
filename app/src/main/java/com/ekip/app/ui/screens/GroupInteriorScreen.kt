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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ekip.app.data.model.Album
import com.ekip.app.data.model.Group
import com.ekip.app.data.model.GroupMember
import com.ekip.app.data.model.Photo
import coil.compose.AsyncImage
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.layout.aspectRatio
import com.ekip.app.ui.components.AlbumCardSkeleton
import com.ekip.app.ui.components.EkipEmptyState
import com.ekip.app.ui.components.ProfileItem
import com.ekip.app.ui.components.StackedAvatars
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.ui.viewmodels.GroupViewModel
import com.ekip.app.util.UiState
import com.ekip.app.util.localize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupInteriorView(
    groupId: String,
    isPersian: Boolean,
    onBack: () -> Unit,
    onAlbumClick: (String) -> Unit,
    onCreateAlbum: () -> Unit,
    onMemberClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    onPhotoClick: (String) -> Unit
) {
    val vm: GroupViewModel = hiltViewModel()
    val tabs = if (isPersian) listOf("آلبوم‌ها", "اعضا", "عکس‌ها") else listOf("Albums", "Members", "Photos")

    LaunchedEffect(groupId) {
        // ViewModel already fetches in init
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EkipTheme.colors.background)
    ) {
        // Top Bar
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
                when (val state = vm.groupState) {
                    is UiState.Success -> {
                        Text(
                            text = state.data.name.localize(isPersian),
                            fontWeight = FontWeight.Bold,
                            color = EkipTheme.colors.t1
                        )
                    }
                    else -> {
                        Text(
                            text = if (isPersian) "گروه" else "Group",
                            fontWeight = FontWeight.Bold,
                            color = EkipTheme.colors.t1
                        )
                    }
                }
            },
            actions = {
                IconButton(onClick = onSettingsClick) {
                    Icon(
                        imageVector = Icons.Filled.MoreHoriz,
                        contentDescription = if (isPersian) "تنظیمات" else "Settings",
                        tint = EkipTheme.colors.t1
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = EkipTheme.colors.background
            )
        )

        // Group Cover / Info
        when (val groupState = vm.groupState) {
            is UiState.Success -> {
                val group = groupState.data
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .background(EkipTheme.colors.bg3),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = group.name.localize(isPersian).take(2).uppercase(),
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                        color = EkipTheme.colors.t3
                    )
                }

                // Members strip with StackedAvatars
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (val memberState = vm.membersState) {
                        is UiState.Success -> {
                            val members = memberState.data
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StackedAvatars(
                                    profiles = members.map { m ->
                                        ProfileItem(
                                            id = m.userId,
                                            avatarLetter = m.avatarLetter ?: "",
                                            displayName = m.displayName
                                        )
                                    },
                                    avatarSize = 28.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isPersian) "${members.size} عضو" else "${members.size} members",
                                    fontSize = 14.sp,
                                    color = EkipTheme.colors.t2
                                )
                            }
                        }
                        else -> {}
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = EkipTheme.colors.t3,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "0",
                            fontSize = 12.sp,
                            color = EkipTheme.colors.t3
                        )
                    }
                }
            }
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .background(EkipTheme.colors.bg3)
                )
            }
            is UiState.Error -> {
                EkipEmptyState(
                    emoji = "⚠️",
                    title = if (isPersian) "خطا" else "Error",
                    description = groupState.message,
                    isPersian = isPersian
                )
            }
            is UiState.Empty -> {}
        }

        // Tab Row
        ScrollableTabRow(
            selectedTabIndex = vm.selectedTab,
            containerColor = EkipTheme.colors.background,
            contentColor = EkipTheme.colors.primary,
            edgePadding = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = vm.selectedTab == index,
                    onClick = { vm.selectTab(index) },
                    text = {
                        Text(
                            text = title,
                            fontWeight = if (vm.selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                            color = if (vm.selectedTab == index) EkipTheme.colors.primary else EkipTheme.colors.t3
                        )
                    }
                )
            }
        }

        // Tab Content
        when (vm.selectedTab) {
            0 -> AlbumsTab(
                albumsState = vm.albumsState,
                isPersian = isPersian,
                onAlbumClick = onAlbumClick,
                onCreateAlbum = onCreateAlbum
            )
            1 -> MembersTab(
                membersState = vm.membersState,
                isPersian = isPersian,
                onMemberClick = onMemberClick
            )
            2 -> PhotosTab(
                photosState = vm.photosState,
                isPersian = isPersian,
                onPhotoClick = onPhotoClick
            )
        }
    }
}

@Composable
private fun AlbumsTab(
    albumsState: UiState<List<Album>>,
    isPersian: Boolean,
    onAlbumClick: (String) -> Unit,
    onCreateAlbum: () -> Unit
) {
    when (albumsState) {
        is UiState.Loading -> {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(4) {
                    AlbumCardSkeleton()
                }
            }
        }
        is UiState.Success -> {
            val albums = albumsState.data.sortedBy { if (it.isDefault) 0 else 1 }
            if (albums.isEmpty()) {
                EkipEmptyState(
                    emoji = "📁",
                    title = if (isPersian) "آلبومی وجود ندارد" else "No albums yet",
                    description = if (isPersian) "اولین آلبوم را بسازید" else "Create the first album",
                    isPersian = isPersian,
                    ctaText = if (isPersian) "ساخت آلبوم" else "Create Album",
                    onCtaClick = onCreateAlbum
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(albums, key = { it.id }) { album ->
                        val albumTitleLocalized = album.title.localize(isPersian)
                        val albumDescLocalized = album.description.orEmpty().localize(isPersian)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onAlbumClick(album.id) }
                                ),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(EkipTheme.colors.bg3),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = albumTitleLocalized.take(2).uppercase(),
                                        fontWeight = FontWeight.Bold,
                                        color = EkipTheme.colors.t3
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = albumTitleLocalized,
                                            fontWeight = FontWeight.Bold,
                                            color = EkipTheme.colors.t1,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (album.isDefault) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(EkipTheme.colors.blue.copy(alpha = 0.15f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = if (isPersian) "عمومی" else "General",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = EkipTheme.colors.blue
                                                )
                                            }
                                        }
                                    }
                                    if (albumDescLocalized.isNotBlank()) {
                                        Text(
                                            text = albumDescLocalized,
                                            fontSize = 12.sp,
                                            color = EkipTheme.colors.t3,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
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
                description = albumsState.message,
                isPersian = isPersian
            )
        }
        is UiState.Empty -> {}
    }
}

@Composable
private fun MembersTab(
    membersState: UiState<List<GroupMember>>,
    isPersian: Boolean,
    onMemberClick: (String) -> Unit
) {
    when (membersState) {
        is UiState.Loading -> {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(6) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EkipTheme.colors.surface)
                    )
                }
            }
        }
        is UiState.Success -> {
            val members = membersState.data
            if (members.isEmpty()) {
                EkipEmptyState(
                    emoji = "👥",
                    title = if (isPersian) "هیچ عضوی وجود ندارد" else "No members",
                    description = if (isPersian) "دعوت دوستان به گروه" else "Invite friends to the group",
                    isPersian = isPersian
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(members, key = { it.userId }) { member ->
                        MemberRow(
                            member = member,
                            isPersian = isPersian,
                            onClick = { onMemberClick(member.userId) }
                        )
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

@Composable
private fun PhotosTab(
    photosState: UiState<List<Photo>>,
    isPersian: Boolean,
    onPhotoClick: (String) -> Unit
) {
    when (photosState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.CircularProgressIndicator(
                    color = EkipTheme.colors.primary
                )
            }
        }
        is UiState.Success -> {
            val photos = photosState.data
            if (photos.isEmpty()) {
                EkipEmptyState(
                    emoji = "🖼️",
                    title = if (isPersian) "عکس‌ها" else "Photos",
                    description = if (isPersian) "هیچ عکسی در این گروه آپلود نشده است" else "No photos have been uploaded to this group",
                    isPersian = isPersian
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(photos.size) { index ->
                        val photo = photos[index]
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(EkipTheme.colors.bg3)
                                .clickable { onPhotoClick(photo.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = photo.url ?: photo.storagePath,
                                contentDescription = photo.caption,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }
        }
        is UiState.Error -> {
            EkipEmptyState(
                emoji = "⚠️",
                title = if (isPersian) "خطا" else "Error",
                description = photosState.message,
                isPersian = isPersian
            )
        }
        is UiState.Empty -> {}
    }
}

@Composable
private fun MemberRow(
    member: GroupMember,
    isPersian: Boolean,
    onClick: () -> Unit
) {
    val displayNameLocalized = member.displayName.localize(isPersian).ifEmpty { member.userId }
    val avatarLetter = displayNameLocalized.take(1).uppercase().ifEmpty { "U" }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(com.ekip.app.ui.components.getAvatarColor(avatarLetter)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = avatarLetter.take(2).uppercase(),
                color = EkipTheme.colors.onPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayNameLocalized,
                fontWeight = FontWeight.Medium,
                color = EkipTheme.colors.t1,
                fontSize = 14.sp
            )
            if (member.username.isNotEmpty()) {
                Text(
                    text = "@${member.username}",
                    fontSize = 12.sp,
                    color = EkipTheme.colors.t3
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
    }
}
