package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EkipTheme
import com.example.localization.Strings
import com.example.localization.localizedString
import com.example.R

@Composable
fun NotificationsView(
    isPersian: Boolean,
    unreadCount: Int,
    notificationsReadState: List<Boolean>,
    onMarkAllAsRead: () -> Unit,
    onNotificationClick: (Int) -> Unit
) {
    val notificationsMeta = listOf(
        Triple("Ali", localizedString(R.string.notif_liked_photo, isPersian), "2m ago"),
        Triple("Sara", localizedString(R.string.notif_commented, isPersian), "15m ago"),
        Triple("Kamran", localizedString(R.string.notif_joined, isPersian), "1h ago")
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = Strings.notifications.get(isPersian),
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = EkipTheme.colors.t1
            )
            
            if (unreadCount > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(Color(0xFFFF3B30))
                        .clickable { onMarkAllAsRead() }
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = localizedString(R.string.notif_unread_badge, isPersian, unreadCount),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(EkipTheme.colors.bg2)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = Strings.allCaughtUp.get(isPersian),
                        color = EkipTheme.colors.t3,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = Strings.today.get(isPersian),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = EkipTheme.colors.t3,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
        )
        
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            notificationsMeta.forEachIndexed { index, item ->
                val isUnread = index < notificationsReadState.size && !notificationsReadState[index]
                NotificationItemRow(
                    senderName = item.first,
                    text = item.second,
                    time = item.third,
                    isUnread = isUnread,
                    onClick = { onNotificationClick(index) }
                )
            }
        }
    }
}

@Composable
fun NotificationItemRow(senderName: String, text: String, time: String, isUnread: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isUnread) EkipTheme.colors.fill.copy(alpha = 0.05f) else Color.Transparent)
            .clickable { onClick() }
            .padding(20.dp, 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0xFFE5E5E5)),
            contentAlignment = Alignment.Center
        ) {
            Text(senderName.first().toString(), fontWeight = FontWeight.Bold, color = Color.Black)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EkipTheme.colors.t1)) { append(senderName) }
                    append(" ")
                    append(text)
                },
                fontSize = 14.sp
            )
            Text(time, fontSize = 12.sp, color = EkipTheme.colors.t3, modifier = Modifier.padding(top = 3.dp))
        }
        if (isUnread) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(EkipTheme.colors.fill)
            )
        }
    }
}
