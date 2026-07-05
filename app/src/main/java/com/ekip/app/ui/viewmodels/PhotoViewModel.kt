package com.ekip.app.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ekip.app.data.model.Photo
import com.ekip.app.data.remote.PhotoRepository
import com.ekip.app.data.remote.SupabaseClientProvider
import com.ekip.app.util.UiState
import kotlinx.coroutines.launch

class PhotoViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {
    private val photoRepo = PhotoRepository()

    val photoId: String = checkNotNull(savedStateHandle["photoId"])

    var photoState by mutableStateOf<UiState<Photo>>(UiState.Empty)
        private set
    var isLiked by mutableStateOf(false)
        private set
    var likeCount by mutableIntStateOf(0)
        private set

    init {
        fetchPhoto()
    }

    fun fetchPhoto() {
        viewModelScope.launch {
            photoState = UiState.Loading
            try {
                // Fetch directly by photo ID from the photos table
                val photo = SupabaseClientProvider.client.postgrest["photos"]
                    .select {
                        filter { eq("id" to photoId) }
                    }
                    .decodeSingle<Photo>()

                photoState = UiState.Success(photo)
                likeCount = photo.likeCount

                // Check if current user has liked this photo
                isLiked = try {
                    photoRepo.isLiked(photoId)
                } catch (_: Exception) {
                    false
                }
            } catch (e: Exception) {
                photoState = UiState.Error(e.message ?: "Failed to load photo")
            }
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
}
