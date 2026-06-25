package com.example.util

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.example.localization.Strings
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

@Composable
fun rememberSnackbarHostState(): SnackbarHostState {
    return remember { SnackbarHostState() }
}

fun SnackbarHostState.show(message: String, scope: CoroutineScope) {
    scope.launch {
        this@show.showSnackbar(message)
    }
}
