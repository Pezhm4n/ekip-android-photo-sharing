package com.ekip.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.foundation.border
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekip.app.ui.theme.EkipTheme

enum class BottomNavDestination(
    val label: String,
    val labelFa: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", "خانه", Icons.Filled.Home, Icons.Outlined.Home),
    EXPLORE("Explore", "اکتشاف", Icons.Filled.Explore, Icons.Outlined.Explore),
    NOTIFICATIONS("Notifications", "اعلان‌ها", Icons.Filled.Notifications, Icons.Outlined.Notifications),
    PROFILE("Profile", "پروفایل", Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun BottomNavItem(
    destination: BottomNavDestination,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPersian: Boolean = false,
    badgeCount: Int? = null
) {
    val tint by animateColorAsState(
        targetValue = if (isSelected) EkipTheme.colors.primary else EkipTheme.colors.t3,
        animationSpec = tween(200),
        label = "nav_tint"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = if (isSelected) destination.selectedIcon else destination.unselectedIcon,
                contentDescription = if (isPersian) destination.labelFa else destination.label,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )

            // Animated dot indicator at top
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(EkipTheme.colors.primary)
                        .align(Alignment.TopEnd)
                )
            }

            // Notification badge
            if (badgeCount != null && badgeCount > 0) {
                val badgeText = if (badgeCount > 9) "9+" else badgeCount.toString()
                Box(
                    modifier = Modifier
                        .size(width = if (badgeCount > 9) 18.dp else 16.dp, height = 16.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(EkipTheme.colors.error)
                        .align(Alignment.TopEnd),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        color = EkipTheme.colors.onPrimary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Text(
            text = if (isPersian) destination.labelFa else destination.label,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = tint,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
fun EkipBottomNavigationBar(
    currentRoute: String?,
    isPersian: Boolean,
    onNavigate: (String) -> Unit,
    onFabClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(80.dp)
            .background(EkipTheme.colors.surface)
            .border(
                0.5.dp, 
                EkipTheme.colors.sep, 
                RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        // Home
        BottomNavItem(
            destination = BottomNavDestination.HOME,
            isSelected = currentRoute == com.ekip.app.navigation.Screen.Home.route,
            onClick = { onNavigate(com.ekip.app.navigation.Screen.Home.route) },
            isPersian = isPersian,
            modifier = Modifier.weight(1f)
        )

        // Explore
        BottomNavItem(
            destination = BottomNavDestination.EXPLORE,
            isSelected = currentRoute == com.ekip.app.navigation.Screen.Explore.route,
            onClick = { onNavigate(com.ekip.app.navigation.Screen.Explore.route) },
            isPersian = isPersian,
            modifier = Modifier.weight(1f)
        )

        // FAB Central Plus Button
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.FloatingActionButton(
                onClick = onFabClick,
                shape = CircleShape,
                containerColor = EkipTheme.colors.fill,
                contentColor = EkipTheme.colors.fillText,
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = if (isPersian) "اقدام سریع" else "Quick Actions",
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        // Notifications
        BottomNavItem(
            destination = BottomNavDestination.NOTIFICATIONS,
            isSelected = currentRoute == com.ekip.app.navigation.Screen.Notifications.route,
            onClick = { onNavigate(com.ekip.app.navigation.Screen.Notifications.route) },
            isPersian = isPersian,
            modifier = Modifier.weight(1f)
        )

        // Profile
        BottomNavItem(
            destination = BottomNavDestination.PROFILE,
            isSelected = currentRoute == com.ekip.app.navigation.Screen.Profile.route,
            onClick = { onNavigate(com.ekip.app.navigation.Screen.Profile.route) },
            isPersian = isPersian,
            modifier = Modifier.weight(1f)
        )
    }
}
