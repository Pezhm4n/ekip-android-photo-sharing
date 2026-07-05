package com.ekip.app.data.remote

import com.ekip.app.data.model.Comment
import com.ekip.app.data.model.Photo
import com.ekip.app.data.model.PhotoWithCoordinates
import com.ekip.app.util.EkipError
import com.ekip.app.util.mapSupabaseException
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.FilterOperator
import io.github.jan.supabase.realtime.RealtimePostgresChangeAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PhotoRepository @Inject constructor(
    private val supabaseClient: io.github.jan.supabase.SupabaseClient = SupabaseClientProvider.client
) {

    /**
     * Upload raw bytes to Supabase Storage and return the public URL.
     */
    suspend fun uploadPhoto(bytes: ByteArray, storagePath: String): Result<String> = runCatching {
        supabaseClient.storage["photos"].upload(
            path = storagePath,
            data = bytes
        )
        getPhotoUrl(storagePath)
    }

    /**
     * Insert a photo record into the photos table with visibility options.
     */
    suspend fun insertPhoto(
        albumId: String,
        groupId: String,
        storagePath: String,
        caption: String?,
        uploadedBy: String,
        visibilityMode: String = "all_members",
        photoId: String? = null
    ): Result<Photo> = runCatching {
        val json = buildJsonObject {
            if (photoId != null) put("id", photoId)
            put("album_id", albumId)
            put("group_id", groupId)
            put("storage_path", storagePath)
            put("uploader_id", uploadedBy)
            put("caption", caption ?: "")
            put("like_count", 0)
            put("visibility_mode", visibilityMode)
        }

        supabaseClient.postgrest["photos"].insert(json) {
            select()
        }.decodeSingle<Photo>()
    }

    /**
     * Fetch photos for an album with pagination and sort order.
     * Queries from v_photo_feed view which includes display_path, version_count, like_count, comment_count.
     */
    suspend fun getPhotos(
        albumId: String,
        sortOrder: String = "newest",
        page: Int = 0,
        limit: Int = 30
    ): Result<List<Photo>> = runCatching {
        val orderDirection = if (sortOrder == "oldest") Order.ASCENDING else Order.DESCENDING

        val offset = page * limit

        supabaseClient.postgrest["v_photo_feed"]
            .select {
                filter { eq("album_id" to albumId) }
                order("created_at" to orderDirection)
                range(offset..(offset + limit - 1))
            }
            .decodeList<Photo>()
            .map { photo ->
                val url = try {
                    getPhotoUrl(photo.storagePath)
                } catch (_: Exception) {
                    null
                }
                photo.copy(url = url)
            }
    }

    /**
     * Delete a photo record and its storage file.
     */
    suspend fun deletePhoto(photoId: String): Result<Unit> = runCatching {
        // Get the photo to find its storage path
        val photo = supabaseClient.postgrest["photos"]
            .select {
                filter { eq("id" to photoId) }
            }
            .decodeSingle<Photo>()

        // Delete from storage
        supabaseClient.storage["photos"].delete(photo.storagePath)

        // Delete from database
        supabaseClient.postgrest["photos"]
            .delete {
                filter { eq("id" to photoId) }
            }
    }

    /**
     * Toggle like on a photo. Returns the new liked state (true = liked).
     */
    suspend fun toggleLike(photoId: String, userId: String): Result<Boolean> = runCatching {
        // Check if like already exists
        val existingLikes = supabaseClient.postgrest["likes"]
            .select {
                filter {
                    and {
                        eq("photo_id" to photoId)
                        eq("user_id" to userId)
                    }
                }
            }
            .decodeList<LikeRecord>()

        if (existingLikes.isNotEmpty()) {
            // Unlike: remove the like record
            supabaseClient.postgrest["likes"]
                .delete {
                    filter {
                        and {
                            eq("photo_id" to photoId)
                            eq("user_id" to userId)
                        }
                    }
                }

            // Decrement like count
            val photo = supabaseClient.postgrest["photos"]
                .select { filter { eq("id" to photoId) } }
                .decodeSingle<Photo>()

            supabaseClient.postgrest["photos"].update({
                buildJsonObject { put("like_count", (photo.likeCount - 1).coerceAtLeast(0)) }
            }) {
                filter { eq("id" to photoId) }
            }

            false // now unliked
        } else {
            // Like: add a like record
            val likeJson = buildJsonObject {
                put("photo_id", photoId)
                put("user_id", userId)
            }
            supabaseClient.postgrest["likes"].insert(likeJson)

            // Increment like count
            val photo = supabaseClient.postgrest["photos"]
                .select { filter { eq("id" to photoId) } }
                .decodeSingle<Photo>()

            supabaseClient.postgrest["photos"].update({
                buildJsonObject { put("like_count", photo.likeCount + 1) }
            }) {
                filter { eq("id" to photoId) }
            }

            true // now liked
        }
    }

    /**
     * Check if the currently authenticated user has liked a photo.
     */
    suspend fun isLiked(photoId: String): Boolean {
        val userId = supabaseClient.auth.currentUserOrNull()?.id
            ?: return false

        return supabaseClient.postgrest["likes"]
            .select {
                filter {
                    and {
                        eq("photo_id" to photoId)
                        eq("user_id" to userId)
                    }
                }
            }
            .decodeList<LikeRecord>()
            .isNotEmpty()
    }

    /**
     * Like a photo. Inserts a like record.
     */
    suspend fun likePhoto(photoId: String): Result<Unit> = runCatching {
        val userId = supabaseClient.auth.currentUserOrNull()?.id
            ?: throw Exception("Not authenticated")

        supabaseClient.postgrest["likes"].insert(
            buildJsonObject {
                put("photo_id", photoId)
                put("user_id", userId)
            }
        )
    }

    /**
     * Unlike a photo. Deletes the like record.
     */
    suspend fun unlikePhoto(photoId: String): Result<Unit> = runCatching {
        val userId = supabaseClient.auth.currentUserOrNull()?.id
            ?: throw Exception("Not authenticated")

        supabaseClient.postgrest["likes"].delete {
            filter {
                and {
                    eq("photo_id" to photoId)
                    eq("user_id" to userId)
                }
            }
        }
    }

    /**
     * Get a signed URL for a photo from the private photos bucket.
     * Signed URLs expire after 1 hour (3600 seconds).
     */
    suspend fun getPhotoUrl(storagePath: String): String {
        return supabaseClient.storage["photos"]
            .createSignedUrl(path = storagePath, expiresIn = 3600L)
    }

    /**
     * Fetch photos from v_photo_feed view with pagination and sort order.
     */
    suspend fun fetchPhotoFeed(albumId: String, sortOrder: String = "newest", page: Int = 0, limit: Int = 30): Result<List<Photo>> = runCatching {
        val orderDir = if (sortOrder == "newest") Order.DESCENDING else Order.ASCENDING
        val offset = page * limit

        supabaseClient.postgrest["v_photo_feed"]
            .select {
                filter { eq("album_id" to albumId) }
                order("created_at" to orderDir)
                range(offset..(offset + limit - 1))
            }
            .decodeList<Photo>()
            .map { photo ->
                val url = try {
                    getPhotoUrl(photo.storagePath)
                } catch (_: Exception) {
                    null
                }
                photo.copy(url = url)
            }
    }

    /**
     * Observe comments for a photo in realtime via Supabase Realtime.
     * First emits existing comments, then streams new ones as they arrive.
     */
    fun observeComments(photoId: String): Flow<List<Comment>> = channelFlow {
        val channel = supabaseClient.realtime.channel("comments:$photoId")

        // Load existing comments first
        try {
            val existing = supabaseClient.postgrest["comments"].select {
                filter { eq("photo_id" to photoId) }
                order("created_at" to Order.ASCENDING)
            }.decodeList<Comment>()
            send(existing)
        } catch (_: Exception) {
            send(emptyList())
        }

        // Set up realtime listener
        val changeFlow = channel.postgresChangeFlow<RealtimePostgresChangeAction>(schema = "public") {
            table = "comments"
            filter("photo_id", FilterOperator.EQ, photoId)
        }

        // Subscribe BEFORE collecting
        channel.subscribe()

        try {
            changeFlow.collect { _ ->
                // Re-fetch all comments on any change
                val current = supabaseClient.postgrest["comments"].select {
                    filter { eq("photo_id" to photoId) }
                    order("created_at" to Order.ASCENDING)
                }.decodeList<Comment>()
                send(current)
            }
        } catch (_: Exception) {
            // Realtime not available — just silently degrade to polling
        }

        // Cleanup
        awaitClose {
            runCatching {
                supabaseClient.realtime.removeChannel(channel)
            }
        }
    }

    /**
     * Add a comment to a photo. Handles comment depth constraint (23514).
     */
    suspend fun addComment(photoId: String, userId: String, text: String, parentId: String? = null): Result<Comment> = runCatching {
        try {
            supabaseClient.postgrest["comments"].insert(
                buildJsonObject {
                    put("photo_id", photoId)
                    put("user_id", userId)
                    put("text", text)
                    if (parentId != null) put("parent_id", parentId)
                }
            )
            // Fetch the inserted comment
            supabaseClient.postgrest["comments"].select {
                filter {
                    and {
                        eq("photo_id" to photoId)
                        eq("user_id" to userId)
                    }
                }
                order("created_at" to Order.DESCENDING)
                limit(1)
            }.decodeSingle<Comment>()
        } catch (e: Exception) {
            if (e.message?.contains("23514") == true) {
                throw Exception("Cannot reply to a reply. Comments only support one level of nesting.")
            }
            throw e
        }
    }

    // ──────────────────────────────────────────────
    // Versioning, Tagging & Ownership methods
    // ──────────────────────────────────────────────

    /**
     * Fork a photo — create a new version (child) linked to a parent.
     * Used when a user edits a photo and saves as a new version.
     */
    suspend fun forkPhoto(parentPhotoId: String, editedStoragePath: String, editMetadata: JsonObject): Result<Photo> = runCatching {
        val newId = java.util.UUID.randomUUID().toString()
        val parent = supabaseClient.postgrest["photos"].select { eq("id", parentPhotoId) }.decodeList<Map<String, String>>().firstOrNull()
            ?: throw Exception("Original photo not found")

        supabaseClient.postgrest["photos"].insert(buildJsonObject {
            put("id", newId)
            put("album_id", parent["album_id"] ?: "")
            put("group_id", parent["group_id"] ?: "")
            put("storage_path", editedStoragePath)
            put("uploaded_by", supabaseClient.auth.currentUserOrNull()?.id ?: "")
            put("parent_id", parentPhotoId)
            put("visibility_mode", parent["visibility_mode"] ?: "all_members")
            put("edit_metadata", editMetadata.toString())
        })
        supabaseClient.postgrest["photos"].select { eq("id", newId) }.decodeSingle<Photo>()
    }

    /**
     * Set the active version for a photo. If versionId is null, restores the original.
     * Calls the RPC set_active_version which updates the photo's active_version_id.
     */
    suspend fun setActiveVersion(photoId: String, versionId: String?): Result<Unit> = runCatching {
        supabaseClient.postgrest.rpc("set_active_version", buildJsonObject {
            put("p_photo_id", photoId)
            put("p_version_id", versionId)
        })
    }

    /**
     * Tag a user in a photo. Inserts into photo_tags table.
     * Handles RLS violations (42501) and permission errors (P0001).
     */
    suspend fun tagUserInPhoto(photoId: String, targetUserId: String): Result<Unit> = runCatching {
        try {
            supabaseClient.postgrest["photo_tags"].insert(buildJsonObject {
                put("photo_id", photoId)
                put("user_id", targetUserId)
                put("tagged_by", supabaseClient.auth.currentUserOrNull()?.id ?: "")
            })
        } catch (e: Exception) {
            if (e.message?.contains("42501") == true) {
                throw Exception("Cannot tag this user: the photo's visibility settings prevent it")
            }
            if (e.message?.contains("P0001") == true) {
                throw Exception("Permission denied: you cannot tag users in this photo")
            }
            throw e
        }
    }

    /**
     * Get all versions (child photos) for a given photo, ordered by newest first.
     * Queries from v_photo_feed view filtered by parent_id.
     */
    suspend fun getPhotoVersions(photoId: String): Result<List<Photo>> = runCatching {
        supabaseClient.postgrest["v_photo_feed"].select {
            eq("parent_id", photoId)
            order("created_at", Order.DESCENDING)
        }.decodeList<Photo>()
    }

    /**
     * Get the list of user IDs who can see a photo when visibility_mode is "select_members".
     * Queries the photo_visibility table.
     */
    suspend fun getPhotoVisibilityMembers(photoId: String): Result<List<String>> = runCatching {
        supabaseClient.postgrest["photo_visibility"].select { eq("photo_id", photoId) }
            .decodeList<Map<String, String>>().map { it["user_id"] ?: "" }
    }

    // ── Location ──────────────────────────────────────────────────────────────────────

    /**
     * Fetch all photos from an album that have embedded GPS coordinates in their edit_metadata.
     * Parses editMetadata as JSON and extracts latitude/longitude.
     * Returns an empty list (not an error) if no location photos are found.
     */
    suspend fun fetchPhotosWithLocation(albumId: String): Result<List<PhotoWithCoordinates>> = runCatching {
        val allPhotos = supabaseClient.postgrest["photos"]
            .select {
                filter { eq("album_id" to albumId) }
            }
            .decodeList<Photo>()

        allPhotos.mapNotNull { photo ->
            val metadata = photo.editMetadata ?: return@mapNotNull null
            val lat = metadata["latitude"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val lng = metadata["longitude"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null

            PhotoWithCoordinates(
                id = photo.id,
                albumId = photo.albumId,
                groupId = photo.groupId,
                storagePath = photo.storagePath,
                url = photo.url,
                caption = photo.caption,
                latitude = lat,
                longitude = lng,
                uploadedBy = photo.uploadedBy,
                uploaderDisplayName = null,
                uploaderAvatarUrl = null,
                likeCount = photo.likeCount,
                createdAt = photo.createdAt
            )
        }
    }

    /**
     * Set visibility for a specific user on a photo (select_members mode).
     */
    suspend fun setPhotoVisibility(photoId: String, userId: String): Result<Unit> = runCatching {
        supabaseClient.postgrest["photo_visibility"].insert(
            buildJsonObject {
                put("photo_id", photoId)
                put("user_id", userId)
            }
        )
    }

    @kotlinx.serialization.Serializable
    private data class LikeRecord(
        val id: String = "",
        @kotlinx.serialization.SerialName("photo_id") val photoId: String = "",
        @kotlinx.serialization.SerialName("user_id") val userId: String = ""
    )
}
