package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.CustomTopBar
import com.example.ui.theme.EkipTheme
import com.example.localization.Strings

@Composable
fun GroupSettingsView(
    isPersian: Boolean,
    onBack: () -> Unit,
    groupName: String,
    onGroupNameChange: (String) -> Unit,
    isPublic: Boolean,
    onToggleVisibility: (Boolean) -> Unit,
    maxSpots: Int,
    onMaxSpotsChange: (Int) -> Unit,
    onDeleteGroup: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        CustomTopBar(
            title = Strings.groupSettings.get(isPersian),
            actionText = Strings.done.get(isPersian),
            onBack = onBack,
            onActionClick = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Group Name Section
            Text(
                text = Strings.groupName.get(isPersian),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = EkipTheme.colors.t3
            )
            BasicTextField(
                value = groupName,
                onValueChange = onGroupNameChange,
                textStyle = TextStyle(
                    color = EkipTheme.colors.t1,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                ),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(EkipTheme.colors.bg2)
                            .padding(14.dp)
                    ) {
                        if (groupName.isEmpty()) {
                            Text(
                                Strings.enterGroupName.get(isPersian),
                                color = EkipTheme.colors.t3,
                                fontSize = 15.sp
                            )
                        }
                        innerTextField()
                    }
                }
            )

            // Group Visibility Toggle Card
            Text(
                text = Strings.privacyTitle.get(isPersian),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = EkipTheme.colors.t3
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(EkipTheme.colors.card)
                    .border(1.dp, EkipTheme.colors.sep, RoundedCornerShape(12.dp))
                    .clickable { onToggleVisibility(!isPublic) }
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (isPublic) "🌐" else "🔒", fontSize = 18.sp)
                    Column {
                        Text(
                            text = Strings.publicAccess.get(isPersian),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = EkipTheme.colors.t1
                        )
                        Text(
                            text = if (isPublic) {
                                Strings.publicAccessDesc.get(isPersian)
                            } else {
                                Strings.privateAccessDesc.get(isPersian)
                            },
                            fontSize = 11.sp,
                            color = EkipTheme.colors.t3
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(if (isPublic) EkipTheme.colors.fill else EkipTheme.colors.bg2)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isPublic) {
                            Strings.public.get(isPersian)
                        } else {
                            Strings.private.get(isPersian)
                        },
                        color = if (isPublic) EkipTheme.colors.fillText else EkipTheme.colors.t2,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp
                    )
                }
            }

            // Max Members Limit Card
            Text(
                text = Strings.maxMembers.get(isPersian),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = EkipTheme.colors.t3
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(EkipTheme.colors.card)
                    .border(1.dp, EkipTheme.colors.sep, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("👥", fontSize = 16.sp)
                    Text(
                        text = Strings.maxSpots.get(isPersian),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = EkipTheme.colors.t1
                    )
                }
                // Counter buttons (- & +)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(EkipTheme.colors.bg2)
                            .clickable { if (maxSpots > 2) onMaxSpotsChange(maxSpots - 1) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("-", color = EkipTheme.colors.t1, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = maxSpots.toString(),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = EkipTheme.colors.t1
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(EkipTheme.colors.bg2)
                            .clickable { if (maxSpots < 100) onMaxSpotsChange(maxSpots + 1) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+", color = EkipTheme.colors.t1, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Danger Zone Warning Box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(BorderStroke(1.dp, Color(0xFFFF3B30).copy(alpha = 0.5f)), RoundedCornerShape(12.dp))
                    .background(Color(0xFFFF3B30).copy(alpha = 0.05f))
                    .padding(16.dp)
            ) {
                Text(
                    text = Strings.dangerZone.get(isPersian),
                    color = Color(0xFFFF3B30),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Text(
                    text = Strings.dangerZoneDesc.get(isPersian),
                    fontSize = 12.sp,
                    color = EkipTheme.colors.t2,
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onDeleteGroup,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF3B30)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                ) {
                    Text(
                        text = Strings.deleteGroup.get(isPersian),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}
