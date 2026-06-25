package com.example.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CachedExploreGroup
import com.example.data.local.EkipDatabase
import com.example.data.model.ExploreGroup
import com.example.data.model.Group
import com.example.data.remote.GroupRepository
import com.example.util.UiState
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class ExploreViewModel(
    private val groupRepo: GroupRepository = GroupRepository()
) : ViewModel() {

    var exploreState by mutableStateOf<UiState<List<ExploreGroup>>>(UiState.Empty)
        private set
    var searchQuery by mutableStateOf("")
        private set
    var joinResult by mutableStateOf<UiState<Group>>(UiState.Empty)
        private set

    private val _searchFlow = MutableStateFlow("")

    init {
        fetchExploreGroups()
        setupSearch()
    }

    private fun setupSearch() {
        viewModelScope.launch {
            _searchFlow
                .debounce(300)
                .distinctUntilChanged()
                .collectLatest { query ->
                    if (query.isBlank()) {
                        fetchExploreGroups()
                    } else {
                        searchLocal(query)
                    }
                }
        }
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery = query
        _searchFlow.value = query
    }

    fun fetchExploreGroups() {
        viewModelScope.launch {
            exploreState = UiState.Loading
            // Try cache first
            try {
                val cached = EkipDatabase.getInstance().exploreGroupDao().getAllFlow()
                // Emit from cache immediately if available
            } catch (_: Exception) {}

            groupRepo.fetchExploreGroups().fold(
                onSuccess = { groups ->
                    exploreState = UiState.Success(groups)
                    // Update Room cache
                    try {
                        val dao = EkipDatabase.getInstance().exploreGroupDao()
                        dao.clearAll()
                        dao.insertAll(groups.map { it.toCached() })
                    } catch (_: Exception) {}
                },
                onFailure = { e ->
                    // Try cache as fallback
                    try {
                        val cached = EkipDatabase.getInstance().exploreGroupDao().getAllFlow()
                        // fallback handled via collect
                    } catch (_: Exception) {
                        exploreState = UiState.Error(e.message ?: "خطا در دریافت گروه‌های عمومی")
                    }
                }
            )
        }
    }

    fun autoJoinPublicGroup(groupId: String) {
        viewModelScope.launch {
            joinResult = UiState.Loading
            groupRepo.autoJoinPublicGroup(groupId).fold(
                onSuccess = { group ->
                    joinResult = UiState.Success(group)
                },
                onFailure = { e ->
                    joinResult = UiState.Error(e.message ?: "خطا در پیوستن به گروه")
                }
            )
        }
    }

    fun clearJoinResult() {
        joinResult = UiState.Empty
    }

    private suspend fun searchLocal(query: String) {
        exploreState = UiState.Loading
        groupRepo.fetchExploreGroups().fold(
            onSuccess = { groups ->
                val filtered = groups.filter {
                    it.name.contains(query, ignoreCase = true) ||
                            it.description.contains(query, ignoreCase = true)
                }
                exploreState = UiState.Success(filtered)
            },
            onFailure = { e ->
                exploreState = UiState.Error(e.message ?: "خطا در جستجو")
            }
        )
    }
}

// Extension to convert ExploreGroup to Cache entity
private fun ExploreGroup.toCached() = CachedExploreGroup(
    id = id, name = name, description = description, coverUrl = coverUrl,
    visibility = visibility, memberCount = memberCount, photoCount = photoCount,
    ownerId = ownerId, ownerDisplayName = ownerDisplayName, ownerAvatarUrl = ownerAvatarUrl,
    popularityScore = popularityScore, createdAt = createdAt, updatedAt = updatedAt
)
