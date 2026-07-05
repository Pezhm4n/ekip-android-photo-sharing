package com.ekip.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.ekip.app.data.model.ExploreGroup
import com.ekip.app.data.model.Photo
import com.ekip.app.data.remote.DemoData
import com.ekip.app.ui.components.EkipEmptyState
import com.ekip.app.ui.components.GroupCardSkeleton
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.ui.viewmodels.ExploreViewModel
import com.ekip.app.util.UiState
import com.ekip.app.util.localize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreView(
    isPersian: Boolean,
    onGroupClick: (String) -> Unit,
    onPhotoClick: (String) -> Unit,
    onBack: () -> Unit,
    vm: ExploreViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val categories = if (isPersian) {
        listOf("همه", "سفر", "خانواده", "رویدادها", "طبیعت")
    } else {
        listOf("All", "Travel", "Family", "Events", "Nature")
    }

    // Handle Join Group results
    LaunchedEffect(vm.joinResult) {
        when (val result = vm.joinResult) {
            is UiState.Success -> {
                val groupName = result.data.name
                val message = if (isPersian) {
                    "شما با موفقیت به گروه «$groupName» پیوستید"
                } else {
                    "Successfully joined group \"$groupName\""
                }
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                vm.clearJoinResult()
                vm.fetchExploreGroups() // Refresh lists
            }
            is UiState.Error -> {
                val errorMsg = result.message
                Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
                vm.clearJoinResult()
            }
            else -> {}
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = EkipTheme.colors.background,
        topBar = {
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
                        text = if (isPersian) "اکتشاف" else "Explore",
                        fontWeight = FontWeight.Black,
                        color = EkipTheme.colors.t1,
                        fontSize = 24.sp
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EkipTheme.colors.background
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search Bar
            TextField(
                value = vm.searchQuery,
                onValueChange = { vm.onSearchQueryChanged(it) },
                placeholder = {
                    Text(
                        text = if (isPersian) "جستجوی گروه‌های عمومی..." else "Search public groups...",
                        color = EkipTheme.colors.t3,
                        fontSize = 15.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = EkipTheme.colors.t3,
                        modifier = Modifier.size(22.dp)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                colors = TextFieldDefaults.colors(
                    focusedTextColor = EkipTheme.colors.t1,
                    unfocusedTextColor = EkipTheme.colors.t1,
                    focusedContainerColor = EkipTheme.colors.bg2,
                    unfocusedContainerColor = EkipTheme.colors.bg2,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent
                ),
                shape = RoundedCornerShape(24.dp),
                singleLine = true
            )

            // Category Row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(categories) { index, category ->
                    val isSelected = when (isPersian) {
                        true -> {
                            when (index) {
                                0 -> vm.selectedCategory == "All"
                                1 -> vm.selectedCategory == "Travel"
                                2 -> vm.selectedCategory == "Family"
                                3 -> vm.selectedCategory == "Events"
                                4 -> vm.selectedCategory == "Nature"
                                else -> false
                            }
                        }
                        else -> vm.selectedCategory == category
                    }
                    val englishCategory = when (category) {
                        "همه" -> "All"
                        "سفر" -> "Travel"
                        "خانواده" -> "Family"
                        "رویدادها" -> "Events"
                        "طبیعت" -> "Nature"
                        else -> category
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isSelected) {
                                    Color.Black
                                } else {
                                    EkipTheme.colors.bg2
                                }
                            )
                            .clickable { vm.selectCategory(englishCategory) }
                            .padding(horizontal = 18.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = category,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else EkipTheme.colors.t2
                        )
                    }
                }
            }

            // Main Scrollable Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                // Section: Featured Groups
                Text(
                    text = if (isPersian) "گروه‌های برجسته" else "Featured Groups",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = EkipTheme.colors.t1,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )

                when (val exploreState = vm.exploreState) {
                    is UiState.Loading -> {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            repeat(3) {
                                GroupCardSkeleton()
                            }
                        }
                    }

                    is UiState.Success -> {
                        val groups = exploreState.data
                        if (groups.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                EkipEmptyState(
                                    emoji = "🔍",
                                    title = if (isPersian) "نتیجه‌ای یافت نشد" else "No results",
                                    description = if (isPersian) {
                                        "گروه عمومی هماهنگ با جستجوی شما یافت نشد"
                                    } else {
                                        "No public groups found matching your criteria"
                                    },
                                    isPersian = isPersian
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                groups.forEach { group ->
                                    // Check if user is a member of the group
                                    val isMember = remember(group.id, DemoData.groupMembers.size) {
                                        DemoData.groupMembers.any {
                                            it.groupId == group.id && it.userId == DemoData.currentUser.id
                                        }
                                    }

                                    RedesignedExploreGroupCard(
                                        group = group,
                                        isPersian = isPersian,
                                        isMember = isMember,
                                        onJoinClick = {
                                            if (isMember) {
                                                onGroupClick(group.id)
                                            } else {
                                                vm.autoJoinPublicGroup(group.id)
                                            }
                                        },
                                        onClick = { onGroupClick(group.id) }
                                    )
                                }
                            }
                        }
                    }

                    is UiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            EkipEmptyState(
                                emoji = "⚠️",
                                title = if (isPersian) "خطا" else "Error",
                                description = exploreState.message,
                                isPersian = isPersian,
                                ctaText = if (isPersian) "تلاش مجدد" else "Retry",
                                onCtaClick = { vm.fetchExploreGroups() }
                            )
                        }
                    }

                    is UiState.Empty -> {}
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Section: Trending Photos
                Text(
                    text = if (isPersian) "تصاویر پربازدید" else "Trending Photos",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = EkipTheme.colors.t1,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                when (val trendingState = vm.trendingPhotosState) {
                    is UiState.Loading -> {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(4) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 180.dp, height = 110.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(EkipTheme.colors.bg2)
                                )
                            }
                        }
                    }

                    is UiState.Success -> {
                        val photos = trendingState.data
                        if (photos.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isPersian) "عکسی یافت نشد" else "No photos available",
                                    color = EkipTheme.colors.t3,
                                    fontSize = 13.sp
                                )
                            }
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                itemsIndexed(photos) { idx, photo ->
                                    TrendingPhotoItem(
                                        photo = photo,
                                        isPersian = isPersian,
                                        isHot = idx == 0,
                                        onClick = { onPhotoClick(photo.id) }
                                    )
                                }
                            }
                        }
                    }

                    is UiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = trendingState.message,
                                color = EkipTheme.colors.error,
                                fontSize = 13.sp
                            )
                        }
                    }

                    is UiState.Empty -> {}
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Section: Explore Feed (Public Posts)
                Text(
                    text = if (isPersian) "کاوش تصاویر عمومی" else "Explore Public Posts",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = EkipTheme.colors.t1,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                when (val feedState = vm.explorePhotosState) {
                    is UiState.Loading -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(EkipTheme.colors.bg2)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(EkipTheme.colors.bg2)
                            )
                        }
                    }

                    is UiState.Success -> {
                        val feedPhotos = feedState.data
                        if (feedPhotos.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isPersian) "پستی یافت نشد" else "No posts found",
                                    color = EkipTheme.colors.t3,
                                    fontSize = 14.sp
                                )
                            }
                        } else {
                            val chunkedPhotos = feedPhotos.chunked(2)
                            chunkedPhotos.forEach { rowPhotos ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowPhotos.forEach { photo ->
                                        ExploreFeedPhotoCard(
                                            photo = photo,
                                            isPersian = isPersian,
                                            onClick = { onPhotoClick(photo.id) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowPhotos.size < 2) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    is UiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = feedState.message,
                                color = EkipTheme.colors.error,
                                fontSize = 13.sp
                            )
                        }
                    }

                    else -> {}
                }

                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

@Composable
private fun RedesignedExploreGroupCard(
    group: ExploreGroup,
    isPersian: Boolean,
    isMember: Boolean,
    onJoinClick: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClick,
                indication = null
            ),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Group cover photo on the left
            if (!group.coverUrl.isNullOrEmpty()) {
                AsyncImage(
                    model = group.coverUrl,
                    contentDescription = group.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 96.dp, height = 110.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(width = 96.dp, height = 110.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(EkipTheme.colors.bg3),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = group.name.localize(isPersian).take(2).uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = EkipTheme.colors.t3
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Right Info Column
            Column(
                modifier = Modifier.weight(1f)
            ) {
                // Group title
                Text(
                    text = group.name.localize(isPersian),
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 16.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Public/Private Status Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(EkipTheme.colors.green.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isPersian) "عمومی" else "Public",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = EkipTheme.colors.green
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Member and Photo Counts
                val photosCount = group.memberCount * 6
                Text(
                    text = if (isPersian) {
                        "${group.memberCount} عضو · $photosCount عکس"
                    } else {
                        "${group.memberCount} members · $photosCount photos"
                    },
                    fontSize = 12.sp,
                    color = EkipTheme.colors.t3,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Action Button (Join / Joined)
                Button(
                    onClick = onJoinClick,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isMember) EkipTheme.colors.bg2 else Color.Black,
                        contentColor = if (isMember) EkipTheme.colors.t2 else Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(32.dp)
                        .wrapContentWidth()
                ) {
                    Text(
                        text = if (isMember) {
                            if (isPersian) "مشاهده گروه" else "View Group"
                        } else {
                            if (isPersian) "عضویت در گروه" else "Join Group"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendingPhotoItem(
    photo: Photo,
    isPersian: Boolean,
    isHot: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 180.dp, height = 110.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = photo.url,
            contentDescription = photo.caption,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        if (isHot) {
            Box(
                modifier = Modifier
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xE6FF3B30)) // Red with high opacity
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .align(Alignment.TopStart)
            ) {
                Text(
                    text = if (isPersian) "🔥 داغ" else "🔥 HOT",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun ExploreFeedPhotoCard(
    photo: Photo,
    isPersian: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            ) {
                AsyncImage(
                    model = photo.url,
                    contentDescription = photo.caption,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Spot/Category tag
                Box(
                    modifier = Modifier
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .align(Alignment.TopEnd)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "❤️ ${photo.likeCount}",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(10.dp)
            ) {
                // Caption (localized)
                Text(
                    text = photo.caption.localize(isPersian),
                    style = MaterialTheme.typography.bodySmall,
                    color = EkipTheme.colors.t1,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Creator & upload info
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val uploaderName = when (photo.uploadedBy) {
                        "demo-user-123" -> DemoData.currentUser.displayName
                        "user-alice" -> if (isPersian) "آلیس" else "Alice"
                        "user-bob" -> if (isPersian) "باب" else "Bob"
                        else -> photo.uploadedBy
                    }

                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(EkipTheme.colors.primary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = uploaderName.take(1).uppercase(),
                            color = EkipTheme.colors.primary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = uploaderName,
                        style = MaterialTheme.typography.labelSmall,
                        color = EkipTheme.colors.t2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
