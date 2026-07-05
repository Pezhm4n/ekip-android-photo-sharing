package com.ekip.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekip.app.ui.theme.EkipTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupSettingsView(
    groupId: String,
    isPersian: Boolean,
    onBack: () -> Unit,
    isPrivate: Boolean = true,
    currentMembers: Int = 0,
    onInvite: () -> Unit
) {
    val maxAllowed = if (isPrivate) 50 else 1000
    val isFull = currentMembers >= maxAllowed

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
                    text = if (isPersian) "تنظیمات گروه" else "Group Settings",
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t1
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = EkipTheme.colors.background
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Group type info
            SettingsCard {
                Text(
                    text = if (isPersian) "نوع گروه" else "Group Type",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = EkipTheme.colors.t1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isPersian) {
                        if (isPrivate) "خصوصی - حداکثر ۵۰ عضو" else "عمومی - حداکثر ۱۰۰۰ عضو"
                    } else {
                        if (isPrivate) "Private - Max 50 members" else "Public - Max 1,000 members"
                    },
                    fontSize = 14.sp,
                    color = EkipTheme.colors.t2
                )
            }

            // Member capacity
            SettingsCard {
                Text(
                    text = if (isPersian) "ظرفیت اعضا" else "Member Capacity",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = EkipTheme.colors.t1
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Progress bar
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { (currentMembers.toFloat() / maxAllowed).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (isFull) EkipTheme.colors.error else EkipTheme.colors.primary,
                        trackColor = EkipTheme.colors.bg3,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "$currentMembers/$maxAllowed",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isFull) EkipTheme.colors.error else EkipTheme.colors.t1
                    )
                }
            }

            // Invite button
            Button(
                onClick = onInvite,
                enabled = !isFull,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFull) EkipTheme.colors.bg3 else EkipTheme.colors.primary,
                    contentColor = if (isFull) EkipTheme.colors.t3 else EkipTheme.colors.onPrimary,
                    disabledContainerColor = EkipTheme.colors.bg3,
                    disabledContentColor = EkipTheme.colors.t3
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isFull) {
                    Text(
                        text = if (isPersian) "ظرفیت پر است" else "Full Capacity",
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = if (isPersian) "دعوت دوستان" else "Invite Friends",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (isFull) {
                Text(
                    text = if (isPersian) {
                        "گروه شما به حداکثر ظرفیت $maxAllowed نفری رسیده است"
                    } else {
                        "Your group has reached the maximum capacity of $maxAllowed members"
                    },
                    fontSize = 12.sp,
                    color = EkipTheme.colors.error,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = EkipTheme.colors.surface,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(16.dp)
    ) {
        content()
    }
}
