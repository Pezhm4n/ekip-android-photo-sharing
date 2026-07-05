package com.ekip.app.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.util.UiEvent
import com.ekip.app.util.localize
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

/**
 * Collects UiEvent.ShowSnackbar events from a flow and displays them.
 * Call this in a screen-level composable.
 */
@Composable
fun SnackbarEffect(
    events: Flow<UiEvent>,
    snackbarHostState: SnackbarHostState,
    isPersian: Boolean
) {
    LaunchedEffect(Unit) {
        events.collectLatest { event ->
            when (event) {
                is UiEvent.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(event.message.localize(isPersian))
                }
                else -> { /* other events handled elsewhere */ }
            }
        }
    }
}

@Composable
fun EkipSnackbarHost(
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = snackbarHostState,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    ) { data: SnackbarData ->
        Snackbar(
            snackbarData = data,
            containerColor = EkipTheme.colors.t1,
            contentColor = EkipTheme.colors.background,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Ekip styled snackbar content for custom snackbar design.
 */
@Composable
fun EkipSnackbarContent(
    message: String,
    modifier: Modifier = Modifier
) {
    Snackbar(
        containerColor = EkipTheme.colors.t1,
        contentColor = EkipTheme.colors.background,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        androidx.compose.material3.Text(
            text = message,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}
