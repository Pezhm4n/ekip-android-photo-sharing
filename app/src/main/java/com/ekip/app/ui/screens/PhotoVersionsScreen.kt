package com.ekip.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ekip.app.data.model.Photo
import com.ekip.app.ui.components.EkipEmptyState
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.ui.viewmodels.PhotoVersionsViewModel
import com.ekip.app.util.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoVersionsView(
    isPersian: Boolean,
    photoId: String,
    isAdmin: Boolean = false,
    onBack: () -> Unit,
    viewModel: PhotoVersionsViewModel = viewModel()
) {
    LaunchedEffect(photoId) {
        viewModel.fetchVersions(photoId, isAdmin)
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
                Text(
                    text = if (isPersian) "ورژن‌ها" else "Versions",
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t1
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = EkipTheme.colors.background
            )
        )

        when (val state = viewModel.versionsState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isPersian) "در حال بارگذاری..." else "Loading...",
                        color = EkipTheme.colors.t3
                    )
                }
            }

            is UiState.Empty -> {
                EkipEmptyState(
                    emoji = "📸",
                    title = if (isPersian) "بدون ورژن" else "No Versions",
                    description = if (isPersian) "این عکس ورژن دیگری ندارد" else "This photo has no other versions",
                    isPersian = isPersian
                )
            }

            is UiState.Error -> {
                EkipEmptyState(
                    emoji = "⚠️",
                    title = if (isPersian) "خطا" else "Error",
                    description = state.message,
                    isPersian = isPersian
                )
            }

            is UiState.Success -> {
                val versions = state.data
                val activeVersionId = viewModel.currentActiveVersionId
                val canManage = viewModel.canManageVersions

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(versions, key = { it.id }) { version ->
                        VersionCard(
                            isPersian = isPersian,
                            version = version,
                            isActive = version.id == activeVersionId,
                            canManage = canManage,
                            onSetActive = { viewModel.setActiveVersion(photoId, version.id) }
                        )
                    }

                    // Restore original option
                    if (activeVersionId != null) {
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { viewModel.setActiveVersion(photoId, null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EkipTheme.colors.sep,
                                    contentColor = EkipTheme.colors.t1
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = if (isPersian) "بازگردانی نسخه اصلی" else "Restore Original",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VersionCard(
    isPersian: Boolean,
    version: Photo,
    isActive: Boolean,
    canManage: Boolean,
    onSetActive: () -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) EkipTheme.colors.card else EkipTheme.colors.bg2
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(version.url ?: version.storagePath)
                    .crossfade(300)
                    .build(),
                contentDescription = if (isPersian) "ورژن عکس" else "Photo version",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(EkipTheme.colors.bg3)
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Version ${version.id.take(8)}",
                    color = EkipTheme.colors.t1,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = version.createdAt ?: "",
                    color = EkipTheme.colors.t3,
                    fontSize = 12.sp
                )

                if (isActive) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isPersian) "فعال" else "Active",
                        color = EkipTheme.colors.green,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Set Active button (only if can manage and not already active)
            if (canManage && !isActive) {
                Button(
                    onClick = onSetActive,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EkipTheme.colors.blue
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (isPersian) "فعال کردن" else "Set Active",
                        color = EkipTheme.colors.t1,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
