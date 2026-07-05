package com.ekip.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ---------- Core Palette ----------
private val BgColor = Color(0xFFF8F6F2)
private val Bg2Color = Color(0xFFF2EFE9)
private val Bg3Color = Color(0xFFE8E4DC)
private val CardColor = Color(0xFFFFFFFF)

private val T1Color = Color(0xFF1D1B1A)
private val T2Color = Color(0xFF6B6660)
private val T3Color = Color(0xFFA59F96)
private val T4Color = Color(0xFFD0CAC0)

private val SepColor = Color(0xFFE8E4DC)
private val Sep2Color = Color(0xFF6B6660)

private val BlueAccent = Color(0xFF4D96FF)
private val GreenAccent = Color(0xFF34C759)
private val RedAccent = Color(0xFFFF3B30)
private val OrangeAccent = Color(0xFFFF9500)

private val FillElement = Color(0xFF1D1B1A)
private val FillElementText = Color(0xFFF8F6F2)

/**
 * Ekip design‑system colours.
 * Every composable MUST reference its colours through `EkipTheme.colors.*`
 * so that dark‑theme swapping is automatic.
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
) {
    /** Semantic alias – surface = card */
    val surface: Color get() = card
    /** Semantic alias – background = bg */
    val background: Color get() = bg
    /** Semantic alias – primary = blue */
    val primary: Color get() = blue
    /** Semantic alias – onPrimary = fillText */
    val onPrimary: Color get() = fillText
    /** Semantic alias – error = red */
    val error: Color get() = red
}

/**
 * Dedicated gradients object holding linear gradient brushes configured
 * based on CSS specification (correct angles and colors).
 */
data class EkipGradients(
    val cv1: Brush = Brush.linearGradient(
        colors = listOf(Color(0xFFF8F6F2), Color(0xFFF2EFE9)),
        start = Offset(0f, 0f),
        end = Offset(0f, Float.POSITIVE_INFINITY)
    ),
    val cv2: Brush = Brush.linearGradient(
        colors = listOf(Color(0xFF1D1B1A), Color(0xFF6B6660)),
        start = Offset(0f, 0f),
        end = Offset(0f, Float.POSITIVE_INFINITY)
    ),
    val cv3: Brush = Brush.linearGradient(
        colors = listOf(Color(0xFFA59F96), Color(0xFF6B6660)),
        start = Offset(Float.POSITIVE_INFINITY, 0f),
        end = Offset(0f, 0f)
    )
)
