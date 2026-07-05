package com.ekip.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ekip.app.ui.components.EkipEmptyState
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.ui.viewmodels.AlbumViewModel
import com.ekip.app.ui.viewmodels.SortOrder
import com.ekip.app.util.UiState
import com.ekip.app.data.remote.DemoData
import com.ekip.app.util.localize
import androidx.compose.ui.platform.LocalContext
import android.graphics.drawable.ColorDrawable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumGridView(
    albumId: String,
    albumName: String,
    isPersian: Boolean,
    onBack: () -> Unit,
    onPhotoClick: (String) -> Unit
) {
    val vm: AlbumViewModel = hiltViewModel()
    val gridState = rememberLazyGridState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= gridState.layoutInfo.totalItemsCount - 3
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore && !vm.isLoadingMore) {
            vm.loadMore()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EkipTheme.colors.background)
    ) {
        TopAppBar(
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = if (isPersian) "بازگشت" else "Back",
                        tint = EkipTheme.colors.t1
                    )
                }
            },
            title = {
                val album = remember(albumId) { DemoData.albums.firstOrNull { it.id == albumId } }
                val displayTitle = album?.title?.localize(isPersian) ?: albumName.ifBlank { if (isPersian) "آلبوم" else "Album" }
                Text(
                    text = displayTitle,
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t1
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = EkipTheme.colors.background
            )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = vm.sortOrder == SortOrder.NEWEST,
                onClick = { vm.setSortOrder(SortOrder.NEWEST) },
                label = {
                    Text(
                        text = if (isPersian) "جدیدترین" else "Newest",
                        fontSize = 12.sp
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EkipTheme.colors.primary.copy(alpha = 0.15f),
                    selectedLabelColor = EkipTheme.colors.primary
                )
            )
            FilterChip(
                selected = vm.sortOrder == SortOrder.OLDEST,
                onClick = { vm.setSortOrder(SortOrder.OLDEST) },
                label = {
                    Text(
                        text = if (isPersian) "قدیمی‌ترین" else "Oldest",
                        fontSize = 12.sp
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EkipTheme.colors.primary.copy(alpha = 0.15f),
                    selectedLabelColor = EkipTheme.colors.primary
                )
            )
        }

        when (val photosState = vm.photosState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = EkipTheme.colors.primary)
                }
            }

            is UiState.Success -> {
                val photos = photosState.data
                if (photos.isEmpty()) {
                    EkipEmptyState(
                        emoji = "🖼️",
                        title = if (isPersian) "عکسی وجود ندارد" else "No photos yet",
                        description = if (isPersian) "اولین عکس را آپلود کنید" else "Upload the first photo",
                        isPersian = isPersian
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        state = gridState,
                        contentPadding = PaddingValues(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(photos, key = { it.id }) { photo ->
                            val context = LocalContext.current
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(EkipTheme.colors.bg3)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onPhotoClick(photo.id) }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(photo.url ?: photo.storagePath)
                                        .crossfade(300)
                                        .placeholder(ColorDrawable(android.graphics.Color.TRANSPARENT))
                                        .error(ColorDrawable(android.graphics.Color.LTGRAY))
                                        .build(),
                                    contentDescription = photo.caption?.localize(isPersian) ?: if (isPersian) "عکس" else "Photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Version count badge — shown when photo has multiple versions (activeVersionId set)
                                if (photo.activeVersionId != null) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(EkipTheme.colors.t1.copy(alpha = 0.7f))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "v2",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = EkipTheme.colors.background
                                        )
                                    }
                                }
                            }
                        }

                        if (vm.isLoadingMore) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = EkipTheme.colors.primary,
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            is UiState.Error -> {
                EkipEmptyState(
                    emoji = "⚠️",
                    title = if (isPersian) "خطا" else "Error",
                    description = photosState.message,
                    isPersian = isPersian
                )
            }

            is UiState.Empty -> {}
        }
    }
}
