package com.example.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EkipTheme
import com.example.localization.Strings
import com.example.localization.localizedString
import com.example.R

@Composable
fun ProfileView(
    isPersian: Boolean,
    userName: String,
    userHandle: String,
    userBio: String,
    userBioFa: String,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    onEditProfileClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = Strings.myProfile.get(isPersian),
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = EkipTheme.colors.t1
            )
            // Edit Profile Button Icon
            IconButton(onClick = onEditProfileClick) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit Profile",
                    tint = EkipTheme.colors.fill
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        // Large Premium User Avatar
        Box(
            modifier = Modifier
                .size(86.dp)
                .clip(CircleShape)
                .background(Color(0xFFE0D4C8))
                .border(2.dp, EkipTheme.colors.sep, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            val letter = userName.firstOrNull()?.toString() ?: "P"
            Text(
                text = letter,
                color = Color(0xFF8A6A5A),
                fontSize = 32.sp,
                fontWeight = FontWeight.Black
            )
        }
        Spacer(modifier = Modifier.height(14.dp))

        // Dynamic Name and Handle
        Text(
            text = userName,
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            color = EkipTheme.colors.t1
        )
        Text(
            text = userHandle,
            fontSize = 14.sp,
            color = EkipTheme.colors.t3
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Dynamic Bio
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(EkipTheme.colors.bg2)
                .padding(12.dp)
        ) {
            Text(
                text = if (isPersian) userBioFa else userBio,
                fontSize = 13.sp,
                color = EkipTheme.colors.t2,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        Spacer(modifier = Modifier.height(20.dp))

        // Stats Card Layout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(EkipTheme.colors.card)
                .border(1.dp, EkipTheme.colors.sep, RoundedCornerShape(16.dp))
                .padding(vertical = 14.dp)
        ) {
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("148", fontSize = 22.sp, fontWeight = FontWeight.Black, color = EkipTheme.colors.t1)
                Text(localizedString(R.string.photos_label, isPersian), fontSize = 11.sp, color = EkipTheme.colors.t3)
            }
            Box(modifier = Modifier.width(1.dp).height(36.dp).background(EkipTheme.colors.sep))
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("3", fontSize = 22.sp, fontWeight = FontWeight.Black, color = EkipTheme.colors.t1)
                Text(localizedString(R.string.groups_label, isPersian), fontSize = 11.sp, color = EkipTheme.colors.t3)
            }
            Box(modifier = Modifier.width(1.dp).height(36.dp).background(EkipTheme.colors.sep))
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("7", fontSize = 22.sp, fontWeight = FontWeight.Black, color = EkipTheme.colors.t1)
                Text(localizedString(R.string.friends_label, isPersian), fontSize = 11.sp, color = EkipTheme.colors.t3)
            }
        }
        Spacer(modifier = Modifier.height(24.dp))

        // Settings Header
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            Text(
                text = Strings.systemSettings.get(isPersian),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = EkipTheme.colors.t3
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        // Setting Item: Theme Switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(EkipTheme.colors.card)
                .border(1.dp, EkipTheme.colors.sep, RoundedCornerShape(12.dp))
                .clickable { onToggleTheme() }
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("🌓", fontSize = 16.sp)
                Text(
                    text = Strings.darkTheme.get(isPersian),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = EkipTheme.colors.t1
                )
            }
            // Styled custom indicator pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(if (isDarkTheme) EkipTheme.colors.fill else EkipTheme.colors.bg2)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isDarkTheme) Strings.on.get(isPersian) else Strings.off.get(isPersian),
                    color = if (isDarkTheme) EkipTheme.colors.fillText else EkipTheme.colors.t2,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        // Setting Item: Language Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(EkipTheme.colors.card)
                .border(1.dp, EkipTheme.colors.sep, RoundedCornerShape(12.dp))
                .clickable { onToggleLanguage() }
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("🌐", fontSize = 16.sp)
                Text(
                    text = Strings.activeLanguage.get(isPersian),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = EkipTheme.colors.t1
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(Color.Black)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = localizedString(if (isPersian) R.string.farsi else R.string.english, isPersian),
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))

        // Quick Actions Section
        Button(
            onClick = onEditProfileClick,
            colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.fill),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(
                text = Strings.editProfileDetails.get(isPersian),
                color = EkipTheme.colors.fillText,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = onLogoutClick,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp),
            border = BorderStroke(1.dp, Color(0xFFFF3B30))
        ) {
            Text(
                text = Strings.logoutAccount.get(isPersian),
                color = Color(0xFFFF3B30),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}
