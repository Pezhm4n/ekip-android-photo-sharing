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
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekip.app.data.model.EkipNotification
import com.ekip.app.ui.components.EkipEmptyState
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.ui.viewmodels.NotificationsViewModel
import com.ekip.app.util.UiState
import com.ekip.app.util.localize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsView(
    isPersian: Boolean,
    onBack: () -> Unit,
    onNotificationClick: (entityType: String, entityId: String) -> Unit
) {
    val vm: NotificationsViewModel = hiltViewModel()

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
                    text = if (isPersian) "اعلان‌ها" else "Notifications",
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t1
                )
            },
            actions = {
                if (vm.unreadCount > 0) {
                    IconButton(onClick = { vm.markAllAsRead() }) {
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = if (isPersian) "همه را خوانده شود" else "Mark all read",
                            tint = EkipTheme.colors.primary
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = EkipTheme.colors.background
            )
        )

        when (val state = vm.notificationsState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = EkipTheme.colors.primary)
                }
            }

            is UiState.Success -> {
                val notifications = state.data
                if (notifications.isEmpty()) {
                    EkipEmptyState(
                        emoji = "🔔",
                        title = if (isPersian) "اعلانی وجود ندارد" else "No notifications",
                        description = if (isPersian) "اعلان‌های جدید در اینجا نمایش داده می‌شوند" else "New notifications will appear here",
                        isPersian = isPersian
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(notifications, key = { it.id }) { notification ->
                            NotificationItem(
                                notification = notification,
                                isPersian = isPersian,
                                onClick = {
                                    vm.markAsRead(notification.id)
                                    onNotificationClick(
                                        notification.entityType,
                                        notification.entityId
                                    )
                                }
                            )
                        }
                    }
                }
            }

            is UiState.Error -> {
                EkipEmptyState(
                    emoji = "⚠️",
                    title = if (isPersian) "خطا" else "Error",
                    description = state.message,
                    isPersian = isPersian
                )
            }

            is UiState.Empty -> {}
        }
    }
}

private fun getNotificationEmoji(type: String): String {
    return when (type) {
        "like" -> "❤️"
        "comment" -> "💬"
        "photo_tag" -> "🏷️"
        "group_join" -> "👋"
        "join_request" -> "📩"
        "photo_upload" -> "📸"
        "version_created" -> "✏️"
        else -> "🔔"
    }
}

@Composable
private fun NotificationItem(
    notification: EkipNotification,
    isPersian: Boolean,
    onClick: () -> Unit
) {
    val isRead = notification.readAt != null
    val bgColor = if (isRead) {
        EkipTheme.colors.background
    } else {
        EkipTheme.colors.primary.copy(alpha = 0.05f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Type-specific icon
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (isRead) EkipTheme.colors.bg3 else EkipTheme.colors.primary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = getNotificationEmoji(notification.type),
                fontSize = 20.sp
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = notification.body.localize(isPersian).ifBlank { notification.type },
                fontSize = 14.sp,
                fontWeight = if (isRead) FontWeight.Normal else FontWeight.Medium,
                color = if (isRead) EkipTheme.colors.t2 else EkipTheme.colors.t1,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            // Timestamp
            if (notification.createdAt != null) {
                Text(
                    text = notification.createdAt,
                    fontSize = 11.sp,
                    color = EkipTheme.colors.t3
                )
            }
        }

        // Unread dot
        if (!isRead) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(EkipTheme.colors.primary)
            )
        }
    }
}
