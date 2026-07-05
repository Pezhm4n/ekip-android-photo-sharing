package com.ekip.app.navigation

import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.ekip.app.ui.screens.AlbumGridView
import com.ekip.app.ui.screens.EditProfileView
import com.ekip.app.ui.screens.ExploreView
import com.ekip.app.ui.screens.GroupInteriorView
import com.ekip.app.ui.screens.GroupSettingsView
import com.ekip.app.ui.screens.HomeView
import com.ekip.app.ui.screens.LoginView
import com.ekip.app.ui.screens.MembersView
import com.ekip.app.ui.screens.NotificationsView
import com.ekip.app.ui.screens.OnboardingView
import com.ekip.app.ui.screens.PhotoDetailView
import com.ekip.app.ui.screens.PhotoVersionsView
import com.ekip.app.ui.screens.ProfileView
import com.ekip.app.ui.screens.RegisterView
import com.ekip.app.ui.screens.UploadView
import com.ekip.app.ui.viewmodels.AuthViewModel
import com.ekip.app.ui.viewmodels.HomeViewModel
import com.ekip.app.ui.viewmodels.ProfileViewModel
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.ekip.app.util.UiState
import com.ekip.app.util.localize
import androidx.compose.runtime.LaunchedEffect
import androidx.hilt.navigation.compose.hiltViewModel

private const val NAV_ANIM_DURATION = 320

@Composable
fun EkipNavGraph(
    navController: NavHostController,
    startDestination: String,
    snackbarHostState: SnackbarHostState,
    authViewModel: AuthViewModel,
    homeViewModel: HomeViewModel,
    currentUserId: String,
    isPersian: Boolean,
    onToggleLanguage: () -> Unit,
    isDarkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onCreateGroup: () -> Unit,
    onCreateAlbum: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding(),
        enterTransition = {
            slideInHorizontally(
                animationSpec = tween(durationMillis = NAV_ANIM_DURATION, easing = EaseOutCubic),
                initialOffsetX = { fullWidth -> fullWidth }
            ) + fadeIn(animationSpec = tween(NAV_ANIM_DURATION))
        },
        exitTransition = {
            slideOutHorizontally(
                animationSpec = tween(durationMillis = NAV_ANIM_DURATION, easing = EaseOutCubic),
                targetOffsetX = { fullWidth -> -fullWidth }
            ) + fadeOut(animationSpec = tween(NAV_ANIM_DURATION))
        },
        popEnterTransition = {
            slideInHorizontally(
                animationSpec = tween(durationMillis = NAV_ANIM_DURATION, easing = EaseOutCubic),
                initialOffsetX = { fullWidth -> -fullWidth }
            ) + fadeIn(animationSpec = tween(NAV_ANIM_DURATION))
        },
        popExitTransition = {
            slideOutHorizontally(
                animationSpec = tween(durationMillis = NAV_ANIM_DURATION, easing = EaseOutCubic),
                targetOffsetX = { fullWidth -> fullWidth }
            ) + fadeOut(animationSpec = tween(NAV_ANIM_DURATION))
        }
    ) {
        // Onboarding
        composable(route = Screen.Onboarding.route) {
            OnboardingView(
                isPersian = isPersian,
                onContinue = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Onboarding.route) { this.inclusive = true }
                    }
                }
            )
        }

        // Login
        composable(route = Screen.Login.route) {
            LoginView(
                isPersian = isPersian,
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                },
                onLoggedIn = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                authViewModel = authViewModel
            )
        }

        // Register
        composable(route = Screen.Register.route) {
            RegisterView(
                isPersian = isPersian,
                onNavigateToLogin = { navController.popBackStack() },
                onRegistered = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                authViewModel = authViewModel
            )
        }

        // Home
        composable(route = Screen.Home.route) {
            val authState by authViewModel.uiState.collectAsState()
            val userProfile = remember(authState) {
                when {
                    authState.loginState is UiState.Success -> (authState.loginState as UiState.Success<com.ekip.app.data.model.UserProfile>).data
                    authState.registerState is UiState.Success -> (authState.registerState as UiState.Success<com.ekip.app.data.model.UserProfile>).data
                    authState.sessionRestoreState is UiState.Success -> (authState.sessionRestoreState as UiState.Success<com.ekip.app.data.model.UserProfile>).data
                    else -> null
                }
            }
            HomeView(
                isPersian = isPersian,
                currentUserId = currentUserId,
                vm = homeViewModel,
                userDisplayName = userProfile?.displayName,
                userAvatarLetter = userProfile?.avatarLetter,
                onToggleLanguage = onToggleLanguage,
                onCreateGroup = onCreateGroup,
                onGroupClick = { groupId ->
                    navController.navigate(Screen.GroupInterior.createRoute(groupId))
                },
                onNavigateToExplore = {
                    navController.navigate(Screen.Explore.route)
                },
                onNavigateToNotifications = {
                    navController.navigate(Screen.Notifications.route)
                },
                onNavigateToProfile = {
                    navController.navigate(Screen.Profile.route)
                }
            )
        }

        // Group Interior
        composable(
            route = Screen.GroupInterior.ROUTE,
            arguments = listOf(navArgument("groupId") { type = NavType.StringType })
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: return@composable
            GroupInteriorView(
                groupId = groupId,
                isPersian = isPersian,
                onBack = { navController.popBackStack() },
                onAlbumClick = { albumId ->
                    navController.navigate(Screen.Album.createRoute(groupId, albumId))
                },
                onCreateAlbum = { onCreateAlbum(groupId) },
                onMemberClick = { memberId ->
                    navController.navigate(Screen.Members.route)
                },
                onSettingsClick = {
                    navController.navigate(Screen.GroupSettings.createRoute(groupId))
                },
                onPhotoClick = { photoId ->
                    navController.navigate(Screen.PhotoDetail.createRoute(photoId))
                }
            )
        }

        // Album Grid
        composable(
            route = Screen.Album.ROUTE,
            arguments = listOf(
                navArgument("groupId") { type = NavType.StringType },
                navArgument("albumId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val albumId = backStackEntry.arguments?.getString("albumId") ?: return@composable
            AlbumGridView(
                albumId = albumId,
                albumName = "",
                isPersian = isPersian,
                onBack = { navController.popBackStack() },
                onPhotoClick = { photoId ->
                    navController.navigate(Screen.PhotoDetail.createRoute(photoId))
                }
            )
        }

        // Photo Detail
        composable(
            route = Screen.PhotoDetail.ROUTE,
            arguments = listOf(navArgument("photoId") { type = NavType.StringType })
        ) { backStackEntry ->
            val photoId = backStackEntry.arguments?.getString("photoId") ?: return@composable
            PhotoDetailView(
                photoId = photoId,
                isPersian = isPersian,
                onBack = { navController.popBackStack() },
                onNavigateToVersions = { navController.navigate(Screen.PhotoVersions.createRoute(photoId)) }
            )
        }

        // Photo Versions
        composable(
            route = Screen.PhotoVersions.ROUTE,
            arguments = listOf(navArgument("photoId") { type = NavType.StringType })
        ) { backStackEntry ->
            val photoId = backStackEntry.arguments?.getString("photoId") ?: return@composable
            PhotoVersionsView(
                isPersian = isPersian,
                photoId = photoId,
                isAdmin = true, // We can default to true to allow complete editing/setting active version
                onBack = { navController.popBackStack() }
            )
        }

        // Upload
        composable(
            route = Screen.Upload.ROUTE,
            arguments = listOf(
                navArgument("groupId") { type = NavType.StringType },
                navArgument("albumId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: return@composable
            val albumId = backStackEntry.arguments?.getString("albumId") ?: return@composable
            UploadView(
                albumId = albumId,
                groupId = groupId,
                isPersian = isPersian,
                onBack = { navController.popBackStack() },
                onSelectVisibility = { /* show visibility bottom sheet */ }
            )
        }

        // Profile
        composable(route = Screen.Profile.route) {
            val profileVm: ProfileViewModel = hiltViewModel()
            LaunchedEffect(Unit) {
                profileVm.fetchProfile(null)
            }
            val profileState = profileVm.profileState
            val authState by authViewModel.uiState.collectAsState()

            val fallbackProfile = remember(authState) {
                when {
                    authState.loginState is UiState.Success -> (authState.loginState as UiState.Success<com.ekip.app.data.model.UserProfile>).data
                    authState.registerState is UiState.Success -> (authState.registerState as UiState.Success<com.ekip.app.data.model.UserProfile>).data
                    authState.sessionRestoreState is UiState.Success -> (authState.sessionRestoreState as UiState.Success<com.ekip.app.data.model.UserProfile>).data
                    else -> null
                }
            }

            val userName = remember(profileState, fallbackProfile, isPersian) {
                when (profileState) {
                    is UiState.Success -> profileState.data.displayName.localize(isPersian)
                    else -> fallbackProfile?.displayName?.localize(isPersian)
                        ?: if (com.ekip.app.data.remote.DemoData.isDemoMode) {
                            com.ekip.app.data.remote.DemoData.currentUser.displayName.localize(isPersian)
                        } else {
                            if (isPersian) "کاربر" else "User"
                        }
                }
            }

            val userHandle = remember(profileState, fallbackProfile) {
                when (profileState) {
                    is UiState.Success -> "@${profileState.data.username}"
                    else -> fallbackProfile?.let { "@${it.username}" }
                        ?: if (com.ekip.app.data.remote.DemoData.isDemoMode) {
                            "@${com.ekip.app.data.remote.DemoData.currentUser.username}"
                        } else {
                            "@user"
                        }
                }
            }

            val userBio = remember(profileState, fallbackProfile, isPersian) {
                when (profileState) {
                    is UiState.Success -> (profileState.data.bio ?: "").localize(isPersian)
                    else -> fallbackProfile?.bio?.localize(isPersian)
                        ?: if (com.ekip.app.data.remote.DemoData.isDemoMode) {
                            (com.ekip.app.data.remote.DemoData.currentUser.bio ?: "").localize(isPersian)
                        } else {
                            ""
                        }
                }
            }

            val createdAt = remember(profileState, fallbackProfile) {
                when (profileState) {
                    is UiState.Success -> profileState.data.createdAt
                    else -> fallbackProfile?.createdAt
                }
            }

            val avatarUrl = remember(profileState, fallbackProfile) {
                when (profileState) {
                    is UiState.Success -> profileState.data.avatarUrl
                    else -> fallbackProfile?.avatarUrl
                }
            }

            val avatarLetter = remember(profileState, fallbackProfile) {
                when (profileState) {
                    is UiState.Success -> profileState.data.avatarLetter
                    else -> fallbackProfile?.avatarLetter
                }
            }

            ProfileView(
                isPersian = isPersian,
                userName = userName,
                userHandle = userHandle,
                userBio = userBio,
                userBioFa = userBio,
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onToggleLanguage = onToggleLanguage,
                onEditProfileClick = {
                    navController.navigate(Screen.EditProfile.route)
                },
                onLogoutClick = { authViewModel.logout() },
                createdAt = createdAt,
                avatarUrl = avatarUrl,
                avatarLetter = avatarLetter,
                userPhotosState = profileVm.userPhotosState,
                likedPhotosState = profileVm.likedPhotosState,
                userGroupsState = profileVm.userGroupsState,
                onPhotoClick = { photoId ->
                    navController.navigate(Screen.PhotoDetail.createRoute(photoId))
                },
                onGroupClick = { groupId ->
                    navController.navigate(Screen.GroupInterior.createRoute(groupId))
                }
            )
        }

        // Edit Profile
        composable(route = Screen.EditProfile.route) {
            EditProfileView(
                isPersian = isPersian,
                currentProfile = null,
                snackbarHostState = snackbarHostState,
                onSave = { _, _, _ -> navController.popBackStack() },
                onBack = { navController.popBackStack() },
                onNavigateToChangeAvatar = { navController.navigate(Screen.EditProfile.route) }
            )
        }

        // Explore
        composable(route = Screen.Explore.route) {
            ExploreView(
                isPersian = isPersian,
                onGroupClick = { groupId ->
                    navController.navigate(Screen.GroupInterior.createRoute(groupId))
                },
                onPhotoClick = { photoId ->
                    navController.navigate(Screen.PhotoDetail.createRoute(photoId))
                },
                onBack = { navController.popBackStack() }
            )
        }

        // Notifications
        composable(route = Screen.Notifications.route) {
            NotificationsView(
                isPersian = isPersian,
                onBack = { navController.popBackStack() },
                onNotificationClick = { entityType, entityId ->
                    if (entityId.isNotBlank()) {
                        when (entityType) {
                            "photo", "comment", "version_created" -> {
                                navController.navigate(Screen.PhotoDetail.createRoute(entityId))
                            }
                            "group" -> {
                                navController.navigate(Screen.GroupInterior.createRoute(entityId))
                            }
                        }
                    }
                }
            )
        }

        // Members
        composable(route = Screen.Members.route) {
            MembersView(
                groupId = "",
                groupName = "",
                isPersian = isPersian,
                onBack = { navController.popBackStack() },
                maxMembers = 50
            )
        }

        // Group Settings
        composable(
            route = Screen.GroupSettings.ROUTE,
            arguments = listOf(navArgument("groupId") { type = NavType.StringType })
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: return@composable
            GroupSettingsView(
                groupId = groupId,
                isPersian = isPersian,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
