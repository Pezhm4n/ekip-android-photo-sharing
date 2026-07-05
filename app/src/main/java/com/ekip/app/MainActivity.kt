package com.ekip.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.ekip.app.navigation.EkipNavGraph
import com.ekip.app.navigation.Screen
import com.ekip.app.data.model.Group
import com.ekip.app.ui.components.EkipSnackbarHost
import com.ekip.app.ui.components.EkipBottomNavigationBar
import com.ekip.app.ui.theme.EkipTheme
import com.ekip.app.ui.viewmodels.AuthViewModel
import com.ekip.app.ui.viewmodels.HomeViewModel
import com.ekip.app.util.UiState
import com.ekip.app.util.localize
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage
import io.github.jan.supabase.gotrue.auth

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            EkipApp()
        }

        // Handle notification deep link from cold start
        handleNotificationDeepLink(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Update the activity's intent so LaunchedEffect re-reads extras
        this.intent = intent
        handleNotificationDeepLink(intent)
    }

    /**
     * Parse notification deep link extras and navigate to the appropriate screen.
     * Called on both cold start (onCreate) and warm start (onNewIntent).
     * Sets "navigate_to" intent extra which is consumed by LaunchedEffect in EkipApp().
     */
    private fun handleNotificationDeepLink(intent: Intent?) {
        val entityType = intent?.getStringExtra("entity_type") ?: return
        val entityId = intent?.getStringExtra("entity_id") ?: return

        val route = when (entityType) {
            "photo", "comment" -> Screen.PhotoDetail.createRoute(entityId)
            "group" -> Screen.GroupInterior.createRoute(entityId)
            "version_created" -> Screen.PhotoDetail.createRoute(entityId)
            // Album and photo_upload notifications carry albumId as entityId,
            // but we need groupId too — navigate to Notifications fallback if missing
            "album", "photo_upload" -> null
            else -> null
        }

        if (route != null) {
            intent?.putExtra("navigate_to", route)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EkipApp() {
    val context = LocalContext.current
    val sharedPrefs = remember(context) { context.getSharedPreferences("ekip_prefs", android.content.Context.MODE_PRIVATE) }
    var isDarkTheme by remember { mutableStateOf(sharedPrefs.getBoolean("dark_theme", false)) }
    var isPersian by remember { mutableStateOf(sharedPrefs.getBoolean("is_persian", false)) } // Default is English (false) as requested
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    var startDestination by remember { mutableStateOf(Screen.Onboarding.route) }
    val activity = context as? androidx.activity.ComponentActivity
    val authViewModel: AuthViewModel = if (activity != null) hiltViewModel(activity) else hiltViewModel()
    val homeViewModel: HomeViewModel = if (activity != null) hiltViewModel(activity) else hiltViewModel()
    val scope = rememberCoroutineScope()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var showQuickActions by remember { mutableStateOf(false) }
    var showCreateGroup by remember { mutableStateOf(false) }
    var showCreateAlbum by remember { mutableStateOf(false) }
    var showUploadSelector by remember { mutableStateOf(false) }
    var targetGroupIdForAlbum by remember { mutableStateOf<String?>(null) }

    val authState by authViewModel.uiState.collectAsState()
    val currentUserId = remember(authState.isLoggedIn, authState.sessionRestoreState) {
        try {
            if (com.ekip.app.data.remote.DemoData.isDemoMode) {
                com.ekip.app.data.remote.DemoData.currentUser.id
            } else {
                com.ekip.app.data.remote.SupabaseClientProvider.client.auth.currentUserOrNull()?.id 
                    ?: com.ekip.app.data.remote.SupabaseClientProvider.activeUserIdInMemory 
                    ?: ""
            }
        } catch (_: Exception) { "" }
    }

    var isCheckingSession by remember { mutableStateOf(true) }

    LaunchedEffect(authState.sessionRestoreState) {
        val restoreState = authState.sessionRestoreState
        if (restoreState !is UiState.Loading) {
            if (authState.isLoggedIn) {
                startDestination = Screen.Home.route
            } else {
                startDestination = Screen.Onboarding.route
            }
            isCheckingSession = false
        }
    }

    LaunchedEffect(currentUserId) {
        if (currentUserId.isNotBlank()) {
            homeViewModel.fetchGroups(currentUserId)
        } else {
            homeViewModel.reset()
        }
    }

    LaunchedEffect(Unit) {
        authViewModel.events.collect { event ->
            when (event) {
                is com.ekip.app.util.UiEvent.NavigateTo -> {
                    navController.navigate(event.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
                is com.ekip.app.util.UiEvent.NavigateBack -> {
                    navController.popBackStack()
                }
                is com.ekip.app.util.UiEvent.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    val groupsState = homeViewModel.groupsState
    val groups = if (groupsState is UiState.Success) groupsState.data else emptyList()

    // Handle deep link extras from DeepLinkHandlerActivity
    LaunchedEffect(Unit) {
        val activity = context as? MainActivity ?: return@LaunchedEffect
        val navigateTo = activity.intent?.getStringExtra("navigate_to")
        val deepLinkError = activity.intent?.getStringExtra("deep_link_error")

        when {
            navigateTo != null -> {
                navController.navigate(navigateTo) {
                    popUpTo(0) { inclusive = true }
                }
            }
            deepLinkError != null -> {
                scope.launch { snackbarHostState.showSnackbar(deepLinkError) }
            }
        }
    }

    EkipTheme(darkTheme = isDarkTheme) {
        if (isCheckingSession) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(EkipTheme.colors.background),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.CircularProgressIndicator(color = EkipTheme.colors.primary)
            }
        } else {
            Scaffold(
            snackbarHost = {
                EkipSnackbarHost(snackbarHostState = snackbarHostState)
            },
            bottomBar = {
                val showBottomBar = currentRoute in listOf(
                    Screen.Home.route,
                    Screen.Explore.route,
                    Screen.Notifications.route,
                    Screen.Profile.route
                )
                if (showBottomBar) {
                    EkipBottomNavigationBar(
                        currentRoute = currentRoute,
                        isPersian = isPersian,
                        onNavigate = { route ->
                            navController.navigate(route) {
                                popUpTo(Screen.Home.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onFabClick = {
                            showQuickActions = true
                        }
                    )
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
        ) { innerPadding ->
            EkipNavGraph(
                modifier = Modifier.padding(innerPadding),
                navController = navController,
                startDestination = startDestination,
                snackbarHostState = snackbarHostState,
                authViewModel = authViewModel,
                homeViewModel = homeViewModel,
                currentUserId = currentUserId,
                isPersian = isPersian,
                onToggleLanguage = {
                    isPersian = !isPersian
                    sharedPrefs.edit().putBoolean("is_persian", isPersian).apply()
                },
                isDarkTheme = isDarkTheme,
                onToggleTheme = {
                    isDarkTheme = it
                    sharedPrefs.edit().putBoolean("dark_theme", isDarkTheme).apply()
                },
                onCreateGroup = { showCreateGroup = true },
                onCreateAlbum = { groupId ->
                    targetGroupIdForAlbum = groupId
                    showCreateAlbum = true
                }
            )
        }

        // --- Bottom Sheets & Dialogs ---

        if (showQuickActions) {
            QuickActionsBottomSheet(
                isPersian = isPersian,
                onDismiss = { showQuickActions = false },
                onCreateGroupClick = { showCreateGroup = true },
                onCreateAlbumClick = { 
                    targetGroupIdForAlbum = null
                    showCreateAlbum = true 
                },
                onUploadClick = { showUploadSelector = true }
            )
        }

        if (showCreateGroup) {
            CreateGroupDialog(
                isPersian = isPersian,
                onDismiss = { showCreateGroup = false },
                currentGroupsCount = groups.size,
                onCreate = { name, desc, isPub, code, iconBytes ->
                    showCreateGroup = false
                    homeViewModel.createGroup(
                        name = name,
                        description = desc,
                        isPublic = isPub,
                        groupCode = code,
                        imageBytes = iconBytes,
                        onSuccess = { group ->
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (isPersian) "گروه \"${group.name}\" با موفقیت ساخته شد" 
                                    else "Group \"${group.name}\" created successfully"
                                )
                            }
                            if (currentUserId.isNotBlank()) {
                                homeViewModel.fetchGroups(currentUserId)
                            }
                        },
                        onFailure = { err ->
                            scope.launch { snackbarHostState.showSnackbar(err) }
                        }
                    )
                }
            )
        }

        if (showCreateAlbum) {
            CreateAlbumDialog(
                isPersian = isPersian,
                groups = groups,
                defaultGroupId = targetGroupIdForAlbum,
                onDismiss = { showCreateAlbum = false },
                onCreate = { gId, name, desc, visibility ->
                    showCreateAlbum = false
                    homeViewModel.createAlbum(
                        groupId = gId,
                        name = name,
                        description = desc,
                        visibility = visibility,
                        onSuccess = { album ->
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (isPersian) "آلبوم \"${album.title}\" با موفقیت ساخته شد" 
                                    else "Album \"${album.title}\" created successfully"
                                )
                            }
                        },
                        onFailure = { err ->
                            scope.launch { snackbarHostState.showSnackbar(err) }
                        }
                    )
                }
            )
        }

        if (showUploadSelector) {
            UploadSelectDialog(
                isPersian = isPersian,
                groups = groups,
                onDismiss = { showUploadSelector = false },
                onSelect = { gId, aId ->
                    showUploadSelector = false
                    navController.navigate(Screen.Upload.createRoute(gId, aId))
                }
            )
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickActionsBottomSheet(
    isPersian: Boolean,
    onDismiss: () -> Unit,
    onCreateGroupClick: () -> Unit,
    onCreateAlbumClick: () -> Unit,
    onUploadClick: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = EkipTheme.colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isPersian) "چه کاری می‌خواهید انجام دهید؟" else "What would you like to do?",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = EkipTheme.colors.t1,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Button 1: Create Group
            Button(
                onClick = {
                    onDismiss()
                    onCreateGroupClick()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.fill, contentColor = EkipTheme.colors.fillText)
            ) {
                Text(
                    text = if (isPersian) "ساخت گروه جدید" else "Create New Group",
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Button 2: Create Album
            Button(
                onClick = {
                    onDismiss()
                    onCreateAlbumClick()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.fill, contentColor = EkipTheme.colors.fillText)
            ) {
                Text(
                    text = if (isPersian) "آلبوم جدید" else "New Album",
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Button 3: Upload Photos
            Button(
                onClick = {
                    onDismiss()
                    onUploadClick()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.fill, contentColor = EkipTheme.colors.fillText)
            ) {
                Text(
                    text = if (isPersian) "آپلود عکس" else "Upload Photos",
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Cancel Button
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = EkipTheme.colors.error)
            ) {
                Text(text = if (isPersian) "انصراف" else "Cancel")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateGroupDialog(
    isPersian: Boolean,
    onDismiss: () -> Unit,
    currentGroupsCount: Int,
    onCreate: (String, String, Boolean, String?, ByteArray?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isPublic by remember { mutableStateOf(false) }
    var groupCode by remember { mutableStateOf("") }
    
    var pendingIconUri by remember { mutableStateOf<android.net.Uri?>(null) }
    val context = LocalContext.current
    
    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            pendingIconUri = uri
        }
    }
    
    val imageBytes = remember(pendingIconUri) {
        pendingIconUri?.let { uri ->
            try {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            } catch (e: Exception) {
                null
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = EkipTheme.colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 40.dp, top = 8.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isPersian) "گروه جدید" else "New Group",
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = EkipTheme.colors.t1,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = if (isPersian) "یک فضای مشترک برای دوستان خود بسازید" else "Create a shared space for your friends",
                fontSize = 13.sp,
                color = EkipTheme.colors.t2,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 18.dp)
            )

            // Circular Dashed Group Icon Picker
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(EkipTheme.colors.bg2)
                    .clickable { photoLauncher.launch("image/*") }
                    .border(
                        width = 1.5.dp,
                        color = EkipTheme.colors.t4,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (pendingIconUri != null) {
                    AsyncImage(
                        model = pendingIconUri,
                        contentDescription = "Selected Icon",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Icon",
                            tint = EkipTheme.colors.t4,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = if (isPersian) "آیکون" else "ICON",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = EkipTheme.colors.t4,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Visibility Segmented Control
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(EkipTheme.colors.bg2)
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (!isPublic) EkipTheme.colors.card else Color.Transparent)
                        .clickable { isPublic = false },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isPersian) "شخصی 🔒" else "Personal 🔒",
                        fontWeight = FontWeight.Bold,
                        color = if (!isPublic) EkipTheme.colors.t1 else EkipTheme.colors.t3,
                        fontSize = 14.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isPublic) EkipTheme.colors.card else Color.Transparent)
                        .clickable { isPublic = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isPersian) "عمومی 🌐" else "Public 🌐",
                        fontWeight = FontWeight.Bold,
                        color = if (isPublic) EkipTheme.colors.t1 else EkipTheme.colors.t3,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Group Name Input
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    Text(
                        text = if (isPersian) "نام گروه" else "Group Name",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = EkipTheme.colors.t3
                    )
                    Text(
                        text = " *",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Red
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(if (isPersian) "نام گروه را وارد کنید" else "Summer Squad") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EkipTheme.colors.fill,
                        unfocusedBorderColor = EkipTheme.colors.sep,
                        focusedContainerColor = EkipTheme.colors.bg2,
                        unfocusedContainerColor = EkipTheme.colors.bg2
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Group ID Input (Only shown if isPublic is true!)
            if (isPublic) {
                Spacer(modifier = Modifier.height(14.dp))
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                        Text(
                            text = if (isPersian) "شناسه گروه (ID)" else "Group ID",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = EkipTheme.colors.t3
                        )
                        Text(
                            text = " *",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Red
                        )
                    }
                    OutlinedTextField(
                        value = groupCode,
                        onValueChange = { groupCode = it.filter { char -> char.isLetterOrDigit() || char == '_' } },
                        placeholder = { Text(if (isPersian) "شناسه یکتا برای جستجو و اشتراک" else "summer_squad_2026") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EkipTheme.colors.fill,
                            unfocusedBorderColor = EkipTheme.colors.sep,
                            focusedContainerColor = EkipTheme.colors.bg2,
                            unfocusedContainerColor = EkipTheme.colors.bg2
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Description Input
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (isPersian) "توضیحات (اختیاری)" else "Description (optional)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t3,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    placeholder = { Text(if (isPersian) "درباره گروه بنویسید..." else "Our trip details...") },
                    minLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EkipTheme.colors.fill,
                        unfocusedBorderColor = EkipTheme.colors.sep,
                        focusedContainerColor = EkipTheme.colors.bg2,
                        unfocusedContainerColor = EkipTheme.colors.bg2
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Slot progress bar matching "Group Slots: 3 / 10 Used"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.5.dp,
                        color = EkipTheme.colors.sep,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val slotsUsed = currentGroupsCount
                Text(
                    text = if (isPersian) "ظرفیت گروه‌ها: $slotsUsed از ۱۰ استفاده شده" else "Group Slots: $slotsUsed / 10 Used",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = EkipTheme.colors.t3,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                val progress = (slotsUsed.toFloat() / 10f).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(EkipTheme.colors.bg2)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(100.dp))
                            .background(EkipTheme.colors.fill)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Action Buttons
            val isConfirmEnabled = name.isNotBlank() && (!isPublic || groupCode.isNotBlank())
            Button(
                onClick = {
                    if (isConfirmEnabled) {
                        onCreate(
                            name,
                            description,
                            isPublic,
                            if (isPublic) groupCode.trim() else null,
                            imageBytes
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.fill),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                enabled = isConfirmEnabled
            ) {
                Text(
                    text = if (isPersian) "ایجاد گروه" else "Create Group",
                    color = EkipTheme.colors.fillText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(
                    text = if (isPersian) "انصراف" else "Cancel",
                    color = EkipTheme.colors.t3,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@Composable
fun CreateAlbumDialog(
    isPersian: Boolean,
    groups: List<Group>,
    defaultGroupId: String? = null,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf(groups.find { it.id == defaultGroupId } ?: groups.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }
    var visibility by remember { mutableStateOf("public") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isPersian) "آلبوم جدید" else "New Album",
                fontWeight = FontWeight.Bold,
                color = EkipTheme.colors.t1
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (defaultGroupId == null && groups.isNotEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = selectedGroup?.name ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(if (isPersian) "انتخاب گروه *" else "Select Group *") },
                            modifier = Modifier.fillMaxWidth().clickable { expanded = true },
                            enabled = false,
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                disabledTextColor = EkipTheme.colors.t1,
                                disabledBorderColor = EkipTheme.colors.sep,
                                disabledLabelColor = EkipTheme.colors.t2
                            )
                        )
                        Box(modifier = Modifier.matchParentSize().clickable { expanded = true })
                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            modifier = Modifier.fillMaxWidth(0.8f).background(EkipTheme.colors.surface)
                        ) {
                            groups.forEach { group ->
                                DropdownMenuItem(
                                    text = { Text(group.name, color = EkipTheme.colors.t1) },
                                    onClick = {
                                        selectedGroup = group
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isPersian) "نام آلبوم *" else "Album Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(if (isPersian) "توضیحات (اختیاری)" else "Description (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isPersian) "آلبوم عمومی (همه ببینند)" else "Public Album",
                        modifier = Modifier.weight(1f),
                        color = EkipTheme.colors.t2,
                        fontSize = 14.sp
                    )
                    Switch(
                        checked = visibility == "public",
                        onCheckedChange = { isPub -> visibility = if (isPub) "public" else "private" }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val gId = selectedGroup?.id ?: defaultGroupId
                    if (name.isNotBlank() && gId != null) {
                        onCreate(gId, name, description, visibility)
                    }
                },
                enabled = name.isNotBlank() && (selectedGroup != null || defaultGroupId != null)
            ) {
                Text(if (isPersian) "ساختن" else "Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isPersian) "انصراف" else "Cancel")
            }
        },
        containerColor = EkipTheme.colors.surface
    )
}

@Composable
fun UploadSelectDialog(
    isPersian: Boolean,
    groups: List<Group>,
    onDismiss: () -> Unit,
    onSelect: (String, String) -> Unit
) {
    var selectedGroup by remember { mutableStateOf(groups.firstOrNull()) }
    var selectedAlbumId by remember { mutableStateOf("") }
    var groupExpanded by remember { mutableStateOf(false) }
    var albumExpanded by remember { mutableStateOf(false) }

    val albumRepo = remember { com.ekip.app.data.remote.AlbumRepository() }
    var albums by remember { mutableStateOf<List<com.ekip.app.data.model.Album>>(emptyList()) }

    LaunchedEffect(selectedGroup) {
        val gId = selectedGroup?.id
        if (gId != null) {
            albumRepo.fetchAlbums(gId).fold(
                onSuccess = { list ->
                    albums = list
                    selectedAlbumId = list.firstOrNull()?.id ?: ""
                },
                onFailure = { albums = emptyList() }
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isPersian) "آپلود عکس" else "Upload Photos",
                fontWeight = FontWeight.Bold,
                color = EkipTheme.colors.t1
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (isPersian) "لطفاً گروه و آلبوم مورد نظر را انتخاب کنید:" else "Please select the target group and album:",
                    fontSize = 14.sp,
                    color = EkipTheme.colors.t2,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Select Group
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedGroup?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (isPersian) "گروه" else "Group") },
                        modifier = Modifier.fillMaxWidth().clickable { groupExpanded = true },
                        enabled = false,
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            disabledTextColor = EkipTheme.colors.t1,
                            disabledBorderColor = EkipTheme.colors.sep,
                            disabledLabelColor = EkipTheme.colors.t2
                        )
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { groupExpanded = true })
                    DropdownMenu(
                        expanded = groupExpanded,
                        onDismissRequest = { groupExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.8f).background(EkipTheme.colors.surface)
                    ) {
                        groups.forEach { group ->
                            DropdownMenuItem(
                                text = { Text(group.name, color = EkipTheme.colors.t1) },
                                onClick = {
                                    selectedGroup = group
                                    groupExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Select Album
                Box(modifier = Modifier.fillMaxWidth()) {
                    val currentAlbumName = (albums.find { it.id == selectedAlbumId }?.title ?: "").localize(isPersian)
                    OutlinedTextField(
                        value = currentAlbumName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (isPersian) "آلبوم" else "Album") },
                        modifier = Modifier.fillMaxWidth().clickable { albumExpanded = true },
                        enabled = false,
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            disabledTextColor = EkipTheme.colors.t1,
                            disabledBorderColor = EkipTheme.colors.sep,
                            disabledLabelColor = EkipTheme.colors.t2
                        )
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { albumExpanded = true })
                    DropdownMenu(
                        expanded = albumExpanded,
                        onDismissRequest = { albumExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.8f).background(EkipTheme.colors.surface)
                    ) {
                        albums.forEach { album ->
                            DropdownMenuItem(
                                text = { Text(album.title.localize(isPersian), color = EkipTheme.colors.t1) },
                                onClick = {
                                    selectedAlbumId = album.id
                                    albumExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val gId = selectedGroup?.id
                    if (gId != null && selectedAlbumId.isNotBlank()) {
                        onSelect(gId, selectedAlbumId)
                    }
                },
                enabled = selectedGroup != null && selectedAlbumId.isNotBlank()
            ) {
                Text(if (isPersian) "ادامه" else "Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isPersian) "انصراف" else "Cancel")
            }
        },
        containerColor = EkipTheme.colors.surface
    )
}
