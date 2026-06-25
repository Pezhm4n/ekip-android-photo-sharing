package com.example.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.EkipTheme
import com.example.localization.Strings

@Composable
fun CustomTopBar(
    title: String,
    actionText: String,
    onBack: () -> Unit,
    onActionClick: () -> Unit,
    onSettingsClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clickable { onBack() },
            contentAlignment = Alignment.Center
        ) {
            Text("←", color = EkipTheme.colors.t1, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = EkipTheme.colors.t1)
            if (onSettingsClick != null) {
                IconButton(onClick = onSettingsClick, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = EkipTheme.colors.t2,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        if (actionText.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .border(1.5.dp, EkipTheme.colors.sep2, RoundedCornerShape(100.dp))
                    .clickable { onActionClick() }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(actionText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = EkipTheme.colors.t2)
            }
        } else {
            Spacer(modifier = Modifier.size(34.dp))
        }
    }
}

@Composable
fun StackedAvatars() {
    Row(horizontalArrangement = Arrangement.spacedBy((-7).dp)) {
        val colors = listOf(Color(0xFFD4C5B5), Color(0xFFC5D4D0), Color(0xFFD0C8D4), Color(0xFFD4CCC0))
        val letters = listOf("A", "S", "K", "R")
        letters.forEachIndexed { i, letter ->
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(colors[i])
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(letter, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(Color(0xFFDCDCDC))
                .border(1.5.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("+8", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color(0xFF777777))
        }
    }
}

@Composable
fun EkipBottomBar(selectedTab: Int, onTabClick: (Int) -> Unit, onFabClick: () -> Unit, isPersian: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp)
            .background(EkipTheme.colors.card)
            .border(BorderStroke(1.dp, EkipTheme.colors.sep))
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomTabItem(selectedTab == 0, Strings.home.get(isPersian), "🏠", onClick = { onTabClick(0) })
            BottomTabItem(selectedTab == 1, Strings.explore.get(isPersian), "🧭", onClick = { onTabClick(1) })
            Spacer(modifier = Modifier.size(56.dp)) // space for floating center FAB
            BottomTabItem(selectedTab == 2, Strings.notifications.get(isPersian), "🔔", onClick = { onTabClick(2) })
            BottomTabItem(selectedTab == 3, Strings.profile.get(isPersian), "👤", onClick = { onTabClick(3) })
        }
        // Centered Overlapping FAB
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-18).dp)
                .size(56.dp)
                .clip(CircleShape)
                .background(EkipTheme.colors.fill)
                .shadow(elevation = 20.dp, shape = CircleShape)
                .clickable { onFabClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add", tint = EkipTheme.colors.fillText, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
fun RowScope.BottomTabItem(isActive: Boolean, label: String, icon: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .weight(1f)
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(icon, fontSize = 20.sp, color = if (isActive) EkipTheme.colors.t1 else EkipTheme.colors.t4)
        Spacer(modifier = Modifier.height(3.dp))
        Text(label.uppercase(), fontSize = 9.sp, fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium, color = if (isActive) EkipTheme.colors.t1 else EkipTheme.colors.t4)
    }
}

@Composable
fun HifiImage(url: String, modifier: Modifier = Modifier, opacity: Float = 1f) {
    AsyncImage(
        model = url,
        contentDescription = "Hifi",
        contentScale = ContentScale.Crop,
        alpha = opacity,
        modifier = modifier.background(EkipTheme.gradients.cv2)
    )
}
