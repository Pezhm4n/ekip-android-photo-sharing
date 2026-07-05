package com.ekip.app.data.remote

import com.ekip.app.data.model.EkipNotification
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.FilterOperator
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.RealtimePostgresChangeAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationRepository @Inject constructor(
    private val supabaseClient: io.github.jan.supabase.SupabaseClient = SupabaseClientProvider.client
) {

    /**
     * Fetch notifications for a user, newest first.
     */
    suspend fun getNotifications(userId: String): Result<List<EkipNotification>> = runCatching {
        supabaseClient.postgrest["notifications"]
            .select {
                eq("recipient_id", userId)
                order("created_at", io.github.jan.supabase.postgrest.query.Order.DESCENDING)
            }
            .decodeList<EkipNotification>()
    }

    /**
     * Get the count of unread notifications for a user.
     */
    suspend fun getUnreadCount(userId: String): Result<Int> = runCatching {
        supabaseClient.postgrest.rpc(
            "get_unread_notification_count",
            buildJsonObject {
                put("p_user_id", userId)
            }
        ).decode<Int>()
    }

    /**
     * Mark a single notification as read.
     */
    suspend fun markAsRead(notificationId: String): Result<Unit> = runCatching {
        supabaseClient.postgrest["notifications"].update(
            buildJsonObject {
                put("read_at", "now()")
            }
        ) {
            eq("id", notificationId)
        }
    }

    /**
     * Mark all notifications for a user as read.
     */
    suspend fun markAllAsRead(userId: String): Result<Unit> = runCatching {
        supabaseClient.postgrest["notifications"].update(
            buildJsonObject {
                put("read_at", "now()")
            }
        ) {
            eq("recipient_id", userId)
            isNull("read_at")
        }
    }

    /**
     * Real-time stream of notifications using Supabase Realtime.
     * Emits existing notifications immediately, then listens for new inserts
     * and re-fetches the full list on each change.
     */
    fun observeNotifications(userId: String): Flow<List<EkipNotification>> = callbackFlow {
        // 1. Emit existing notifications first
        val existing = supabaseClient.postgrest["notifications"]
            .select {
                eq("recipient_id", userId)
                order("created_at", io.github.jan.supabase.postgrest.query.Order.DESCENDING)
                limit(50)
            }
            .decodeList<EkipNotification>()
        send(existing)

        // 2. Open Realtime channel for new inserts
        val channel = supabaseClient.realtime.createChannel("notifications:$userId")

        channel.postgresChangeFlow<RealtimePostgresChangeAction>(
            schema = "public",
            table = "notifications"
        ) {
            filter("recipient_id", FilterOperator.EQ, userId)
        }.collect { action ->
            if (action is RealtimePostgresChangeAction.Insert) {
                // Re-fetch full list on new notification
                val updated = supabaseClient.postgrest["notifications"]
                    .select {
                        eq("recipient_id", userId)
                        order("created_at", io.github.jan.supabase.postgrest.query.Order.DESCENDING)
                        limit(50)
                    }
                    .decodeList<EkipNotification>()
                send(updated)
            }
        }

        // 3. Cleanup on cancellation
        awaitClose {
            supabaseClient.realtime.closeChannel("notifications:$userId")
        }
    }
}
