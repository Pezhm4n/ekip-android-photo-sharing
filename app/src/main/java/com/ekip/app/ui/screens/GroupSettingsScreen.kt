package com.ekip.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.ekip.app.data.model.Group
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.ui.viewmodels.GroupViewModel
import com.ekip.app.util.UiState
import com.ekip.app.util.localize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupSettingsView(
    groupId: String,
    isPersian: Boolean,
    onBack: () -> Unit,
    vm: GroupViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    // Dialog & Sheet States
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showInviteDialog by remember { mutableStateOf(false) }
    var showApprovalsDialog by remember { mutableStateOf(false) }
    var generatedInviteUrl by remember { mutableStateOf("") }

    // Form states
    var groupName by remember { mutableStateOf("") }
    var groupDesc by remember { mutableStateOf("") }
    var isPublic by remember { mutableStateOf(true) }
    var groupCode by remember { mutableStateOf("") }
    var coverUrl by remember { mutableStateOf("") }
    var pushNotifications by remember { mutableStateOf(true) }
    var approvalsEnabled by remember { mutableStateOf(true) }
    var isUploadingCover by remember { mutableStateOf(false) }
    var showPrivateConversionWarningDialog by remember { mutableStateOf(false) }
    var confirmationGroupNameInput by remember { mutableStateOf("") }

    // Photo Picker Launcher
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val bytes = inputStream?.readBytes()
                if (bytes != null) {
                    isUploadingCover = true
                    vm.uploadCover(
                        bytes = bytes,
                        onSuccess = { url ->
                            coverUrl = url
                            isUploadingCover = false
                            Toast.makeText(
                                context,
                                if (isPersian) "عکس کاور با موفقیت تغییر کرد" else "Cover photo updated successfully",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onFailure = { err ->
                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                            isUploadingCover = false
                        }
                    )
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to load image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Initialize local states once from viewModel
    val groupState = vm.groupState
    LaunchedEffect(groupState) {
        if (groupState is UiState.Success) {
            val group = groupState.data
            groupName = group.name.localize(isPersian)
            groupDesc = group.description.orEmpty().localize(isPersian)
            isPublic = group.isPublic
            groupCode = group.groupCode ?: ""
            coverUrl = group.coverUrl ?: "https://images.unsplash.com/photo-1501555088652-021faa106b9b?q=80&w=600"
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = EkipTheme.colors.background,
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
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isPersian) "تنظیمات گروه" else "Group Settings",
                            fontWeight = FontWeight.Bold,
                            color = EkipTheme.colors.t1,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(end = 48.dp) // Offset navigation back button for center alignment
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EkipTheme.colors.background
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (groupState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = EkipTheme.colors.primary)
                    }
                }

                is UiState.Success -> {
                    val group = groupState.data

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        // 1. Cover Photo Block
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(EkipTheme.colors.bg2),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = coverUrl,
                                contentDescription = "Group Cover",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )

                            // Semi-transparent overlay
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.25f))
                            )

                            if (isUploadingCover) {
                                CircularProgressIndicator(color = Color.White)
                            } else {
                                // Glassmorphic/White pill overlay button
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(Color.White.copy(alpha = 0.88f))
                                        .clickable { photoPickerLauncher.launch("image/*") }
                                        .padding(horizontal = 18.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isPersian) "تغییر عکس کاور" else "Change Cover Photo",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = EkipTheme.colors.t1
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // 2. Group Name Field
                        Text(
                            text = if (isPersian) "نام گروه" else "GROUP NAME",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = EkipTheme.colors.t3,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        TextField(
                            value = groupName,
                            onValueChange = { groupName = it },
                            placeholder = { Text(text = if (isPersian) "نام گروه را وارد کنید" else "Group Name...", color = EkipTheme.colors.t3) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = EkipTheme.colors.bg2,
                                unfocusedContainerColor = EkipTheme.colors.bg2,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent,
                                focusedTextColor = EkipTheme.colors.t1,
                                unfocusedTextColor = EkipTheme.colors.t1
                            ),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        // 3. Description Field
                        Text(
                            text = if (isPersian) "توضیحات" else "DESCRIPTION",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = EkipTheme.colors.t3,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        TextField(
                            value = groupDesc,
                            onValueChange = { groupDesc = it },
                            placeholder = { Text(text = if (isPersian) "درباره گروه بنویسید..." else "Group description...", color = EkipTheme.colors.t3) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(96.dp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = EkipTheme.colors.bg2,
                                unfocusedContainerColor = EkipTheme.colors.bg2,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent,
                                focusedTextColor = EkipTheme.colors.t1,
                                unfocusedTextColor = EkipTheme.colors.t1
                            ),
                            shape = RoundedCornerShape(12.dp),
                            maxLines = 3
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        // 4. Settings Card Section
                        Text(
                            text = if (isPersian) "تنظیمات" else "SETTINGS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = EkipTheme.colors.t3,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
                        ) {
                            Column {
                                // Public Group Switch
                                SettingsRow(
                                    icon = Icons.Filled.Public,
                                    iconBgColor = EkipTheme.colors.bg2,
                                    iconColor = EkipTheme.colors.t2,
                                    title = if (isPersian) "گروه عمومی" else "Public Group",
                                    action = {
                                        Switch(
                                            checked = isPublic,
                                            onCheckedChange = { checked ->
                                                if (!checked) {
                                                    confirmationGroupNameInput = ""
                                                    showPrivateConversionWarningDialog = true
                                                } else {
                                                    isPublic = true
                                                }
                                            },
                                            colors = SwitchDefaults.colors(
                                                checkedTrackColor = EkipTheme.colors.green,
                                                checkedThumbColor = Color.White,
                                                uncheckedTrackColor = EkipTheme.colors.sep,
                                                uncheckedThumbColor = Color.White
                                            )
                                        )
                                    }
                                )

                                // Group ID input (only visible when isPublic is checked)
                                if (isPublic) {
                                    HorizontalDivider(color = EkipTheme.colors.bg.copy(alpha = 0.5f), thickness = 1.dp)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(EkipTheme.colors.bg2),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "ID",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = EkipTheme.colors.t2
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(14.dp))
                                        TextField(
                                            value = groupCode,
                                            onValueChange = { groupCode = it.filter { char -> char.isLetterOrDigit() || char == '_' } },
                                            placeholder = { Text(text = if (isPersian) "شناسه گروه" else "group_id", color = EkipTheme.colors.t3, fontSize = 14.sp) },
                                            modifier = Modifier.weight(1f),
                                            colors = TextFieldDefaults.colors(
                                                focusedContainerColor = Color.Transparent,
                                                unfocusedContainerColor = Color.Transparent,
                                                focusedIndicatorColor = Color.Transparent,
                                                unfocusedIndicatorColor = Color.Transparent,
                                                disabledIndicatorColor = Color.Transparent,
                                                focusedTextColor = EkipTheme.colors.t1,
                                                unfocusedTextColor = EkipTheme.colors.t1
                                            ),
                                            singleLine = true,
                                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp)
                                        )
                                    }
                                }

                                HorizontalDivider(color = EkipTheme.colors.bg.copy(alpha = 0.5f), thickness = 1.dp)

                                // Push Notifications Switch
                                SettingsRow(
                                    icon = Icons.Filled.Notifications,
                                    iconBgColor = EkipTheme.colors.bg2,
                                    iconColor = EkipTheme.colors.t2,
                                    title = if (isPersian) "اعلان‌های لحظه‌ای" else "Push Notifications",
                                    action = {
                                        Switch(
                                            checked = pushNotifications,
                                            onCheckedChange = { pushNotifications = it },
                                            colors = SwitchDefaults.colors(
                                                checkedTrackColor = EkipTheme.colors.green,
                                                checkedThumbColor = Color.White,
                                                uncheckedTrackColor = EkipTheme.colors.sep,
                                                uncheckedThumbColor = Color.White
                                            )
                                        )
                                    }
                                )

                                HorizontalDivider(color = EkipTheme.colors.bg.copy(alpha = 0.5f), thickness = 1.dp)

                                // Member Approvals (With Chevron)
                                SettingsRow(
                                    icon = Icons.Filled.Group,
                                    iconBgColor = EkipTheme.colors.bg2,
                                    iconColor = EkipTheme.colors.t2,
                                    title = if (isPersian) "تایید اعضای جدید" else "Member Approvals",
                                    action = {
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = null,
                                            tint = EkipTheme.colors.t3
                                        )
                                    },
                                    onClick = {
                                        showApprovalsDialog = true
                                    }
                                )

                                HorizontalDivider(color = EkipTheme.colors.bg.copy(alpha = 0.5f), thickness = 1.dp)

                                // Invite Link (With Chevron)
                                SettingsRow(
                                    icon = Icons.Filled.Link,
                                    iconBgColor = EkipTheme.colors.bg2,
                                    iconColor = EkipTheme.colors.t2,
                                    title = if (isPersian) "لینک دعوت" else "Invite Link",
                                    action = {
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = null,
                                            tint = EkipTheme.colors.t3
                                        )
                                    },
                                    onClick = {
                                        vm.generateInvite(
                                            onSuccess = { code ->
                                                generatedInviteUrl = "ekip://join/$code"
                                                showInviteDialog = true
                                            },
                                            onFailure = { err ->
                                                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                            }
                                        )
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // 5. Delete Section Card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
                        ) {
                            SettingsRow(
                                icon = Icons.Filled.Delete,
                                iconBgColor = EkipTheme.colors.red.copy(alpha = 0.08f),
                                iconColor = EkipTheme.colors.red,
                                title = if (isPersian) "حذف گروه" else "Delete Group",
                                titleColor = EkipTheme.colors.red,
                                action = {
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = EkipTheme.colors.red
                                    )
                                },
                                onClick = { showDeleteDialog = true }
                            )
                        }

                        Spacer(modifier = Modifier.height(100.dp)) // Padding for bottom sticky button
                    }

                    // 6. Bottom Sticky Save Changes Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(EkipTheme.colors.background.copy(alpha = 0.9f))
                            .padding(horizontal = 20.dp, vertical = 16.dp)
                    ) {
                        Button(
                            onClick = {
                                if (groupName.isBlank()) {
                                    Toast.makeText(
                                        context,
                                        if (isPersian) "نام گروه نمی‌تواند خالی باشد" else "Group name cannot be empty",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    return@Button
                                }
                                vm.updateGroup(
                                    name = groupName,
                                    description = groupDesc,
                                    isPublic = isPublic,
                                    groupCode = if (isPublic && groupCode.isNotBlank()) groupCode.trim() else null,
                                    coverUrl = coverUrl,
                                    onSuccess = {
                                        Toast.makeText(
                                            context,
                                            if (isPersian) "تغییرات با موفقیت ذخیره شد" else "Changes saved successfully",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        onBack()
                                    },
                                    onFailure = { error ->
                                        Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                                    }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Black,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (isPersian) "ذخیره تغییرات" else "Save Changes",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = groupState.message,
                            color = EkipTheme.colors.error,
                            fontSize = 14.sp
                        )
                    }
                }

                is UiState.Empty -> {}
            }
        }
    }

    // --- Interactive Dialogs ---

    // Private Conversion Confirmation Dialog
    if (showPrivateConversionWarningDialog) {
        AlertDialog(
            onDismissRequest = { 
                showPrivateConversionWarningDialog = false 
                confirmationGroupNameInput = ""
            },
            title = {
                Text(
                    text = if (isPersian) "تبدیل گروه به خصوصی" else "Convert Group to Private",
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t1
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = if (isPersian) 
                            "توجه: گروه‌های خصوصی حداکثر می‌توانند ۵۰ عضو داشته باشند. در صورت خصوصی کردن گروه، فقط ۵۰ عضوی که ابتدا عضو شده‌اند در گروه باقی می‌مانند و سایر اعضا به صورت خودکار حذف (کیک) خواهند شد."
                        else 
                            "Warning: Private groups are limited to a maximum of 50 members. If you make this group private, only the first 50 members who joined will remain, and all other members will be automatically kicked.",
                        fontSize = 14.sp,
                        color = EkipTheme.colors.red
                    )
                    
                    Text(
                        text = if (isPersian) 
                            "برای تایید این تصمیم، لطفا نام گروه را دقیقاً وارد کنید:"
                        else 
                            "To confirm this decision, please type the group name exactly:",
                        fontSize = 13.sp,
                        color = EkipTheme.colors.t2
                    )
                    
                    TextField(
                        value = confirmationGroupNameInput,
                        onValueChange = { confirmationGroupNameInput = it },
                        placeholder = { 
                            Text(
                                text = if (isPersian) "نام گروه..." else "Group name...",
                                color = EkipTheme.colors.t3
                            ) 
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = EkipTheme.colors.bg2,
                            unfocusedContainerColor = EkipTheme.colors.bg2,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = EkipTheme.colors.t1,
                            unfocusedTextColor = EkipTheme.colors.t1
                        ),
                        shape = RoundedCornerShape(8.dp),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                val isNameMatching = confirmationGroupNameInput == groupName
                Button(
                    onClick = {
                        isPublic = false
                        showPrivateConversionWarningDialog = false
                        confirmationGroupNameInput = ""
                    },
                    enabled = isNameMatching,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EkipTheme.colors.red,
                        disabledContainerColor = EkipTheme.colors.red.copy(alpha = 0.3f)
                    )
                ) {
                    Text(
                        text = if (isPersian) "تایید" else "Confirm",
                        color = Color.White
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPrivateConversionWarningDialog = false
                        confirmationGroupNameInput = ""
                    }
                ) {
                    Text(
                        text = if (isPersian) "انصراف" else "Cancel",
                        color = EkipTheme.colors.primary
                    )
                }
            },
            containerColor = EkipTheme.colors.surface
        )
    }

    // Invite Link Dialog
    if (showInviteDialog) {
        AlertDialog(
            onDismissRequest = { showInviteDialog = false },
            title = {
                Text(
                    text = if (isPersian) "لینک دعوت به گروه" else "Invite Link",
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t1
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isPersian) "از این لینک برای دعوت دوستان جدید استفاده کنید:" else "Share this link to invite new members to join:",
                        fontSize = 14.sp,
                        color = EkipTheme.colors.t2,
                        textAlign = TextAlign.Center
                    )

                    // Link Container
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(EkipTheme.colors.bg2, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = generatedInviteUrl,
                            fontSize = 13.sp,
                            color = EkipTheme.colors.t1,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(generatedInviteUrl))
                                Toast.makeText(
                                    context,
                                    if (isPersian) "لینک در حافظه کپی شد" else "Link copied to clipboard",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy",
                                tint = EkipTheme.colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Simulated QR visual block
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .background(Color.White, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Custom vector mockup for a premium QR code
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            repeat(8) { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    repeat(8) { col ->
                                        val isSquare = (row < 2 && col < 2) || (row < 2 && col > 5) || (row > 5 && col < 2) || ((row + col) % 3 == 0)
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(RoundedCornerShape(1.dp))
                                                .background(if (isSquare) Color.Black else Color.LightGray.copy(alpha = 0.4f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showInviteDialog = false }) {
                    Text(text = if (isPersian) "بستن" else "Close", color = EkipTheme.colors.primary)
                }
            },
            containerColor = EkipTheme.colors.surface
        )
    }

    // Member Approvals Dialog
    if (showApprovalsDialog) {
        LaunchedEffect(Unit) {
            vm.fetchPendingRequests()
        }
        var approvalsRequired by remember { mutableStateOf(approvalsEnabled) }

        AlertDialog(
            onDismissRequest = { showApprovalsDialog = false },
            title = {
                Text(
                    text = if (isPersian) "تایید اعضای جدید" else "Member Approvals",
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t1
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPersian) "نیاز به تایید مدیر" else "Require Approval",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = EkipTheme.colors.t1
                            )
                            Text(
                                text = if (isPersian) "اعضای جدید قبل از ورود باید تایید شوند" else "New members must be approved to join",
                                fontSize = 11.sp,
                                color = EkipTheme.colors.t3
                            )
                        }
                        Switch(
                            checked = approvalsRequired,
                            onCheckedChange = {
                                approvalsRequired = it
                                approvalsEnabled = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = EkipTheme.colors.green,
                                checkedThumbColor = Color.White
                            )
                        )
                    }

                    HorizontalDivider(color = EkipTheme.colors.bg2, thickness = 1.dp)

                    Text(
                        text = if (isPersian) "درخواست‌های در انتظار تایید:" else "Pending requests:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = EkipTheme.colors.t2
                    )

                    when (val pendingState = vm.pendingRequestsState) {
                        is UiState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = EkipTheme.colors.primary,
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                        }
                        is UiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = pendingState.message,
                                    color = EkipTheme.colors.error,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        is UiState.Success -> {
                            val requests = pendingState.data
                            if (!approvalsRequired || requests.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isPersian) "هیچ درخواستی در انتظار نیست" else "No pending join requests.",
                                        color = EkipTheme.colors.t3,
                                        fontSize = 12.sp
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    requests.forEach { req ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(EkipTheme.colors.bg2, RoundedCornerShape(12.dp))
                                                .padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = req.displayName.ifBlank { req.username },
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = EkipTheme.colors.t1
                                                )
                                                Text(
                                                    text = "@${req.username}",
                                                    fontSize = 10.sp,
                                                    color = EkipTheme.colors.t3
                                                )
                                            }

                                            // Accept Button
                                            Button(
                                                onClick = {
                                                    vm.handleRequest(req.userId, "approve") { msg ->
                                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.green),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier.height(28.dp)
                                            ) {
                                                Text(text = if (isPersian) "تایید" else "Approve", fontSize = 10.sp, color = Color.White)
                                            }

                                            Spacer(modifier = Modifier.width(4.dp))

                                            // Reject Button
                                            Button(
                                                onClick = {
                                                    vm.handleRequest(req.userId, "reject") { msg ->
                                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.red.copy(alpha = 0.1f)),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier.height(28.dp)
                                            ) {
                                                Text(text = if (isPersian) "رد" else "Reject", fontSize = 10.sp, color = EkipTheme.colors.red)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        else -> {}
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showApprovalsDialog = false }) {
                    Text(text = if (isPersian) "بستن" else "Close", color = EkipTheme.colors.primary)
                }
            },
            containerColor = EkipTheme.colors.surface
        )
    }

    // Delete Group Dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = {
                Text(
                    text = if (isPersian) "حذف گروه" else "Delete Group",
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t1
                )
            },
            text = {
                Text(
                    text = if (isPersian) {
                        "آیا از حذف دائم این گروه اطمینان دارید؟ تمامی عکس‌ها، آلبوم‌ها و اطلاعات مشترک برای همیشه پاک خواهند شد و این عملیات غیرقابل بازگشت است."
                    } else {
                        "Are you sure you want to permanently delete this group? All photos, albums, and shared data will be permanently removed. This action cannot be undone."
                    },
                    color = EkipTheme.colors.t2,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        vm.deleteGroup(
                            onSuccess = {
                                Toast.makeText(
                                    context,
                                    if (isPersian) "گروه با موفقیت حذف شد" else "Group deleted successfully",
                                    Toast.LENGTH_SHORT
                                ).show()
                                onBack()
                            },
                            onFailure = { error ->
                                Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                ) {
                    Text(
                        text = if (isPersian) "بله، حذف کن" else "Yes, Delete",
                        color = EkipTheme.colors.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(
                        text = if (isPersian) "انصراف" else "Cancel",
                        color = EkipTheme.colors.t2
                    )
                }
            },
            containerColor = EkipTheme.colors.surface
        )
    }
}

@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBgColor: Color,
    iconColor: Color,
    title: String,
    titleColor: Color = EkipTheme.colors.t1,
    action: @Composable () -> Unit,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(iconBgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = titleColor,
            modifier = Modifier.weight(1f)
        )
        action()
    }
}
