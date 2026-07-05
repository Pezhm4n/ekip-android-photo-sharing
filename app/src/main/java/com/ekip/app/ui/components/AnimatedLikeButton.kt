package com.ekip.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekip.app.ui.theme.EkipTheme

@Composable
fun AnimatedLikeButton(
    isLiked: Boolean,
    likesCount: Int,
    onLikeClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPersian: Boolean = false
) {
    val animatedScale by animateFloatAsState(
        targetValue = if (isLiked) 1.35f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "like_bounce"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = if (isLiked) "پسندیدن" else "پسندیدن",
            tint = if (isLiked) EkipTheme.colors.error else EkipTheme.colors.t1,
            modifier = Modifier
                .size(24.dp)
                .scale(animatedScale)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onLikeClick
                )
        )

        AnimatedContent(
            targetState = likesCount,
            transitionSpec = {
                (fadeIn() + slideInVertically { it }) togetherWith
                        (fadeOut() + slideOutVertically { -it })
            },
            label = "likes_count"
        ) { count ->
            androidx.compose.material3.Text(
                text = if (isPersian) {
                    count.toString().map { char ->
                        when (char) {
                            '0' -> '۰'; '1' -> '۱'; '2' -> '۲'; '3' -> '۳'; '4' -> '۴'
                            '5' -> '۵'; '6' -> '۶'; '7' -> '۷'; '8' -> '۸'; '9' -> '۹'
                            else -> char
                        }
                    }.joinToString("")
                } else {
                    count.toString()
                },
                color = if (isLiked) EkipTheme.colors.error else EkipTheme.colors.t1,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
