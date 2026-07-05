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
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class PhotoVersionsUiState(
    val originalPhoto: Photo? = null,
    val versions: UiState<List<Photo>> = UiState.Empty,
    val currentActiveVersionId: String? = null,
    val selectedVersionIndex: Int = 0,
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
            
            photoRepo.getPhoto(photoId).fold(
                onSuccess = { currentPhoto ->
                    val parentId = currentPhoto.parentId
                    val rootId = parentId ?: currentPhoto.id
                    
                    // Fetch root photo if we accessed this screen from a child photo
                    val rootPhoto = if (parentId != null) {
                        photoRepo.getPhoto(parentId).getOrNull() ?: currentPhoto
                    } else {
                        currentPhoto
                    }

                    photoRepo.getPhotoVersions(rootId).fold(
                        onSuccess = { childVersions ->
                            val allVersions = listOf(rootPhoto) + childVersions.sortedBy { it.createdAt }
                            val activeId = rootPhoto.activeVersionId
                            val initialIdx = allVersions.indexOfFirst { it.id == (activeId ?: rootPhoto.id) }.coerceAtLeast(0)
                            
                            _uiState.value = _uiState.value.copy(
                                originalPhoto = rootPhoto,
                                versions = UiState.Success(allVersions),
                                currentActiveVersionId = activeId,
                                selectedVersionIndex = initialIdx
                            )
                        },
                        onFailure = { e ->
                            _uiState.value = _uiState.value.copy(
                                originalPhoto = rootPhoto,
                                versions = UiState.Success(listOf(rootPhoto)),
                                currentActiveVersionId = rootPhoto.activeVersionId,
                                selectedVersionIndex = 0
                            )
                        }
                    )
                },
                onFailure = { e ->
                    Timber.w(e, "Failed to load photo for versions")
                    _uiState.value = _uiState.value.copy(
                        versions = UiState.Error(e.message ?: "Failed to load photo")
                    )
                }
            )
        }
    }

    fun setSelectedVersionIndex(index: Int) {
        val total = when (val state = _uiState.value.versions) {
            is UiState.Success -> state.data.size
            else -> 0
        }
        if (index in 0 until total) {
            _uiState.value = _uiState.value.copy(selectedVersionIndex = index)
        }
    }

    fun createEditedVersion(parentPhotoId: String, filterName: String, cropRatio: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(versions = UiState.Loading)
            val metadata = buildJsonObject {
                put("filter", filterName)
                put("crop_ratio", cropRatio)
                put("editor", "Demo User")
            }
            val original = _uiState.value.originalPhoto ?: return@launch
            val url = original.url ?: original.storagePath
            
            photoRepo.forkPhoto(parentPhotoId, url, metadata).fold(
                onSuccess = {
                    fetchVersions(parentPhotoId, _uiState.value.canManageVersions)
                    _events.send(UiEvent.ShowSnackbar("New version created successfully!"))
                },
                onFailure = { e ->
                    _uiState.value = _uiState.value.copy(versions = UiState.Error(e.message ?: "Failed to create version"))
                }
            )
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
