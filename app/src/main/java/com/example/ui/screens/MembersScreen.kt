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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.CustomTopBar
import com.example.ui.theme.EkipTheme
import com.example.localization.localizedString
import com.example.R

@Composable
fun MembersView(isPersian: Boolean, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        CustomTopBar(title = localizedString(R.string.group_summer_squad, isPersian), actionText = "+", onBack = onBack, onActionClick = {})
        // Capacity Bar
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(String.format(localizedString(R.string.members_count_format, isPersian), 7, 50), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EkipTheme.colors.t3)
                Text(String.format(localizedString(R.string.spots_remaining_format, isPersian), 43), fontSize = 12.sp, color = EkipTheme.colors.t3)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(EkipTheme.colors.bg2)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.14f)
                        .clip(CircleShape)
                        .background(EkipTheme.colors.t1)
                )
            }
        }
        // Members list
        Column(modifier = Modifier.padding(horizontal = 20.dp).verticalScroll(rememberScrollState())) {
            val members = listOf(
                Pair(localizedString(R.string.member_self, isPersian), localizedString(R.string.role_admin, isPersian)),
                Pair("Ali Karimi", localizedString(R.string.role_member, isPersian)),
                Pair("Sara Mohammadi", localizedString(R.string.role_member, isPersian)),
                Pair("Reza Tehrani", localizedString(R.string.role_member, isPersian))
            )
            members.forEach { member ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(Color(0xFFE5E5E5)), contentAlignment = Alignment.Center) {
                            Text(member.first.first().toString(), fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                        Column {
                            Text(member.first, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = EkipTheme.colors.t1)
                            Text(localizedString(R.string.joined_date, isPersian), fontSize = 12.sp, color = EkipTheme.colors.t3)
                        }
                    }
                    Text(
                        text = member.second,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = EkipTheme.colors.t2,
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(EkipTheme.colors.bg2)
                            .border(1.dp, EkipTheme.colors.sep, RoundedCornerShape(100.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Divider(color = EkipTheme.colors.sep)
            }
        }
    }
}
