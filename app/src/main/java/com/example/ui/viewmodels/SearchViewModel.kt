package com.example.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.SearchResult
import com.example.data.remote.GroupRepository
import com.example.data.remote.ProfileRepository
import com.example.util.UiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class SearchViewModel(
    private val groupRepo: GroupRepository = GroupRepository(),
    private val profileRepo: ProfileRepository = ProfileRepository()
) : ViewModel() {

    var query by mutableStateOf("")
        private set
    var searchState by mutableStateOf<UiState<List<SearchResult>>>(UiState.Empty)
        private set
    var isSearching by mutableStateOf(false)
        private set

    private val _queryFlow = MutableStateFlow("")
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            _queryFlow.collectLatest { q ->
                if (q.length < 2) {
                    searchState = UiState.Empty
                    isSearching = false
                    return@collectLatest
                }
                isSearching = true
                delay(300) // debounce
                searchState = UiState.Loading
                performSearch(q.trim())
                isSearching = false
            }
        }
    }

    fun onQueryChanged(newQuery: String) {
        query = newQuery
        _queryFlow.value = newQuery
    }

    private suspend fun performSearch(q: String) {
        val results = mutableListOf<SearchResult>()
        var error: String? = null

        groupRepo.searchGroups(q).fold(
            onSuccess = { groups ->
                results.addAll(groups.map { group ->
                    SearchResult.GroupResult(
                        id = group.id, name = group.name, description = group.description,
                        coverUrl = group.coverUrl, memberCount = group.memberCount,
                        visibility = group.visibility
                    )
                })
            },
            onFailure = { e -> error = e.message }
        )

        profileRepo.searchUsers(q).fold(
            onSuccess = { profiles ->
                results.addAll(profiles.map { profile ->
                    SearchResult.ProfileResult(
                        id = profile.id, username = profile.username,
                        displayName = profile.displayName, avatarUrl = profile.avatarUrl,
                        bio = profile.bio
                    )
                })
            },
            onFailure = { e -> error = e.message }
        )

        if (results.isEmpty() && error != null) {
            searchState = UiState.Error(error)
        } else {
            searchState = UiState.Success(results.sortedBy {
                when (it) { is SearchResult.GroupResult -> it.name; is SearchResult.ProfileResult -> it.username }
            })
        }
    }

    fun clearSearch() {
        query = ""
        _queryFlow.value = ""
        searchState = UiState.Empty
        isSearching = false
    }
}
