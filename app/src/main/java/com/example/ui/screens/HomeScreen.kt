package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import com.example.model.GroupItem
import com.example.ui.components.StackedAvatars
import com.example.ui.components.HifiImage
import com.example.ui.theme.EkipTheme
import com.example.localization.Strings
import com.example.localization.localizedString
import com.example.R

@Composable
fun HomeView(
    isPersian: Boolean,
    onToggleLanguage: () -> Unit,
    groups: List<GroupItem>,
    onGroupClick: (Int) -> Unit,
    onCreateGroup: () -> Unit,
    userName: String
) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // User Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(Color(0xFFE0D4C8)), contentAlignment = Alignment.Center) {
                    val letter = userName.firstOrNull()?.toString() ?: "P"
                    Text(letter, color = Color(0xFF8A6A5A), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Text(userName, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = EkipTheme.colors.t1)
            }
            // Language selector button
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(Color.Black)
                    .clickable { onToggleLanguage() }
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(if (isPersian) "FA" else "EN", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        // Section header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(Strings.myGroups.get(isPersian), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = EkipTheme.colors.t1)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(EkipTheme.colors.bg2)
                    .border(1.dp, EkipTheme.colors.sep, RoundedCornerShape(100.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(String.format(localizedString(R.string.max_groups_format, isPersian), groups.size), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = EkipTheme.colors.t2)
            }
        }

        // 2-column Grid of dynamic group cards
        Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            groups.chunked(2).forEach { rowGroups ->
                Row(horizontalArrangement = Arrangement.spacedBy(11.dp), modifier = Modifier.fillMaxWidth()) {
                    rowGroups.forEach { group ->
                        Card(
                            modifier = Modifier.weight(1f).clickable { onGroupClick(group.id) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.card)
                        ) {
                            Box(modifier = Modifier.height(148.dp)) {
                                HifiImage(group.imgUrl, Modifier.fillMaxSize())
                                if (group.tag.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(10.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF34C759))
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Text(group.tag, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Column(modifier = Modifier.padding(11.dp)) {
                                Text(
                                    text = if (isPersian) group.nameFa.uppercase() else group.nameEn.uppercase(),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = EkipTheme.colors.t1
                                )
                                Spacer(modifier = Modifier.height(7.dp))
                                StackedAvatars()
                                Spacer(modifier = Modifier.height(7.dp))
                                Text(
                                    text = if (isPersian) group.updateFa else group.updateEn,
                                    fontSize = 11.sp,
                                    color = EkipTheme.colors.t3
                                )
                            }
                        }
                    }
                    if (rowGroups.size == 1) {
                        // New Group placeholder card next to odd group count
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(244.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(BorderStroke(2.dp, EkipTheme.colors.t4), RoundedCornerShape(16.dp))
                                .clickable { onCreateGroup() },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .border(BorderStroke(2.dp, EkipTheme.colors.t4), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Add", tint = EkipTheme.colors.t4)
                                }
                                Spacer(modifier = Modifier.height(9.dp))
                                Text(localizedString(R.string.new_group_label, isPersian), color = EkipTheme.colors.t3, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
            if (groups.size % 2 == 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(11.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(110.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(BorderStroke(2.dp, EkipTheme.colors.t4), RoundedCornerShape(16.dp))
                            .clickable { onCreateGroup() },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .border(BorderStroke(2.dp, EkipTheme.colors.t4), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add", tint = EkipTheme.colors.t4, modifier = Modifier.size(16.dp))
                            }
                            Text(localizedString(R.string.create_group_btn, isPersian), color = EkipTheme.colors.t3, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Recent Activity Section
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
            Text(localizedString(R.string.recent_activity_title, isPersian), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = EkipTheme.colors.t1, modifier = Modifier.padding(bottom = 10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ActivityItemRow(
                    isPersian,
                    boldPrefix = localizedString(R.string.act_user_ali, isPersian),
                    textSuffix = localizedString(R.string.act_uploaded_format, isPersian),
                    time = localizedString(R.string.act_time_2h, isPersian)
                )
                ActivityItemRow(
                    isPersian,
                    boldPrefix = localizedString(R.string.act_user_sara, isPersian),
                    textSuffix = localizedString(R.string.act_commented_format, isPersian),
                    time = localizedString(R.string.act_time_5h, isPersian)
                )
            }
        }
    }
}

@Composable
fun ActivityItemRow(isPersian: Boolean, boldPrefix: String, textSuffix: String, time: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(EkipTheme.colors.card)
            .border(1.dp, EkipTheme.colors.sep, RoundedCornerShape(12.dp))
            .padding(13.dp, 16.dp)
    ) {
        Column {
            Text(
                text = buildAnnotatedString {
                    withStyle(style = SpanStyle(fontWeight = FontWeight.Bold, color = EkipTheme.colors.t1)) {
                        append(boldPrefix)
                    }
                    append(textSuffix)
                },
                fontSize = 14.sp,
                color = EkipTheme.colors.t2
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(time, fontSize = 12.sp, color = EkipTheme.colors.t3)
        }
    }
}
