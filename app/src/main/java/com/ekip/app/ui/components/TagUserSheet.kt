package com.ekip.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.util.UiState

/**
 * Privacy-aware tag picker bottom sheet.
 * Filters visible members based on photo visibility mode:
 * - "all_members" → show all group members
 * - "select_members" → only show members in authorizedUserIds
 * - "only_me" → tagging disabled, shows info message
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun TagUserSheet(
    isPersian: Boolean,
    photoId: String,
    members: List<ProfileItem>,
    photoVisibility: String,
    authorizedUserIds: Set<String>,
    onTagUser: (userId: String) -> Unit,
    onDismiss: () -> Unit
) {
    EkipBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header
            Text(
                text = if (isPersian) "تگ کردن افراد" else "Tag a Person",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = EkipTheme.colors.t1
            )

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = EkipTheme.colors.sep, thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(8.dp))

            when (photoVisibility) {
                "only_me" -> {
                    // Tagging disabled — private photo
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isPersian)
                                "این عکس خصوصی است و نمی‌توانید کسی را تگ کنید"
                            else
                                "This photo is private. You cannot tag anyone.",
                            color = EkipTheme.colors.t3,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }

                "select_members" -> {
                    // Only show authorized users
                    val visibleMembers = members.filter { it.id in authorizedUserIds }

                    if (visibleMembers.isEmpty()) {
                        Text(
                            text = if (isPersian)
                                "هیچ عضوی برای تگ کردن وجود ندارد"
                            else
                                "No members available to tag",
                            color = EkipTheme.colors.t3,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(400.dp)
                        ) {
                            items(visibleMembers, key = { it.id }) { member ->
                                CheckboxMemberRow(
                                    member = member,
                                    isPersian = isPersian,
                                    isSelected = false,
                                    onToggle = { onTagUser(member.id) }
                                )
                                HorizontalDivider(
                                    color = EkipTheme.colors.sep.copy(alpha = 0.3f),
                                    thickness = 0.5.dp
                                )
                            }
                        }
                    }
                }

                else -> {
                    // "all_members" — show all group members
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(400.dp)
                    ) {
                        items(members, key = { it.id }) { member ->
                            CheckboxMemberRow(
                                member = member,
                                isPersian = isPersian,
                                isSelected = false,
                                onToggle = { onTagUser(member.id) }
                            )
                            HorizontalDivider(
                                color = EkipTheme.colors.sep.copy(alpha = 0.3f),
                                thickness = 0.5.dp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Info text
            Text(
                text = if (isPersian)
                    "با تگ کردن افراد، آن‌ها اعلان دریافت می‌کنند"
                else
                    "Tagged users will be notified",
                color = EkipTheme.colors.t4,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
