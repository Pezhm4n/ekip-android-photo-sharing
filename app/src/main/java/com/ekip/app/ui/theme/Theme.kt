package com.ekip.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Color definitions are in Color.kt
val LightColorScheme = lightColorScheme(
    primary = BlueAccent,
    onPrimary = Color.White,
    primaryContainer = BlueAccent.copy(alpha = 0.15f),
    secondary = GreenAccent,
    tertiary = OrangeAccent,
    background = BgColor,
    surface = CardColor,
    error = RedAccent,
    onBackground = T1Color,
    onSurface = T1Color,
    surfaceVariant = Bg2Color
)

val DarkColorScheme = darkColorScheme(
    primary = BlueAccent,
    onPrimary = Color.White,
    primaryContainer = BlueAccent.copy(alpha = 0.25f),
    secondary = GreenAccent,
    tertiary = OrangeAccent,
    background = Color(0xFF0A0A0A),
    surface = Color(0xFF1A1A1A),
    error = RedAccent,
    onBackground = Color(0xFFE8E8E8),
    onSurface = Color(0xFFE8E8E8),
    surfaceVariant = Color(0xFF2A2A2A)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp)
)

val AppTypography = Typography(
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp
    )
)

val LocalEkipColors = staticCompositionLocalOf { EkipColors() }
val LocalEkipGradients = staticCompositionLocalOf { EkipGradients() }
val LocalEkipShapes = staticCompositionLocalOf { AppShapes }

object EkipTheme {
    val colors: EkipColors
        @Composable get() = LocalEkipColors.current

    val gradients: EkipGradients
        @Composable get() = LocalEkipGradients.current

    val shapes: Shapes
        @Composable get() = LocalEkipShapes.current
}

@Composable
fun EkipTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val ekipColors = if (darkTheme) {
        EkipColors(
            bg = DarkColorScheme.background,
            bg2 = DarkColorScheme.surfaceVariant,
            bg3 = Color(0xFF2A2A2A),
            card = DarkColorScheme.surface,
            t1 = Color(0xFFE8E8E8),
            t2 = Color(0xFFA0A0A0),
            t3 = Color(0xFF6A6A6A),
            t4 = Color(0xFF3A3A3A),
            sep = Color(0x33FFFFFF),
            sep2 = Color(0x44FFFFFF),
            blue = BlueAccent,
            green = GreenAccent,
            red = RedAccent,
            orange = OrangeAccent,
            fill = Color(0xFFE8E8E8),
            fillText = Color(0xFF0A0A0A),
            isLight = false
        )
    } else {
        EkipColors()
    }

    CompositionLocalProvider(
        LocalEkipColors provides ekipColors,
        LocalEkipGradients provides EkipGradients(),
        LocalEkipShapes provides AppShapes
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = AppShapes,
            typography = AppTypography,
            content = content
        )
    }
}
