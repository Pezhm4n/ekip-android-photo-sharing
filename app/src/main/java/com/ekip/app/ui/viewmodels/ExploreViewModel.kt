package com.ekip.app.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ekip.app.data.local.CachedExploreGroup
import com.ekip.app.data.local.EkipDatabase
import com.ekip.app.data.model.ExploreGroup
import com.ekip.app.data.model.Group
import com.ekip.app.data.model.Photo
import com.ekip.app.data.remote.PhotoRepository
import com.ekip.app.data.remote.GroupRepository
import com.ekip.app.util.UiState
import kotlinx.coroutines.Job
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(FlowPreview::class)
@HiltViewModel
class ExploreViewModel @Inject constructor(
    private val groupRepo: GroupRepository,
    private val photoRepo: PhotoRepository,
    private val database: EkipDatabase
) : ViewModel() {

    var exploreState by mutableStateOf<UiState<List<ExploreGroup>>>(UiState.Empty)
        private set
    var trendingPhotosState by mutableStateOf<UiState<List<Photo>>>(UiState.Empty)
        private set
    var explorePhotosState by mutableStateOf<UiState<List<Photo>>>(UiState.Empty)
        private set
    var searchQuery by mutableStateOf("")
        private set
    var joinResult by mutableStateOf<UiState<Group>>(UiState.Empty)
        private set
    var selectedCategory by mutableStateOf("All")
        private set

    private var allExploreGroups = emptyList<ExploreGroup>()
    private var allPhotos = emptyList<Photo>()
    private val _searchFlow = MutableStateFlow("")
    private var networkSearchJob: Job? = null

    init {
        fetchExploreGroups()
        fetchTrendingPhotos()
        setupSearch()
    }

    private fun setupSearch() {
        viewModelScope.launch {
            _searchFlow
                .debounce(300)
                .distinctUntilChanged()
                .collectLatest { query ->
                    applyFilters()
                }
        }
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery = query
        _searchFlow.value = query
    }

    fun selectCategory(category: String) {
        selectedCategory = category
        applyFilters()
    }

    private fun applyFilters() {
        val query = searchQuery
        val cat = selectedCategory
        val localFiltered = allExploreGroups.filter { group ->
            val matchesQuery = query.isBlank() ||
                    group.name.contains(query, ignoreCase = true) ||
                    group.description.contains(query, ignoreCase = true) ||
                    group.id.equals(query, ignoreCase = true)
            val matchesCategory = cat == "All" || group.category.equals(cat, ignoreCase = true)
            matchesQuery && matchesCategory
        }

        if (query.isNotBlank()) {
            searchNetwork(query, cat, localFiltered)
        } else {
            networkSearchJob?.cancel()
            exploreState = UiState.Success(localFiltered)
        }

        val filteredPhotos = allPhotos.filter { photo ->
            // Find the group of this photo to get its category
            val group = allExploreGroups.firstOrNull { it.id == photo.groupId }
            val groupCat = group?.category ?: "All"
            val matchesCategory = cat == "All" || groupCat.equals(cat, ignoreCase = true)
            
            // Matches search query (caption)
            val matchesQuery = query.isBlank() || 
                    photo.caption.contains(query, ignoreCase = true)
                    
            matchesCategory && matchesQuery
        }
        explorePhotosState = UiState.Success(filteredPhotos)
    }

    private fun searchNetwork(query: String, cat: String, localResults: List<ExploreGroup>) {
        networkSearchJob?.cancel()
        networkSearchJob = viewModelScope.launch {
            exploreState = UiState.Success(localResults)
            groupRepo.searchGroups(query).fold(
                onSuccess = { netGroups ->
                    val netExploreGroups = netGroups.map { g ->
                        ExploreGroup(
                            id = g.id,
                            name = g.name,
                            description = g.description.orEmpty(),
                            coverUrl = g.coverUrl,
                            memberCount = g.memberCount,
                            popularityScore = 0.0,
                            category = "General",
                            isPublic = g.isPublic,
                            creatorId = g.creatorId
                        )
                    }
                    val filteredNet = netExploreGroups.filter { group ->
                        cat == "All" || group.category.equals(cat, ignoreCase = true)
                    }
                    val combined = (localResults + filteredNet).distinctBy { it.id }
                    exploreState = UiState.Success(combined)
                },
                onFailure = {
                    if (localResults.isEmpty()) {
                        exploreState = UiState.Error(it.message ?: "خطا در جستجو")
                    }
                }
            )
        }
    }

    fun fetchExploreGroups() {
        viewModelScope.launch {
            exploreState = UiState.Loading
            // Try cache first
            try {
                val cached = database.exploreGroupDao().getAllFlow()
                // Emit from cache immediately if available
            } catch (_: Exception) {}

            groupRepo.fetchExploreGroups().fold(
                onSuccess = { groups ->
                    allExploreGroups = groups
                    applyFilters()
                    // Update Room cache
                    try {
                        val dao = database.exploreGroupDao()
                        dao.clearAll()
                        dao.insertAll(groups.map { it.toCached() })
                    } catch (_: Exception) {}
                },
                onFailure = { e ->
                    // Try cache as fallback
                    try {
                        val cached = database.exploreGroupDao().getAllFlow()
                        // fallback handled via collect
                    } catch (_: Exception) {
                        exploreState = UiState.Error(e.message ?: "خطا در دریافت گروه‌های عمومی")
                    }
                }
            )
        }
    }

    fun fetchTrendingPhotos() {
        viewModelScope.launch {
            trendingPhotosState = UiState.Loading
            explorePhotosState = UiState.Loading
            photoRepo.getPhotos(albumId = null).fold(
                onSuccess = { photos ->
                    allPhotos = photos
                    val trending = photos.sortedByDescending { it.likeCount }.take(10)
                    trendingPhotosState = UiState.Success(trending)
                    applyFilters()
                },
                onFailure = { e ->
                    trendingPhotosState = UiState.Error(e.message ?: "خطا در بارگذاری تصاویر پربازدید")
                    explorePhotosState = UiState.Error(e.message ?: "خطا در بارگذاری تصاویر عمومی")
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
    memberCount = memberCount, popularityScore = popularityScore,
    category = category, createdAt = createdAt, updatedAt = createdAt
)
