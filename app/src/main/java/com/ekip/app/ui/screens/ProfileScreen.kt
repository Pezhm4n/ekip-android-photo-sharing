package com.ekip.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GTranslate
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.GroupWork
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.util.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileView(
    isPersian: Boolean,
    userName: String,
    userHandle: String,
    userBio: String,
    userBioFa: String,
    isDarkTheme: Boolean = false,
    onToggleTheme: (Boolean) -> Unit = {},
    onToggleLanguage: () -> Unit = {},
    onEditProfileClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    
    // Figma/High-Fidelity features
    createdAt: String? = null,
    avatarUrl: String? = null,
    avatarLetter: String? = null,
    userPhotosState: UiState<List<com.ekip.app.data.model.Photo>> = UiState.Empty,
    likedPhotosState: UiState<List<com.ekip.app.data.model.Photo>> = UiState.Empty,
    userGroupsState: UiState<List<com.ekip.app.data.model.Group>> = UiState.Empty,
    onPhotoClick: (String) -> Unit = {},
    onGroupClick: (String) -> Unit = {}
) {
    val bio = if (isPersian) userBioFa else userBio
    var selectedTab by remember { mutableStateOf(0) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()

    // 1. Calculate dynamic statistics
    val photosCount = when (userPhotosState) {
        is UiState.Success -> userPhotosState.data.size
        else -> 0
    }
    val groupsCount = when (userGroupsState) {
        is UiState.Success -> userGroupsState.data.size
        else -> 0
    }
    // Dynamic companions count based on actual group member counts (excluding current user)
    val friendsCount = when (userGroupsState) {
        is UiState.Success -> {
            userGroupsState.data.sumOf { maxOf(0, it.memberCount - 1) }
        }
        else -> 0
    }

    // 2. Parse registration/membership year
    val memberYear = remember(createdAt) {
        if (!createdAt.isNullOrBlank() && createdAt.length >= 4) {
            createdAt.take(4)
        } else "2025"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EkipTheme.colors.background)
    ) {
        // App Bar with back navigation and settings gear icon
        TopAppBar(
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isPersian) "بازگشت" else "Back",
                            tint = EkipTheme.colors.t1
                        )
                    }
                }
            },
            title = {
                Text(
                    text = if (isPersian) "پروفایل من" else "My Profile",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = EkipTheme.colors.t1
                )
            },
            actions = {
                IconButton(onClick = { showSettingsSheet = true }) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = if (isPersian) "تنظیمات" else "Settings",
                        tint = EkipTheme.colors.t1
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = EkipTheme.colors.background
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Avatar + Info Row (matching Figma layout)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                // Large Circular Avatar with edit overlap badge
                Box(
                    modifier = Modifier.size(80.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(EkipTheme.colors.bg3)
                            .border(1.5.dp, EkipTheme.colors.sep, CircleShape)
                            .clickable { onEditProfileClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (!avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = userName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            val letter = avatarLetter?.ifBlank { null } ?: userName.firstOrNull()?.toString() ?: "P"
                            Text(
                                text = letter,
                                color = EkipTheme.colors.t1,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                    
                    // Small edit icon badge at bottom right corner
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(EkipTheme.colors.primary)
                            .border(2.dp, EkipTheme.colors.background, CircleShape)
                            .clickable { onEditProfileClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = if (isPersian) "ویرایش" else "Edit",
                            tint = EkipTheme.colors.onPrimary,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = EkipTheme.colors.t1,
                        lineHeight = 24.sp
                    )
                    
                    Text(
                        text = if (isPersian) "$userHandle · عضویت از $memberYear" else "$userHandle · Member since $memberYear",
                        fontSize = 13.sp,
                        color = EkipTheme.colors.t3,
                        modifier = Modifier.padding(top = 2.dp)
                    )

                    Spacer(modifier = Modifier.height(9.dp))

                    // Edit Profile button
                    Box(
                        modifier = Modifier
                            .border(1.5.dp, EkipTheme.colors.sep2, RoundedCornerShape(10.dp))
                            .clickable { onEditProfileClick() }
                            .padding(horizontal = 18.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = if (isPersian) "ویرایش پروفایل" else "Edit Profile",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EkipTheme.colors.t1
                        )
                    }
                }
            }

            // Bio description
            if (bio.isNotBlank()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = bio,
                    fontSize = 14.sp,
                    color = EkipTheme.colors.t2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    textAlign = if (isPersian) TextAlign.Right else TextAlign.Left
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 3. Stats row
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Photos Column
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "$photosCount",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = EkipTheme.colors.t1
                        )
                        Text(
                            text = if (isPersian) "عکس‌ها" else "Photos",
                            fontSize = 12.sp,
                            color = EkipTheme.colors.t3
                        )
                    }

                    // Divider 1
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(24.dp)
                            .background(EkipTheme.colors.sep)
                    )

                    // Groups Column
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "$groupsCount",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = EkipTheme.colors.t1
                        )
                        Text(
                            text = if (isPersian) "گروه‌ها" else "Groups",
                            fontSize = 12.sp,
                            color = EkipTheme.colors.t3
                        )
                    }

                    // Divider 2
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(24.dp)
                            .background(EkipTheme.colors.sep)
                    )

                    // Friends Column
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "$friendsCount",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = EkipTheme.colors.t1
                        )
                        Text(
                            text = if (isPersian) "همراهان" else "Friends",
                            fontSize = 12.sp,
                            color = EkipTheme.colors.t3
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 4. Tab Bar (Photos, Saved, Groups)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(width = 0.5.dp, color = EkipTheme.colors.sep, shape = RoundedCornerShape(0.dp))
                    .padding(top = 12.dp)
            ) {
                val tabs = listOf(
                    if (isPersian) "عکس‌ها" else "Photos",
                    if (isPersian) "ذخیره شده" else "Saved",
                    if (isPersian) "گروه‌ها" else "Groups"
                )
                tabs.forEachIndexed { index, title ->
                    val isSelected = selectedTab == index
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { selectedTab = index }
                            )
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = title,
                            fontSize = 15.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) EkipTheme.colors.t1 else EkipTheme.colors.t3
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.6f)
                                .height(2.5.dp)
                                .background(if (isSelected) EkipTheme.colors.t1 else Color.Transparent)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(1.dp))

            // 5. Tab Content Area
            when (selectedTab) {
                0 -> {
                    // PHOTOS UPLOADED
                    when (userPhotosState) {
                        is UiState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = EkipTheme.colors.primary)
                            }
                        }
                        is UiState.Success -> {
                            val photos = userPhotosState.data
                            if (photos.isEmpty()) {
                                EmptyTabState(
                                    icon = Icons.Default.PhotoLibrary,
                                    text = if (isPersian) "هنوز عکسی بارگذاری نکرده‌اید" else "No photos uploaded yet"
                                )
                            } else {
                                val rows = photos.chunked(3)
                                rows.forEach { rowPhotos ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Start
                                    ) {
                                        rowPhotos.forEach { photo ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .padding(1.dp)
                                                    .clickable { onPhotoClick(photo.id) }
                                            ) {
                                                AsyncImage(
                                                    model = photo.url ?: photo.storagePath,
                                                    contentDescription = photo.caption,
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            }
                                        }
                                        repeat(3 - rowPhotos.size) {
                                            Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            EmptyTabState(
                                icon = Icons.Default.PhotoLibrary,
                                text = if (isPersian) "خطا در دریافت عکس‌ها" else "Error loading photos"
                            )
                        }
                    }
                }
                1 -> {
                    // SAVED / LIKED ITEMS
                    when (likedPhotosState) {
                        is UiState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = EkipTheme.colors.primary)
                            }
                        }
                        is UiState.Success -> {
                            val photos = likedPhotosState.data
                            if (photos.isEmpty()) {
                                EmptyTabState(
                                    icon = Icons.Default.BookmarkBorder,
                                    text = if (isPersian) "عکسی ذخیره نکرده‌اید" else "No saved photos yet"
                                )
                            } else {
                                val rows = photos.chunked(3)
                                rows.forEach { rowPhotos ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Start
                                    ) {
                                        rowPhotos.forEach { photo ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .padding(1.dp)
                                                    .clickable { onPhotoClick(photo.id) }
                                            ) {
                                                AsyncImage(
                                                    model = photo.url ?: photo.storagePath,
                                                    contentDescription = photo.caption,
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            }
                                        }
                                        repeat(3 - rowPhotos.size) {
                                            Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            EmptyTabState(
                                icon = Icons.Default.BookmarkBorder,
                                text = if (isPersian) "خطا در دریافت نشان‌شده‌ها" else "Error loading saved items"
                            )
                        }
                    }
                }
                2 -> {
                    // GROUPS
                    when (userGroupsState) {
                        is UiState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = EkipTheme.colors.primary)
                            }
                        }
                        is UiState.Success -> {
                            val groups = userGroupsState.data
                            if (groups.isEmpty()) {
                                EmptyTabState(
                                    icon = Icons.Default.GroupWork,
                                    text = if (isPersian) "در گروهی عضو نیستید" else "No joined groups yet"
                                )
                            } else {
                                Spacer(modifier = Modifier.height(12.dp))
                                groups.forEach { group ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 6.dp)
                                            .clickable { onGroupClick(group.id) },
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
                                                    .size(50.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(EkipTheme.colors.bg3),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (!group.coverUrl.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = group.coverUrl,
                                                        contentDescription = group.name,
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                } else {
                                                    Text(
                                                        text = group.name.firstOrNull()?.toString() ?: "G",
                                                        fontSize = 18.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = EkipTheme.colors.t1
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = group.name,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = EkipTheme.colors.t1
                                                )
                                                if (!group.description.isNullOrBlank()) {
                                                    Text(
                                                        text = group.description.orEmpty(),
                                                        fontSize = 12.sp,
                                                        color = EkipTheme.colors.t3,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = Icons.Default.ChevronRight,
                                                contentDescription = null,
                                                tint = EkipTheme.colors.t3,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            EmptyTabState(
                                icon = Icons.Default.GroupWork,
                                text = if (isPersian) "خطا در دریافت گروه‌ها" else "Error loading groups"
                            )
                        }
                    }
                }
            }
        }
    }

    // Settings Gear triggered Modal Bottom Sheet
    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = sheetState,
            containerColor = EkipTheme.colors.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 40.dp)
            ) {
                Text(
                    text = if (isPersian) "تنظیمات" else "Settings",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = EkipTheme.colors.t1,
                    modifier = Modifier.padding(bottom = 20.dp)
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.surface)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        // Dark Theme Toggle
                        ProfileSettingRow(
                            icon = {
                                Icon(
                                    imageVector = Icons.Filled.DarkMode,
                                    contentDescription = null,
                                    tint = EkipTheme.colors.primary
                                )
                            },
                            title = if (isPersian) "حالت تاریک" else "Dark Theme",
                            trailing = {
                                Switch(
                                    checked = isDarkTheme,
                                    onCheckedChange = onToggleTheme,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = EkipTheme.colors.onPrimary,
                                        checkedTrackColor = EkipTheme.colors.primary,
                                        uncheckedThumbColor = EkipTheme.colors.t3,
                                        uncheckedTrackColor = EkipTheme.colors.bg3
                                    )
                                )
                            },
                            contentDescription = if (isPersian) "تغییر حالت تاریک" else "Toggle dark theme"
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(0.5.dp)
                                .background(EkipTheme.colors.sep)
                        )

                        // Language Toggle
                        ProfileSettingRow(
                            icon = {
                                Icon(
                                    imageVector = Icons.Filled.GTranslate,
                                    contentDescription = null,
                                    tint = EkipTheme.colors.primary
                                )
                            },
                            title = if (isPersian) "تغییر زبان" else "Language",
                            subtitle = if (isPersian) "فارسی" else "English",
                            trailing = {
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = null,
                                    tint = EkipTheme.colors.t3
                                )
                            },
                            onClick = onToggleLanguage,
                            contentDescription = if (isPersian) "تغییر زبان" else "Toggle language"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Logout Button
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                showSettingsSheet = false
                                onLogoutClick()
                            }
                        ),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(EkipTheme.colors.error.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Logout,
                                contentDescription = if (isPersian) "خروج" else "Logout",
                                tint = EkipTheme.colors.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (isPersian) "خروج از حساب" else "Log Out",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = EkipTheme.colors.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileSettingRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    contentDescription: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = EkipTheme.colors.t1
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = EkipTheme.colors.t3
                )
            }
        }

        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
private fun EmptyTabState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 64.dp, horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = EkipTheme.colors.t3,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = EkipTheme.colors.t3,
            textAlign = TextAlign.Center
        )
    }
}
