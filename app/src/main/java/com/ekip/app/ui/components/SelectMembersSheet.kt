package com.ekip.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.util.localize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectMembersSheet(
    isPersian: Boolean,
    members: List<ProfileItem>,
    selectedIds: Set<String>,
    onToggle: (String) -> Unit,
    onDone: () -> Unit,
    onDismiss: () -> Unit
) {
    val allSelected = members.isNotEmpty() && members.all { it.id in selectedIds }

    EkipBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header row: Deselect All
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isPersian) "انتخاب اعضا" else "Select Members",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t1
                )

                Text(
                    text = if (allSelected) {
                        if (isPersian) "لغو انتخاب همه" else "Deselect All"
                    } else {
                        if (isPersian) "انتخاب همه" else "Select All"
                    },
                    color = EkipTheme.colors.blue,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable {
                        if (allSelected) {
                            members.forEach { m ->
                                if (m.id in selectedIds) {
                                    onToggle(m.id)
                                }
                            }
                        } else {
                            members.forEach { m ->
                                if (m.id !in selectedIds) {
                                    onToggle(m.id)
                                }
                            }
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = EkipTheme.colors.sep, thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(8.dp))

            // Members list
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .height(400.dp)
            ) {
                items(members, key = { it.id }) { member ->
                    CheckboxMemberRow(
                        member = member,
                        isPersian = isPersian,
                        isSelected = member.id in selectedIds,
                        onToggle = { onToggle(member.id) }
                    )
                    HorizontalDivider(
                        color = EkipTheme.colors.sep.copy(alpha = 0.3f),
                        thickness = 0.5.dp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Done button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selectedIds.isNotEmpty()) EkipTheme.colors.fill else EkipTheme.colors.sep)
                    .clickable(enabled = selectedIds.isNotEmpty()) {
                        onDone()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isPersian) "انجام شد (${selectedIds.size} انتخاب)"
                    else "Done (${selectedIds.size} selected)",
                    color = if (selectedIds.isNotEmpty()) EkipTheme.colors.fillText else EkipTheme.colors.t3,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun CheckboxMemberRow(
    member: ProfileItem,
    isPersian: Boolean,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    val avatarColors = listOf(
        androidx.compose.ui.graphics.Color(0xFFFF6B6B),
        androidx.compose.ui.graphics.Color(0xFF4ECDC4),
        androidx.compose.ui.graphics.Color(0xFFFFD93D),
        androidx.compose.ui.graphics.Color(0xFF6BCB77),
        androidx.compose.ui.graphics.Color(0xFF4D96FF),
        androidx.compose.ui.graphics.Color(0xFF9B59B6)
    )
    val colorIndex = kotlin.math.abs(member.id.hashCode()) % avatarColors.size
    val avatarColor = avatarColors[colorIndex]

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Colored avatar letter
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(avatarColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = member.avatarLetter.take(1).uppercase(),
                color = androidx.compose.ui.graphics.Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Display name + username
        Column(modifier = Modifier.weight(1f)) {
            val displayNameLocalized = member.displayName.localize(isPersian)
            Text(
                text = displayNameLocalized,
                color = EkipTheme.colors.t1,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "@${member.username}",
                color = EkipTheme.colors.t3,
                fontSize = 13.sp
            )
        }

        // Animated checkbox
        Checkbox(
            checked = isSelected,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = EkipTheme.colors.blue,
                uncheckedColor = EkipTheme.colors.t4,
                checkmarkColor = EkipTheme.colors.t1
            )
        )
    }
}
