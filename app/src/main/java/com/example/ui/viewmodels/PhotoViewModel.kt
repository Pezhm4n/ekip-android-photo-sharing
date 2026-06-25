package com.example.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Photo
import com.example.data.remote.PhotoRepository
import com.example.util.UiState
import kotlinx.coroutines.launch

class PhotoViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {
    private val photoRepo = PhotoRepository()

    val photoId: String = checkNotNull(savedStateHandle["photoId"])

    var photoState by mutableStateOf<UiState<Photo>>(UiState.Empty)
        private set
    var isLiked by mutableStateOf(false)
        private set
    var likesCount by mutableIntStateOf(0)
        private set

    init {
        fetchPhoto()
    }

    fun fetchPhoto() {
        viewModelScope.launch {
            photoState = UiState.Loading
            try {
                val result = photoRepo.getPhotos(albumId = "")
                result.fold(
                    onSuccess = { photos ->
                        val photo = photos.find { it.id == photoId }
                        if (photo != null) {
                            photoState = UiState.Success(photo)
                            likesCount = photo.likesCount
                            // Check if current user has liked
                            try {
                                isLiked = photoRepo.isLiked(photoId)
                            } catch (_: Exception) {
                                isLiked = false
                            }
                        } else {
                            photoState = UiState.Error("عکس یافت نشد")
                        }
                    },
                    onFailure = { e ->
                        photoState = UiState.Error(e.message ?: "خطا در دریافت عکس")
                    }
                )
            } catch (e: Exception) {
                photoState = UiState.Error(e.message ?: "خطا در دریافت عکس")
            }
        }
    }

    fun toggleLike(userId: String) {
        viewModelScope.launch {
            try {
                if (isLiked) {
                    photoRepo.unlikePhoto(photoId)
                    isLiked = false
                    likesCount = (likesCount - 1).coerceAtLeast(0)
                } else {
                    photoRepo.likePhoto(photoId)
                    isLiked = true
                    likesCount++
                }
            } catch (_: Exception) {
                // Revert on failure — state stays the same
            }
        }
    }
}
