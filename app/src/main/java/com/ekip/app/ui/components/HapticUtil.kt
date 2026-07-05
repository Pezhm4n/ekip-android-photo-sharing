package com.ekip.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * Provides haptic feedback constants for use with [Modifier.withHapticFeedback].
 */
object HapticType {
    const val LONG_PRESS = HapticFeedbackConstants.LONG_PRESS
    const val CONFIRM = HapticFeedbackConstants.CONFIRM
    const val REJECT = HapticFeedbackConstants.REJECT
}

/**
 * Extension on Modifier that triggers haptic feedback on long press.
 * Use on important action buttons (e.g., upload, submit, delete).
 *
 * Usage:
 * ```kotlin
 * Modifier.withHapticFeedback(onLongPress = { /* action */ })
 * ```
 */
fun Modifier.withHapticFeedback(
    onLongPress: () -> Unit = {}
): Modifier = composed(
    factory = {
        val view = LocalView.current
        val hapticCallback = remember {
            {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                onLongPress()
            }
        }

        this.then(
            Modifier.pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = { hapticCallback() }
                )
            }
        )
    }
)
