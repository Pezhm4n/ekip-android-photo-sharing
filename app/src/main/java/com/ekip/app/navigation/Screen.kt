package com.ekip.app.navigation

sealed class Screen(val route: String) {
    data object Onboarding : Screen("onboarding")
    data object Splash : Screen("splash")
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object Home : Screen("home")
    data class GroupInterior(val groupId: String) : Screen("group/{groupId}") {
        companion object {
            const val ROUTE = "group/{groupId}"
            fun createRoute(groupId: String) = "group/$groupId"
        }
    }
    data class Album(val groupId: String, val albumId: String) : Screen("album/{groupId}/{albumId}") {
        companion object {
            const val ROUTE = "album/{groupId}/{albumId}"
            fun createRoute(groupId: String, albumId: String) = "album/$groupId/$albumId"
        }
    }
    data class PhotoDetail(val photoId: String) : Screen("photo/{photoId}") {
        companion object {
            const val ROUTE = "photo/{photoId}"
            fun createRoute(photoId: String) = "photo/$photoId"
        }
    }
    data class PhotoVersions(val photoId: String) : Screen("photo_versions/{photoId}") {
        companion object {
            const val ROUTE = "photo_versions/{photoId}"
            fun createRoute(photoId: String) = "photo_versions/$photoId"
        }
    }
    data object Profile : Screen("profile")
    data object EditProfile : Screen("edit_profile")
    data object Explore : Screen("explore")
    data object Notifications : Screen("notifications")
    data object Members : Screen("members")
    data class Upload(val groupId: String, val albumId: String) : Screen("upload/{groupId}/{albumId}") {
        companion object {
            const val ROUTE = "upload/{groupId}/{albumId}"
            fun createRoute(groupId: String, albumId: String) = "upload/$groupId/$albumId"
        }
    }
    data class GroupSettings(val groupId: String) : Screen("group_settings/{groupId}") {
        companion object {
            const val ROUTE = "group_settings/{groupId}"
            fun createRoute(groupId: String) = "group_settings/$groupId"
        }
    }
}
