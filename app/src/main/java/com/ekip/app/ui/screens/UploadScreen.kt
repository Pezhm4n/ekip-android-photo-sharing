package com.ekip.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.ekip.app.ui.components.EkipBottomSheet
import com.ekip.app.ui.components.HifiImage
import com.ekip.app.ui.components.SelectMembersSheet
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.ui.viewmodels.UploadViewModel
import com.ekip.app.ui.viewmodels.VisibilityType
import com.ekip.app.util.UiState
import com.ekip.app.util.localize

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun UploadView(
    albumId: String,
    groupId: String,
    isPersian: Boolean,
    onBack: () -> Unit,
    onSelectVisibility: () -> Unit,
    showVisibilitySheet: Boolean = false,
    onDismissVisibilitySheet: () -> Unit = {},
    vm: UploadViewModel = androidx.hilt.navigation.compose.hiltViewModel()
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var activePreviewIndex by remember { mutableStateOf(0) }
    var showVisibilitySelectionSheet by remember { mutableStateOf(false) }
    var showMemberSelectionSheet by remember { mutableStateOf(false) }
    var showTagSelectionSheet by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            vm.onPhotosSelected(vm.selectedUris + uris)
            activePreviewIndex = (vm.selectedUris.size - uris.size).coerceAtLeast(0)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(EkipTheme.colors.background)) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = if (isPersian) "انصراف" else "Cancel",
                modifier = Modifier
                    .size(24.dp)
                    .clickable { onBack() },
                tint = EkipTheme.colors.t1
            )
            Text(
                text = if (isPersian) "پست جدید" else "New Post",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = EkipTheme.colors.t1
            )
            Text(
                text = if (isPersian) "اشتراک" else "Share",
                color = EkipTheme.colors.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { vm.upload(context) }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Interactive Upload / Preview container (Figma)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(EkipTheme.colors.bg3)
            ) {
                if (vm.selectedUris.isNotEmpty()) {
                    val currentUris = vm.selectedUris
                    val indexToUse = activePreviewIndex.coerceIn(0, currentUris.size - 1)
                    val activeUri = currentUris.getOrNull(indexToUse)

                    if (activeUri != null) {
                        Image(
                            painter = rememberAsyncImagePainter(activeUri),
                            contentDescription = "Selected Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Overlay row of thumbnails (bottom-left)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))
                                )
                            )
                            .padding(12.dp)
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(currentUris) { idx, uri ->
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(
                                            width = if (idx == indexToUse) 2.dp else 1.dp,
                                            color = if (idx == indexToUse) Color.White else Color.White.copy(alpha = 0.5f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { activePreviewIndex = idx }
                                ) {
                                    Image(
                                        painter = rememberAsyncImagePainter(uri),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    // Remove button overlay
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(16.dp)
                                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                                            .clickable {
                                                vm.removePhoto(uri)
                                                if (activePreviewIndex >= vm.selectedUris.size) {
                                                    activePreviewIndex = (vm.selectedUris.size - 1).coerceAtLeast(0)
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove",
                                            tint = Color.White,
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                }
                            }

                            // Add more button
                            item {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.15f))
                                        .border(
                                            width = 1.dp,
                                            color = Color.White.copy(alpha = 0.4f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { photoPickerLauncher.launch("image/*") },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add more",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Placeholder cream color
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { photoPickerLauncher.launch("image/*") }
                            .background(Color(0xFFFAF6EE)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = Color(0xFFC4B297),
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = if (isPersian) "انتخاب عکس‌ها" else "Select Photos",
                                color = Color(0xFF8A7E6D),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }

            // ALBUM section label & Card row
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isPersian) "آلبوم" else "ALBUM",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t3
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = null,
                                tint = EkipTheme.colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = vm.albumName.ifBlank { if (isPersian) "آلبوم گروه" else "Group Album" },
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = EkipTheme.colors.t1
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = EkipTheme.colors.t3
                        )
                    }
                }
            }

            // WHO CAN SEE THIS section label & Card row
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isPersian) "چه کسی می‌تواند ببیند" else "WHO CAN SEE THIS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t3
                )
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showVisibilitySelectionSheet = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = null,
                                tint = EkipTheme.colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            val currentText = when (vm.visibility) {
                                VisibilityType.ALL_MEMBERS -> if (isPersian) "همه اعضای گروه" else "All group members"
                                VisibilityType.ONLY_ME -> if (isPersian) "فقط من" else "Only me"
                                VisibilityType.SELECTED -> if (isPersian) "${vm.selectedMemberIds.size} عضو انتخاب شده" else "${vm.selectedMemberIds.size} members selected"
                            }
                            Text(
                                text = currentText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = EkipTheme.colors.t1
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = EkipTheme.colors.t3
                        )
                    }
                }
            }

            // CAPTION section label & Soft input
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isPersian) "توضیحات" else "CAPTION",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t3
                )
                OutlinedTextField(
                    value = vm.caption,
                    onValueChange = { vm.setCaption(it) },
                    placeholder = {
                        Text(
                            text = if (isPersian) "توضیحی درباره این پست بنویسید..." else "Write a caption for this post...",
                            color = EkipTheme.colors.t3,
                            fontSize = 14.sp
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = EkipTheme.colors.surface,
                        unfocusedContainerColor = EkipTheme.colors.surface,
                        focusedTextColor = EkipTheme.colors.t1,
                        unfocusedTextColor = EkipTheme.colors.t1
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // TAG PEOPLE section label & Horizontal flow of tags
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isPersian) "برچسب زدن افراد" else "TAG PEOPLE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t3
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val taggedProfiles = vm.membersList.filter { it.id in vm.taggedUserIds }
                    taggedProfiles.forEach { profile ->
                        val nameLocalized = profile.displayName.localize(isPersian)
                        TagChip(
                            name = nameLocalized,
                            avatarLetter = nameLocalized.take(1).uppercase().ifEmpty { "U" },
                            avatarColor = getAvatarColor(profile.id),
                            onRemove = { vm.toggleTaggedUser(profile.id) }
                        )
                    }

                    // + Add button
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(EkipTheme.colors.surface)
                            .clickable { showTagSelectionSheet = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = EkipTheme.colors.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isPersian) "افزودن" else "Add",
                                color = EkipTheme.colors.primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Upload progress bar & Status indicator
            if (vm.uploadState is UiState.Loading) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { vm.uploadProgress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = EkipTheme.colors.primary,
                    trackColor = EkipTheme.colors.bg3
                )
                Text(
                    text = "${vm.uploadProgress.toInt()}%",
                    fontSize = 12.sp,
                    color = EkipTheme.colors.t3,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            // Error display
            if (vm.uploadState is UiState.Error) {
                Text(
                    text = (vm.uploadState as UiState.Error).message,
                    color = EkipTheme.colors.error,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Success feedback
            if (vm.uploadState is UiState.Success) {
                Text(
                    text = if (isPersian) "آپلود با موفقیت انجام شد!" else "Upload successful!",
                    color = EkipTheme.colors.green,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(1500)
                    onBack()
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons at the bottom (Figma)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { onBack() },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.surface)
                ) {
                    Text(
                        text = if (isPersian) "انصراف" else "Cancel",
                        color = EkipTheme.colors.t1,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
                Button(
                    onClick = { vm.upload(context) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.t1)
                ) {
                    Text(
                        text = if (isPersian) "اشتراک‌گذاری" else "Share Now",
                        color = EkipTheme.colors.background,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }

    // Bottom sheets logic
    if (showVisibilitySelectionSheet) {
        EkipBottomSheet(onDismissRequest = { showVisibilitySelectionSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp)
            ) {
                Text(
                    text = if (isPersian) "تنظیمات حریم خصوصی" else "Visibility Settings",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = EkipTheme.colors.t1,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))

                OptionRow(
                    title = if (isPersian) "همه اعضای گروه" else "All group members",
                    desc = if (isPersian) "همه افراد عضو این گروه قادر به مشاهده هستند" else "Everyone in this group can see this photo",
                    isSelected = vm.visibility == VisibilityType.ALL_MEMBERS,
                    onClick = {
                        vm.setVisibility(VisibilityType.ALL_MEMBERS)
                        showVisibilitySelectionSheet = false
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = EkipTheme.colors.sep.copy(alpha = 0.4f), thickness = 0.5.dp)
                Spacer(modifier = Modifier.height(8.dp))

                OptionRow(
                    title = if (isPersian) "انتخاب اعضا" else "Select members",
                    desc = if (isPersian) "فقط اعضای انتخاب شده قادر به مشاهده هستند" else "Only chosen members can view this photo",
                    isSelected = vm.visibility == VisibilityType.SELECTED,
                    onClick = {
                        showVisibilitySelectionSheet = false
                        showMemberSelectionSheet = true
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = EkipTheme.colors.sep.copy(alpha = 0.4f), thickness = 0.5.dp)
                Spacer(modifier = Modifier.height(8.dp))

                OptionRow(
                    title = if (isPersian) "فقط من" else "Only me",
                    desc = if (isPersian) "فقط خودتان این پست را می‌بینید" else "Only you can see this photo",
                    isSelected = vm.visibility == VisibilityType.ONLY_ME,
                    onClick = {
                        vm.setVisibility(VisibilityType.ONLY_ME)
                        showVisibilitySelectionSheet = false
                    }
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { showVisibilitySelectionSheet = false },
                    colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.bg2),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text(
                        text = if (isPersian) "بستن" else "Close",
                        color = EkipTheme.colors.t1,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showMemberSelectionSheet) {
        SelectMembersSheet(
            isPersian = isPersian,
            members = vm.membersList,
            selectedIds = vm.selectedMemberIds,
            onToggle = { memberId -> vm.toggleMemberSelection(memberId) },
            onDone = {
                vm.setVisibility(VisibilityType.SELECTED)
                showMemberSelectionSheet = false
            },
            onDismiss = { showMemberSelectionSheet = false }
        )
    }

    if (showTagSelectionSheet) {
        SelectMembersSheet(
            isPersian = isPersian,
            members = vm.membersList,
            selectedIds = vm.taggedUserIds,
            onToggle = { memberId -> vm.toggleTaggedUser(memberId) },
            onDone = { showTagSelectionSheet = false },
            onDismiss = { showTagSelectionSheet = false }
        )
    }
}

@Composable
private fun TagChip(
    name: String,
    avatarLetter: String,
    avatarColor: Color,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(EkipTheme.colors.surface)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(avatarColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = avatarLetter,
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = name,
            fontSize = 12.sp,
            color = EkipTheme.colors.t1,
            fontWeight = FontWeight.Medium
        )
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Remove",
            tint = EkipTheme.colors.t3,
            modifier = Modifier
                .size(14.dp)
                .clickable { onRemove() }
        )
    }
}

private val tagColors = listOf(
    Color(0xFFE57373), Color(0xFFF06292), Color(0xFFBA68C8), Color(0xFF9575CD),
    Color(0xFF7986CB), Color(0xFF64B5F6), Color(0xFF4FC3F7), Color(0xFF4DB6AC),
    Color(0xFF81C784), Color(0xFFAED581), Color(0xFFFFD54F), Color(0xFFFFB74D)
)

private fun getAvatarColor(id: String): Color {
    val index = (id.hashCode() % tagColors.size).coerceAtLeast(0)
    return tagColors[index]
}

@Composable
private fun OptionRow(
    title: String,
    desc: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = EkipTheme.colors.t1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = desc,
                fontSize = 13.sp,
                color = EkipTheme.colors.t3
            )
        }
        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(EkipTheme.colors.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = EkipTheme.colors.onPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
