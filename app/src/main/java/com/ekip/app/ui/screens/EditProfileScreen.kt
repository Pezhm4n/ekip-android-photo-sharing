package com.ekip.app.ui.screens

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.hilt.navigation.compose.hiltViewModel
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.ui.viewmodels.ProfileViewModel
import com.ekip.app.data.model.UserProfile
import com.ekip.app.util.localize
import com.ekip.app.ui.components.SnackbarEffect
import kotlinx.coroutines.delay

private val avatarColors = listOf(
    Color(0xFFFF6B6B), Color(0xFF4ECDC4), Color(0xFFFFD93D),
    Color(0xFF6BCB77), Color(0xFF4D96FF), Color(0xFF9B59B6)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileView(
    isPersian: Boolean,
    currentProfile: UserProfile?,
    snackbarHostState: SnackbarHostState,
    onSave: (displayName: String, bio: String, avatarLetter: String) -> Unit,
    onBack: () -> Unit,
    onNavigateToChangeAvatar: () -> Unit = {}
) {
    val vm: ProfileViewModel = hiltViewModel()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    SnackbarEffect(events = vm.events, snackbarHostState = snackbarHostState, isPersian = isPersian)

    val profileState = vm.profileState
    val resolvedProfile = currentProfile ?: (profileState as? com.ekip.app.util.UiState.Success)?.data

    var displayName by remember { mutableStateOf(resolvedProfile?.displayName?.localize(isPersian) ?: "") }
    var username by remember { mutableStateOf(resolvedProfile?.username ?: "") }
    var bio by remember { mutableStateOf(resolvedProfile?.bio?.localize(isPersian) ?: "") }
    var avatarLetter by remember { mutableStateOf(resolvedProfile?.avatarLetter?.take(1)?.uppercase() ?: "P") }
    var selectedAvatarColor by remember { mutableStateOf(avatarColors[0]) }
    var isSaving by remember { mutableStateOf(false) }
    var pendingAvatarUri by remember { mutableStateOf<Uri?>(null) }

    // Photo picker for avatar upload
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingAvatarUri = uri
            vm.uploadAvatar(uri, context)
        }
    }

    LaunchedEffect(Unit) {
        vm.fetchProfile(null)
    }

    LaunchedEffect(resolvedProfile, isPersian) {
        if (resolvedProfile != null) {
            displayName = resolvedProfile.displayName.localize(isPersian)
            username = resolvedProfile.username
            bio = resolvedProfile.bio?.localize(isPersian) ?: ""
            avatarLetter = resolvedProfile.avatarLetter?.take(1)?.uppercase() ?: "P"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EkipTheme.colors.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { focusManager.clearFocus() }
            )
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
                    text = if (isPersian) "ویرایش پروفایل" else "Edit Profile",
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t1
                )
            },
            actions = {
                val saveState = vm.saveState
                val isCurrentlySaving = saveState is com.ekip.app.util.UiState.Loading

                TextButton(
                    onClick = {
                        focusManager.clearFocus()
                        vm.saveProfile(displayName, bio, username) { success ->
                            if (success) {
                                onBack()
                            }
                        }
                    },
                    enabled = displayName.isNotBlank() && !isCurrentlySaving
                ) {
                    if (isCurrentlySaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = EkipTheme.colors.primary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = if (isPersian) "ذخیره" else "Save",
                            fontWeight = FontWeight.Bold,
                            color = if (displayName.isNotBlank()) EkipTheme.colors.primary else EkipTheme.colors.t3
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = EkipTheme.colors.background
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Avatar with camera overlay
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .clickable { photoPickerLauncher.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                if (pendingAvatarUri != null || resolvedProfile?.avatarUrl != null) {
                    // Show Coil AsyncImage when avatar URL or pending URI exists
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(pendingAvatarUri ?: resolvedProfile?.avatarUrl)
                            .crossfade(300)
                            .build(),
                        contentDescription = if (isPersian) "آواتار" else "Avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                    )
                } else {
                    // Fallback letter avatar
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(selectedAvatarColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = avatarLetter,
                            color = EkipTheme.colors.onPrimary,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                // Camera overlay icon
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(EkipTheme.colors.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = if (isPersian) "تغییر عکس" else "Change photo",
                        tint = EkipTheme.colors.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Avatar letter color picker (only when no avatar URL)
            if (resolvedProfile?.avatarUrl == null && pendingAvatarUri == null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    avatarColors.forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    if (color == selectedAvatarColor) 2.dp else 0.dp,
                                    if (color == selectedAvatarColor) EkipTheme.colors.t1 else androidx.compose.ui.graphics.Color.Transparent,
                                    CircleShape
                                )
                                .clickable {
                                    selectedAvatarColor = color
                                }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Display Name
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = {
                    Text(
                        text = if (isPersian) "نام نمایشی" else "Display Name",
                        color = EkipTheme.colors.t3
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EkipTheme.colors.primary,
                    unfocusedBorderColor = EkipTheme.colors.bg3,
                    focusedContainerColor = EkipTheme.colors.surface,
                    unfocusedContainerColor = EkipTheme.colors.surface,
                    focusedTextColor = EkipTheme.colors.t1,
                    unfocusedTextColor = EkipTheme.colors.t1
                ),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Username with cooldown info
            Column {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = {
                        Text(
                            text = if (isPersian) "نام کاربری" else "Username",
                            color = EkipTheme.colors.t3
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EkipTheme.colors.primary,
                        unfocusedBorderColor = EkipTheme.colors.bg3,
                        focusedContainerColor = EkipTheme.colors.surface,
                        unfocusedContainerColor = EkipTheme.colors.surface,
                        focusedTextColor = EkipTheme.colors.t1,
                        unfocusedTextColor = EkipTheme.colors.t1
                    ),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                // Cooldown helper text
                if (vm.remainingCooldown.isNotBlank()) {
                    Text(
                        text = if (isPersian) {
                            "${vm.remainingCooldown} تا تغییر بعدی"
                        } else {
                            "${vm.remainingCooldown} remaining until change"
                        },
                        fontSize = 11.sp,
                        color = EkipTheme.colors.orange,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bio
            OutlinedTextField(
                value = bio,
                onValueChange = { if (it.length <= 120) bio = it },
                label = {
                    Text(
                        text = if (isPersian) "بیو" else "Bio",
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
                    unfocusedContainerColor = EkipTheme.colors.surface,
                    focusedTextColor = EkipTheme.colors.t1,
                    unfocusedTextColor = EkipTheme.colors.t1
                ),
                shape = RoundedCornerShape(12.dp),
                supportingText = {
                    Text(
                        text = "${bio.length}/120",
                        fontSize = 11.sp,
                        color = if (bio.length >= 120) EkipTheme.colors.error else EkipTheme.colors.t3
                    )
                }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

