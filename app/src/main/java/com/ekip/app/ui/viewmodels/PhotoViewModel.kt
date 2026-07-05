package com.ekip.app.ui.viewmodels

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ekip.app.data.model.Photo
import com.ekip.app.data.model.Comment
import com.ekip.app.data.model.UserProfile
import com.ekip.app.data.remote.PhotoRepository
import com.ekip.app.data.remote.GroupRepository
import com.ekip.app.data.remote.ProfileRepository
import com.ekip.app.data.remote.SupabaseClientProvider
import com.ekip.app.util.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PhotoViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val photoRepo: PhotoRepository,
    private val groupRepo: GroupRepository,
    private val profileRepo: ProfileRepository,
    private val app: Application
) : ViewModel() {

    val photoId: String = checkNotNull(savedStateHandle["photoId"])

    var photoState by mutableStateOf<UiState<Photo>>(UiState.Empty)
        private set
    var groupName by mutableStateOf("")
        private set
    var uploaderProfile by mutableStateOf<UserProfile?>(null)
        private set
    var isLiked by mutableStateOf(false)
        private set
    var likeCount by mutableIntStateOf(0)
        private set

    var commentsState by mutableStateOf<UiState<List<Comment>>>(UiState.Empty)
        private set

    var isBookmarked by mutableStateOf(false)
        private set

    private val prefs = app.getSharedPreferences("ekip_bookmarks", Context.MODE_PRIVATE)

    init {
        fetchPhoto()
        observeComments()
        loadBookmarkStatus()
    }

    fun loadBookmarkStatus() {
        isBookmarked = prefs.getBoolean(photoId, false)
    }

    fun toggleBookmark() {
        isBookmarked = !isBookmarked
        prefs.edit().putBoolean(photoId, isBookmarked).apply()
    }

    fun observeComments() {
        viewModelScope.launch {
            commentsState = UiState.Loading
            photoRepo.observeComments(photoId).collect { list ->
                commentsState = UiState.Success(list)
            }
        }
    }

    fun fetchPhoto() {
        viewModelScope.launch {
            photoState = UiState.Loading
            photoRepo.getPhoto(photoId).fold(
                onSuccess = { photo ->
                    photoState = UiState.Success(photo)
                    likeCount = photo.likeCount

                    // Fetch group name
                    viewModelScope.launch {
                        try {
                            groupRepo.getGroupById(photo.groupId).fold(
                                onSuccess = { group ->
                                    groupName = group.name
                                },
                                onFailure = {}
                            )
                        } catch (_: Exception) {}
                    }

                    // Fetch uploader profile
                    viewModelScope.launch {
                        try {
                            profileRepo.getProfile(photo.uploadedBy).fold(
                                onSuccess = { profile ->
                                    uploaderProfile = profile
                                },
                                onFailure = {}
                            )
                        } catch (_: Exception) {}
                    }

                    // Check if current user has liked this photo
                    isLiked = try {
                        photoRepo.isLiked(photoId)
                    } catch (_: Exception) {
                        false
                    }
                },
                onFailure = { e ->
                    photoState = UiState.Error(e.message ?: "Failed to load photo")
                }
            )
        }
    }

    fun toggleLike(userId: String) {
        viewModelScope.launch {
            val wasLiked = isLiked
            // Optimistic update
            isLiked = !wasLiked
            likeCount = if (wasLiked) (likeCount - 1).coerceAtLeast(0) else likeCount + 1

            try {
                if (wasLiked) {
                    photoRepo.unlikePhoto(photoId).getOrThrow()
                } else {
                    photoRepo.likePhoto(photoId).getOrThrow()
                }
            } catch (_: Exception) {
                // Revert optimistic update on failure
                isLiked = wasLiked
                likeCount = if (wasLiked) likeCount + 1 else (likeCount - 1).coerceAtLeast(0)
            }
        }
    }

    fun updatePhotoDetails(caption: String, visibilityMode: String, onDone: () -> Unit) {
        viewModelScope.launch {
            photoRepo.updatePhotoDetails(photoId, caption, visibilityMode).fold(
                onSuccess = {
                    fetchPhoto()
                    onDone()
                },
                onFailure = {}
            )
        }
    }

    fun deletePhoto(onSuccess: () -> Unit) {
        viewModelScope.launch {
            photoRepo.deletePhoto(photoId).fold(
                onSuccess = {
                    onSuccess()
                },
                onFailure = {}
            )
        }
    }

    fun addComment(text: String, userId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            photoRepo.addComment(photoId, userId, text).fold(
                onSuccess = {
                    observeComments()
                    onDone()
                },
                onFailure = {
                    observeComments()
                    onDone()
                }
            )
        }
    }
}
