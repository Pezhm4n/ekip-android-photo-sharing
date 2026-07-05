package com.ekip.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.doubleOrNull

// ─── Profile ─────────────────────────────────────────────────────────────────

@Serializable
data class UserProfile(
    val id: String = "",
    @SerialName("display_name")
    val displayName: String = "",
    val username: String = "",
    val email: String = "",
    val bio: String? = null,
    @SerialName("avatar_url")
    val avatarUrl: String? = null,
    @SerialName("avatar_letter")
    val avatarLetter: String? = "",
    @SerialName("avatar_color")
    val avatarColor: Int? = null,
    @SerialName("language_pref")
    val languagePref: String = "en",
    @SerialName("fcm_token")
    val fcmToken: String? = null,
    @SerialName("username_changed_at")
    val usernameChangedAt: String? = null,
    @SerialName("created_at")
    val createdAt: String = "",
    @SerialName("updated_at")
    val updatedAt: String = ""
)

// ─── Group ────────────────────────────────────────────────────────────────────

@Serializable
data class Group(
    val id: String = "",
    val name: String = "",
    val description: String? = "",
    @SerialName("cover_url")
    val coverUrl: String? = null,
    @SerialName("is_public")
    val isPublic: Boolean = false,
    @SerialName("group_code")
    val groupCode: String? = null,
    @SerialName("creator_id")
    val creatorId: String = "",
    @SerialName("member_count")
    val memberCount: Int = 1,
    @SerialName("photo_count")
    val photoCount: Int = 0,
    @SerialName("created_at")
    val createdAt: String = "",
    @SerialName("updated_at")
    val updatedAt: String = ""
)

// ─── Album ────────────────────────────────────────────────────────────────────

@Serializable
data class Album(
    @SerialName("id")
    val id: String = "",
    @SerialName("group_id")
    val groupId: String = "",
    @SerialName("title")
    val title: String = "",
    val description: String? = "",
    @SerialName("cover_url")
    val coverUrl: String? = null,
    @SerialName("photo_count")
    val photoCount: Int = 0,
    @SerialName("is_default")
    val isDefault: Boolean = false,
    @SerialName("created_at")
    val createdAt: String = "",
    @SerialName("updated_at")
    val updatedAt: String = ""
)

// ─── Photo ────────────────────────────────────────────────────────────────────

@Serializable
data class Photo(
    val id: String = "",
    @SerialName("album_id")
    val albumId: String = "",
    @SerialName("group_id")
    val groupId: String = "",
    @SerialName("uploaded_by")
    val uploadedBy: String = "",
    @SerialName("storage_path")
    val storagePath: String = "",
    val url: String? = null,
    val caption: String = "",
    @SerialName("like_count")
    val likeCount: Int = 0,
    val width: Int? = null,
    val height: Int? = null,
    @SerialName("visibility_mode")
    val visibilityMode: String = "all_members", // "all_members", "select_members", "only_me"
    @SerialName("active_version_id")
    val activeVersionId: String? = null,
    @SerialName("parent_id")
    val parentId: String? = null,
    @SerialName("edit_metadata")
    val editMetadata: JsonObject? = null,
    @SerialName("created_at")
    val createdAt: String = ""
)

// ─── Comment ──────────────────────────────────────────────────────────────────

@Serializable
data class Comment(
    val id: String = "",
    @SerialName("photo_id")
    val photoId: String = "",
    @SerialName("user_id")
    val userId: String = "",
    @SerialName("display_name")
    val displayName: String = "",
    @SerialName("avatar_url")
    val avatarUrl: String? = null,
    val content: String = "",
    @SerialName("created_at")
    val createdAt: String = ""
)

// ─── Notification ─────────────────────────────────────────────────────────────

@Serializable
data class Notification(
    val id: String = "",
    @SerialName("user_id")
    val userId: String = "",
    @SerialName("actor_id")
    val actorId: String = "",
    @SerialName("actor_name")
    val actorName: String = "",
    @SerialName("actor_avatar_url")
    val actorAvatarUrl: String? = null,
    val type: String = "", // "like", "comment", "member_joined", "new_photo"
    @SerialName("reference_id")
    val referenceId: String? = null,
    val message: String = "",
    val read: Boolean = false,
    @SerialName("created_at")
    val createdAt: String = ""
)

// ─── New EkipNotification (from DB schema) ────────────────────────────────────

@Serializable
data class EkipNotification(
    @SerialName("id") val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("type") val type: String, // like, comment, photo_tag, group_join, join_request, photo_upload, version_created
    @SerialName("entity_type") val entityType: String, // photo, group, comment
    @SerialName("entity_id") val entityId: String,
    @SerialName("body") val body: String,
    @SerialName("read_at") val readAt: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("actor_id") val actorId: String? = null,
    @SerialName("actor_name") val actorName: String? = null,
    @SerialName("actor_avatar") val actorAvatar: String? = null
)

// ─── GroupMember ──────────────────────────────────────────────────────────────

@Serializable
data class GroupMember(
    val id: String = "",
    @SerialName("group_id")
    val groupId: String = "",
    @SerialName("user_id")
    val userId: String = "",
    @SerialName("display_name")
    val displayName: String = "",
    val username: String = "",
    @SerialName("avatar_url")
    val avatarUrl: String? = null,
    @SerialName("avatar_letter")
    val avatarLetter: String? = "",
    @SerialName("avatar_color")
    val avatarColor: Int? = null,
    val role: String = "member", // "admin", "creator", or "member"
    val status: String = "active", // "active" or "pending_approval"
    @SerialName("can_invite")
    val canInvite: Boolean = false,
    @SerialName("can_create_albums")
    val canCreateAlbums: Boolean = false,
    @SerialName("can_delete_others")
    val canDeleteOthers: Boolean = false,
    @SerialName("joined_at")
    val joinedAt: String = ""
)

// ─── GroupInvite ──────────────────────────────────────────────────────────────

@Serializable
data class GroupInvite(
    @SerialName("id") val id: String,
    @SerialName("group_id") val groupId: String,
    @SerialName("token") val token: String,
    @SerialName("created_by") val createdBy: String,
    @SerialName("max_uses") val maxUses: Int? = null,
    @SerialName("uses_count") val usesCount: Int = 0,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("created_at") val createdAt: String
)

// ─── PhotoTag ─────────────────────────────────────────────────────────────────

@Serializable
data class PhotoTag(
    @SerialName("photo_id") val photoId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("tagged_by") val taggedBy: String,
    @SerialName("created_at") val createdAt: String
)

// ─── ExploreGroup ──────────────────────────────────────────────────────────

@Serializable
data class ExploreGroup(
    @SerialName("group_id") val id: String = "",
    val name: String = "",
    val description: String = "",
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("member_count") val memberCount: Int = 0,
    @SerialName("popularity_score") val popularityScore: Double = 0.0,
    val category: String = "",
    @SerialName("created_at") val createdAt: String = "",
    val isPublic: Boolean = true,
    val creatorId: String = "",
    val ownerDisplayName: String? = null,
    val ownerAvatarUrl: String? = null
)

// ─── PhotoWithCoordinates ──────────────────────────────────────────────────

data class PhotoWithCoordinates(
    val id: String,
    val albumId: String,
    val groupId: String,
    val storagePath: String,
    val url: String?,
    val caption: String,
    val latitude: Double,
    val longitude: Double,
    val uploadedBy: String,
    val uploaderDisplayName: String?,
    val uploaderAvatarUrl: String?,
    val likeCount: Int,
    val createdAt: String
)

// ─── SearchResult ──────────────────────────────────────────────────────────

sealed class SearchResult {
    data class GroupResult(
        val id: String,
        val name: String,
        val description: String,
        val coverUrl: String?,
        val memberCount: Int,
        val isPublic: Boolean
    ) : SearchResult()

    data class ProfileResult(
        val id: String,
        val username: String,
        val displayName: String,
        val avatarUrl: String?,
        val bio: String?
    ) : SearchResult()
}

// ─── Photo Extensions ──────────────────────────────────────────────────────

/**
 * Extract latitude/longitude from a photo's editMetadata JSONB field.
 * Returns null if no metadata exists or coordinates are invalid.
 */
fun Photo.extractCoordinates(): Pair<Double, Double>? {
    val meta = editMetadata ?: return null
    val lat = meta["latitude"]?.jsonPrimitive?.doubleOrNull ?: return null
    val lon = meta["longitude"]?.jsonPrimitive?.doubleOrNull ?: return null
    return Pair(lat, lon)
}
