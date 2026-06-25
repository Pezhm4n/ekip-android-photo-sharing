package com.example.data.remote

import com.example.data.model.EkipNotification
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class NotificationRepository {

    /**
     * Fetch notifications for a user, newest first.
     */
    suspend fun getNotifications(userId: String): Result<List<EkipNotification>> = runCatching {
        SupabaseClientProvider.client.postgrest["notifications"]
            .select {
                filter { eq("user_id" to userId) }
                order("created_at" to Order.DESCENDING)
            }
            .decodeList<EkipNotification>()
    }

    /**
     * Get the count of unread notifications for a user.
     */
    suspend fun getUnreadCount(userId: String): Result<Int> = runCatching {
        SupabaseClientProvider.client.postgrest.rpc(
            "get_unread_notification_count",
            buildJsonObject {
                put("p_user_id", userId)
            }
        ).decodeSingle<Int>()
    }

    /**
     * Mark a single notification as read.
     */
    suspend fun markAsRead(notificationId: String): Result<Unit> = runCatching {
        SupabaseClientProvider.client.postgrest["notifications"].update(
            buildJsonObject {
                put("read_at", "now()")
            }
        ) {
            filter { eq("id" to notificationId) }
        }
    }

    /**
     * Mark all notifications for a user as read.
     */
    suspend fun markAllAsRead(userId: String): Result<Unit> = runCatching {
        SupabaseClientProvider.client.postgrest["notifications"].update(
            buildJsonObject {
                put("read_at", "now()")
            }
        ) {
            filter { eq("user_id" to userId) }
            filter { isNull("read_at") }
        }
    }
}
