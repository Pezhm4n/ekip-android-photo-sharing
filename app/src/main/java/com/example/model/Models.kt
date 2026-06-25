package com.example.model

data class GroupItem(
    val id: Int,
    val nameEn: String,
    val nameFa: String,
    val imgUrl: String,
    val tag: String,
    val updateEn: String,
    val updateFa: String,
    var isPublic: Boolean = false,
    var currentMembers: Int = 7,
    var maxMembers: Int = 50,
    var descriptionEn: String = "Shared group for team members.",
    var descriptionFa: String = "گروه مشترک برای اعضای تیم."
)

data class AlbumItem(
    val id: Int,
    val nameEn: String,
    val nameFa: String,
    val count: Int,
    val dateEn: String,
    val dateFa: String,
    val coverImg: String = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=300"
)

data class CommentItem(
    val id: Int,
    val sender: String,
    val senderFa: String,
    val textEn: String,
    val textFa: String,
    val avatarLetter: String = "U"
)

enum class Screen {
    Onboarding, Login, Register, Home, GroupInterior, AlbumGrid, PhotoDetail, Upload, Members, Explore, Notifications, Profile, GroupSettings, PhotoVersions
}

enum class SheetType {
    CreateGroup, Visibility, SelectMembers, QuickActions, EditPhoto
}
