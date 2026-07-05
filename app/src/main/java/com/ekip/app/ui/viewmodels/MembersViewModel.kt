package com.ekip.app.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ekip.app.data.model.GroupMember
import com.ekip.app.data.remote.GroupRepository
import com.ekip.app.data.remote.SupabaseClientProvider
import com.ekip.app.util.UiEvent
import com.ekip.app.util.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject

@HiltViewModel
class MembersViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val groupRepo: GroupRepository
) : ViewModel() {

    val groupId: String = checkNotNull(savedStateHandle["groupId"])

    var membersState by mutableStateOf<UiState<List<GroupMember>>>(UiState.Empty)
        private set
    var isCurrentUserAdmin by mutableStateOf(false)
        private set
    var searchQuery by mutableStateOf("")
        private set
    var pendingMembers by mutableStateOf<List<GroupMember>>(emptyList())
        private set

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        fetchMembers()
    }

    fun fetchMembers() {
        viewModelScope.launch {
            membersState = UiState.Loading
            try {
                val result = groupRepo.getGroupMembers(groupId)
                result.fold(
                    onSuccess = { members ->
                        // Separate pending members
                        pendingMembers = members.filter { it.status == "pending_approval" }
                        val activeMembers = members.filter { it.status != "pending_approval" }
                        membersState = UiState.Success(activeMembers)

                        // Check if current user is admin
                        val currentUserId = try {
                            if (com.ekip.app.data.remote.DemoData.isDemoMode) {
                                com.ekip.app.data.remote.DemoData.currentUser.id
                            } else {
                                SupabaseClientProvider.client.auth.currentUserOrNull()?.id
                            }
                        } catch (_: Exception) { null }
                        if (currentUserId != null) {
                            isCurrentUserAdmin = activeMembers.any {
                                it.userId == currentUserId && it.role == "admin"
                            }
                        }
                    },
                    onFailure = { e ->
                        membersState = UiState.Error(e.message ?: "خطا در دریافت اعضا")
                    }
                )
            } catch (e: Exception) {
                membersState = UiState.Error(e.message ?: "خطا در دریافت اعضا")
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery = query
    }

    fun approveMember(userId: String) {
        viewModelScope.launch {
            try {
                val result = groupRepo.handleJoinRequest(groupId, userId, "approve")
                result.fold(
                    onSuccess = {
                        pendingMembers = pendingMembers.filter { it.userId != userId }
                        _events.send(UiEvent.ShowSnackbar("عضویت تایید شد"))
                        fetchMembers() // Refresh
                    },
                    onFailure = { e ->
                        _events.send(UiEvent.ShowSnackbar(e.message ?: "خطا در تایید عضویت"))
                    }
                )
            } catch (e: Exception) {
                _events.send(UiEvent.ShowSnackbar(e.message ?: "خطا در تایید عضویت"))
            }
        }
    }

    fun rejectMember(userId: String) {
        viewModelScope.launch {
            try {
                val result = groupRepo.handleJoinRequest(groupId, userId, "reject")
                result.fold(
                    onSuccess = {
                        pendingMembers = pendingMembers.filter { it.userId != userId }
                        _events.send(UiEvent.ShowSnackbar("درخواست رد شد"))
                    },
                    onFailure = { e ->
                        _events.send(UiEvent.ShowSnackbar(e.message ?: "خطا در رد درخواست"))
                    }
                )
            } catch (e: Exception) {
                _events.send(UiEvent.ShowSnackbar(e.message ?: "خطا در رد درخواست"))
            }
        }
    }

    fun removeMember(userId: String) {
        viewModelScope.launch {
            try {
                val result = groupRepo.removeMember(groupId, userId)
                result.fold(
                    onSuccess = {
                        val currentList = (membersState as? UiState.Success)?.data ?: return@launch
                        membersState = UiState.Success(currentList.filter { it.userId != userId })
                        _events.send(UiEvent.ShowSnackbar("عضو با موفقیت حذف شد"))
                    },
                    onFailure = { e ->
                        _events.send(UiEvent.ShowSnackbar(e.message ?: "خطا در حذف عضو"))
                    }
                )
            } catch (e: Exception) {
                _events.send(UiEvent.ShowSnackbar(e.message ?: "خطا در حذف عضو"))
            }
        }
    }

    fun makeAdmin(userId: String) {
        viewModelScope.launch {
            try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    SupabaseClientProvider.client.postgrest["group_members"]
                        .update(mapOf("role" to "admin")) {
                            filter { eq("user_id", userId) }
                            filter { eq("group_id", groupId) }
                        }
                }
                val currentList = (membersState as? UiState.Success)?.data ?: return@launch
                val updated = currentList.map {
                    if (it.userId == userId) it.copy(role = "admin") else it
                }
                membersState = UiState.Success(updated)
                _events.send(UiEvent.ShowSnackbar("دسترسی ادمین با موفقیت اعطا شد"))
            } catch (e: Exception) {
                _events.send(UiEvent.ShowSnackbar(e.message ?: "خطا در تغییر نقش"))
            }
        }
    }

    fun getFilteredMembers(): List<GroupMember> {
        val members = (membersState as? UiState.Success)?.data ?: return emptyList()
        return if (searchQuery.isBlank()) {
            members
        } else {
            members.filter {
                it.displayName.contains(searchQuery, ignoreCase = true) ||
                it.username.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    // ── Permission Toggles ──────────────────────────────────────────────

    fun toggleInvitePermission(groupId: String, userId: String, enabled: Boolean) {
        viewModelScope.launch {
            runCatching {
                SupabaseClientProvider.client.postgrest["group_members"].update(
                    buildJsonObject { put("can_invite", enabled) }
                ) {
                    filter {
                        eq("group_id", groupId)
                        eq("user_id", userId)
                    }
                }
            }.onSuccess {
                fetchMembers()
                _events.send(UiEvent.ShowSnackbar(
                    if (enabled) "دسترسی دعوت اعطا شد" else "دسترسی دعوت لغو شد"
                ))
            }.onFailure {
                _events.send(UiEvent.ShowSnackbar(it.message ?: "خطا در بروزرسانی دسترسی"))
            }
        }
    }

    fun toggleAlbumCreationPermission(groupId: String, userId: String, enabled: Boolean) {
        viewModelScope.launch {
            runCatching {
                SupabaseClientProvider.client.postgrest["group_members"].update(
                    buildJsonObject { put("can_create_albums", enabled) }
                ) {
                    filter {
                        eq("group_id", groupId)
                        eq("user_id", userId)
                    }
                }
            }.onSuccess {
                fetchMembers()
                _events.send(UiEvent.ShowSnackbar("دسترسی ساخت آلبوم بروزرسانی شد"))
            }.onFailure {
                _events.send(UiEvent.ShowSnackbar(it.message ?: "خطا"))
            }
        }
    }

    fun toggleDeletePermission(groupId: String, userId: String, enabled: Boolean) {
        viewModelScope.launch {
            runCatching {
                SupabaseClientProvider.client.postgrest["group_members"].update(
                    buildJsonObject { put("can_delete_others", enabled) }
                ) {
                    filter {
                        eq("group_id", groupId)
                        eq("user_id", userId)
                    }
                }
            }.onSuccess {
                fetchMembers()
                _events.send(UiEvent.ShowSnackbar("دسترسی حذف بروزرسانی شد"))
            }.onFailure {
                _events.send(UiEvent.ShowSnackbar(it.message ?: "خطا"))
            }
        }
    }
}
