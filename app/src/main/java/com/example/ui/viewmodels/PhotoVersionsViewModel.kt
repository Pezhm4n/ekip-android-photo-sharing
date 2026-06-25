package com.example.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Photo
import com.example.data.remote.PhotoRepository
import com.example.util.UiEvent
import com.example.util.UiState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class PhotoVersionsViewModel : ViewModel() {
    private val photoRepo = PhotoRepository()

    var versionsState by mutableStateOf<UiState<List<Photo>>>(UiState.Empty)
        private set
    var currentActiveVersionId by mutableStateOf<String?>(null)
        private set
    var canManageVersions by mutableStateOf(false)
        private set

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun fetchVersions(photoId: String, isAdmin: Boolean = false) {
        canManageVersions = isAdmin
        viewModelScope.launch {
            versionsState = UiState.Loading
            photoRepo.getPhotoVersions(photoId)
                .onSuccess { versions ->
                    val sorted = versions.sortedByDescending { it.createdAt }
                    versionsState = UiState.Success(sorted)
                }
                .onFailure {
                    versionsState = UiState.Error(it.message ?: "Failed to load versions")
                }
        }
    }

    fun setActiveVersion(photoId: String, versionId: String?) {
        viewModelScope.launch {
            photoRepo.setActiveVersion(photoId, versionId)
                .onSuccess {
                    currentActiveVersionId = versionId
                    _events.send(
                        UiEvent.ShowSnackbar(
                            if (versionId == null) "Original version restored"
                            else "Version set as active"
                        )
                    )
                }
                .onFailure {
                    _events.send(UiEvent.ShowSnackbar(it.message ?: "Failed to set version"))
                }
        }
    }
}
