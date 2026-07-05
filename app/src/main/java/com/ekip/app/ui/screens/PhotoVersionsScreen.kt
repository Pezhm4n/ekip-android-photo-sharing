package com.ekip.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ekip.app.data.model.Photo
import com.ekip.app.ui.components.EkipBottomSheet
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.ui.viewmodels.PhotoVersionsViewModel
import com.ekip.app.util.UiState
import com.ekip.app.util.localize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoVersionsView(
    isPersian: Boolean,
    photoId: String,
    isAdmin: Boolean = false,
    onBack: () -> Unit,
    viewModel: PhotoVersionsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showEditorDialog by remember { mutableStateOf(false) }

    LaunchedEffect(photoId) {
        viewModel.fetchVersions(photoId, isAdmin)
    }

    Scaffold(
        topBar = {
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
                        text = if (isPersian) "نسخه‌های عکس" else "Photo Versions",
                        fontWeight = FontWeight.Bold,
                        color = EkipTheme.colors.t1
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EkipTheme.colors.background
                )
            )
        },
        containerColor = EkipTheme.colors.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (val state = uiState.versions) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = EkipTheme.colors.primary)
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                is UiState.Success -> {
                    val versionsList = state.data
                    val selectedIdx = uiState.selectedVersionIndex
                    val currentPhoto = versionsList.getOrNull(selectedIdx)

                    if (currentPhoto != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 24.dp)
                        ) {
                            // 1. Interactive Slider / Carousel view
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(300.dp)
                                    .padding(horizontal = 16.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(EkipTheme.colors.bg3),
                                contentAlignment = Alignment.Center
                            ) {
                                // Real-time preview of filters for existing versions if stored in metadata
                                val meta = currentPhoto.editMetadata
                                val filterName = meta?.get("filter")?.toString()?.replace("\"", "") ?: "None"
                                val colorFilter = remember(filterName) {
                                    getFilterMatrix(filterName)
                                }

                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(currentPhoto.url ?: currentPhoto.storagePath)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    colorFilter = colorFilter,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Left/Right navigation overlays
                                if (versionsList.size > 1) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = {
                                                val next = if (selectedIdx - 1 < 0) versionsList.size - 1 else selectedIdx - 1
                                                viewModel.setSelectedVersionIndex(next)
                                            },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ChevronLeft,
                                                contentDescription = "Previous",
                                                tint = Color.White
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                val next = (selectedIdx + 1) % versionsList.size
                                                viewModel.setSelectedVersionIndex(next)
                                            },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ChevronRight,
                                                contentDescription = "Next",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                }

                                // Overlay label showing version index
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(12.dp)
                                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (selectedIdx == 0) {
                                            if (isPersian) "نسخه اصلی - v1" else "v1 - Original"
                                        } else {
                                            if (isPersian) "نسخه ویرایش شده - v${selectedIdx + 1}" else "v${selectedIdx + 1} - Edit"
                                        },
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            // 2. Horizontal Thumbnail selector
                            Text(
                                text = if (isPersian) "${versionsList.size} نسخه موجود" else "${versionsList.size} VERSIONS",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = EkipTheme.colors.t2,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                itemsIndexed(versionsList) { idx, v ->
                                    val isSelected = idx == selectedIdx
                                    val borderCol = if (isSelected) EkipTheme.colors.primary else EkipTheme.colors.t3.copy(alpha = 0.3f)
                                    val vMeta = v.editMetadata
                                    val vFilter = vMeta?.get("filter")?.toString()?.replace("\"", "") ?: "None"

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(72.dp)
                                            .clickable { viewModel.setSelectedVersionIndex(idx) }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .border(2.dp, borderCol, RoundedCornerShape(10.dp))
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(EkipTheme.colors.bg3)
                                        ) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(LocalContext.current)
                                                    .data(v.url ?: v.storagePath)
                                                    .build(),
                                                contentDescription = null,
                                                colorFilter = getFilterMatrix(vFilter),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(topStart = 6.dp))
                                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                            ) {
                                                Text("v${idx + 1}", color = Color.White, fontSize = 10.sp)
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (idx == 0) (if (isPersian) "اصلی" else "Original") else (if (isPersian) "ویرایش v${idx+1}" else "Edit v${idx+1}"),
                                            fontSize = 11.sp,
                                            color = if (isSelected) EkipTheme.colors.primary else EkipTheme.colors.t2,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            // 3. Selected Version Details Card
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = EkipTheme.colors.t3.copy(alpha = 0.05f)
                                )
                            ) {
                                val meta = currentPhoto.editMetadata
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (selectedIdx == 0) (if (isPersian) "نسخه اصلی" else "Original Version") else (if (isPersian) "نسخه ویرایشی v${selectedIdx + 1}" else "Edited Version v${selectedIdx + 1}"),
                                            fontWeight = FontWeight.Bold,
                                            color = EkipTheme.colors.t1,
                                            fontSize = 15.sp
                                        )
                                        
                                        val isActive = currentPhoto.id == uiState.currentActiveVersionId || (selectedIdx == 0 && uiState.currentActiveVersionId == null)
                                        if (isActive) {
                                            Box(
                                                modifier = Modifier
                                                    .background(Color(0xFF4CAF50).copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = if (isPersian) "فعال در گروه" else "Active in Group",
                                                    color = Color(0xFF388E3C),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        } else {
                                            Button(
                                                onClick = {
                                                    // Set active version id
                                                    val targetId = if (selectedIdx == 0) null else currentPhoto.id
                                                    viewModel.setActiveVersion(photoId, targetId)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.primary),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.height(28.dp)
                                            ) {
                                                Text(if (isPersian) "فعال کردن" else "Make Active", fontSize = 11.sp, color = Color.White)
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = if (selectedIdx == 0) {
                                            if (isPersian) "توسط علی - ۱۵ ژوئن ۲۰۲۶" else "by Ali - Jun 15, 2026"
                                        } else {
                                            val editorName = (meta?.get("editor")?.toString()?.replace("\"", "") ?: "Demo User").localize(isPersian)
                                            if (isPersian) "توسط $editorName - جدیدترین ویرایش" else "by $editorName - Recent Edit"
                                        },
                                        color = EkipTheme.colors.t3,
                                        fontSize = 13.sp
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    HorizontalDivider(color = EkipTheme.colors.t3.copy(alpha = 0.15f))
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = if (selectedIdx == 0) {
                                            if (isPersian) "این عکس اصلی است. تمامی نسخه‌های دیگر کپی‌ها و فورک‌های این عکس می‌باشند. عکس اصلی هرگز رونویسی نمی‌شود." else "This is the original photo. All other versions are forks. The original can never be overwritten."
                                        } else {
                                            val appliedFilter = meta?.get("filter")?.toString()?.replace("\"", "") ?: "None"
                                            val appliedRatio = meta?.get("crop_ratio")?.toString()?.replace("\"", "") ?: "Original"
                                            if (isPersian) "این نسخه به صورت مشارکتی ویرایش شده است. فیلتر اعمال شده: $appliedFilter، نسبت کراپ: $appliedRatio." else "This version was cooperatively edited. Applied filter: $appliedFilter, Crop ratio: $appliedRatio."
                                        },
                                        fontSize = 12.sp,
                                        color = EkipTheme.colors.t2,
                                        lineHeight = 18.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            // 4. Create your own version Dash card
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .border(1.5.dp, Color(0xFF2196F3).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF2196F3).copy(alpha = 0.04f))
                                    .clickable { showEditorDialog = true }
                                    .padding(20.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = Color(0xFF2196F3),
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isPersian) "ساخت نسخه اختصاصی خودتان" else "Create your own version",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = EkipTheme.colors.t1
                                        )
                                        Text(
                                            text = if (isPersian) "کراپ، فیلتر، تغییر رنگ - فایل اصلی همیشه محفوظ است" else "Crop, filter, adjust — original is always preserved",
                                            fontSize = 12.sp,
                                            color = EkipTheme.colors.t2
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = { showEditorDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Text(if (isPersian) "ویرایش" else "Edit", fontSize = 12.sp, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {}
            }
        }
    }

    // High Fidelity Photo Editor Bottom Sheet / Dialog Overlay
    if (showEditorDialog) {
        val rootPhoto = uiState.originalPhoto
        if (rootPhoto != null) {
            var selectedFilter by remember { mutableStateOf("None") }
            var selectedRatio by remember { mutableStateOf("Original") }
            var filterIntensity by remember { mutableFloatStateOf(100f) }

            EkipBottomSheet(onDismissRequest = { showEditorDialog = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                        .background(EkipTheme.colors.background)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isPersian) "ویرایشگر عکس اکیپ" else "Ekip Photo Editor",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = EkipTheme.colors.t1
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // Live Filter Preview container
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EkipTheme.colors.bg3)
                    ) {
                        val activeFilterMatrix = remember(selectedFilter) {
                            getFilterMatrix(selectedFilter)
                        }
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(rootPhoto.url ?: rootPhoto.storagePath)
                                .build(),
                            contentDescription = null,
                            colorFilter = activeFilterMatrix,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Filters selection
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.ColorLens, contentDescription = null, tint = EkipTheme.colors.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = if (isPersian) "فیلترهای رنگی" else "Filters", fontWeight = FontWeight.Bold, color = EkipTheme.colors.t1, fontSize = 14.sp)
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    val filtersList = listOf("None", "B&W", "Warm", "Cool", "Vintage")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filtersList.forEach { f ->
                            val isSelected = selectedFilter == f
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) EkipTheme.colors.primary else EkipTheme.colors.t3.copy(alpha = 0.1f))
                                    .clickable { selectedFilter = f }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = f,
                                    color = if (isSelected) Color.White else EkipTheme.colors.t1,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Crop Presets Selection
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.Crop, contentDescription = null, tint = EkipTheme.colors.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = if (isPersian) "نسبت‌های ابعاد کراپ" else "Crop Ratios", fontWeight = FontWeight.Bold, color = EkipTheme.colors.t1, fontSize = 14.sp)
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    val ratioList = listOf("Original", "1:1 Square", "4:3 Classic", "16:9 Cinema")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ratioList.forEach { r ->
                            val isSelected = selectedRatio == r
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) EkipTheme.colors.primary else EkipTheme.colors.t3.copy(alpha = 0.1f))
                                    .clickable { selectedRatio = r }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = r,
                                    color = if (isSelected) Color.White else EkipTheme.colors.t1,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Adjustment slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = if (isPersian) "شدت فیلتر" else "Filter Intensity", fontSize = 12.sp, color = EkipTheme.colors.t2)
                        Text(text = "${filterIntensity.toInt()}%", fontSize = 12.sp, color = EkipTheme.colors.primary, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = filterIntensity,
                        onValueChange = { filterIntensity = it },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            activeTrackColor = EkipTheme.colors.primary,
                            thumbColor = EkipTheme.colors.primary
                        )
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // Save / Cancel action buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = { showEditorDialog = false },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isPersian) "لغو" else "Cancel")
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Button(
                            onClick = {
                                viewModel.createEditedVersion(
                                    parentPhotoId = photoId,
                                    filterName = selectedFilter,
                                    cropRatio = selectedRatio
                                )
                                showEditorDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.primary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isPersian) "ذخیره نسخه جدید" else "Save as Version", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Custom color matrix color filters to represent real-time photo processing!
 */
private fun getFilterMatrix(filter: String): ColorFilter? {
    return when (filter) {
        "B&W" -> {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        }
        "Warm" -> {
            ColorFilter.tint(Color(0xFFFFB300).copy(alpha = 0.25f), BlendMode.ColorBurn)
        }
        "Cool" -> {
            ColorFilter.tint(Color(0xFF03A9F4).copy(alpha = 0.20f), BlendMode.ColorBurn)
        }
        "Vintage" -> {
            ColorFilter.tint(Color(0xFF8D6E63).copy(alpha = 0.25f), BlendMode.Overlay)
        }
        else -> null
    }
}
