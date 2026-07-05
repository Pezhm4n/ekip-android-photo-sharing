package com.ekip.app.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ekip.app.data.model.Photo
import com.ekip.app.data.remote.PhotoRepository
import com.ekip.app.util.UiEvent
import com.ekip.app.util.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

data class PhotoVersionsUiState(
    val versions: UiState<List<Photo>> = UiState.Empty,
    val currentActiveVersionId: String? = null,
    val canManageVersions: Boolean = false
)

@HiltViewModel
class PhotoVersionsViewModel @Inject constructor(
    private val photoRepo: PhotoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PhotoVersionsUiState())
    val uiState: StateFlow<PhotoVersionsUiState> = _uiState.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun fetchVersions(photoId: String, isAdmin: Boolean = false) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(versions = UiState.Loading, canManageVersions = isAdmin)
            photoRepo.getPhotoVersions(photoId)
                .onSuccess { versions ->
                    val sorted = versions.sortedByDescending { it.createdAt }
                    _uiState.value = _uiState.value.copy(versions = UiState.Success(sorted))
                }
                .onFailure { e ->
                    Timber.w(e, "Failed to load versions for $photoId")
                    _uiState.value = _uiState.value.copy(versions = UiState.Error(e.message ?: "Failed to load versions"))
                }
        }
    }

    fun setActiveVersion(photoId: String, versionId: String?) {
        viewModelScope.launch {
            photoRepo.setActiveVersion(photoId, versionId)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(currentActiveVersionId = versionId)
                    _events.send(
                        UiEvent.ShowSnackbar(
                            if (versionId == null) "Original version restored"
                            else "Version set as active"
                        )
                    )
                }
                .onFailure { e ->
                    Timber.w(e, "Failed to set active version")
                    _events.send(UiEvent.ShowSnackbar(e.message ?: "Failed to set version"))
                }
        }
    }

    fun clearVersionState() {
        _uiState.value = PhotoVersionsUiState()
    }
}
