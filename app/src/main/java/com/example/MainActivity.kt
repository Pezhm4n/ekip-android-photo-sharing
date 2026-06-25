package com.example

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.example.navigation.EkipNavGraph
import com.example.navigation.Screen
import com.example.ui.components.EkipSnackbarHost
import com.example.ui.theme.EkipTheme
import com.example.ui.viewmodels.AuthViewModel
import com.example.util.getInitialLocale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            EkipApp()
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
