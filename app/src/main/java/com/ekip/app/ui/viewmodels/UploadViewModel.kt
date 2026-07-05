package com.ekip.app.ui.viewmodels

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.media.ExifInterface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ekip.app.data.remote.PhotoRepository
import com.ekip.app.data.remote.AlbumRepository
import com.ekip.app.data.remote.SupabaseClientProvider
import com.ekip.app.util.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.ByteArrayOutputStream
import javax.inject.Inject

enum class VisibilityType {
    ALL_MEMBERS, SELECTED, ONLY_ME
}

@HiltViewModel
class UploadViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val photoRepo: PhotoRepository,
    private val groupRepo: com.ekip.app.data.remote.GroupRepository,
    private val albumRepo: com.ekip.app.data.remote.AlbumRepository
) : ViewModel() {
    val albumId: String = checkNotNull(savedStateHandle["albumId"])
    val groupId: String = checkNotNull(savedStateHandle["groupId"])

    var membersList by mutableStateOf<List<com.ekip.app.ui.components.ProfileItem>>(emptyList())
        private set

    var albumName by mutableStateOf("")
        private set

    var taggedUserIds by mutableStateOf<Set<String>>(emptySet())
        private set

    init {
        loadGroupMembers()
        loadAlbumDetails()
    }

    private fun loadAlbumDetails() {
        viewModelScope.launch {
            albumRepo.fetchAlbums(groupId).fold(
                onSuccess = { albums ->
                    albumName = albums.find { it.id == albumId }?.title ?: ""
                },
                onFailure = {}
              )
        }
    }

    fun toggleTaggedUser(memberId: String) {
        taggedUserIds = if (memberId in taggedUserIds) {
            taggedUserIds - memberId
        } else {
            taggedUserIds + memberId
        }
    }

    private fun loadGroupMembers() {
        viewModelScope.launch {
            groupRepo.getGroupMembers(groupId).fold(
                onSuccess = { members ->
                    membersList = members.map { member ->
                        com.ekip.app.ui.components.ProfileItem(
                            id = member.userId,
                            displayName = member.displayName,
                            username = member.username,
                            avatarUrl = member.avatarUrl,
                            avatarLetter = (member.avatarLetter ?: "").ifBlank { member.displayName.firstOrNull()?.toString() ?: "U" }
                        )
                    }
                },
                onFailure = {}
            )
        }
    }

    var selectedUris by mutableStateOf<List<Uri>>(emptyList())
        private set
    private var _caption by mutableStateOf("")
    val caption: String get() = _caption

    private var _visibility by mutableStateOf(VisibilityType.ALL_MEMBERS)
    val visibility: VisibilityType get() = _visibility

    var selectedMemberIds by mutableStateOf<Set<String>>(emptySet())
        private set
    var uploadProgress by mutableFloatStateOf(0f)
        private set
    var uploadState by mutableStateOf<UiState<Unit>>(UiState.Empty)
        private set

    fun onPhotosSelected(uris: List<Uri>) {
        selectedUris = uris.take(10)
    }

    fun removePhoto(uri: Uri) {
        selectedUris = selectedUris - uri
    }

    fun setCaption(text: String) {
        _caption = text
    }

    fun setVisibility(type: VisibilityType) {
        _visibility = type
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
            uploadState = UiState.Error(
                if (context.getString(android.R.string.ok).isNotEmpty()) "لطفاً حداقل یک عکس انتخاب کنید"
                else "Please select at least one photo"
            )
            return
        }

        viewModelScope.launch {
            uploadState = UiState.Loading
            uploadProgress = 0f

            // Get current user ID at the start of upload
            val userId = if (com.ekip.app.data.remote.DemoData.isDemoMode) {
                com.ekip.app.data.remote.DemoData.currentUser.id
            } else {
                SupabaseClientProvider.client.auth.currentUserOrNull()?.id
            } ?: run {
                uploadState = UiState.Error("Not authenticated. Please log in again.")
                return@launch
            }

            try {
                val total = selectedUris.size
                for ((index, uri) in selectedUris.withIndex()) {
                    // STEP 1: Compress
                    val compressedBytes = compressImage(uri, context)

                    // STEP 2: Generate storage path with groupId
                    val photoId = java.util.UUID.randomUUID().toString()
                    val storagePath = "$groupId/$albumId/originals/$photoId.jpg"

                    // STEP 3: Upload to storage
                    photoRepo.uploadPhoto(compressedBytes, storagePath).getOrThrow()

                    // STEP 4: Insert metadata record with real userId and groupId
                    val visibilityMode = when (visibility) {
                        VisibilityType.ALL_MEMBERS -> "all_members"
                        VisibilityType.SELECTED -> "select_members"
                        VisibilityType.ONLY_ME -> "only_me"
                    }
                    val options = android.graphics.BitmapFactory.Options().apply {
                        inJustDecodeBounds = true
                    }
                    android.graphics.BitmapFactory.decodeByteArray(compressedBytes, 0, compressedBytes.size, options)
                    val width = if (options.outWidth > 0) options.outWidth else null
                    val height = if (options.outHeight > 0) options.outHeight else null

                    photoRepo.insertPhoto(
                        albumId = albumId,
                        groupId = groupId,
                        storagePath = storagePath,
                        caption = caption,
                        uploadedBy = userId,
                        visibilityMode = visibilityMode,
                        photoId = photoId,
                        width = width,
                        height = height
                    ).getOrThrow()

                    // Insert visibility records if select_members
                    if (visibility == VisibilityType.SELECTED && selectedMemberIds.isNotEmpty()) {
                        for (memberId in selectedMemberIds) {
                            runCatching {
                                photoRepo.setPhotoVisibility(photoId, memberId)
                            }
                        }
                    }

                    // Tag users in this photo
                    if (taggedUserIds.isNotEmpty()) {
                        for (taggedUserId in taggedUserIds) {
                            runCatching {
                                photoRepo.tagUserInPhoto(photoId, taggedUserId)
                            }
                        }
                    }

                    uploadProgress = ((index + 1).toFloat() / total) * 100f
                }
                uploadState = UiState.Success(Unit)
                selectedUris = emptyList()
                _caption = ""
                taggedUserIds = emptySet()
                uploadProgress = 0f
            } catch (e: Exception) {
                val msg = when {
                    e.message?.contains("42501") == true ->
                        "Access denied. You don't have permission to upload here."
                    e.message?.contains("P0001") == true ->
                        e.message ?: "Business rule violation"
                    else -> e.message ?: "Upload failed"
                }
                uploadState = UiState.Error(msg)
            }
        }
    }

    suspend fun compressImage(uri: Uri, context: Context): ByteArray = withContext(Dispatchers.IO) {
        val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.setTargetSize(1920, 1920)
            }
        } else {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext ByteArray(0)
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
                inputStream.use { BitmapFactory.decodeStream(it, null, this) }
                inSampleSize = calculateInSampleSize(this, 1920, 1920)
                inJustDecodeBounds = false
            }
            inputStream.use { BitmapFactory.decodeStream(it, null, options) }
                ?: return@withContext ByteArray(0)
        }

        // Handle EXIF orientation
        val rotatedBitmap = try {
            val inputStream = context.contentResolver.openInputStream(uri)
            inputStream?.use { stream ->
                val exif = ExifInterface(stream)
                val orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
                when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> {
                        val matrix = android.graphics.Matrix()
                        matrix.postRotate(90f)
                        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                    }
                    ExifInterface.ORIENTATION_ROTATE_180 -> {
                        val matrix = android.graphics.Matrix()
                        matrix.postRotate(180f)
                        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                    }
                    ExifInterface.ORIENTATION_ROTATE_270 -> {
                        val matrix = android.graphics.Matrix()
                        matrix.postRotate(270f)
                        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                    }
                    else -> bitmap
                }
            } ?: bitmap
        } catch (_: Exception) {
            bitmap
        }

        // Compress targeting <500KB
        val outputStream = ByteArrayOutputStream()
        var quality = 85
        rotatedBitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)

        while (outputStream.size() > 500_000 && quality > 20) {
            outputStream.reset()
            quality -= 10
            rotatedBitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
        }

        if (rotatedBitmap !== bitmap && !rotatedBitmap.isRecycled) rotatedBitmap.recycle()
        if (!bitmap.isRecycled) bitmap.recycle()

        outputStream.toByteArray()
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    fun resetUploadState() {
        uploadState = UiState.Empty
    }
}
