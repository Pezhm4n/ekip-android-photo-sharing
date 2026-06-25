package com.example.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.PhotoRepository
import com.example.util.UiState
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.mutableFloatStateOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

enum class VisibilityType {
    ALL_MEMBERS, SELECTED, ONLY_ME
}

class UploadViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {
    private val photoRepo = PhotoRepository()

    val albumId: String = checkNotNull(savedStateHandle["albumId"])

    var selectedUris by mutableStateOf<List<Uri>>(emptyList())
        private set
    var caption by mutableStateOf("")
    var visibility by mutableStateOf(VisibilityType.ALL_MEMBERS)
    var selectedMemberIds by mutableStateOf<Set<String>>(emptySet())
        private set
    var uploadProgress by mutableFloatStateOf(0f)
        private set
    var uploadState by mutableStateOf<UiState<Unit>>(UiState.Empty)
        private set

    fun onPhotosSelected(uris: List<Uri>) {
        selectedUris = uris.take(10)
    }

    fun setCaption(text: String) {
        caption = text
    }

    fun setVisibility(type: VisibilityType) {
        visibility = type
        // When ONLY_ME is selected, clear selected members
        if (type == VisibilityType.ONLY_ME) {
            selectedMemberIds = emptySet()
        }
    }

    fun toggleMemberSelection(memberId: String) {
        if (visibility == VisibilityType.ONLY_ME) return
        selectedMemberIds = if (memberId in selectedMemberIds) {
            selectedMemberIds - memberId
        } else {
            selectedMemberIds + memberId
        }
    }

    fun upload(context: Context) {
        if (selectedUris.isEmpty()) {
            uploadState = UiState.Error(if (context.getString(android.R.string.ok).isNotEmpty()) "لطفاً حداقل یک عکس انتخاب کنید" else "Please select at least one photo")
            return
        }

        val visibilityMode = when (visibility) {
            VisibilityType.ALL_MEMBERS -> "all_members"
            VisibilityType.SELECTED -> "select_members"
            VisibilityType.ONLY_ME -> "only_me"
        }

        viewModelScope.launch {
            uploadState = UiState.Loading
            uploadProgress = 0f

            try {
                val total = selectedUris.size
                for ((index, uri) in selectedUris.withIndex()) {
                    val compressedBytes = compressImage(uri, context)
                    val result = photoRepo.uploadPhoto(
                        albumId = albumId,
                        imageBytes = compressedBytes,
                        caption = caption,
                        visibilityMode = visibilityMode,
                        selectedMemberIds = if (visibility == VisibilityType.SELECTED) selectedMemberIds else null
                    )
                    result.fold(
                        onSuccess = {
                            uploadProgress = ((index + 1).toFloat() / total) * 100f
                        },
                        onFailure = { e ->
                            uploadState = UiState.Error(e.message ?: "خطا در آپلود عکس")
                            return@launch
                        }
                    )
                }
                uploadState = UiState.Success(Unit)
                selectedUris = emptyList()
                caption = ""
                uploadProgress = 0f
            } catch (e: Exception) {
                uploadState = UiState.Error(e.message ?: "خطا در آپلود عکس")
            }
        }
    }

    suspend fun compressImage(uri: Uri, context: Context): ByteArray = withContext(Dispatchers.IO) {
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: return@withContext ByteArray(0)

        val bitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
        inputStream.close()

        val maxDimension = 1920f
        val scale = minOf(
            maxDimension / bitmap.width,
            maxDimension / bitmap.height,
            1f
        )

        val resizedBitmap = if (scale < 1f) {
            android.graphics.Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt(),
                (bitmap.height * scale).toInt(),
                true
            )
        } else {
            bitmap
        }

        val outputStream = ByteArrayOutputStream()
        resizedBitmap.compress(
            android.graphics.Bitmap.CompressFormat.JPEG,
            85,
            outputStream
        )

        if (scale < 1f) resizedBitmap.recycle()
        bitmap.recycle()

        outputStream.toByteArray()
    }

    fun resetUploadState() {
        uploadState = UiState.Empty
    }
}
