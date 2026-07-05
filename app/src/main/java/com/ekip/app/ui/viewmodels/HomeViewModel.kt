package com.ekip.app.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ekip.app.data.model.Group
import com.ekip.app.data.model.Album
import com.ekip.app.data.model.Photo
import com.ekip.app.data.remote.GroupRepository
import com.ekip.app.data.remote.AlbumRepository
import com.ekip.app.data.remote.PhotoRepository
import com.ekip.app.util.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val groupRepo: GroupRepository,
    private val albumRepo: AlbumRepository
) : ViewModel() {
    private val photoRepo = PhotoRepository()
    private val profileRepo = com.ekip.app.data.remote.ProfileRepository()

    var groupsState by mutableStateOf<UiState<List<Group>>>(UiState.Empty)
        private set
    var recentActivityState by mutableStateOf<UiState<List<Photo>>>(UiState.Empty)
        private set
    var uploaderProfiles by mutableStateOf<Map<String, com.ekip.app.data.model.UserProfile>>(emptyMap())
        private set

    fun createGroup(
        name: String,
        description: String,
        isPublic: Boolean,
        groupCode: String? = null,
        imageBytes: ByteArray? = null,
        onSuccess: (Group) -> Unit,
        onFailure: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = groupRepo.createGroup(
                name = name,
                description = description,
                isPublic = isPublic,
                maxMembers = 50,
                avatarLetter = name.firstOrNull()?.toString()?.uppercase() ?: "G",
                groupCode = groupCode
            )
            result.fold(
                onSuccess = { group ->
                    if (imageBytes != null) {
                        val uploadResult = groupRepo.uploadGroupCover(group.id, imageBytes)
                        uploadResult.fold(
                            onSuccess = { newCoverUrl ->
                                onSuccess(group.copy(coverUrl = newCoverUrl))
                            },
                            onFailure = {
                                // Even if image upload fails, group creation succeeded
                                onSuccess(group)
                            }
                        )
                    } else {
                        onSuccess(group)
                    }
                },
                onFailure = { e -> onFailure(e.message ?: "Failed to create group") }
            )
        }
    }

    fun createAlbum(
        groupId: String,
        name: String,
        description: String,
        visibility: String,
        onSuccess: (Album) -> Unit,
        onFailure: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = albumRepo.createAlbum(
                groupId = groupId,
                name = name,
                description = description,
                visibility = visibility
            )
            result.fold(
                onSuccess = { album -> onSuccess(album) },
                onFailure = { e -> onFailure(e.message ?: "Failed to create album") }
            )
        }
    }

    fun fetchGroups(userId: String) {
        viewModelScope.launch {
            groupsState = UiState.Loading
            try {
                val result = groupRepo.getMyGroups(userId)
                result.fold(
                    onSuccess = { groups -> groupsState = UiState.Success(groups) },
                    onFailure = { e -> groupsState = UiState.Error(e.message ?: "خطا در دریافت گروه‌ها") }
                )
            } catch (e: Exception) {
                groupsState = UiState.Error(e.message ?: "خطا در دریافت گروه‌ها")
            }
        }
    }

    fun refresh(userId: String) {
        viewModelScope.launch {
            // Reset both states
            groupsState = UiState.Loading
            recentActivityState = UiState.Loading
            try {
                val groupsResult = groupRepo.getMyGroups(userId)
                groupsResult.fold(
                    onSuccess = { groups -> groupsState = UiState.Success(groups) },
                    onFailure = { e -> groupsState = UiState.Error(e.message ?: "خطا در دریافت گروه‌ها") }
                )

                // Fetch recent photos across all groups
                try {
                    val photosResult = photoRepo.getPhotos(albumId = null) // null = all accessible
                    photosResult.fold(
                        onSuccess = { photos ->
                            val sortedPhotos = photos.sortedByDescending { it.createdAt }.take(20)
                            val uploaderIds = sortedPhotos.map { it.uploadedBy }.filter { it.isNotBlank() }.distinct()
                            viewModelScope.launch {
                                try {
                                    if (uploaderIds.isNotEmpty()) {
                                        val profilesResult = profileRepo.getProfiles(uploaderIds)
                                        if (profilesResult.isSuccess) {
                                            uploaderProfiles = uploaderProfiles + profilesResult.getOrThrow().associateBy { it.id }
                                        }
                                    }
                                } catch (e: Exception) {
                                    // ignore profile fetch error
                                }
                            }
                            recentActivityState = UiState.Success(sortedPhotos)
                        },
                        onFailure = { e ->
                            recentActivityState = UiState.Error(e.message ?: "خطا در دریافت فعالیت‌ها")
                        }
                    )
                } catch (e: Exception) {
                    recentActivityState = UiState.Error(e.message ?: "خطا در دریافت فعالیت‌ها")
                }
            } catch (e: Exception) {
                groupsState = UiState.Error(e.message ?: "خطا در دریافت گروه‌ها")
            }
        }
    }

    fun clearErrors() {
        if (groupsState is UiState.Error) groupsState = UiState.Empty
        if (recentActivityState is UiState.Error) recentActivityState = UiState.Empty
    }

    fun reset() {
        groupsState = UiState.Empty
        recentActivityState = UiState.Empty
        uploaderProfiles = emptyMap()
    }
}
