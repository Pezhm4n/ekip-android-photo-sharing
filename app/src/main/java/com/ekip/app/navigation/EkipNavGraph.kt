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
import com.ekip.app.ui.screens.ProfileView
import com.ekip.app.ui.screens.RegisterView
import com.ekip.app.ui.screens.UploadView
import com.ekip.app.ui.viewmodels.AuthViewModel

private const val NAV_ANIM_DURATION = 320

@Composable
fun EkipNavGraph(
    navController: NavHostController,
    startDestination: String,
    snackbarHostState: SnackbarHostState,
    authViewModel: AuthViewModel,
    isPersian: Boolean,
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
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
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
            HomeView(
                isPersian = isPersian,
                onCreateGroup = { /* Group creation is handled via dialog in HomeScreen */ },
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
            arguments = listOf(navArgument("groupId") { type = NavType.StringType }),
            deepLinks = listOf(navDeepLink { uriPattern = "ekip://join/{token}" })
        ) { backStackEntry ->
            val groupId = backStackEntry.arguments?.getString("groupId") ?: return@composable
            GroupInteriorView(
                groupId = groupId,
                isPersian = isPersian,
                onBack = { navController.popBackStack() },
                onAlbumClick = { albumId ->
                    navController.navigate(Screen.Album.createRoute(groupId, albumId))
                },
                onCreateAlbum = { /* CreateAlbumDialog shown via state in GroupInteriorScreen */ },
                onMemberClick = { memberId ->
                    navController.navigate(Screen.Members.route)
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
            ProfileView(
                isPersian = isPersian,
                userName = "User",
                userHandle = "@user",
                userBio = "",
                userBioFa = "",
                isDarkTheme = false,
                onToggleTheme = { /* Theme toggle — planned for next release */ },
                onToggleLanguage = { /* Language toggle — planned for next release */ },
                onEditProfileClick = {
                    navController.navigate(Screen.EditProfile.route)
                },
                onLogoutClick = { authViewModel.logout() }
            )
        }

        // Edit Profile
        composable(route = Screen.EditProfile.route) {
            EditProfileView(
                isPersian = isPersian,
                currentProfile = null,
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
                onBack = { navController.popBackStack() }
            )
        }

        // Notifications
        composable(route = Screen.Notifications.route) {
            NotificationsView(
                isPersian = isPersian,
                onBack = { navController.popBackStack() },
                onNotificationClick = { relatedId ->
                    if (relatedId.isNotBlank()) {
                        navController.navigate(Screen.PhotoDetail.createRoute(relatedId))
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
                onBack = { navController.popBackStack() },
                isPrivate = true,
                currentMembers = 0,
                onInvite = { /* Invite dialog handled in GroupSettingsScreen */ }
            )
        }
    }
}
