package com.ekip.app.data.remote

import com.ekip.app.data.model.EkipNotification
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationRepository @Inject constructor() {
    private val supabaseClient: io.github.jan.supabase.SupabaseClient
        get() = SupabaseClientProvider.client

    /**
     * Fetch notifications for a user, newest first.
     */
    suspend fun getNotifications(userId: String): Result<List<EkipNotification>> = runCatching {
        if (DemoData.isDemoMode) {
            return@runCatching DemoData.notifications.filter { it.userId == userId }
        }
        supabaseClient.postgrest["notifications"]
            .select {
                filter { eq("user_id", userId) }
                order("created_at", io.github.jan.supabase.postgrest.query.Order.DESCENDING)
            }
            .decodeList<EkipNotification>()
    }

    /**
     * Get the count of unread notifications for a user.
     */
    suspend fun getUnreadCount(userId: String): Result<Int> = runCatching {
        if (DemoData.isDemoMode) {
            return@runCatching DemoData.notifications.filter { it.userId == userId && it.readAt == null }.size
        }
        supabaseClient.postgrest.rpc(
            "get_unread_notification_count",
            buildJsonObject {
                put("p_user_id", userId)
            }
        ).decodeAs<Int>()
    }

    /**
     * Mark a single notification as read.
     */
    suspend fun markAsRead(notificationId: String): Result<Unit> = runCatching {
        if (DemoData.isDemoMode) {
            val idx = DemoData.notifications.indexOfFirst { it.id == notificationId }
            if (idx != -1) {
                DemoData.notifications[idx] = DemoData.notifications[idx].copy(readAt = "2026-06-28T00:00:00Z")
            }
            return@runCatching Unit
        }
        supabaseClient.postgrest["notifications"].update(
            buildJsonObject {
                put("read_at", "now()")
            }
        ) {
            filter { eq("id", notificationId) }
        }
    }

    /**
     * Mark all notifications for a user as read.
     */
    suspend fun markAllAsRead(userId: String): Result<Unit> = runCatching {
        if (DemoData.isDemoMode) {
            DemoData.notifications.forEachIndexed { idx, notification ->
                if (notification.userId == userId) {
                    DemoData.notifications[idx] = notification.copy(readAt = "2026-06-28T00:00:00Z")
                }
            }
            return@runCatching Unit
        }
        supabaseClient.postgrest["notifications"].update(
            buildJsonObject {
                put("read_at", "now()")
            }
        ) {
            filter {
                eq("user_id", userId)
                exact("read_at", null)
            }
        }
    }

    /**
     * Real-time stream of notifications using Supabase Realtime.
     * Emits existing notifications immediately, then listens for new inserts
     * and re-fetches the full list on each change.
     */
    fun observeNotifications(userId: String): Flow<List<EkipNotification>> = callbackFlow {
        if (DemoData.isDemoMode) {
            send(DemoData.notifications.filter { it.userId == userId })
            awaitClose { }
            return@callbackFlow
        }
        // 1. Emit existing notifications first
        val existing = supabaseClient.postgrest["notifications"]
            .select {
                filter { eq("user_id", userId) }
                order("created_at", io.github.jan.supabase.postgrest.query.Order.DESCENDING)
                limit(50)
            }
            .decodeList<EkipNotification>()
        send(existing)

        // 2. Open Realtime channel for new inserts
        val channel = supabaseClient.realtime.channel("notifications:$userId")

        channel.postgresChangeFlow<PostgresAction>(
            schema = "public"
        ) {
            table = "notifications"
            filter = "user_id=eq.$userId"
        }.collect { action ->
            if (action is PostgresAction.Insert) {
                // Re-fetch full list on new notification
                val updated = supabaseClient.postgrest["notifications"]
                    .select {
                        filter { eq("user_id", userId) }
                        order("created_at", io.github.jan.supabase.postgrest.query.Order.DESCENDING)
                        limit(50)
                    }
                    .decodeList<EkipNotification>()
                send(updated)
            }
        }

        // 3. Cleanup on cancellation
        awaitClose {
            launch {
                supabaseClient.realtime.removeChannel(channel)
            }
        }
    }
}
