package com.ekip.app.ui.screens

import androidx.compose.animation.core.rememberTransformableState
import androidx.compose.animation.core.transformable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ekip.app.ui.components.AnimatedLikeButton
import com.ekip.app.ui.components.EkipEmptyState
import com.ekip.app.ui.components.withHapticFeedback
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.ui.viewmodels.PhotoViewModel
import com.ekip.app.util.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoDetailView(
    photoId: String,
    isPersian: Boolean,
    onBack: () -> Unit
) {
    val vm: PhotoViewModel = viewModel()
    val context = LocalContext.current

    // Pinch-to-zoom state
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        offsetX += panChange.x
        offsetY += panChange.y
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
                when (val state = vm.photoState) {
                    is UiState.Success -> {
                        Text(
                            text = if (isPersian) "عکس" else "Photo",
                            fontWeight = FontWeight.Bold,
                            color = EkipTheme.colors.t1
                        )
                    }
                    else -> {
                        Text(
                            text = if (isPersian) "عکس" else "Photo",
                            fontWeight = FontWeight.Bold,
                            color = EkipTheme.colors.t1
                        )
                    }
                }
            },
            actions = {
                // Share button
                IconButton(onClick = {
                    val photoUrl = when (val state = vm.photoState) {
                        is UiState.Success -> state.data.storagePath
                        else -> ""
                    }
                    if (photoUrl.isNotBlank()) {
                        val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_TEXT, photoUrl)
                        }
                        context.startActivity(
                            android.content.Intent.createChooser(shareIntent, "Share")
                        )
                    }
                }) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = if (isPersian) "اشتراک‌گذاری" else "Share",
                        tint = EkipTheme.colors.t1
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = EkipTheme.colors.background
            )
        )

        when (val photoState = vm.photoState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = EkipTheme.colors.primary)
                }
            }

            is UiState.Success -> {
                val photo = photoState.data
                val scrollState = rememberScrollState()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                ) {
                    // Photo image with pinch-to-zoom and swipe-to-go-back
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures { _, dragAmount ->
                                    if (dragAmount > 80f) onBack()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(photo.storagePath)
                                .crossfade(300)
                                .build(),
                            contentDescription = photo.caption ?: if (isPersian) "عکس" else "Photo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offsetX,
                                    translationY = offsetY
                                )
                                .transformable(state = transformState)
                        )
                    }

                    // Caption
                    if (!photo.caption.isNullOrBlank()) {
                        Text(
                            text = photo.caption,
                            fontSize = 16.sp,
                            color = EkipTheme.colors.t1,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Like button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val currentUserId = remember {
                            try {
                                com.ekip.app.data.remote.SupabaseClient.client.auth.currentUserOrNull()?.id
                            } catch (_: Exception) { null }
                        }

                        AnimatedLikeButton(
                            isLiked = vm.isLiked,
                            likesCount = vm.likeCount,
                            onLikeClick = {
                                if (currentUserId != null) {
                                    vm.toggleLike(currentUserId)
                                }
                            },
                            isPersian = isPersian,
                            modifier = Modifier.withHapticFeedback(
                                onLongPress = {
                                    if (currentUserId != null) {
                                        vm.toggleLike(currentUserId)
                                    }
                                }
                            )
                        )
                    }

                    // Upload info
                    Text(
                        text = if (isPersian) "آپلود شده در" else "Uploaded",
                        fontSize = 12.sp,
                        color = EkipTheme.colors.t3,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            is UiState.Error -> {
                EkipEmptyState(
                    emoji = "⚠️",
                    title = if (isPersian) "خطا" else "Error",
                    description = photoState.message,
                    isPersian = isPersian,
                    ctaText = if (isPersian) "تلاش مجدد" else "Retry",
                    onCtaClick = { vm.fetchPhoto() }
                )
            }

            is UiState.Empty -> {}
        }
    }
}
