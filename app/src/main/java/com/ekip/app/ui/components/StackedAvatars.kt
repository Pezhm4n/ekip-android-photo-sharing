package com.ekip.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ekip.app.ui.theme.EkipTheme

private val avatarColors = listOf(
    Color(0xFFE53935), // Red
    Color(0xFF1E88E5), // Blue
    Color(0xFF43A047), // Green
    Color(0xFFFB8C00), // Orange
    Color(0xFF8E24AA), // Purple
    Color(0xFF00ACC1), // Cyan
    Color(0xFFF4511E), // Deep Orange
)

fun getAvatarColor(letter: String): Color {
    if (letter.isBlank()) return avatarColors[0]
    val index = letter.first().code % avatarColors.size
    return avatarColors[index]
}

data class ProfileItem(
    val id: String,
    val username: String = "",
    val avatarLetter: String = "",
    val avatarUrl: String? = null,
    val displayName: String = ""
)

@Composable
fun StackedAvatars(
    profiles: List<ProfileItem>,
    modifier: Modifier = Modifier,
    maxVisible: Int = 4,
    avatarSize: Dp = 28.dp,
    borderWidth: Dp = 1.5.dp,
    overlap: Dp = (-7).dp,
    isPersian: Boolean = false
) {
    val visibleItems = profiles.take(maxVisible)
    val overflowCount = (profiles.size - maxVisible).coerceAtLeast(0)

    Row(
        modifier = modifier.widthIn(max = avatarSize * (maxVisible + 1)),
        horizontalArrangement = Arrangement.spacedBy(overlap)
    ) {
        visibleItems.forEach { profile ->
            Box(
                modifier = Modifier
                    .size(avatarSize)
                    .border(borderWidth, Color.White, CircleShape)
                    .clip(CircleShape)
                    .background(getAvatarColor(profile.avatarLetter)),
                contentAlignment = Alignment.Center
            ) {
                if (!profile.avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(profile.avatarUrl)
                            .crossfade(300)
                            .build(),
                        contentDescription = "آواتار",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(avatarSize)
                            .clip(CircleShape)
                    )
                } else {
                    Text(
                        text = profile.avatarLetter.take(2).uppercase(),
                        color = Color.White,
                        fontSize = (avatarSize.value * 0.4).sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (overflowCount > 0) {
            Box(
                modifier = Modifier
                    .size(avatarSize)
                    .border(borderWidth, Color.White, CircleShape)
                    .clip(CircleShape)
                    .background(EkipTheme.colors.t4),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+$overflowCount",
                    color = EkipTheme.colors.t1,
                    fontSize = (avatarSize.value * 0.35).sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * A circle avatar composable that shows a Coil network image when [avatarUrl] is provided,
 * otherwise falls back to a coloured letter circle.
 */
@Composable
fun ColoredAvatar(
    letter: String,
    modifier: Modifier = Modifier,
    avatarUrl: String? = null,
    avatarSize: Dp = 40.dp,
    borderWidth: Dp = 0.dp,
    onClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val color = getAvatarColor(letter)

    Box(
        modifier = modifier
            .size(avatarSize)
            .then(if (borderWidth > 0.dp) Modifier.border(borderWidth, EkipTheme.colors.surface, CircleShape) else Modifier)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(avatarUrl)
                    .crossfade(300)
                    .build(),
                contentDescription = "آواتار",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(avatarSize)
                    .clip(CircleShape)
            )
        } else {
            Text(
                text = letter.take(2).uppercase(),
                color = EkipTheme.colors.onPrimary,
                fontSize = (avatarSize.value * 0.4).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
