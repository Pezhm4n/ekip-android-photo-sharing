package com.ekip.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.hilt.navigation.compose.hiltViewModel
import io.github.jan.supabase.gotrue.auth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Scaffold
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.graphics.Color
import com.ekip.app.ui.components.EkipBottomSheet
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
import androidx.compose.runtime.mutableStateOf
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
import com.ekip.app.util.localize

private fun downloadPhoto(context: Context, url: String, filename: String, isPersian: Boolean) {
    try {
        val request = DownloadManager.Request(Uri.parse(url)).apply {
            setTitle(if (isPersian) "دانلود تصویر با کیفیت اصلی" else "Downloading Original Photo")
            setDescription(if (isPersian) "در حال دانلود فایل تصویر با بالاترین کیفیت..." else "Downloading the highest quality photo file...")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, filename)
            setAllowedOverMetered(true)
            setAllowedOverRoaming(true)
        }
        val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        downloadManager.enqueue(request)
        Toast.makeText(
            context,
            if (isPersian) "دانلود آغاز شد. وضعیت دانلود را از بخش اعلان‌ها پیگیری کنید." else "Download started. Check notifications for progress.",
            Toast.LENGTH_SHORT
        ).show()
    } catch (e: Exception) {
        Toast.makeText(
            context,
            if (isPersian) "خطا در دانلود تصویر: ${e.localizedMessage}" else "Failed to download image: ${e.localizedMessage}",
            Toast.LENGTH_LONG
        ).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoDetailView(
    photoId: String,
    isPersian: Boolean,
    onBack: () -> Unit,
    onNavigateToVersions: () -> Unit = {}
) {
    val vm: PhotoViewModel = hiltViewModel()
    val context = LocalContext.current
    var showEditSheet by remember { mutableStateOf(false) }

    // Pinch-to-zoom state using Animatable
    val scale = remember { Animatable(1f) }
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()
    val isZoomed = scale.value > 1.01f

    var commentText by remember { mutableStateOf("") }
    val currentUserId = remember {
        try {
            if (com.ekip.app.data.remote.DemoData.isDemoMode) {
                com.ekip.app.data.remote.DemoData.currentUser.id
            } else {
                com.ekip.app.data.remote.SupabaseClientProvider.client.auth.currentUserOrNull()?.id 
                    ?: com.ekip.app.data.remote.SupabaseClientProvider.activeUserIdInMemory 
                    ?: com.ekip.app.data.remote.DemoData.currentUser.id
            }
        } catch (_: Exception) {
            com.ekip.app.data.remote.SupabaseClientProvider.activeUserIdInMemory 
                ?: com.ekip.app.data.remote.DemoData.currentUser.id
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = if (isZoomed) Color.White else EkipTheme.colors.background,
        topBar = {
            TopAppBar(
                modifier = Modifier.graphicsLayer(alpha = if (isZoomed) 0f else 1f),
                navigationIcon = {
                    IconButton(onClick = { if (!isZoomed) onBack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isPersian) "بازگشت" else "Back",
                            tint = EkipTheme.colors.t1
                        )
                    }
                },
                title = {
                    Text(
                        text = vm.groupName.ifBlank { if (isPersian) "جزئیات عکس" else "Photo Detail" },
                        fontWeight = FontWeight.Bold,
                        color = EkipTheme.colors.t1,
                        fontSize = 18.sp
                    )
                },
                actions = {
                    // Share button
                    IconButton(onClick = {
                        if (isZoomed) return@IconButton
                        val photoUrl = when (val state = vm.photoState) {
                            is UiState.Success -> state.data.url ?: state.data.storagePath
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
 
                    // More Options / Edit Photo Button
                    IconButton(onClick = { if (!isZoomed) showEditSheet = true }) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = if (isPersian) "ویرایش" else "Edit",
                            tint = EkipTheme.colors.t1
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isZoomed) Color.White else EkipTheme.colors.background
                )
            )
        },
        bottomBar = {
            if (vm.photoState is UiState.Success) {
                Row(
                    modifier = Modifier
                        .graphicsLayer(alpha = if (isZoomed) 0f else 1f)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .background(if (isZoomed) Color.White else EkipTheme.colors.background)
                        .border(1.dp, EkipTheme.colors.t3.copy(alpha = if (isZoomed) 0f else 0.1f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.ekip.app.ui.components.ColoredAvatar(
                        letter = "U",
                        avatarUrl = null,
                        avatarSize = 36.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = {
                            Text(
                                text = if (isPersian) "افزودن نظر..." else "Add a comment...",
                                fontSize = 14.sp,
                                color = EkipTheme.colors.t3
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        maxLines = 3,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EkipTheme.colors.primary,
                            unfocusedBorderColor = EkipTheme.colors.t3.copy(alpha = 0.3f),
                            focusedTextColor = EkipTheme.colors.t1,
                            unfocusedTextColor = EkipTheme.colors.t1,
                            focusedContainerColor = EkipTheme.colors.background,
                            unfocusedContainerColor = EkipTheme.colors.background
                        ),
                        shape = RoundedCornerShape(20.dp)
                    )
                    IconButton(
                        onClick = {
                            if (commentText.isNotBlank() && currentUserId != null) {
                                vm.addComment(commentText, currentUserId) {
                                    commentText = ""
                                }
                            }
                        },
                        enabled = commentText.isNotBlank(),
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (commentText.isNotBlank()) EkipTheme.colors.primary else EkipTheme.colors.t3.copy(alpha = 0.2f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = if (isPersian) "ارسال" else "Send",
                            tint = if (commentText.isNotBlank()) Color.White else EkipTheme.colors.t2,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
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
                    val commentsList = (vm.commentsState as? UiState.Success)?.data ?: emptyList()

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState, enabled = !isZoomed)
                    ) {
                        val aspectRatio = if (photo.width != null && photo.height != null && photo.width > 0 && photo.height > 0) {
                            photo.width.toFloat() / photo.height.toFloat()
                        } else {
                            null
                        }

                        // Photo image with pinch-to-zoom, double-tap-to-like, and swipe-to-go-back
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (aspectRatio != null) {
                                        Modifier.aspectRatio(aspectRatio.coerceIn(0.5f, 2.0f))
                                    } else {
                                        Modifier.heightIn(min = 250.dp, max = 500.dp)
                                    }
                                )
                                .background(if (isZoomed) Color.White else Color.Black.copy(alpha = 0.05f))
                                .pointerInput(Unit) {
                                    detectHorizontalDragGestures { _, dragAmount ->
                                        if (!isZoomed && dragAmount > 80f) onBack()
                                    }
                                }
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            if (currentUserId.isNotBlank() && !isZoomed) {
                                                vm.toggleLike(currentUserId)
                                            }
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(photo.url ?: photo.storagePath)
                                    .crossfade(300)
                                    .build(),
                                contentDescription = photo.caption ?: if (isPersian) "عکس" else "Photo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(
                                        scaleX = scale.value,
                                        scaleY = scale.value,
                                        translationX = offsetX.value,
                                        translationY = offsetY.value
                                    )
                                    .pointerInput(Unit) {
                                        while (true) {
                                            detectTransformGestures { _, pan, zoom, _ ->
                                                val newScale = (scale.value * zoom).coerceIn(1f, 5f)
                                                coroutineScope.launch {
                                                    scale.snapTo(newScale)
                                                    if (newScale > 1f) {
                                                        offsetX.snapTo(offsetX.value + pan.x * newScale)
                                                        offsetY.snapTo(offsetY.value + pan.y * newScale)
                                                    } else {
                                                        offsetX.snapTo(0f)
                                                        offsetY.snapTo(0f)
                                                    }
                                                }
                                            }
                                            // Gesture ended! Animate back
                                            coroutineScope.launch {
                                                scale.animateTo(1f, tween(250))
                                            }
                                            coroutineScope.launch {
                                                offsetX.animateTo(0f, tween(250))
                                            }
                                            coroutineScope.launch {
                                                offsetY.animateTo(0f, tween(250))
                                            }
                                        }
                                    }
                            )
                        }

                        // Wrap all following details in a fading container when zoomed
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer(alpha = if (isZoomed) 0f else 1f)
                        ) {
                            // Dots indicator
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(EkipTheme.colors.primary)
                            )
                        }

                        // Action Buttons row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (currentUserId != null) {
                                        vm.toggleLike(currentUserId)
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (vm.isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = if (isPersian) "لایک" else "Like",
                                    tint = if (vm.isLiked) Color.Red else EkipTheme.colors.t1,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Text(
                                text = "${vm.likeCount}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EkipTheme.colors.t1,
                                modifier = Modifier.padding(start = 4.dp, end = 16.dp)
                            )

                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = if (isPersian) "دیدگاه‌ها" else "Comments",
                                tint = EkipTheme.colors.t1,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "${commentsList.size}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EkipTheme.colors.t1,
                                modifier = Modifier.padding(start = 4.dp, end = 16.dp)
                            )

                            IconButton(
                                onClick = {
                                    val photoUrl = photo.url ?: photo.storagePath
                                    if (photoUrl.isNotBlank()) {
                                        val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(android.content.Intent.EXTRA_TEXT, photoUrl)
                                        }
                                        context.startActivity(
                                            android.content.Intent.createChooser(shareIntent, "Share")
                                        )
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = if (isPersian) "اشتراک‌گذاری" else "Share",
                                    tint = EkipTheme.colors.t1,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            IconButton(
                                onClick = {
                                    val photoUrl = photo.url ?: photo.storagePath
                                    if (photoUrl.isNotBlank()) {
                                        val extension = if (photoUrl.contains(".png", ignoreCase = true)) "png" else "jpg"
                                        val filename = "Ekip_Photo_${photo.id}.$extension"
                                        downloadPhoto(context, photoUrl, filename, isPersian)
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = if (isPersian) "دانلود کیفیت اصلی" else "Download original",
                                    tint = EkipTheme.colors.t1,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            IconButton(
                                onClick = { vm.toggleBookmark() },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (vm.isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = if (isPersian) "ذخیره" else "Save",
                                    tint = if (vm.isBookmarked) EkipTheme.colors.primary else EkipTheme.colors.t1,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        // Divider
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(EkipTheme.colors.t3.copy(alpha = 0.15f))
                        )

                        // Uploader Info
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            val uploader = vm.uploaderProfile
                            val uploaderName = uploader?.displayName?.localize(isPersian)
                            val letter = uploaderName?.take(1)?.uppercase() ?: "U"
                            com.ekip.app.ui.components.ColoredAvatar(
                                letter = letter,
                                avatarUrl = uploader?.avatarUrl,
                                avatarSize = 44.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = uploaderName ?: (if (isPersian) "کاربر اکیپ" else "Ekip Member"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = EkipTheme.colors.t1
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                val localizedCaption = photo.caption.localize(isPersian)
                                Text(
                                    text = localizedCaption,
                                    fontSize = 14.sp,
                                    color = EkipTheme.colors.t1,
                                    lineHeight = 20.sp
                                )

                                // Hashtags dynamically parsed
                                val hashtags = localizedCaption.split(" ", "\n").filter { it.startsWith("#") }
                                if (hashtags.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
                                    ) {
                                        hashtags.forEach { tag ->
                                            Text(
                                                text = tag,
                                                fontSize = 12.sp,
                                                color = EkipTheme.colors.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "Jun 15 · 10:32 PM · Kish Island",
                                    fontSize = 11.sp,
                                    color = EkipTheme.colors.t3
                                )
                            }
                        }

                        // Divider
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(EkipTheme.colors.t3.copy(alpha = 0.15f))
                        )

                        // Comments header
                        Text(
                            text = if (isPersian) "${commentsList.size} دیدگاه" else "${commentsList.size} Comments",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = EkipTheme.colors.t1,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )

                        // Comments list
                        if (commentsList.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isPersian) "هنوز دیدگاهی ثبت نشده است" else "No comments yet. Be the first!",
                                    fontSize = 13.sp,
                                    color = EkipTheme.colors.t3
                                )
                            }
                        } else {
                            commentsList.forEach { comment ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    val commenterLetter = comment.displayName.localize(isPersian).take(1).uppercase()
                                    com.ekip.app.ui.components.ColoredAvatar(
                                        letter = commenterLetter,
                                        avatarUrl = comment.avatarUrl,
                                        avatarSize = 36.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = comment.displayName.localize(isPersian),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = EkipTheme.colors.t1
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "2h ago",
                                                fontSize = 11.sp,
                                                color = EkipTheme.colors.t3
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = comment.content.localize(isPersian),
                                            fontSize = 13.sp,
                                            color = EkipTheme.colors.t1,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                            }
                        }

                        } // End of graphicsLayer faded details Column

                        Spacer(modifier = Modifier.height(32.dp))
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

    if (showEditSheet) {
        val photo = (vm.photoState as? UiState.Success)?.data
        var editedCaption by remember(photo) { mutableStateOf(photo?.caption?.localize(isPersian) ?: "") }
        var editedVisibility by remember(photo) { mutableStateOf(photo?.visibilityMode ?: "all_members") }
        var editingDetails by remember { mutableStateOf(false) }

        EkipBottomSheet(onDismissRequest = { 
            showEditSheet = false 
            editingDetails = false
        }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .background(EkipTheme.colors.background),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Handle bar
                Box(
                    modifier = Modifier
                        .size(40.dp, 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(EkipTheme.colors.t3)
                )
                Spacer(modifier = Modifier.height(16.dp))

                if (editingDetails) {
                    Text(
                        text = if (isPersian) "ویرایش جزئیات عکس" else "Edit Photo Details",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = EkipTheme.colors.t1
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = editedCaption,
                        onValueChange = { editedCaption = it },
                        label = { Text(if (isPersian) "توضیحات عکس" else "Caption") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EkipTheme.colors.primary,
                            unfocusedBorderColor = EkipTheme.colors.t3,
                            focusedTextColor = EkipTheme.colors.t1,
                            unfocusedTextColor = EkipTheme.colors.t1,
                            focusedLabelColor = EkipTheme.colors.primary,
                            unfocusedLabelColor = EkipTheme.colors.t3
                        )
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = if (isPersian) "حالت نمایش" else "Visibility Mode",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = EkipTheme.colors.t2,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly
                    ) {
                        val modes = listOf(
                            "all_members" to (if (isPersian) "همه اعضا" else "All Members"),
                            "select_members" to (if (isPersian) "انتخاب اعضا" else "Select"),
                            "only_me" to (if (isPersian) "فقط من" else "Only Me")
                        )
                        modes.forEach { (mode, label) ->
                            val isSelected = editedVisibility == mode
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) EkipTheme.colors.primary else Color.Transparent)
                                    .border(1.dp, if (isSelected) EkipTheme.colors.primary else EkipTheme.colors.t3, RoundedCornerShape(8.dp))
                                    .clickable { editedVisibility = mode }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSelected) Color.White else EkipTheme.colors.t1,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
                    ) {
                        Button(
                            onClick = { editingDetails = false },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = EkipTheme.colors.t1),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isPersian) "لغو" else "Cancel")
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Button(
                            onClick = {
                                vm.updatePhotoDetails(editedCaption, editedVisibility) {
                                    editingDetails = false
                                    showEditSheet = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.primary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isPersian) "ذخیره" else "Save")
                        }
                    }
                } else {
                    Text(
                        text = if (isPersian) "ویرایش عکس" else "Edit Photo",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = EkipTheme.colors.t1
                    )
                    Spacer(modifier = Modifier.height(24.dp))

                    // Option 1: Edit Caption & Permissions
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(EkipTheme.colors.t3.copy(alpha = 0.1f))
                            .clickable { editingDetails = true }
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = EkipTheme.colors.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPersian) "ویرایش توضیحات و دسترسی" else "Edit Caption & Permissions",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = EkipTheme.colors.t1
                                )
                                Text(
                                    text = if (isPersian) "تغییر کسانی که می‌توانند این عکس را ببینند" else "Change who can see this photo or update the caption.",
                                    fontSize = 12.sp,
                                    color = EkipTheme.colors.t2
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    // Option 2: Collaborative Edit / Crop
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.5.dp, Color(0xFF2196F3), RoundedCornerShape(12.dp))
                            .background(Color(0xFF2196F3).copy(alpha = 0.05f))
                            .clickable { 
                                showEditSheet = false
                                onNavigateToVersions()
                            }
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = Color(0xFF2196F3),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPersian) "ویرایش مشارکتی / کراپ" else "Collaborative Edit / Crop",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = EkipTheme.colors.t1
                                )
                                Text(
                                    text = if (isPersian) "ذخیره به عنوان یک نسخه جدید - عکس اصلی همیشه بدون تغییر می‌ماند." else "Saves as a NEW VERSION — original photo is kept untouched.",
                                    fontSize = 12.sp,
                                    color = EkipTheme.colors.t2
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF2196F3).copy(alpha = 0.1f))
                                .clickable {
                                    showEditSheet = false
                                    onNavigateToVersions()
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = Color(0xFF2196F3),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isPersian) "عکس اصلی همیشه محفوظ است. مشاهده همه نسخه‌ها ←" else "Original is always preserved. View all versions →",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1976D2)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    // Option 3: Delete Photo
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.5.dp, Color(0xFFEF5350), RoundedCornerShape(12.dp))
                            .background(Color(0xFFEF5350).copy(alpha = 0.05f))
                            .clickable { 
                                vm.deletePhoto {
                                    showEditSheet = false
                                    onBack()
                                }
                            }
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = Color(0xFFEF5350),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPersian) "حذف عکس" else "Delete Photo",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = Color(0xFFEF5350)
                                )
                                Text(
                                    text = if (isPersian) "پاک کردن دائمی این عکس." else "Permanently removes the photo. Owner only.",
                                    fontSize = 12.sp,
                                    color = EkipTheme.colors.t2
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = { showEditSheet = false },
                        colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.t3.copy(alpha = 0.15f), contentColor = EkipTheme.colors.t1),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isPersian) "انصراف" else "Cancel")
                    }
                }
            }
        }
    }
}
