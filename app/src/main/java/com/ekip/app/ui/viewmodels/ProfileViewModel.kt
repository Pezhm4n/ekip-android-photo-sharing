package com.ekip.app.ui.viewmodels

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ekip.app.data.model.UserProfile
import com.ekip.app.data.remote.ProfileRepository
import com.ekip.app.data.remote.SupabaseClientProvider
import com.ekip.app.util.UiEvent
import com.ekip.app.util.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.temporal.ChronoUnit

class ProfileViewModel : ViewModel() {
    private val profileRepo = ProfileRepository()

    var profileState by mutableStateOf<UiState<UserProfile>>(UiState.Empty)
        private set
    var isCurrentUser by mutableStateOf(true)
        private set
    var remainingCooldown by mutableStateOf("")
        private set

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun fetchProfile(userId: String?) {
        viewModelScope.launch {
            profileState = UiState.Loading
            try {
                if (userId == null) {
                    val currentUserId = SupabaseClientProvider.client.auth.currentUserOrNull()?.id ?: return@launch
                    val result = profileRepo.getProfile(currentUserId)
                    result.fold(
                        onSuccess = { profile ->
                            profileState = UiState.Success(profile)
                            isCurrentUser = true
                            calculateCooldown(profile)
                        },
                        onFailure = { e ->
                            profileState = UiState.Error(e.message ?: "خطا در دریافت پروفایل")
                        }
                    )
                } else {
                    val result = profileRepo.getProfile(userId)
                    result.fold(
                        onSuccess = { profile ->
                            profileState = UiState.Success(profile)
                            isCurrentUser = false
                        },
                        onFailure = { e ->
                            profileState = UiState.Error(e.message ?: "خطا در دریافت پروفایل")
                        }
                    )
                }
            } catch (e: Exception) {
                profileState = UiState.Error(e.message ?: "خطا در دریافت پروفایل")
            }
        }
    }

    fun updateProfile(displayName: String, bio: String, avatarLetter: String) {
        viewModelScope.launch {
            val currentState = profileState
            if (currentState !is UiState.Success) return@launch

            profileState = UiState.Loading
            try {
                val userId = SupabaseClientProvider.client.auth.currentUserOrNull()?.id ?: return@launch
                val result = profileRepo.updateProfile(
                    userId = userId,
                    displayName = displayName,
                    bio = bio
                )
                result.fold(
                    onSuccess = {
                        fetchProfile(null)
                        _events.send(UiEvent.ShowSnackbar("پروفایل با موفقیت بروزرسانی شد"))
                    },
                    onFailure = { e ->
                        profileState = currentState
                        _events.send(UiEvent.ShowSnackbar(e.message ?: "خطا در بروزرسانی پروفایل"))
                    }
                )
            } catch (e: Exception) {
                profileState = currentState
                _events.send(UiEvent.ShowSnackbar(e.message ?: "خطا در بروزرسانی پروفایل"))
            }
        }
    }

    fun changeUsername(newUsername: String) {
        viewModelScope.launch {
            try {
                val currentProfile = (profileState as? UiState.Success)?.data ?: return@launch

                // Client-side cooldown check: 30 days from usernameChangedAt
                val remainingDays = getUsernameCooldownDays(currentProfile.usernameChangedAt)
                if (remainingDays > 0) {
                    val msg = if (remainingDays == 1) {
                        if (true) "شما می‌توانید ۱ روز دیگر نام کاربری خود را تغییر دهید"
                        else "You can change your username in 1 day"
                    } else {
                        if (true) "شما می‌توانید $remainingDays روز دیگر نام کاربری خود را تغییر دهید"
                        else "You can change your username in $remainingDays days"
                    }
                    _events.send(UiEvent.ShowSnackbar(msg))
                    return@launch
                }

                val userId = SupabaseClientProvider.client.auth.currentUserOrNull()?.id ?: return@launch
                val result = profileRepo.changeUsername(userId, newUsername)
                result.fold(
                    onSuccess = {
                        _events.send(UiEvent.ShowSnackbar("نام کاربری با موفقیت تغییر یافت"))
                        fetchProfile(null)
                    },
                    onFailure = { e ->
                        _events.send(UiEvent.ShowSnackbar(e.message ?: "خطا در تغییر نام کاربری"))
                    }
                )
            } catch (e: Exception) {
                _events.send(UiEvent.ShowSnackbar(e.message ?: "خطا در تغییر نام کاربری"))
            }
        }
    }

    fun uploadAvatar(uri: Uri, context: Context) {
        viewModelScope.launch {
            try {
                val compressed = compressAvatar(uri, context)
                val userId = SupabaseClientProvider.client.auth.currentUserOrNull()?.id ?: return@launch
                val result = profileRepo.uploadAvatar(compressed, userId)
                result.fold(
                    onSuccess = { publicUrl ->
                        // Update profile with new avatar URL
                        profileRepo.updateProfile(
                            userId = userId,
                            avatarUrl = publicUrl
                        )
                        _events.send(UiEvent.ShowSnackbar("آواتار با موفقیت بروزرسانی شد"))
                        fetchProfile(null)
                    },
                    onFailure = { e ->
                        _events.send(UiEvent.ShowSnackbar(e.message ?: "خطا در آپلود آواتار"))
                    }
                )
            } catch (e: Exception) {
                _events.send(UiEvent.ShowSnackbar(e.message ?: "خطا در آپلود آواتار"))
            }
        }
    }

    private suspend fun compressAvatar(uri: Uri, context: Context): ByteArray = withContext(Dispatchers.IO) {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext ByteArray(0)
        val bitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
        inputStream.close()

        val size = minOf(512f / bitmap.width, 512f / bitmap.height, 1f)
        val resized = if (size < 1f) {
            android.graphics.Bitmap.createScaledBitmap(bitmap, (bitmap.width * size).toInt(), (bitmap.height * size).toInt(), true)
        } else bitmap

        val out = ByteArrayOutputStream()
        resized.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, out)
        if (size < 1f) resized.recycle()
        bitmap.recycle()
        out.toByteArray()
    }

    private fun calculateCooldown(profile: UserProfile) {
        val changedAt = profile.usernameChangedAt ?: return
        try {
            val lastChange = Instant.parse(changedAt)
            val cooldownEnd = lastChange.plus(30, ChronoUnit.DAYS)
            val now = Instant.now()
            val daysLeft = ChronoUnit.DAYS.between(now, cooldownEnd)
            if (daysLeft > 0) {
                remainingCooldown = "$daysLeft روز باقی‌مانده"
            } else {
                remainingCooldown = ""
            }
        } catch (_: Exception) {
            remainingCooldown = ""
        }
    }

    /**
     * Returns the number of days remaining in the 30-day username cooldown.
     * Returns 0 if no cooldown is active (never changed or past 30 days).
     */
    fun getUsernameCooldownDays(usernameChangedAt: String?): Int {
        if (usernameChangedAt == null) return 0
        return try {
            val formatter = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US)
            val changeDate = formatter.parse(usernameChangedAt) ?: return 0
            val now = java.util.Date()
            val diff = now.time - changeDate.time
            val daysSince = java.util.concurrent.TimeUnit.MILLISECONDS.toDays(diff)
            (30 - daysSince).toInt().coerceAtLeast(0)
        } catch (_: Exception) {
            0
        }
    }

    fun updateAvatar(avatarLetter: String) {
        viewModelScope.launch {
            try {
                val userId = SupabaseClientProvider.client.auth.currentUserOrNull()?.id ?: return@launch
                profileRepo.updateProfile(userId = userId, avatarUrl = null) // letter-only update
                val currentProfile = (profileState as? UiState.Success)?.data
                if (currentProfile != null) {
                    profileState = UiState.Success(currentProfile.copy(avatarLetter = avatarLetter))
                }
                _events.send(UiEvent.ShowSnackbar("آواتار بروزرسانی شد"))
            } catch (e: Exception) {
                _events.send(UiEvent.ShowSnackbar(e.message ?: "خطا در بروزرسانی آواتار"))
            }
        }
    }
}
