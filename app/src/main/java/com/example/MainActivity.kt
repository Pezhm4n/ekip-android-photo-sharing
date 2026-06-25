package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.platform.LocalContext
import com.example.model.*
import com.example.ui.theme.EkipTheme
import com.example.ui.screens.*
import com.example.ui.components.*
import com.example.localization.Strings
import com.example.localization.localizedString

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var isPersian by remember { mutableStateOf(false) }
            var isDarkTheme by remember { mutableStateOf(false) }
            EkipTheme(isPersian = isPersian, darkTheme = isDarkTheme) {
                Surface(modifier = Modifier.fillMaxSize(), color = EkipTheme.colors.bg) {
                    EkipApp(
                        isPersian = isPersian,
                        onToggleLanguage = { isPersian = !isPersian },
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = { isDarkTheme = !isDarkTheme }
                    )
                }
            }
        }
    }
}

@Composable
fun EkipApp(isPersian: Boolean, onToggleLanguage: () -> Unit, isDarkTheme: Boolean, onToggleTheme: () -> Unit) {
    val context = LocalContext.current
    val getLocalizedString = { id: Int ->
        val locale = if (isPersian) java.util.Locale("fa") else java.util.Locale("en")
        val config = android.content.res.Configuration(context.resources.configuration).apply {
            setLocale(locale)
        }
        val localizedContext = context.createConfigurationContext(config)
        localizedContext.resources.getString(id)
    }

    var screenStack by remember { mutableStateOf(listOf(Screen.Onboarding)) }
    val currentScreen = screenStack.last()
    var activeSheet by remember { mutableStateOf<SheetType?>(null) }
    var selectedTab by remember { mutableStateOf(0) } // 0: Home, 1: Explore, 2: Notifs, 3: Profile
    
    // States for custom interactions & Dynamic lists
    var groups by remember {
        mutableStateOf(listOf(
            GroupItem(1, "SUMMER SQUAD", "گروه تابستان", "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=300", "12 NEW", "Kish · updated 2h ago", "کیش · آپدیت ۲ ساعت پیش", false, 7, 50, "Kish summer trip squad with close friends.", "گروه سفر تابستانه کیش با دوستان صمیمی."),
            GroupItem(2, "Family", "خانواده", "https://images.unsplash.com/photo-1529156069898-49953e39b3ac?w=300", "", "General · updated 1d ago", "عمومی · آپدیت ۱ روز پیش", false, 4, 15, "Immediate and extended family photos.", "عکس‌های خانوادگی درجه یک و فامیل."),
            GroupItem(3, "North 2024", "شمال ۲۰۲۴", "https://images.unsplash.com/photo-1448375240586-882707db888b?w=300", "", "Forest · updated 5d ago", "جنگل · آپدیت ۵ روز پیش", false, 5, 20, "Memories from our forest cottage roadtrip.", "خاطرات سفر جاده‌ای کلبه جنگلی ما.")
        ))
    }
    
    var selectedGroupId by remember { mutableStateOf(1) }
    val selectedGroup = groups.find { it.id == selectedGroupId } ?: groups[0]
    
    var albums by remember {
        mutableStateOf(listOf(
            AlbumItem(1, "Kish 2026", "کیش ۲۰۲۶", 48, "Jun 15", "۱۵ خرداد", "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=300"),
            AlbumItem(2, "General", "عمومی", 18, "Jun 10", "۱۰ خرداد", "https://images.unsplash.com/photo-1529156069898-49953e39b3ac?w=300"),
            AlbumItem(3, "North 2024", "شمال ۲۰۲۴", 31, "Sep 4", "۴ شهریور", "https://images.unsplash.com/photo-1448375240586-882707db888b?w=300")
        ))
    }
    
    var selectedAlbumId by remember { mutableStateOf(1) }
    val selectedAlbum = albums.find { it.id == selectedAlbumId } ?: albums[0]
    
    var comments by remember {
        mutableStateOf(listOf(
            CommentItem(1, "Sara", "سارا", "This is absolutely gorgeous! 😍 The colors are amazing", "این واقعاً فوق‌العاده است! 😍 رنگ‌ها شگفت‌انگیزند", "S"),
            CommentItem(2, "Reza", "رضا", "We should definitely go back next summer", "ما قطعاً باید تابستان آینده دوباره برگردیم", "R")
        ))
    }
    
    var photoUrls by remember {
        mutableStateOf(listOf(
            "https://images.unsplash.com/photo-1529156069898-49953e39b3ac?w=200",
            "https://images.unsplash.com/photo-1477959858617-67f85cf4f1df?w=200",
            "https://images.unsplash.com/photo-1495474472287-4d71bcdd2085?w=200",
            "https://images.unsplash.com/photo-1565299624946-b28f40a0ae38?w=200",
            "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=200",
            "https://images.unsplash.com/photo-1519501025264-65ba15a82390?w=200",
            "https://images.unsplash.com/photo-1448375240586-882707db888b?w=200",
            "https://images.unsplash.com/photo-1514565131-fce0801e6f10?w=200",
            "https://images.unsplash.com/photo-1531746020798-e6953c6e8e04?w=200",
            "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=200",
            "https://images.unsplash.com/photo-1505118380757-91f5f5632de0?w=200",
            "https://images.unsplash.com/photo-1495616811223-4d98c6e9c869?w=200"
        ))
    }

    var isLiked by remember { mutableStateOf(true) }
    var likesCount by remember { mutableStateOf(14) }
    var activeVersion by remember { mutableStateOf(1) } // 1: Original, 2: Cropped, 3: B&W Edit
    var selectedMembersCount by remember { mutableStateOf(3) }
    var groupVisibilityPublic by remember { mutableStateOf(false) }
    
    // Notification & Dialog Trigger States
    var toastMessage by remember { mutableStateOf<String?>(null) }
    var showScannerOverlay by remember { mutableStateOf(false) }
    var showCreateAlbumDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showInviteFriendDialog by remember { mutableStateOf(false) }
    var isSortedLatest by remember { mutableStateOf(true) }
    
    // Explore Joined States
    var joinedTravel by remember { mutableStateOf(false) }
    var joinedTehran by remember { mutableStateOf(false) }
    var travelMembers by remember { mutableStateOf(38) }
    var tehranMembers by remember { mutableStateOf(12) }
    
    // Notifications States
    var unreadCount by remember { mutableStateOf(3) }
    var notificationsReadState by remember { mutableStateOf(listOf(false, false, false)) }
    
    // Profile details state
    var userName by remember { mutableStateOf("Pezhman") }
    var userHandle by remember { mutableStateOf("pezhman") }
    var userBio by remember { mutableStateOf("Travel enthusiast & amateur photographer. Sharing life's best moments with close friends.") }
    var userBioFa by remember { mutableStateOf("علاقه‌مند به سفر و عکاسی آماتور. به اشتراک گذاشتن بهترین لحظات زندگی با دوستان نزدیک.") }
    
    // Sheet creation group name state
    var sheetGroupName by remember { mutableStateOf("Summer Squad") }

    val layoutDirection = if (isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr
    
    fun showToast(msg: String) {
        toastMessage = msg
    }
    
    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            kotlinx.coroutines.delay(2200)
            toastMessage = null
        }
    }

    fun navigateTo(screen: Screen) {
        screenStack = screenStack + screen
    }

    fun navigateBack() {
        if (screenStack.size > 1) screenStack = screenStack.dropLast(1)
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        val isBackEnabled = screenStack.size > 1 || activeSheet != null || showScannerOverlay || showCreateAlbumDialog || showEditProfileDialog || showInviteFriendDialog
        BackHandler(enabled = isBackEnabled) {
            if (activeSheet != null) {
                activeSheet = null
            } else if (showScannerOverlay) {
                showScannerOverlay = false
            } else if (showCreateAlbumDialog) {
                showCreateAlbumDialog = false
            } else if (showEditProfileDialog) {
                showEditProfileDialog = false
            } else if (showInviteFriendDialog) {
                showInviteFriendDialog = false
            } else {
                navigateBack()
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Main screen routing
                Box(modifier = Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = currentScreen,
                        transitionSpec = {
                            val isTabTransition = (initialState == Screen.Home || initialState == Screen.Explore || initialState == Screen.Notifications || initialState == Screen.Profile) &&
                                                  (targetState == Screen.Home || targetState == Screen.Explore || targetState == Screen.Notifications || targetState == Screen.Profile)
                            if (isTabTransition) {
                                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                            } else {
                                val isPush = when {
                                    initialState == Screen.Onboarding -> true
                                    targetState == Screen.Onboarding -> false
                                    initialState == Screen.Home -> true
                                    targetState == Screen.Home -> false
                                    initialState == Screen.GroupInterior && targetState != Screen.Home -> true
                                    targetState == Screen.GroupInterior && initialState != Screen.Home -> false
                                    initialState == Screen.AlbumGrid && targetState == Screen.PhotoDetail -> true
                                    targetState == Screen.AlbumGrid && initialState == Screen.PhotoDetail -> false
                                    else -> true
                                }
                                if (isPush) {
                                    (slideInHorizontally(animationSpec = tween(350), initialOffsetX = { if (isPersian) -it else it }) + fadeIn(animationSpec = tween(350))) togetherWith
                                    (slideOutHorizontally(animationSpec = tween(350), targetOffsetX = { if (isPersian) it / 3 else -it / 3 }) + fadeOut(animationSpec = tween(350)))
                                } else {
                                    (slideInHorizontally(animationSpec = tween(350), initialOffsetX = { if (isPersian) it / 3 else -it / 3 }) + fadeIn(animationSpec = tween(350))) togetherWith
                                    (slideOutHorizontally(animationSpec = tween(350), targetOffsetX = { if (isPersian) -it else it }) + fadeOut(animationSpec = tween(350)))
                                }
                            }
                        },
                        label = "ScreenTransition"
                    ) { targetScreen ->
                        when (targetScreen) {
                            Screen.Onboarding -> OnboardingView(isPersian = isPersian, onContinue = { navigateTo(Screen.Home) })
                            Screen.Home -> HomeView(
                                isPersian = isPersian,
                                onToggleLanguage = onToggleLanguage,
                                groups = groups,
                                onGroupClick = { id ->
                                    selectedGroupId = id
                                    navigateTo(Screen.GroupInterior)
                                },
                                onCreateGroup = { activeSheet = SheetType.CreateGroup },
                                userName = userName
                            )
                            Screen.GroupInterior -> GroupInteriorView(
                                isPersian = isPersian,
                                group = selectedGroup,
                                albums = albums,
                                onBack = { navigateBack() },
                                onMembersClick = { navigateTo(Screen.Members) },
                                onAlbumClick = { id ->
                                    selectedAlbumId = id
                                    navigateTo(Screen.AlbumGrid)
                                },
                                onNewAlbumClick = { showCreateAlbumDialog = true },
                                onSettingsClick = { navigateTo(Screen.GroupSettings) },
                                onCopyInviteClick = { showToast(getLocalizedString(R.string.toast_invite_copied)) }
                            )
                            Screen.AlbumGrid -> AlbumGridView(
                                isPersian = isPersian,
                                albumName = if (isPersian) selectedAlbum.nameFa else selectedAlbum.nameEn,
                                photoUrls = photoUrls,
                                isSortedLatest = isSortedLatest,
                                onSortToggle = {
                                    isSortedLatest = !isSortedLatest
                                    photoUrls = photoUrls.reversed()
                                    showToast(getLocalizedString(R.string.toast_sorting_changed))
                                },
                                onBack = { navigateBack() },
                                onPhotoClick = { navigateTo(Screen.PhotoDetail) }
                            )
                            Screen.PhotoDetail -> PhotoDetailView(
                                isPersian = isPersian,
                                isLiked = isLiked,
                                likesCount = likesCount,
                                onLikeToggle = {
                                    isLiked = !isLiked
                                    likesCount += if (isLiked) 1 else -1
                                },
                                comments = comments,
                                onAddComment = { text ->
                                    comments = comments + CommentItem(
                                        id = comments.size + 1,
                                        sender = userName,
                                        senderFa = userName,
                                        textEn = text,
                                        textFa = text,
                                        avatarLetter = userName.firstOrNull()?.toString() ?: "U"
                                    )
                                    showToast(getLocalizedString(R.string.toast_comment_posted))
                                },
                                onBack = { navigateBack() },
                                onOptionsClick = { activeSheet = SheetType.EditPhoto },
                                onViewVersions = { navigateTo(Screen.PhotoVersions) }
                            )
                            Screen.Upload -> UploadView(
                                isPersian = isPersian,
                                onBack = { navigateBack() },
                                onSelectVisibility = { activeSheet = SheetType.Visibility }
                            )
                            Screen.Members -> MembersView(isPersian, onBack = { navigateBack() })
                            Screen.Explore -> ExploreView(
                                isPersian = isPersian,
                                joinedTravel = joinedTravel,
                                joinedTehran = joinedTehran,
                                travelMembers = travelMembers,
                                tehranMembers = tehranMembers,
                                onJoinTravelClick = {
                                    joinedTravel = !joinedTravel
                                    travelMembers += if (joinedTravel) 1 else -1
                                    showToast(
                                        if (joinedTravel) {
                                            getLocalizedString(R.string.toast_joined_travel)
                                        } else {
                                            getLocalizedString(R.string.toast_left_group)
                                        }
                                    )
                                },
                                onJoinTehranClick = {
                                    joinedTehran = !joinedTehran
                                    tehranMembers += if (joinedTehran) 1 else -1
                                    showToast(
                                        if (joinedTehran) {
                                            getLocalizedString(R.string.toast_joined_tehran)
                                        } else {
                                            getLocalizedString(R.string.toast_left_group)
                                        }
                                    )
                                }
                            )
                            Screen.Notifications -> NotificationsView(
                                isPersian = isPersian,
                                unreadCount = unreadCount,
                                notificationsReadState = notificationsReadState,
                                onMarkAllAsRead = {
                                    unreadCount = 0
                                    notificationsReadState = listOf(true, true, true)
                                    showToast(getLocalizedString(R.string.all_caught_up))
                                },
                                onNotificationClick = { index ->
                                    if (index in notificationsReadState.indices && !notificationsReadState[index]) {
                                        val updated = notificationsReadState.toMutableList()
                                        updated[index] = true
                                        notificationsReadState = updated
                                        if (unreadCount > 0) unreadCount--
                                    }
                                }
                            )
                            Screen.Profile -> ProfileView(
                                isPersian = isPersian,
                                userName = userName,
                                userHandle = userHandle,
                                userBio = userBio,
                                userBioFa = userBioFa,
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = onToggleTheme,
                                onToggleLanguage = onToggleLanguage,
                                onEditProfileClick = { showEditProfileDialog = true },
                                onLogoutClick = { showToast(getLocalizedString(R.string.toast_signout_simulated)) }
                            )
                            Screen.GroupSettings -> GroupSettingsView(
                                isPersian = isPersian,
                                onBack = { navigateBack() },
                                groupName = selectedGroup.nameEn,
                                onGroupNameChange = { name ->
                                    groups = groups.map {
                                        if (it.id == selectedGroupId) it.copy(nameEn = name, nameFa = name) else it
                                    }
                                },
                                isPublic = selectedGroup.isPublic,
                                onToggleVisibility = { pub ->
                                    groups = groups.map {
                                        if (it.id == selectedGroupId) it.copy(isPublic = pub) else it
                                    }
                                    showToast(
                                        if (pub) getLocalizedString(R.string.toast_group_public)
                                        else getLocalizedString(R.string.toast_group_private)
                                    )
                                },
                                maxSpots = selectedGroup.maxMembers,
                                onMaxSpotsChange = { num ->
                                    groups = groups.map {
                                        if (it.id == selectedGroupId) it.copy(maxMembers = num) else it
                                    }
                                },
                                onDeleteGroup = {
                                    groups = groups.filter { it.id != selectedGroupId }
                                    showToast(getLocalizedString(R.string.toast_group_deleted))
                                    selectedTab = 0
                                    screenStack = listOf(Screen.Home)
                                }
                            )
                            Screen.PhotoVersions -> PhotoVersionsView(isPersian, activeVersion, onVersionSelect = { activeVersion = it }, onBack = { navigateBack() })
                        }
                    }
                }

                // Global Bottom Navigation Bar (hidden on Onboarding)
                if (currentScreen != Screen.Onboarding) {
                    EkipBottomBar(
                        selectedTab = selectedTab,
                        onTabClick = { tab ->
                            selectedTab = tab
                            val targetScreen = when (tab) {
                                0 -> Screen.Home
                                1 -> Screen.Explore
                                2 -> Screen.Notifications
                                else -> Screen.Profile
                            }
                            screenStack = listOf(targetScreen)
                        },
                        onFabClick = { activeSheet = SheetType.QuickActions },
                        isPersian = isPersian
                    )
                }
            }

            // Glassmorphic Overlays (Slide-up bottom sheets)
            var lastActiveSheet by remember { mutableStateOf<SheetType?>(null) }
            LaunchedEffect(activeSheet) {
                if (activeSheet != null) {
                    lastActiveSheet = activeSheet
                }
            }
            val sheetToRender = activeSheet ?: lastActiveSheet

            Box(modifier = Modifier.fillMaxSize()) {
                // Scrim background fade animation
                AnimatedVisibility(
                    visible = activeSheet != null,
                    enter = fadeIn(animationSpec = tween(300)),
                    exit = fadeOut(animationSpec = tween(300))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.38f))
                            .clickable { activeSheet = null }
                    )
                }

                // Sheet card slide-up animation
                AnimatedVisibility(
                    visible = activeSheet != null,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = tween(durationMillis = 350, easing = LinearOutSlowInEasing)
                    ) + fadeIn(),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(durationMillis = 300, easing = FastOutLinearInEasing)
                    ) + fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    if (sheetToRender != null) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = false) {},
                            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                            colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.card)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp)) {
                                // Bottom Sheet Handle Bar
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .size(40.dp, 4.dp)
                                        .clip(CircleShape)
                                        .background(EkipTheme.colors.t4)
                                        .padding(bottom = 12.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                when (sheetToRender) {
                                    SheetType.CreateGroup -> CreateGroupSheet(
                                        isPersian = isPersian,
                                        groupName = sheetGroupName,
                                        onGroupNameChange = { sheetGroupName = it },
                                        isPublic = groupVisibilityPublic,
                                        onToggleVisibility = { groupVisibilityPublic = it },
                                        onCreateGroup = {
                                            if (sheetGroupName.isNotEmpty()) {
                                                groups = groups + GroupItem(
                                                    id = groups.size + 1,
                                                    nameEn = sheetGroupName,
                                                    nameFa = sheetGroupName,
                                                    imgUrl = "https://images.unsplash.com/photo-1519501025264-65ba15a82390?w=300",
                                                    tag = "NEW",
                                                    updateEn = "Just created",
                                                    updateFa = "همین الان ایجاد شد",
                                                    isPublic = groupVisibilityPublic
                                                )
                                                activeSheet = null
                                                showToast(getLocalizedString(R.string.toast_group_created))
                                            }
                                        },
                                        onDismiss = { activeSheet = null }
                                    )
                                    SheetType.Visibility -> VisibilitySheet(isPersian, onSelectMembers = { activeSheet = SheetType.SelectMembers }, onDismiss = { activeSheet = null })
                                    SheetType.SelectMembers -> SelectMembersSheet(isPersian, selectedMembersCount, onSelectAll = { selectedMembersCount = 5 }, onDismiss = { activeSheet = null })
                                    SheetType.QuickActions -> QuickActionsSheet(
                                        isPersian = isPersian,
                                        onCreateGroup = { activeSheet = SheetType.CreateGroup },
                                        onUpload = {
                                            activeSheet = null
                                            navigateTo(Screen.Upload)
                                        },
                                        onScanQR = {
                                            activeSheet = null
                                            showScannerOverlay = true
                                        },
                                        onInvite = {
                                            activeSheet = null
                                            showInviteFriendDialog = true
                                        },
                                        onDismiss = { activeSheet = null }
                                    )
                                    SheetType.EditPhoto -> EditPhotoSheet(isPersian, onDismiss = { activeSheet = null })
                                }
                            }
                        }
                    }
                }
            }
            
            // Custom Animated Toast Notification Overlay
            AnimatedVisibility(
                visible = toastMessage != null,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 40.dp).zIndex(99f)
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Black),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.padding(horizontal = 24.dp).clickable { toastMessage = null }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Info, contentDescription = "Info", tint = Color.White, modifier = Modifier.size(18.dp))
                        Text(toastMessage ?: "", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            
            // Interactive Scan QR dialog overlay with bouncing green scan lines
            if (showScannerOverlay) {
                var scanningProgress by remember { mutableStateOf(0f) }
                var isBouncingDown by remember { mutableStateOf(true) }
                
                LaunchedEffect(showScannerOverlay) {
                    while (showScannerOverlay) {
                        kotlinx.coroutines.delay(50)
                        if (isBouncingDown) {
                            scanningProgress += 0.04f
                            if (scanningProgress >= 1f) isBouncingDown = false
                        } else {
                            scanningProgress -= 0.04f
                            if (scanningProgress <= 0f) isBouncingDown = true
                        }
                    }
                }
                
                LaunchedEffect(showScannerOverlay) {
                    kotlinx.coroutines.delay(2500)
                    showScannerOverlay = false
                    val newGroup = GroupItem(
                        id = groups.size + 1,
                        nameEn = "Tehran Hikers ⛰️",
                        nameFa = "کوهنوردان تهران ⛰️",
                        imgUrl = "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=300",
                        tag = "NEWLY JOINED",
                        updateEn = "Tehran · updated now",
                        updateFa = "تهران · آپدیت الان",
                        isPublic = true,
                        currentMembers = 14,
                        maxMembers = 100
                    )
                    groups = groups + newGroup
                    showToast(getLocalizedString(R.string.toast_joined_hikers_qr))
                }
                
                Dialog(onDismissRequest = { showScannerOverlay = false }) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1E)),
                        modifier = Modifier.fillMaxWidth().height(460.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                localizedString(R.string.qr_scanning, isPersian),
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                localizedString(R.string.qr_align_frame, isPersian),
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            
                            Spacer(modifier = Modifier.height(30.dp))
                            
                            // Scanner frame
                            Box(
                                modifier = Modifier
                                    .size(200.dp)
                                    .border(3.dp, Color.White, RoundedCornerShape(24.dp))
                                    .padding(16.dp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                // Bouncing Scan Line
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .offset(y = (160.dp * scanningProgress))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color.Transparent, Color(0xFF34C759), Color.Transparent)
                                            )
                                        )
                                )
                                Text("📷", fontSize = 72.sp, modifier = Modifier.align(Alignment.Center).alpha(0.12f))
                            }
                            
                            Spacer(modifier = Modifier.height(30.dp))
                            
                            Button(
                                onClick = { showScannerOverlay = false },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.15f)),
                                shape = RoundedCornerShape(100.dp)
                            ) {
                                Text(localizedString(R.string.qr_close_scanner, isPersian), color = Color.White)
                            }
                        }
                    }
                }
            }

            // Create Album Dialog
            if (showCreateAlbumDialog) {
                var newAlbumName by remember { mutableStateOf("") }
                Dialog(onDismissRequest = { showCreateAlbumDialog = false }) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.card),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(localizedString(R.string.create_album, isPersian), fontWeight = FontWeight.Black, fontSize = 18.sp, color = EkipTheme.colors.t1)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(EkipTheme.colors.bg2)
                                    .padding(14.dp)
                            ) {
                                BasicTextField(
                                    value = newAlbumName,
                                    onValueChange = { newAlbumName = it },
                                    textStyle = TextStyle(color = EkipTheme.colors.t1, fontSize = 14.sp),
                                    decorationBox = { innerTextField ->
                                        if (newAlbumName.isEmpty()) {
                                            Text(localizedString(R.string.album_name_hint, isPersian), color = EkipTheme.colors.t3, fontSize = 14.sp)
                                        }
                                        innerTextField()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { showCreateAlbumDialog = false },
                                    colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.bg2),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(localizedString(R.string.cancel, isPersian), color = EkipTheme.colors.t1)
                                }
                                Button(
                                    onClick = {
                                        if (newAlbumName.isNotEmpty()) {
                                            albums = albums + AlbumItem(albums.size + 1, newAlbumName, newAlbumName, 0, "Jun 16", "۱۶ خرداد")
                                            showCreateAlbumDialog = false
                                            showToast(getLocalizedString(R.string.toast_album_created))
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.fill),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1.5f)
                                ) {
                                    Text(localizedString(R.string.btn_create, isPersian), color = EkipTheme.colors.fillText, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Edit Profile Dialog
            if (showEditProfileDialog) {
                var tempName by remember { mutableStateOf(userName) }
                var tempHandle by remember { mutableStateOf(userHandle) }
                var tempBio by remember { mutableStateOf(userBio) }
                var tempBioFa by remember { mutableStateOf(userBioFa) }
                
                Dialog(onDismissRequest = { showEditProfileDialog = false }) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.card),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(localizedString(R.string.edit_profile_title, isPersian), fontWeight = FontWeight.Black, fontSize = 18.sp, color = EkipTheme.colors.t1)
                            
                            Column {
                                Text(localizedString(R.string.profile_display_name, isPersian), fontSize = 11.sp, color = EkipTheme.colors.t3, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(EkipTheme.colors.bg2).padding(12.dp)) {
                                    BasicTextField(value = tempName, onValueChange = { tempName = it }, textStyle = TextStyle(color = EkipTheme.colors.t1, fontSize = 14.sp), modifier = Modifier.fillMaxWidth())
                                }
                            }
                            
                            Column {
                                Text(localizedString(R.string.profile_username, isPersian), fontSize = 11.sp, color = EkipTheme.colors.t3, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(EkipTheme.colors.bg2).padding(12.dp)) {
                                    BasicTextField(value = tempHandle, onValueChange = { tempHandle = it }, textStyle = TextStyle(color = EkipTheme.colors.t1, fontSize = 14.sp), modifier = Modifier.fillMaxWidth())
                                }
                            }
                            
                            Column {
                                Text(localizedString(R.string.profile_bio_en, isPersian), fontSize = 11.sp, color = EkipTheme.colors.t3, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(EkipTheme.colors.bg2).padding(12.dp)) {
                                    BasicTextField(value = tempBio, onValueChange = { tempBio = it }, textStyle = TextStyle(color = EkipTheme.colors.t1, fontSize = 14.sp), modifier = Modifier.fillMaxWidth())
                                }
                            }

                            Column {
                                Text(localizedString(R.string.profile_bio_fa, isPersian), fontSize = 11.sp, color = EkipTheme.colors.t3, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(EkipTheme.colors.bg2).padding(12.dp)) {
                                    BasicTextField(value = tempBioFa, onValueChange = { tempBioFa = it }, textStyle = TextStyle(color = EkipTheme.colors.t1, fontSize = 14.sp), modifier = Modifier.fillMaxWidth())
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { showEditProfileDialog = false },
                                    colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.bg2),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(localizedString(R.string.cancel, isPersian), color = EkipTheme.colors.t1)
                                }
                                Button(
                                    onClick = {
                                        userName = tempName
                                        userHandle = tempHandle
                                        userBio = tempBio
                                        userBioFa = tempBioFa
                                        showEditProfileDialog = false
                                        showToast(getLocalizedString(R.string.toast_profile_updated))
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.fill),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1.5f)
                                ) {
                                    Text(localizedString(R.string.btn_save, isPersian), color = EkipTheme.colors.fillText, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Invite Friend Dialog
            if (showInviteFriendDialog) {
                var inviteEmail by remember { mutableStateOf("") }
                Dialog(onDismissRequest = { showInviteFriendDialog = false }) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = EkipTheme.colors.card),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(localizedString(R.string.invite_friends, isPersian), fontWeight = FontWeight.Black, fontSize = 18.sp, color = EkipTheme.colors.t1)
                            Text(
                                localizedString(R.string.invite_friend_desc, isPersian),
                                fontSize = 13.sp, color = EkipTheme.colors.t2, lineHeight = 18.sp
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(EkipTheme.colors.bg2)
                                    .padding(14.dp)
                            ) {
                                BasicTextField(
                                    value = inviteEmail,
                                    onValueChange = { inviteEmail = it },
                                    textStyle = TextStyle(color = EkipTheme.colors.t1, fontSize = 14.sp),
                                    decorationBox = { innerTextField ->
                                        if (inviteEmail.isEmpty()) {
                                            Text("example@email.com", color = EkipTheme.colors.t3, fontSize = 14.sp)
                                        }
                                        innerTextField()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { showInviteFriendDialog = false },
                                    colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.bg2),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(localizedString(R.string.cancel, isPersian), color = EkipTheme.colors.t1)
                                }
                                Button(
                                    onClick = {
                                        if (inviteEmail.isNotEmpty()) {
                                            showInviteFriendDialog = false
                                            showToast(getLocalizedString(R.string.toast_invite_sent))
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EkipTheme.colors.fill),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1.5f)
                                ) {
                                    Text(localizedString(R.string.btn_send, isPersian), color = EkipTheme.colors.fillText, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
