package com.example.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.AuthRepository
import com.example.util.UiEvent
import com.example.util.UiState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {
    private val authRepository = AuthRepository()

    var uiState by mutableStateOf<UiState<Unit>>(UiState.Empty)
        private set
    var isLoggedIn by mutableStateOf(false)
        private set

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        checkSession()
    }

    private fun checkSession() {
        viewModelScope.launch {
            try {
                val user = authRepository.currentUser()
                isLoggedIn = user != null
            } catch (_: Exception) {
                isLoggedIn = false
            }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            uiState = UiState.Loading
            try {
                authRepository.login(email, password)
                uiState = UiState.Success(Unit)
                isLoggedIn = true
            } catch (e: Exception) {
                uiState = UiState.Error(e.message ?: "ورود ناموفق بود")
                _events.send(UiEvent.ShowSnackbar(e.message ?: "ورود ناموفق بود"))
            }
        }
    }

    fun register(
        email: String,
        password: String,
        username: String,
        displayName: String,
        avatarLetter: String = ""
    ) {
        viewModelScope.launch {
            uiState = UiState.Loading
            try {
                authRepository.register(email, password, username, displayName, avatarLetter)
                uiState = UiState.Success(Unit)
                isLoggedIn = true
            } catch (e: Exception) {
                uiState = UiState.Error(e.message ?: "ثبت‌نام ناموفق بود")
                _events.send(UiEvent.ShowSnackbar(e.message ?: "ثبت‌نام ناموفق بود"))
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            try {
                authRepository.logout()
                isLoggedIn = false
                uiState = UiState.Empty
            } catch (e: Exception) {
                _events.send(UiEvent.ShowSnackbar(e.message ?: "خطا در خروج"))
            }
        }
    }
}
