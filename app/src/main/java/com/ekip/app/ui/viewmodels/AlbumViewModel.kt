package com.ekip.app.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ekip.app.data.model.Photo
import com.ekip.app.data.remote.PhotoRepository
import com.ekip.app.util.UiState
import kotlinx.coroutines.launch

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

enum class SortOrder {
    NEWEST, OLDEST
}

@HiltViewModel
class AlbumViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val photoRepo = PhotoRepository()

    val albumId: String = checkNotNull(savedStateHandle["albumId"])

    var photosState by mutableStateOf<UiState<List<Photo>>>(UiState.Empty)
        private set
    private var _sortOrder by mutableStateOf(SortOrder.NEWEST)
    val sortOrder: SortOrder get() = _sortOrder
    var isLoadingMore by mutableStateOf(false)
        private set

    private var currentPage = 0
    private var hasMore = true
    private val pageSize = 20

    init {
        fetchPhotos()
    }

    fun fetchPhotos() {
        viewModelScope.launch {
            photosState = UiState.Loading
            currentPage = 0
            hasMore = true
            try {
                val result = photoRepo.getPhotos(albumId)
                result.fold(
                    onSuccess = { photos ->
                        val sorted = sortPhotos(photos)
                        hasMore = sorted.size >= pageSize
                        currentPage = 1
                        photosState = UiState.Success(sorted)
                    },
                    onFailure = { e ->
                        photosState = UiState.Error(e.message ?: "خطا در دریافت عکس‌ها")
                    }
                )
            } catch (e: Exception) {
                photosState = UiState.Error(e.message ?: "خطا در دریافت عکس‌ها")
            }
        }
    }

    fun loadMore() {
        if (isLoadingMore || !hasMore) return
        viewModelScope.launch {
            isLoadingMore = true
            try {
                val result = photoRepo.getPhotos(albumId)
                result.fold(
                    onSuccess = { allPhotos ->
                        val sorted = sortPhotos(allPhotos)
                        hasMore = sorted.size >= (currentPage + 1) * pageSize
                        currentPage++
                        val currentList = (photosState as? UiState.Success)?.data ?: emptyList()
                        photosState = UiState.Success(currentList + sorted.drop(currentList.size).take(pageSize))
                    },
                    onFailure = { /* keep existing state */ }
                )
            } catch (_: Exception) { /* keep existing state */ }
            finally {
                isLoadingMore = false
            }
        }
    }

    fun setSortOrder(order: SortOrder) {
        _sortOrder = order
        val currentList = (photosState as? UiState.Success)?.data
        if (currentList != null) {
            photosState = UiState.Success(sortPhotos(currentList))
        }
    }

    private fun sortPhotos(photos: List<Photo>): List<Photo> {
        return when (sortOrder) {
            SortOrder.NEWEST -> photos.sortedByDescending { it.createdAt }
            SortOrder.OLDEST -> photos.sortedBy { it.createdAt }
        }
    }
}
