package com.ekip.app.localization

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import android.content.res.Configuration
import java.util.Locale
import com.ekip.app.R

@Composable
fun localizedString(id: Int, isPersian: Boolean): String {
    val context = LocalContext.current
    val locale = if (isPersian) Locale("fa") else Locale("en")
    val config = Configuration(context.resources.configuration).apply {
        setLocale(locale)
    }
    val localizedContext = context.createConfigurationContext(config)
    return localizedContext.resources.getString(id)
}

@Composable
fun localizedString(id: Int, isPersian: Boolean, vararg formatArgs: Any): String {
    val context = LocalContext.current
    val locale = if (isPersian) Locale("fa") else Locale("en")
    val config = Configuration(context.resources.configuration).apply {
        setLocale(locale)
    }
    val localizedContext = context.createConfigurationContext(config)
    return localizedContext.resources.getString(id, *formatArgs)
}

class ResourceTrans(val resId: Int) {
    @Composable
    fun get(isFa: Boolean): String = localizedString(resId, isFa)
    
    @Composable
    fun get(isFa: Boolean, vararg formatArgs: Any): String = localizedString(resId, isFa, *formatArgs)
}

object Strings {
    val onboardingTitle = ResourceTrans(R.string.onboarding_title)
    val onboardingSubtitle = ResourceTrans(R.string.onboarding_subtitle)
    val onboardingButton = ResourceTrans(R.string.onboarding_button)
    
    val home = ResourceTrans(R.string.home)
    val explore = ResourceTrans(R.string.explore)
    val notifications = ResourceTrans(R.string.notifications)
    val profile = ResourceTrans(R.string.profile)
    
    val myGroups = ResourceTrans(R.string.my_groups)
    val searchPlaceholder = ResourceTrans(R.string.search_placeholder)
    val createGroupBtn = ResourceTrans(R.string.create_group_btn)
    val createGroupDesc = ResourceTrans(R.string.create_group_desc)
    val scanQR = ResourceTrans(R.string.scan_qr)
    val scanQRDesc = ResourceTrans(R.string.scan_qr_desc)
    val inviteFriends = ResourceTrans(R.string.invite_friends)
    val inviteFriendsDesc = ResourceTrans(R.string.invite_friends_desc)
    val uploadPhotos = ResourceTrans(R.string.upload_photos)
    val uploadPhotosDesc = ResourceTrans(R.string.upload_photos_desc)
    val cancel = ResourceTrans(R.string.cancel)
    val emptyGroups = ResourceTrans(R.string.empty_groups)
    
    val members = ResourceTrans(R.string.members)
    val albums = ResourceTrans(R.string.albums)
    val activeNow = ResourceTrans(R.string.active_now)
    val createAlbum = ResourceTrans(R.string.create_album)
    val createAlbumDesc = ResourceTrans(R.string.create_album_desc)
    val enterAlbumName = ResourceTrans(R.string.enter_album_name)
    val groupSettings = ResourceTrans(R.string.group_settings)
    val done = ResourceTrans(R.string.done)
    
    val groupName = ResourceTrans(R.string.group_name)
    val enterGroupName = ResourceTrans(R.string.enter_group_name)
    val privacyTitle = ResourceTrans(R.string.privacy_title)
    val publicAccess = ResourceTrans(R.string.public_access)
    val publicAccessDesc = ResourceTrans(R.string.public_access_desc)
    val privateAccessDesc = ResourceTrans(R.string.private_access_desc)
    val public = ResourceTrans(R.string.public_badge)
    val private = ResourceTrans(R.string.private_badge)
    val maxMembers = ResourceTrans(R.string.max_members)
    val maxSpots = ResourceTrans(R.string.max_spots)
    val dangerZone = ResourceTrans(R.string.danger_zone)
    val dangerZoneDesc = ResourceTrans(R.string.danger_zone_desc)
    val deleteGroup = ResourceTrans(R.string.delete_group)
    
    val comments = ResourceTrans(R.string.comments)
    val commentsTitle = ResourceTrans(R.string.comments_title)
    val addCommentPlaceholder = ResourceTrans(R.string.add_comment_placeholder)
    val sendComment = ResourceTrans(R.string.send_comment)
    val collaborativeEdit = ResourceTrans(R.string.collaborative_edit)
    val collaborativeEditDesc = ResourceTrans(R.string.collaborative_edit_desc)
    val viewVersions = ResourceTrans(R.string.view_versions)
    
    val versionHistory = ResourceTrans(R.string.version_history)
    val restoreVersion = ResourceTrans(R.string.restore_version)
    val original = ResourceTrans(R.string.original)
    val cropped = ResourceTrans(R.string.cropped)
    val bwFilter = ResourceTrans(R.string.bw_filter)
    
    val featuredGroups = ResourceTrans(R.string.featured_groups)
    val join = ResourceTrans(R.string.join)
    val joined = ResourceTrans(R.string.joined)
    
    val myProfile = ResourceTrans(R.string.my_profile)
    val editProfileDetails = ResourceTrans(R.string.edit_profile_details)
    val logoutAccount = ResourceTrans(R.string.logout_account)
    val systemSettings = ResourceTrans(R.string.system_settings)
    val darkTheme = ResourceTrans(R.string.dark_theme)
    val activeLanguage = ResourceTrans(R.string.active_language)
    val on = ResourceTrans(R.string.on_label)
    val off = ResourceTrans(R.string.off_label)
    val farsi = ResourceTrans(R.string.farsi)
    val english = ResourceTrans(R.string.english)
    val editProfileTitle = ResourceTrans(R.string.edit_profile_title)
    val enterName = ResourceTrans(R.string.enter_name)
    val enterHandle = ResourceTrans(R.string.enter_handle)
    val enterBio = ResourceTrans(R.string.enter_bio)
    
    val today = ResourceTrans(R.string.today)
    val markRead = ResourceTrans(R.string.mark_read)
    val newCount = ResourceTrans(R.string.new_count)
    val allCaughtUp = ResourceTrans(R.string.all_caught_up)
    
    val selectAlbum = ResourceTrans(R.string.select_album)
    val chooseAlbumToUpload = ResourceTrans(R.string.choose_album_to_upload)
    val uploadConfirm = ResourceTrans(R.string.upload_confirm)
    val selectGroupMembers = ResourceTrans(R.string.select_group_members)
    val selectGroupMembersDesc = ResourceTrans(R.string.select_group_members_desc)
    val confirmMembers = ResourceTrans(R.string.confirm_members)
}
