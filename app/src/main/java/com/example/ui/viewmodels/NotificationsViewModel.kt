package com.example.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.EkipNotification
import com.example.data.remote.NotificationRepository
import com.example.data.remote.SupabaseClientProvider
import com.example.util.UiState
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class NotificationsViewModel : ViewModel() {
    private val notificationRepo = NotificationRepository()

    var notificationsState by mutableStateOf<UiState<List<EkipNotification>>>(UiState.Empty)
        private set
    var unreadCount by mutableIntStateOf(0)
        private set

    init {
        fetchNotifications()
        subscribeToRealtime()
    }

    fun fetchNotifications() {
        viewModelScope.launch {
            notificationsState = UiState.Loading
            try {
                val result = notificationRepo.getNotifications()
                result.fold(
                    onSuccess = { notifications ->
                        notificationsState = UiState.Success(notifications)
                        unreadCount = notifications.count { it.readAt == null }
                    },
                    onFailure = { e ->
                        notificationsState = UiState.Error(e.message ?: "خطا در دریافت اعلان‌ها")
                    }
                )
            } catch (e: Exception) {
                notificationsState = UiState.Error(e.message ?: "خطا در دریافت اعلان‌ها")
            }
        }
    }

    private fun subscribeToRealtime() {
        viewModelScope.launch {
            try {
                val currentUserId = SupabaseClientProvider.client.auth.currentUserOrNull()?.id ?: return@launch
                SupabaseClientProvider.client.channel("notifications-$currentUserId") {
                    postgresChangeFlow("notifications") {
                        filter { eq("user_id", currentUserId) }
                    }
                }
            } catch (_: Exception) { /* optional */ }
        }
    }

    fun markAsRead(notificationId: String) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    SupabaseClientProvider.client.postgrest["notifications"]
                        .update(mapOf("read_at" to java.time.Instant.now().toString())) {
                            filter { eq("id", notificationId) }
                        }
                }
                val currentList = (notificationsState as? UiState.Success)?.data ?: return@launch
                val updated = currentList.map {
                    if (it.id == notificationId) it.copy(readAt = java.time.Instant.now().toString()) else it
                }
                notificationsState = UiState.Success(updated)
                unreadCount = updated.count { it.readAt == null }
            } catch (_: Exception) { /* ignore */ }
        }
    }

    fun markAllAsRead() {
        viewModelScope.launch {
            try {
                val currentUserId = SupabaseClientProvider.client.auth.currentUserOrNull()?.id ?: return@launch
                withContext(Dispatchers.IO) {
                    SupabaseClientProvider.client.postgrest["notifications"]
                        .update(mapOf("read_at" to java.time.Instant.now().toString())) {
                            filter { eq("user_id", currentUserId) }
                            filter { is_("read_at", null) }
                        }
                }
                val currentList = (notificationsState as? UiState.Success)?.data ?: return@launch
                val updated = currentList.map { it.copy(readAt = java.time.Instant.now().toString()) }
                notificationsState = UiState.Success(updated)
                unreadCount = 0
            } catch (_: Exception) { /* ignore */ }
        }
    }
}
