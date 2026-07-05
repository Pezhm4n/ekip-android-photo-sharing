package com.ekip.app.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ekip.app.data.model.Album
import com.ekip.app.data.model.Group
import com.ekip.app.data.model.GroupMember
import com.ekip.app.data.model.Photo
import com.ekip.app.data.remote.AlbumRepository
import com.ekip.app.data.remote.GroupRepository
import com.ekip.app.data.remote.PhotoRepository
import com.ekip.app.util.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GroupViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val groupRepo: GroupRepository,
    private val albumRepo: AlbumRepository,
    private val photoRepo: PhotoRepository
) : ViewModel() {

    val groupId: String = checkNotNull(savedStateHandle["groupId"])

    var groupState by mutableStateOf<UiState<Group>>(UiState.Empty)
        private set
    var albumsState by mutableStateOf<UiState<List<Album>>>(UiState.Empty)
        private set
    var membersState by mutableStateOf<UiState<List<GroupMember>>>(UiState.Empty)
        private set
    var photosState by mutableStateOf<UiState<List<Photo>>>(UiState.Empty)
        private set
    var selectedTab by mutableIntStateOf(0)

    init {
        fetchGroupDetail()
        fetchAlbums()
        fetchMembers()
        fetchPhotos()
        viewModelScope.launch {
            albumRepo.albumChanges.collect {
                fetchAlbums()
            }
        }
    }

    fun fetchGroupDetail() {
        viewModelScope.launch {
            groupState = UiState.Loading
            groupRepo.getGroupById(groupId).fold(
                onSuccess = { group -> groupState = UiState.Success(group) },
                onFailure = { e -> groupState = UiState.Error(e.message ?: "Failed to load group") }
            )
        }
    }

    fun fetchAlbums() {
        viewModelScope.launch {
            albumsState = UiState.Loading
            try {
                val result = albumRepo.fetchAlbums(groupId)
                result.fold(
                    onSuccess = { albums -> albumsState = UiState.Success(albums) },
                    onFailure = { e -> albumsState = UiState.Error(e.message ?: "خطا در دریافت آلبوم‌ها") }
                )
            } catch (e: Exception) {
                albumsState = UiState.Error(e.message ?: "خطا در دریافت آلبوم‌ها")
            }
        }
    }

    fun fetchPhotos() {
        viewModelScope.launch {
            photosState = UiState.Loading
            try {
                val result = photoRepo.getPhotos(albumId = null, groupId = groupId)
                result.fold(
                    onSuccess = { photos -> photosState = UiState.Success(photos) },
                    onFailure = { e -> photosState = UiState.Error(e.message ?: "خطا در دریافت عکس‌ها") }
                )
            } catch (e: Exception) {
                photosState = UiState.Error(e.message ?: "خطا در دریافت عکس‌ها")
            }
        }
    }

    fun fetchMembers() {
        viewModelScope.launch {
            membersState = UiState.Loading
            try {
                val result = groupRepo.getGroupMembers(groupId)
                result.fold(
                    onSuccess = { members -> membersState = UiState.Success(members) },
                    onFailure = { e -> membersState = UiState.Error(e.message ?: "خطا در دریافت اعضا") }
                )
            } catch (e: Exception) {
                membersState = UiState.Error(e.message ?: "خطا در دریافت اعضا")
            }
        }
    }

    fun selectTab(index: Int) {
        selectedTab = index
    }

    fun leaveGroup(onSuccess: () -> Unit) {
        viewModelScope.launch {
            groupRepo.leaveGroup(groupId).fold(
                onSuccess = { onSuccess() },
                onFailure = { /* handle error */ }
            )
        }
    }

    var pendingRequestsState by mutableStateOf<UiState<List<GroupMember>>>(UiState.Empty)
        private set

    fun fetchPendingRequests() {
        viewModelScope.launch {
            pendingRequestsState = UiState.Loading
            groupRepo.getGroupMembers(groupId).fold(
                onSuccess = { members ->
                    val pending = members.filter { it.status == "pending_approval" }
                    pendingRequestsState = UiState.Success(pending)
                },
                onFailure = { e ->
                    pendingRequestsState = UiState.Error(e.message ?: "Failed to load requests")
                }
            )
        }
    }

    fun handleRequest(userId: String, action: String, onComplete: (String) -> Unit) {
        viewModelScope.launch {
            groupRepo.handleJoinRequest(groupId, userId, action).fold(
                onSuccess = {
                    fetchPendingRequests()
                    fetchMembers() // refresh members list
                    onComplete(if (action == "approve") "Approved successfully" else "Rejected successfully")
                },
                onFailure = { e ->
                    onComplete(e.message ?: "Action failed")
                }
            )
        }
    }

    fun generateInvite(
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        viewModelScope.launch {
            groupRepo.generateInviteLink(groupId).fold(
                onSuccess = { invite -> onSuccess(invite.token) },
                onFailure = { e -> onFailure(e.message ?: "Error generating invite") }
            )
        }
    }

    fun updateGroup(
        name: String,
        description: String,
        isPublic: Boolean,
        groupCode: String?,
        coverUrl: String?,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        viewModelScope.launch {
            val originalIsPublic = (groupState as? UiState.Success)?.data?.isPublic ?: true
            if (originalIsPublic && !isPublic) {
                // Fetch members first
                val membersResult = groupRepo.getGroupMembers(groupId)
                var fetchError: String? = null
                membersResult.fold(
                    onSuccess = { members ->
                        // Filter out pending approvals if any, only kick approved members
                        val activeMembers = members.filter { it.status == "approved" || it.status.isBlank() }
                        val sortedMembers = activeMembers.sortedBy { it.joinedAt }
                        if (sortedMembers.size > 50) {
                            val membersToKick = sortedMembers.drop(50)
                            for (member in membersToKick) {
                                groupRepo.removeMember(groupId, member.userId)
                            }
                        }
                    },
                    onFailure = { e ->
                        fetchError = e.message ?: "Failed to fetch members for private conversion"
                    }
                )
                if (fetchError != null) {
                    onFailure(fetchError!!)
                    return@launch
                }
            }

            val updates = mutableMapOf<String, Any>(
                "name" to name,
                "description" to description,
                "is_public" to isPublic
            )
            if (groupCode != null) {
                updates["group_code"] = groupCode
            } else {
                updates["group_code"] = ""
            }
            if (coverUrl != null) {
                updates["cover_url"] = coverUrl
            }
            groupRepo.updateGroup(groupId, updates).fold(
                onSuccess = {
                    fetchGroupDetail()
                    fetchMembers()
                    onSuccess()
                },
                onFailure = { e -> onFailure(e.message ?: "Error updating group") }
            )
        }
    }

    fun deleteGroup(onSuccess: () -> Unit, onFailure: (String) -> Unit) {
        viewModelScope.launch {
            groupRepo.deleteGroup(groupId).fold(
                onSuccess = { onSuccess() },
                onFailure = { e -> onFailure(e.message ?: "Error deleting group") }
            )
        }
    }

    fun uploadCover(bytes: ByteArray, onSuccess: (String) -> Unit, onFailure: (String) -> Unit) {
        viewModelScope.launch {
            groupRepo.uploadGroupCover(groupId, bytes).fold(
                onSuccess = { url ->
                    fetchGroupDetail()
                    onSuccess(url)
                },
                onFailure = { e -> onFailure(e.message ?: "Upload failed") }
            )
        }
    }
}
