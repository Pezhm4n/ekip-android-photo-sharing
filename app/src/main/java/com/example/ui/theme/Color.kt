package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Raw design tokens from high-fidelity design specification
val BgColor = Color(0xFFF8F8F8)
val Bg2Color = Color(0xFFF0F0F0)
val Bg3Color = Color(0xFFE8E8E8)
val CardColor = Color(0xFFFFFFFF)

val T1Color = Color(0xFF0A0A0A)
val T2Color = Color(0xFF5A5A5A)
val T3Color = Color(0xFFA0A0A0)
val T4Color = Color(0xFFD0D0D0)

val SepColor = Color(0x12000000)   // rgba(0,0,0,0.07) -> ~7% alpha
val Sep2Color = Color(0x1F000000)  // rgba(0,0,0,0.12) -> ~12% alpha

val BlueAccent = Color(0xFF007AFF)
val GreenAccent = Color(0xFF34C759)
val RedAccent = Color(0xFFFF3B30)
val OrangeAccent = Color(0xFFFF9500)

val FillElement = Color(0xFF0A0A0A)
val FillElementText = Color(0xFFFFFFFF)

/**
 * Custom semantic color palette that isn't native to standard Material 3 ColorScheme.
 * This holds our precise CSS design tokens.
 */
@Immutable
data class EkipColors(
    val bg: Color = BgColor,
    val bg2: Color = Bg2Color,
    val bg3: Color = Bg3Color,
    val card: Color = CardColor,
    val t1: Color = T1Color,
    val t2: Color = T2Color,
    val t3: Color = T3Color,
    val t4: Color = T4Color,
    val sep: Color = SepColor,
    val sep2: Color = Sep2Color,
    val blue: Color = BlueAccent,
    val green: Color = GreenAccent,
    val red: Color = RedAccent,
    val orange: Color = OrangeAccent,
    val fill: Color = FillElement,
    val fillText: Color = FillElementText,
    val isLight: Boolean = true
)

/**
 * Dedicated gradients object holding linear gradient brushes configured
 * based on CSS specification (correct angles and colors).
 */
@Immutable
data class EkipGradients(
    // cv1: 160 degrees from #BFC4C8 to #A8ADB2
    val cv1: Brush = Brush.linearGradient(
        colors = listOf(Color(0xFFBFC4C8), Color(0xFFA8ADB2)),
        start = Offset(0.15f, 0.0f),
        end = Offset(0.85f, 1.0f)
    ),
    // cv2: 145 degrees from #C8C2BA to #B0AAA2
    val cv2: Brush = Brush.linearGradient(
        colors = listOf(Color(0xFFC8C2BA), Color(0xFFB0AAA2)),
        start = Offset(0.28f, 0.0f),
        end = Offset(0.72f, 1.0f)
    ),
    // cv3: 150 degrees from #C4CCCA to #ADB5B3
    val cv3: Brush = Brush.linearGradient(
        colors = listOf(Color(0xFFC4CCCA), Color(0xFFADB5B3)),
        start = Offset(0.25f, 0.0f),
        end = Offset(0.75f, 1.0f)
    )
)
