package com.ekip.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ekip.app.ui.theme.EkipTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomTopBar(
    title: String,
    isPersian: Boolean,
    onBack: () -> Unit,
    primaryAction: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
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
                text = title,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = EkipTheme.colors.t1
            )
        },
        actions = {
            if (primaryAction != null) {
                primaryAction()
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = EkipTheme.colors.background
        ),
        modifier = modifier
    )
}

@Composable
fun StackedAvatars() {
    // Empty placeholder — use the real StackedAvatars from StackedAvatars.kt
}

/**
 * ColoredAvatar — Use the implementation from StackedAvatars.kt directly.
 *
 * Import:
 * ```
 * import com.ekip.app.ui.components.ColoredAvatar
 * ```
 *
 * The actual composable lives in StackedAvatars.kt with full support for
 * Coil network images (via avatarUrl), coloured letter fallback, and
 * optional border + click handling.
 */
// Note: Implementation lives in StackedAvatars.kt in the same package

@Composable
fun EkipBottomBar(
    selectedTab: Int,
    onTabClick: (Int) -> Unit,
    onFabClick: () -> Unit,
    isPersian: Boolean
) {
    BottomAppBar(
        containerColor = EkipTheme.colors.background,
        tonalElevation = 0.dp
    ) {
        // Use BottomNavItem from BottomNavItem.kt
    }
}

@Composable
fun RowScope.BottomTabItem(
    isActive: Boolean,
    label: String,
    icon: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = when (icon) {
                "home" -> "🏠"
                "explore" -> "🔍"
                "notifications" -> "🔔"
                "profile" -> "👤"
                else -> "•"
            },
            fontSize = 18.sp
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = if (isActive) EkipTheme.colors.primary else EkipTheme.colors.t3,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun HifiImage(url: String, modifier: Modifier = Modifier, opacity: Float = 1f) {
    val context = LocalContext.current
    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(url)
            .crossfade(300)
            .build(),
        contentDescription = "تصویر",
        contentScale = ContentScale.Crop,
        alpha = opacity,
        modifier = modifier.background(EkipTheme.gradients.cv2)
    )
}
