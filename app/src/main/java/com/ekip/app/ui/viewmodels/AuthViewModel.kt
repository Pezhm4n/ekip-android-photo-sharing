package com.ekip.app.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ekip.app.data.model.UserProfile
import com.ekip.app.data.local.EkipDatabase
import com.ekip.app.data.remote.AuthRepository
import com.ekip.app.navigation.Screen
import com.ekip.app.util.SupabaseExceptionMapper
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

data class AuthUiState(
    val loginState: UiState<UserProfile> = UiState.Empty,
    val registerState: UiState<UserProfile> = UiState.Empty,
    val sessionRestoreState: UiState<UserProfile> = UiState.Loading,
    val isLoggedIn: Boolean = false
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val database: EkipDatabase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            if (authRepository.isLoggedIn()) {
                restoreSession()
            } else {
                _uiState.value = _uiState.value.copy(sessionRestoreState = UiState.Empty)
            }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loginState = UiState.Loading)
            authRepository.signInWithEmail(email, password)
                .onSuccess { profile ->
                    _uiState.value = _uiState.value.copy(loginState = UiState.Success(profile), isLoggedIn = true)
                    _events.send(UiEvent.NavigateTo(Screen.Home.route))
                }
                .onFailure { e ->
                    Timber.w(e, "Login failed")
                    val errorMessage = SupabaseExceptionMapper.toUserMessage(
                        SupabaseExceptionMapper.map(e)
                    )
                    _uiState.value = _uiState.value.copy(loginState = UiState.Error(errorMessage))
                    _events.send(UiEvent.ShowSnackbar(errorMessage))
                }
        }
    }

    fun loginDemo() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loginState = UiState.Loading)
            authRepository.signInAsDemo()
                .onSuccess { profile ->
                    _uiState.value = _uiState.value.copy(loginState = UiState.Success(profile), isLoggedIn = true)
                    _events.send(UiEvent.NavigateTo(Screen.Home.route))
                }
                .onFailure { e ->
                    Timber.w(e, "Demo login failed")
                    _uiState.value = _uiState.value.copy(loginState = UiState.Error(e.message ?: "Demo login failed"))
                }
        }
    }

    fun register(
        email: String, password: String, username: String,
        displayName: String, avatarLetter: String, fcmToken: String? = null
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(registerState = UiState.Loading)
            authRepository.signUpWithEmail(email, password, username, displayName, avatarLetter, fcmToken)
                .onSuccess { profile ->
                    _uiState.value = _uiState.value.copy(registerState = UiState.Success(profile), isLoggedIn = true)
                    _events.send(UiEvent.NavigateTo(Screen.Home.route))
                }
                .onFailure { e ->
                    Timber.w(e, "Registration failed")
                    val errorMessage = SupabaseExceptionMapper.toUserMessage(
                        SupabaseExceptionMapper.map(e)
                    )
                    _uiState.value = _uiState.value.copy(registerState = UiState.Error(errorMessage))
                    _events.send(UiEvent.ShowSnackbar(errorMessage))
                }
        }
    }

    private suspend fun restoreSession() {
        _uiState.value = _uiState.value.copy(sessionRestoreState = UiState.Loading)
        authRepository.restoreSession()
            .onSuccess { profile ->
                _uiState.value = _uiState.value.copy(sessionRestoreState = UiState.Success(profile), isLoggedIn = true)
            }
            .onFailure { e ->
                Timber.w(e, "Session restore failed")
                _uiState.value = _uiState.value.copy(sessionRestoreState = UiState.Empty)
                authRepository.signOut()
            }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.signOut()
            try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    database.clearAllTables()
                }
            } catch (e: Exception) {
                Timber.e(e, "Error clearing local database on logout")
            }
            _uiState.value = AuthUiState()
            _events.send(UiEvent.NavigateTo(Screen.Login.route))
        }
    }

    fun resetState() {
        _uiState.value = _uiState.value.copy(
            loginState = UiState.Empty,
            registerState = UiState.Empty
        )
    }

    fun navigateTo(path: String) {
        viewModelScope.launch {
            _events.send(UiEvent.NavigateTo(path))
        }
    }
}
