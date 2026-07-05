package com.ekip.app.ui.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

/**
 * Custom shapes defined exactly as specified in the CSS design tokens:
 * - r1: 8.dp
 * - r2: 12.dp
 * - r3: 16.dp
 * - r4: 20.dp
 * - r5: 100.dp (or pill)
 */
@Immutable
data class EkipShapes(
    val small: CornerBasedShape = RoundedCornerShape(8.dp),      // r1
    val medium: CornerBasedShape = RoundedCornerShape(12.dp),    // r2
    val large: CornerBasedShape = RoundedCornerShape(16.dp),     // r3
    val extraLarge: CornerBasedShape = RoundedCornerShape(20.dp), // r4
    val pill: CornerBasedShape = RoundedCornerShape(100.dp)      // r5
)

// Map standard Material 3 shapes to use our custom values
val EkipMaterialShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

val LocalEkipShapes = androidx.compose.runtime.staticCompositionLocalOf { EkipShapes() }
