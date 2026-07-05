package com.ekip.app.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ekip.app.data.model.Group
import com.ekip.app.data.model.Photo
import com.ekip.app.data.remote.GroupRepository
import com.ekip.app.data.remote.PhotoRepository
import com.ekip.app.util.UiState
import kotlinx.coroutines.launch

class HomeViewModel(
    private val groupRepo: GroupRepository = GroupRepository()
) : ViewModel() {
    private val photoRepo = PhotoRepository()

    var groupsState by mutableStateOf<UiState<List<Group>>>(UiState.Empty)
        private set
    var recentActivityState by mutableStateOf<UiState<List<Photo>>>(UiState.Empty)
        private set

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
                            recentActivityState = UiState.Success(
                                photos.sortedByDescending { it.createdAt }.take(20)
                            )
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
}
