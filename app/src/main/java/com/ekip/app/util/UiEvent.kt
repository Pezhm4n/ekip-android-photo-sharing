package com.ekip.app.util

sealed class UiEvent {
    data class ShowSnackbar(val message: String) : UiEvent()
    data object NavigateBack : UiEvent()
    data class NavigateTo(val route: String) : UiEvent()
}
