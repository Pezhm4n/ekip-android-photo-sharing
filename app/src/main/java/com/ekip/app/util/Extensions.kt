package com.ekip.app.util

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.ekip.app.localization.Strings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

fun Int.toLocalizedString(isPersian: Boolean): String {
    val digits = if (isPersian) {
        charArrayOf('\u06F0', '\u06F1', '\u06F2', '\u06F3', '\u06F4', '\u06F5', '\u06F6', '\u06F7', '\u06F8', '\u06F9')
    } else {
        charArrayOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9')
    }
    return this.toString().map { c ->
        if (c.isDigit()) digits[c - '0'] else c
    }.joinToString("")
}

fun String.localize(isPersian: Boolean): String {
    if (this.equals("General", ignoreCase = true)) {
        return if (isPersian) "عمومی" else "General"
    }
    if (this.equals("Default album for all photos", ignoreCase = true)) {
        return if (isPersian) "آلبوم پیش‌فرض برای همه عکس‌ها" else "Default album for all photos"
    }
    if (this.contains("|")) {
        val parts = this.split("|")
        return if (isPersian) {
            parts.firstOrNull()?.trim() ?: this
        } else {
            parts.getOrNull(1)?.trim() ?: parts.first().trim()
        }
    }
    return this
}

@Composable
fun rememberSnackbarHostState(): SnackbarHostState {
    return remember { SnackbarHostState() }
}

fun SnackbarHostState.show(message: String, scope: CoroutineScope) {
    scope.launch {
        this@show.showSnackbar(message)
    }
}

/**
 * Retry a suspending block with exponential backoff.
 * Useful for operations that rely on async DB triggers (e.g., profile creation).
 *
 * @param maxAttempts Maximum number of retry attempts
 * @param initialDelayMs Initial delay in milliseconds (doubles after each attempt)
 * @param block The suspending operation that returns null if the result is not ready
 * @return The first non-null result, or null if all attempts failed
 */
suspend fun <T> retryWithBackoff(
    maxAttempts: Int = 6,
    initialDelayMs: Long = 200L,
    block: suspend () -> T?
): T? {
    var delay = initialDelayMs
    for (attempt in 1..maxAttempts) {
        val result = block()
        if (result != null) return result
        if (attempt < maxAttempts) {
            kotlinx.coroutines.delay(delay)
            delay *= 2
        }
    }
    return null
}
