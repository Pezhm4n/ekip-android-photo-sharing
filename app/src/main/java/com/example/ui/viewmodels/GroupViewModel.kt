package com.example.ui.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Album
import com.example.data.model.Group
import com.example.data.model.GroupMember
import com.example.data.remote.AlbumRepository
import com.example.data.remote.GroupRepository
import com.example.util.UiState
import kotlinx.coroutines.launch

class GroupViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {
    private val groupRepo = GroupRepository()
    private val albumRepo = AlbumRepository()

    val groupId: String = checkNotNull(savedStateHandle["groupId"])

    var groupState by mutableStateOf<UiState<Group>>(UiState.Empty)
        private set
    var albumsState by mutableStateOf<UiState<List<Album>>>(UiState.Empty)
        private set
    var membersState by mutableStateOf<UiState<List<GroupMember>>>(UiState.Empty)
        private set
    var selectedTab by mutableIntStateOf(0)

    init {
        fetchGroupDetail()
        fetchAlbums()
        fetchMembers()
    }

    fun fetchGroupDetail() {
        viewModelScope.launch {
            groupState = UiState.Loading
            try {
                val result = groupRepo.getMyGroups("") // We fetch the specific group by id
                result.fold(
                    onSuccess = { groups ->
                        val group = groups.find { it.id == groupId }
                        if (group != null) {
                            groupState = UiState.Success(group)
                        } else {
                            groupState = UiState.Error("گروه یافت نشد")
                        }
                    },
                    onFailure = { e ->
                        groupState = UiState.Error(e.message ?: "خطا در دریافت اطلاعات گروه")
                    }
                )
            } catch (e: Exception) {
                groupState = UiState.Error(e.message ?: "خطا در دریافت اطلاعات گروه")
            }
        }
    }

    fun fetchAlbums() {
        viewModelScope.launch {
            albumsState = UiState.Loading
            try {
                val result = albumRepo.getAlbums(groupId)
                result.fold(
                    onSuccess = { albums -> albumsState = UiState.Success(albums) },
                    onFailure = { e -> albumsState = UiState.Error(e.message ?: "خطا در دریافت آلبوم‌ها") }
                )
            } catch (e: Exception) {
                albumsState = UiState.Error(e.message ?: "خطا در دریافت آلبوم‌ها")
            }
        }
    }

    fun fetchMembers() {
        viewModelScope.launch {
            membersState = UiState.Loading
            try {
                val result = groupRepo.getGroupMembers(groupId)
                result.fold(
                    onSuccess = { members -> membersState = UiState.Success(members) },
                    onFailure = { e -> membersState = UiState.Error(e.message ?: "خطا در دریافت اعضا") }
                )
            } catch (e: Exception) {
                membersState = UiState.Error(e.message ?: "خطا در دریافت اعضا")
            }
        }
    }

    fun selectTab(index: Int) {
        selectedTab = index
    }
}
