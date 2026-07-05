package com.ekip.app.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ekip.app.data.model.EkipNotification
import com.ekip.app.data.remote.NotificationRepository
import com.ekip.app.data.remote.SupabaseClientProvider
import com.ekip.app.util.UiEvent
import com.ekip.app.util.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.gotrue.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val notificationRepo: NotificationRepository
) : ViewModel() {

    var notificationsState by mutableStateOf<UiState<List<EkipNotification>>>(UiState.Empty)
        private set
    var unreadCount by mutableIntStateOf(0)
        private set

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        observeNotifications()
    }

    /**
     * Observe notifications in real-time via Supabase Realtime channel.
     * First emits existing notifications, then listens for inserts and re-fetches.
     */
    private fun observeNotifications() {
        viewModelScope.launch {
            try {
                val currentUserId = if (com.ekip.app.data.remote.DemoData.isDemoMode) {
                    com.ekip.app.data.remote.DemoData.currentUser.id
                } else {
                    SupabaseClientProvider.client.auth.currentUserOrNull()?.id
                } ?: return@launch

                notificationRepo.observeNotifications(currentUserId).collect { notifications ->
                    notificationsState = UiState.Success(notifications)
                    unreadCount = notifications.count { it.readAt == null }
                }
            } catch (_: Exception) {
                // Fallback: try a one-time fetch if real-time fails
                fetchNotifications()
            }
        }
    }

    /**
     * One-time fetch of notifications (fallback when real-time fails).
     */
    private suspend fun fetchNotifications() {
        try {
            val currentUserId = if (com.ekip.app.data.remote.DemoData.isDemoMode) {
                com.ekip.app.data.remote.DemoData.currentUser.id
            } else {
                SupabaseClientProvider.client.auth.currentUserOrNull()?.id
            } ?: return
            val result = notificationRepo.getNotifications(currentUserId)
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

    fun markAsRead(notificationId: String) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    notificationRepo.markAsRead(notificationId)
                }
                // Optimistic UI update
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
                val currentUserId = if (com.ekip.app.data.remote.DemoData.isDemoMode) {
                    com.ekip.app.data.remote.DemoData.currentUser.id
                } else {
                    SupabaseClientProvider.client.auth.currentUserOrNull()?.id
                } ?: return@launch
                withContext(Dispatchers.IO) {
                    notificationRepo.markAllAsRead(currentUserId)
                }
                // Optimistic UI update
                val currentList = (notificationsState as? UiState.Success)?.data ?: return@launch
                val updated = currentList.map { it.copy(readAt = java.time.Instant.now().toString()) }
                notificationsState = UiState.Success(updated)
                unreadCount = 0
                _events.send(UiEvent.ShowSnackbar("همه اعلان‌ها به‌عنوان خوانده شده علامت‌گذاری شدند"))
            } catch (_: Exception) { /* ignore */ }
        }
    }
}
