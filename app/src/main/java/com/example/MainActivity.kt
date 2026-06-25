package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.rememberNavController
import com.example.navigation.EkipNavGraph
import com.example.navigation.Screen
import com.example.ui.components.EkipSnackbarHost
import com.example.ui.theme.EkipTheme
import com.example.ui.viewmodels.AuthViewModel
import com.example.util.getInitialLocale
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            EkipApp()
        }

        // Handle notification deep link from cold start
        handleNotificationDeepLink(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Update the activity's intent so LaunchedEffect re-reads extras
        this.intent = intent
        handleNotificationDeepLink(intent)
    }

    /**
     * Parse notification deep link extras and navigate to the appropriate screen.
     * Called on both cold start (onCreate) and warm start (onNewIntent).
     * Sets "navigate_to" intent extra which is consumed by LaunchedEffect in EkipApp().
     */
    private fun handleNotificationDeepLink(intent: Intent?) {
        val entityType = intent?.getStringExtra("entity_type") ?: return
        val entityId = intent?.getStringExtra("entity_id") ?: return

        val route = when (entityType) {
            "photo", "comment" -> Screen.PhotoDetail.createRoute(entityId)
            "group" -> Screen.GroupInterior.createRoute(entityId)
            "version_created" -> Screen.PhotoDetail.createRoute(entityId)
            // Album and photo_upload notifications carry albumId as entityId,
            // but we need groupId too — navigate to Notifications fallback if missing
            "album", "photo_upload" -> null
            else -> null
        }

        if (route != null) {
            intent?.putExtra("navigate_to", route)
        }
    }
}

@Composable
fun EkipApp() {
    var isDarkTheme by remember { mutableStateOf(false) }
    val isPersian = getInitialLocale()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    var startDestination by remember { mutableStateOf(Screen.Onboarding.route) }
    val authViewModel = remember { AuthViewModel() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Handle deep link extras from DeepLinkHandlerActivity
    LaunchedEffect(Unit) {
        val activity = context as? MainActivity ?: return@LaunchedEffect
        val navigateTo = activity.intent?.getStringExtra("navigate_to")
        val deepLinkError = activity.intent?.getStringExtra("deep_link_error")

        when {
            navigateTo != null -> {
                navController.navigate(navigateTo) {
                    popUpTo(0) { inclusive = true }
                }
            }
            deepLinkError != null -> {
                scope.launch { snackbarHostState.show(deepLinkError) }
            }
        }
    }

    EkipTheme(darkTheme = isDarkTheme) {
        Scaffold(
            snackbarHost = {
                EkipSnackbarHost(snackbarHostState = snackbarHostState)
            },
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
        ) { innerPadding ->
            EkipNavGraph(
                navController = navController,
                startDestination = startDestination,
                snackbarHostState = snackbarHostState,
                authViewModel = authViewModel,
                isPersian = isPersian
            )
        }
    }
}
