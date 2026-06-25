package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Standard light color scheme mapped from our custom design tokens
private val LightColorScheme = lightColorScheme(
    primary = FillElement,
    onPrimary = FillElementText,
    primaryContainer = Bg2Color,
    onPrimaryContainer = T1Color,
    secondary = BlueAccent,
    onSecondary = Color.White,
    background = BgColor,
    onBackground = T1Color,
    surface = CardColor,
    onSurface = T1Color,
    surfaceVariant = Bg2Color,
    onSurfaceVariant = T2Color,
    outline = T3Color,
    error = RedAccent
)

// Standard dark color scheme placeholder mapping
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFF5F5F5),
    onPrimary = Color(0xFF0A0A0A),
    primaryContainer = Color(0xFF1E1E1E),
    onPrimaryContainer = Color(0xFFF5F5F5),
    secondary = Color(0xFF0A84FF),
    onSecondary = Color.White,
    background = Color(0xFF121212),
    onBackground = Color(0xFFF5F5F5),
    surface = Color(0xFF1D1D1D),
    onSurface = Color(0xFFF5F5F5),
    surfaceVariant = Color(0xFF1E1E1E),
    onSurfaceVariant = Color(0xFFB0B0B0),
    outline = Color(0xFF7C7C7C),
    error = Color(0xFFFF453A)
)

// Dark version of custom design tokens
val DarkEkipColors = EkipColors(
    bg = Color(0xFF121212),
    bg2 = Color(0xFF1E1E1E),
    bg3 = Color(0xFF2C2C2C),
    card = Color(0xFF1D1D1D),
    t1 = Color(0xFFF5F5F5),
    t2 = Color(0xFFB0B0B0),
    t3 = Color(0xFF7C7C7C),
    t4 = Color(0xFF4C4C4C),
    sep = Color(0x1F222222),
    sep2 = Color(0x33222222),
    blue = Color(0xFF0A84FF),
    green = Color(0xFF30D158),
    red = Color(0xFFFF453A),
    orange = Color(0xFFFF9F0A),
    fill = Color(0xFFF5F5F5),
    fillText = Color(0xFF121212),
    isLight = false
)

// Define local composition providers for our unified design system
val LocalEkipColors = staticCompositionLocalOf { EkipColors() }
val LocalEkipGradients = staticCompositionLocalOf { EkipGradients() }

/**
 * Access object shortcut for our design system attributes inside screens/components.
 * e.g., EkipTheme.colors.t1, EkipTheme.gradients.cv1, EkipTheme.shapes.medium
 */
object EkipTheme {
    val colors: EkipColors
        @Composable
        @ReadOnlyComposable
        get() = LocalEkipColors.current

    val gradients: EkipGradients
        @Composable
        @ReadOnlyComposable
        get() = LocalEkipGradients.current

    val shapes: EkipShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalEkipShapes.current
}

/**
 * Unified application theme composable wrapper.
 * Dynamically switches typography and design tokens based on language and system appearance.
 */
@Composable
fun EkipTheme(
    isPersian: Boolean = false, // Set dynamically from user language settings / preferences
    darkTheme: Boolean = isSystemInDarkTheme(), // Provide dark theme fallback
    dynamicColor: Boolean = false, // Disable M3 system dynamic color by default to preserve custom branding
    content: @Composable () -> Unit
) {
    // 1. Select our custom colors depending on light/dark mode
    val ekipColors = if (darkTheme) DarkEkipColors else EkipColors()
    
    // 2. Select corresponding standard M3 color scheme
    val m3ColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    // 3. Dynamically choose typography based on isPersian toggling seamlessly and verify resource files validity
    val context = LocalContext.current
    val typography = getEkipTypography(context, isPersian)

    // 4. Wrap everything in a CompositionLocalProvider along with MaterialTheme
    CompositionLocalProvider(
        LocalEkipColors provides ekipColors,
        LocalEkipGradients provides EkipGradients(),
        LocalEkipShapes provides EkipShapes()
    ) {
        MaterialTheme(
            colorScheme = m3ColorScheme,
            shapes = EkipMaterialShapes,
            typography = typography,
            content = content
        )
    }
}
