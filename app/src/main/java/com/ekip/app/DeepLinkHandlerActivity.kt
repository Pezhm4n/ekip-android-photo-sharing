package com.ekip.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.ekip.app.data.remote.GroupRepository
import com.ekip.app.navigation.Screen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class DeepLinkHandlerActivity : ComponentActivity() {

    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onDestroy() {
        super.onDestroy()
        activityScope.cancel()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleDeepLink(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        val uri = intent?.data ?: run {
            finish()
            return
        }

        // Parse: ekip://join/{token}
        if (uri.scheme == "ekip" && uri.host == "join") {
            val token = uri.pathSegments.firstOrNull() ?: ""
            activityScope.launch {
                val result = GroupRepository().joinViaInvite(token)
                result.onSuccess { group ->
                    // Navigate to GroupInterior
                    val navIntent = Intent(this@DeepLinkHandlerActivity, MainActivity::class.java).apply {
                        putExtra("navigate_to", Screen.GroupInterior.createRoute(group.id))
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                    startActivity(navIntent)
                }.onFailure { error ->
                    // Show error in MainActivity
                    val navIntent = Intent(this@DeepLinkHandlerActivity, MainActivity::class.java).apply {
                        putExtra("deep_link_error", error.message)
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                    startActivity(navIntent)
                }
                finish()
            }
        } else {
            finish()
        }
    }
}
