package com.example.data.remote

import android.util.Log
import com.example.util.EkipNotificationManager
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class EkipMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM token: $token")
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ProfileRepository().updateFcmToken(token)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to sync FCM token", e)
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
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
    }
}
