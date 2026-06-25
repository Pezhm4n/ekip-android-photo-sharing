package com.example.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Group
import com.example.data.remote.GroupRepository
import com.example.util.UiState
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class ExploreViewModel : ViewModel() {
    private val groupRepo = GroupRepository()

    var searchQuery by mutableStateOf("")
        private set
    var selectedCategory by mutableStateOf("All")
        private set
    var channelsState by mutableStateOf<UiState<List<Group>>>(UiState.Empty)
        private set

    private val _debouncedQuery = MutableStateFlow("")

    init {
        fetchPublicGroups()

        viewModelScope.launch {
            _debouncedQuery
                .debounce(300)
                .distinctUntilChanged()
                .flatMapLatest { query ->
                    flow {
                        emit(searchGroups(query))
                    }
                }
                .collect { result ->
                    result.fold(
                        onSuccess = { groups -> channelsState = UiState.Success(groups) },
                        onFailure = { e -> channelsState = UiState.Error(e.message ?: "خطا در جستجو") }
                    )
                }
        }
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery = query
        _debouncedQuery.value = query
    }

    fun selectCategory(category: String) {
        selectedCategory = category
        // Re-fetch with category filter
        viewModelScope.launch {
            channelsState = UiState.Loading
            try {
                val result = groupRepo.getPublicGroups()
                result.fold(
                    onSuccess = { groups ->
                        val filtered = if (category == "All") {
                            groups
                        } else {
                            groups.filter { it.category == category }
                        }
                        channelsState = UiState.Success(filtered)
                    },
                    onFailure = { e ->
                        channelsState = UiState.Error(e.message ?: "خطا در دریافت گروه‌ها")
                    }
                )
            } catch (e: Exception) {
                channelsState = UiState.Error(e.message ?: "خطا در دریافت گروه‌ها")
            }
        }
    }

    fun fetchPublicGroups() {
        viewModelScope.launch {
            channelsState = UiState.Loading
            try {
                val result = groupRepo.getPublicGroups()
                result.fold(
                    onSuccess = { groups ->
                        val filtered = if (selectedCategory == "All") {
                            groups
                        } else {
                            groups.filter { it.category == selectedCategory }
                        }
                        channelsState = UiState.Success(filtered)
                    },
                    onFailure = { e ->
                        channelsState = UiState.Error(e.message ?: "خطا در دریافت گروه‌ها")
                    }
                )
            } catch (e: Exception) {
                channelsState = UiState.Error(e.message ?: "خطا در دریافت گروه‌ها")
            }
        }
    }

    private suspend fun searchGroups(query: String): Result<List<Group>> {
        if (query.isBlank()) {
            return groupRepo.getPublicGroups()
        }
        return groupRepo.searchGroups(query)
    }
}
