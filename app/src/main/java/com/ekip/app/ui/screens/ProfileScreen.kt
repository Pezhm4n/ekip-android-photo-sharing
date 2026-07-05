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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekip.app.ui.theme.EkipTheme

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
    onBack: (() -> Unit)? = null
) {
    val bio = if (isPersian) userBioFa else userBio

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EkipTheme.colors.background)
    ) {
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
            title = {},
            actions = {
                IconButton(onClick = onEditProfileClick) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = if (isPersian) "ویرایش پروفایل" else "Edit Profile",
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
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Avatar
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(CircleShape)
                    .background(EkipTheme.colors.bg3)
                    .border(2.dp, EkipTheme.colors.sep, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                val letter = userName.firstOrNull()?.toString() ?: "P"
                Text(
                    text = letter,
                    color = EkipTheme.colors.t1,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = userName,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = EkipTheme.colors.t1
            )

            Text(
                text = userHandle,
                fontSize = 14.sp,
                color = EkipTheme.colors.t3
            )

            if (bio.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = bio,
                    fontSize = 14.sp,
                    color = EkipTheme.colors.t2,
                    modifier = Modifier.padding(horizontal = 32.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Settings Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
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

                    EkipTheme.colors.sep.let { sep ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(0.5.dp)
                                .background(sep)
                        )
                    }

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
                        onClick = onLogoutClick
                    ),
                shape = RoundedCornerShape(12.dp),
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
                        fontWeight = FontWeight.Medium,
                        color = EkipTheme.colors.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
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
                fontWeight = FontWeight.Medium,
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
