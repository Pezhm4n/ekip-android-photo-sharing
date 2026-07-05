package com.ekip.app.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekip.app.ui.components.EkipBottomSheet
import com.ekip.app.ui.components.HifiImage
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.ui.viewmodels.UploadViewModel
import com.ekip.app.ui.viewmodels.VisibilityType
import com.ekip.app.util.UiState

@Composable
fun UploadView(
    albumId: String,
    groupId: String,
    isPersian: Boolean,
    onBack: () -> Unit,
    onSelectVisibility: () -> Unit,
    showVisibilitySheet: Boolean = false,
    onDismissVisibilitySheet: () -> Unit = {}
) {
    val vm = remember(albumId, groupId) { UploadViewModel(albumId = albumId, groupId = groupId) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "×",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onBack() },
                color = EkipTheme.colors.t1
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
                modifier = Modifier.clickable { vm.upload(androidx.compose.ui.platform.LocalContext.current) }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Upload preview zone
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                if (vm.selectedUris.isNotEmpty()) {
                    HifiImage(vm.selectedUris.first().toString(), Modifier.fillMaxSize())
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(EkipTheme.colors.t1.copy(alpha = 0.5f))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${vm.selectedUris.size} / 10",
                            color = EkipTheme.colors.background,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(EkipTheme.colors.bg3, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isPersian) "انتخاب عکس" else "Select Photos",
                            color = EkipTheme.colors.t3,
                            fontSize = 16.sp
                        )
                    }
                }
            }

            // Caption field
            OutlinedTextField(
                value = vm.caption,
                onValueChange = { vm.setCaption(it) },
                placeholder = {
                    Text(
                        text = if (isPersian) "توضیحات..." else "Caption...",
                        color = EkipTheme.colors.t3
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EkipTheme.colors.primary,
                    unfocusedBorderColor = EkipTheme.colors.bg3,
                    focusedContainerColor = EkipTheme.colors.surface,
                    unfocusedContainerColor = EkipTheme.colors.surface
                ),
                shape = RoundedCornerShape(12.dp)
            )

            // 3-state Visibility Segmented Control
            Text(
                text = if (isPersian) "حریم خصوصی" else "Visibility",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = EkipTheme.colors.t1
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(EkipTheme.colors.bg3),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                VisibilityOption(
                    label = if (isPersian) "همه" else "All Members",
                    isSelected = vm.visibility == VisibilityType.ALL_MEMBERS,
                    onClick = { vm.setVisibility(VisibilityType.ALL_MEMBERS) },
                    modifier = Modifier.weight(1f)
                )
                VisibilityOption(
                    label = if (isPersian) "انتخابی" else "Select",
                    isSelected = vm.visibility == VisibilityType.SELECTED,
                    onClick = {
                        vm.setVisibility(VisibilityType.SELECTED)
                        onSelectVisibility()
                    },
                    modifier = Modifier.weight(1f)
                )
                VisibilityOption(
                    label = if (isPersian) "فقط من" else "Only Me",
                    isSelected = vm.visibility == VisibilityType.ONLY_ME,
                    onClick = { vm.setVisibility(VisibilityType.ONLY_ME) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Info text for ONLY_ME
            if (vm.visibility == VisibilityType.ONLY_ME) {
                Text(
                    text = if (isPersian) "فقط شما می‌توانید این عکس را ببینید" else "Only you can see this photo",
                    fontSize = 12.sp,
                    color = EkipTheme.colors.t3,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            // Upload progress
            if (vm.uploadState is UiState.Loading) {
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

            // Error state
            if (vm.uploadState is UiState.Error) {
                Text(
                    text = (vm.uploadState as UiState.Error).message,
                    color = EkipTheme.colors.error,
                    fontSize = 13.sp
                )
            }

            // Success state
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
        }
    }
}

@Composable
private fun VisibilityOption(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .padding(4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) EkipTheme.colors.surface else EkipTheme.colors.bg3)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) EkipTheme.colors.primary else EkipTheme.colors.t3
        )
    }
}
