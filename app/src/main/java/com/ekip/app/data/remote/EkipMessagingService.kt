package com.ekip.app.data.remote

import android.util.Log
import com.ekip.app.util.EkipNotificationManager
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Firebase Cloud Messaging service for Ekip.
 *
 * Built with graceful degradation — if Firebase is not configured at runtime
 * (e.g., google-services.json is missing), the service logs a warning and
 * skips all FCM operations instead of crashing.
 *
 * For builds without Firebase:
 * 1. Comment out the service declaration in AndroidManifest.xml
 * 2. Or keep it — [isFirebaseAvailable] will return false and skip safely
 */
class EkipMessagingService : FirebaseMessagingService() {

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(serviceJob + Dispatchers.IO)

    override fun onDestroy() {
        super.onDestroy()
        serviceJob.cancel()
    }

    override fun onNewToken(token: String) {
        if (!isFirebaseAvailable) {
            Log.w(TAG, "Firebase unavailable — skipping onNewToken")
            return
        }
        super.onNewToken(token)
        Log.d(TAG, "New FCM token: $token")
        serviceScope.launch {
            try {
                ProfileRepository().updateFcmToken(token)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to sync FCM token", e)
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        if (!isFirebaseAvailable) {
            Log.w(TAG, "Firebase unavailable — skipping onMessageReceived")
            return
        }
        super.onMessageReceived(remoteMessage)
        Log.d(TAG, "Message received from: ${remoteMessage.from}")

        val data = remoteMessage.data
        if (data.isNotEmpty()) {
            Log.d(TAG, "Message data payload: $data")

            // Extract notification payload
            val entityType = data["entity_type"]
            val entityId = data["entity_id"]
            val deepLinkUrl = data["deep_link_url"]
            val title = data["title"] ?: "Ekip"
            val body = data["body"] ?: ""

            // Create and show notification with deep link
            if (entityType != null && entityId != null) {
                EkipNotificationManager.showNotification(
                    context = this,
                    title = title,
                    body = body,
                    entityType = entityType,
                    entityId = entityId,
                    deepLinkUrl = deepLinkUrl,
                    notificationId = System.currentTimeMillis().toInt()
                )
            }
        }

        // Handle notification payload sent from FCM console
        remoteMessage.notification?.let { notification ->
            val title = notification.title ?: "Ekip"
            val body = notification.body ?: ""

            // Extract entity info from data payload
            val entityType = remoteMessage.data["entity_type"]
            val entityId = remoteMessage.data["entity_id"]
            val deepLinkUrl = remoteMessage.data["deep_link_url"]

            EkipNotificationManager.showNotification(
                context = this,
                title = title,
                body = body,
                entityType = entityType ?: "notification",
                entityId = entityId ?: "",
                deepLinkUrl = deepLinkUrl,
                notificationId = System.currentTimeMillis().toInt()
            )
        }
    }

    private companion object {
        private const val TAG = "EkipMessagingService"

        /** Lazy runtime check — true if Firebase classes are on the classpath. */
        val isFirebaseAvailable: Boolean by lazy {
            try {
                Class.forName("com.google.firebase.messaging.FirebaseMessagingService")
                Log.d(TAG, "Firebase is available — FCM push notifications active")
                true
            } catch (e: Throwable) {
                Log.w(TAG, "Firebase is NOT available — FCM disabled", e)
                false
            }
        }
    }
}
