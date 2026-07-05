package com.ekip.app.data.remote

import com.ekip.app.data.model.Comment
import com.ekip.app.data.model.Photo
import com.ekip.app.data.model.Group
import com.ekip.app.data.model.PhotoWithCoordinates
import com.ekip.app.util.EkipError
import com.ekip.app.util.mapSupabaseException
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlin.time.Duration.Companion.seconds
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class LikeRecord(
    @SerialName("photo_id") val photoId: String,
    @SerialName("user_id") val userId: String
)

@Singleton
class PhotoRepository @Inject constructor() {
    private val supabaseClient: io.github.jan.supabase.SupabaseClient
        get() = SupabaseClientProvider.client

    /**
     * Upload raw bytes to Supabase Storage and return the public URL.
     */
    suspend fun uploadPhoto(bytes: ByteArray, storagePath: String): Result<String> = runCatching {
        if (DemoData.isDemoMode) {
            return@runCatching "https://images.unsplash.com/photo-1544816155-12df9643f363?q=80&w=400"
        }
        try {
            supabaseClient.storage["photos"].upload(
                path = storagePath,
                data = bytes,
                upsert = true
            )
        } catch (e: Exception) {
            val errorMsg = e.message ?: ""
            if (errorMsg.contains("Bucket not found", ignoreCase = true) || errorMsg.contains("not found", ignoreCase = true)) {
                try {
                    supabaseClient.storage.createBucket(id = "photos") {
                        public = true
                    }
                    // Retry upload
                    supabaseClient.storage["photos"].upload(
                        path = storagePath,
                        data = bytes,
                        upsert = true
                    )
                } catch (bucketCreateErr: Exception) {
                    throw Exception("The storage bucket 'photos' was not found in your Supabase project. Please create a public bucket named 'photos' in your Supabase Dashboard -> Storage. Error: ${bucketCreateErr.message}")
                }
            } else {
                throw e
            }
        }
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
        photoId: String? = null,
        width: Int? = null,
        height: Int? = null
    ): Result<Photo> = runCatching {
        if (DemoData.isDemoMode) {
            val photo = Photo(
                id = photoId ?: ("photo-" + System.currentTimeMillis()),
                albumId = albumId,
                groupId = groupId,
                uploadedBy = uploadedBy,
                storagePath = storagePath,
                url = "https://images.unsplash.com/photo-1544816155-12df9643f363?q=80&w=400",
                caption = caption ?: "",
                likeCount = 0,
                width = width,
                height = height,
                visibilityMode = visibilityMode,
                createdAt = "2026-06-28T00:00:00Z"
            )
            DemoData.photos.add(0, photo)
            val albumIdx = DemoData.albums.indexOfFirst { it.id == albumId }
            if (albumIdx != -1) {
                DemoData.albums[albumIdx] = DemoData.albums[albumIdx].copy(
                    photoCount = DemoData.albums[albumIdx].photoCount + 1,
                    coverUrl = photo.url
                )
            }
            return@runCatching photo
        }
        val json = buildJsonObject {
            if (photoId != null) put("id", photoId)
            put("album_id", albumId)
            put("group_id", groupId)
            put("storage_path", storagePath)
            put("uploaded_by", uploadedBy)
            put("caption", caption ?: "")
            put("like_count", 0)
            put("visibility_mode", visibilityMode)
            if (width != null) put("width", width)
            if (height != null) put("height", height)
        }

        supabaseClient.postgrest["photos"].insert(json) {
            select()
        }.decodeSingle<Photo>()
    }

    /**
     * Fetch a single photo by ID, respecting demo mode.
     */
    suspend fun getPhoto(photoId: String): Result<Photo> = runCatching {
        if (DemoData.isDemoMode) {
            return@runCatching DemoData.photos.find { it.id == photoId }
                ?: throw Exception("Photo not found in demo data")
        }
        val photo = supabaseClient.postgrest["photos"]
            .select {
                filter { eq("id", photoId) }
            }
            .decodeSingle<Photo>()
        val url = try {
            getPhotoUrl(photo.storagePath)
        } catch (_: Exception) {
            null
        }
        photo.copy(url = url)
    }

    /**
     * Fetch photos for an album with pagination and sort order.
     * Queries from v_photo_feed view which includes display_path, version_count, like_count, comment_count.
     */
    suspend fun getPhotos(
        albumId: String?,
        groupId: String? = null,
        sortOrder: String = "newest",
        page: Int = 0,
        limit: Int = 30
    ): Result<List<Photo>> = runCatching {
        if (DemoData.isDemoMode) {
            return@runCatching DemoData.photos.filter { 
                (albumId == null || it.albumId == albumId) &&
                (groupId == null || it.groupId == groupId) &&
                (albumId != null || groupId != null || DemoData.groups.firstOrNull { g -> g.id == it.groupId }?.isPublic == true)
            }
        }
        val orderDirection = if (sortOrder == "oldest") Order.ASCENDING else Order.DESCENDING

        val offset = page * limit

        val publicGroupIds: List<String>? = if (albumId.isNullOrBlank() && groupId.isNullOrBlank()) {
            try {
                supabaseClient.postgrest["groups"]
                    .select {
                        filter {
                            eq("is_public", true)
                        }
                    }
                    .decodeList<Group>()
                    .map { it.id }
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }

        supabaseClient.postgrest["v_photo_feed"]
            .select {
                filter {
                    if (!albumId.isNullOrBlank() && albumId != "null") {
                        eq("album_id", albumId)
                    }
                    if (!groupId.isNullOrBlank() && groupId != "null") {
                        eq("group_id", groupId)
                    }
                    if (publicGroupIds != null) {
                        if (publicGroupIds.isNotEmpty()) {
                            isIn("group_id", publicGroupIds)
                        } else {
                            eq("group_id", "00000000-0000-0000-0000-000000000000")
                        }
                    }
                }
                order("created_at", orderDirection)
                range(offset.toLong()..(offset + limit - 1).toLong())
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

    suspend fun getUserPhotos(userId: String): Result<List<Photo>> = runCatching {
        if (DemoData.isDemoMode) {
            return@runCatching DemoData.photos.filter { it.uploadedBy == userId }
        }
        supabaseClient.postgrest["v_photo_feed"]
            .select {
                filter {
                    eq("uploaded_by", userId)
                }
                order("created_at", io.github.jan.supabase.postgrest.query.Order.DESCENDING)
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

    suspend fun getLikedPhotos(userId: String): Result<List<Photo>> = runCatching {
        if (DemoData.isDemoMode) {
            val photoIds = DemoData.likes.filter { it.second == userId }.map { it.first }
            return@runCatching DemoData.photos.filter { it.id in photoIds }
        }
        val likes = supabaseClient.postgrest["likes"]
            .select {
                filter {
                    eq("user_id", userId)
                }
            }
            .decodeList<LikeRecord>()
        
        if (likes.isEmpty()) return@runCatching emptyList()
        val photoIds = likes.map { it.photoId }
        
        supabaseClient.postgrest["v_photo_feed"]
            .select {
                filter {
                    isIn("id", photoIds)
                }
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
        if (DemoData.isDemoMode) {
            val photo = DemoData.photos.firstOrNull { it.id == photoId }
            if (photo != null) {
                DemoData.photos.remove(photo)
                val albumIdx = DemoData.albums.indexOfFirst { it.id == photo.albumId }
                if (albumIdx != -1) {
                    DemoData.albums[albumIdx] = DemoData.albums[albumIdx].copy(
                        photoCount = (DemoData.albums[albumIdx].photoCount - 1).coerceAtLeast(0)
                    )
                }
            }
            return@runCatching Unit
        }
        // Get the photo to find its storage path
        val photo = supabaseClient.postgrest["photos"]
            .select {
                filter { eq("id", photoId) }
            }
            .decodeSingle<Photo>()

        // Delete from storage
        supabaseClient.storage["photos"].delete(photo.storagePath)

        // Delete from database
        supabaseClient.postgrest["photos"]
            .delete {
                filter { eq("id", photoId) }
            }
    }

    /**
     * Update photo details like caption and visibility mode.
     */
    suspend fun updatePhotoDetails(photoId: String, caption: String, visibilityMode: String): Result<Unit> = runCatching {
        if (DemoData.isDemoMode) {
            val idx = DemoData.photos.indexOfFirst { it.id == photoId }
            if (idx != -1) {
                DemoData.photos[idx] = DemoData.photos[idx].copy(
                    caption = caption,
                    visibilityMode = visibilityMode
                )
            }
            return@runCatching Unit
        }
        supabaseClient.postgrest["photos"].update({
            buildJsonObject {
                put("caption", caption)
                put("visibility_mode", visibilityMode)
            }
        }) {
            filter { eq("id", photoId) }
        }
    }

    /**
     * Toggle like on a photo. Returns the new liked state (true = liked).
     */
    suspend fun toggleLike(photoId: String, userId: String): Result<Boolean> = runCatching {
        if (DemoData.isDemoMode) {
            val idx = DemoData.photos.indexOfFirst { it.id == photoId }
            if (idx != -1) {
                val p = DemoData.photos[idx]
                val isCurrentlyLiked = DemoData.likes.any { it.first == photoId && it.second == userId }
                if (isCurrentlyLiked) {
                    DemoData.likes.removeAll { it.first == photoId && it.second == userId }
                    DemoData.photos[idx] = p.copy(likeCount = (p.likeCount - 1).coerceAtLeast(0))
                    return@runCatching false
                } else {
                    DemoData.likes.add(Pair(photoId, userId))
                    DemoData.photos[idx] = p.copy(likeCount = p.likeCount + 1)
                    return@runCatching true
                }
            }
            return@runCatching false
        }
        // Check if like already exists
        val existingLikes = supabaseClient.postgrest["likes"]
            .select {
                filter {
                    and {
                        eq("photo_id", photoId)
                        eq("user_id", userId)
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
                            eq("photo_id", photoId)
                            eq("user_id", userId)
                        }
                    }
                }

            // Decrement like count
            val photo = supabaseClient.postgrest["photos"]
                .select { filter { eq("id", photoId) } }
                .decodeSingle<Photo>()

            supabaseClient.postgrest["photos"].update({
                buildJsonObject { put("like_count", (photo.likeCount - 1).coerceAtLeast(0)) }
            }) {
                filter { eq("id", photoId) }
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
                .select { filter { eq("id", photoId) } }
                .decodeSingle<Photo>()

            supabaseClient.postgrest["photos"].update({
                buildJsonObject { put("like_count", photo.likeCount + 1) }
            }) {
                filter { eq("id", photoId) }
            }

            true // now liked
        }
    }

    /**
     * Check if the currently authenticated user has liked a photo.
     */
    suspend fun isLiked(photoId: String): Boolean {
        if (DemoData.isDemoMode) {
            val uId = supabaseClient.auth.currentUserOrNull()?.id ?: DemoData.currentUser.id
            return DemoData.likes.any { it.first == photoId && it.second == uId }
        }
        val userId = supabaseClient.auth.currentUserOrNull()?.id
            ?: SupabaseClientProvider.activeUserIdInMemory
            ?: return false

        return supabaseClient.postgrest["likes"]
            .select {
                filter {
                    and {
                        eq("photo_id", photoId)
                        eq("user_id", userId)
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
        if (DemoData.isDemoMode) {
            val uId = supabaseClient.auth.currentUserOrNull()?.id ?: DemoData.currentUser.id
            val alreadyLiked = DemoData.likes.any { it.first == photoId && it.second == uId }
            if (!alreadyLiked) {
                DemoData.likes.add(Pair(photoId, uId))
                val idx = DemoData.photos.indexOfFirst { it.id == photoId }
                if (idx != -1) {
                    DemoData.photos[idx] = DemoData.photos[idx].copy(likeCount = DemoData.photos[idx].likeCount + 1)
                }
            }
            return@runCatching Unit
        }
        val userId = supabaseClient.auth.currentUserOrNull()?.id
            ?: SupabaseClientProvider.activeUserIdInMemory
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
        if (DemoData.isDemoMode) {
            val uId = supabaseClient.auth.currentUserOrNull()?.id ?: DemoData.currentUser.id
            DemoData.likes.removeAll { it.first == photoId && it.second == uId }
            val idx = DemoData.photos.indexOfFirst { it.id == photoId }
            if (idx != -1) {
                DemoData.photos[idx] = DemoData.photos[idx].copy(likeCount = (DemoData.photos[idx].likeCount - 1).coerceAtLeast(0))
            }
            return@runCatching Unit
        }
        val userId = supabaseClient.auth.currentUserOrNull()?.id
            ?: SupabaseClientProvider.activeUserIdInMemory
            ?: throw Exception("Not authenticated")

        supabaseClient.postgrest["likes"].delete {
            filter {
                and {
                    eq("photo_id", photoId)
                    eq("user_id", userId)
                }
            }
        }
    }

    /**
     * Get a signed URL for a photo from the private photos bucket.
     * Signed URLs expire after 1 hour (3600 seconds).
     */
    suspend fun getPhotoUrl(storagePath: String): String {
        if (DemoData.isDemoMode) {
            return "https://images.unsplash.com/photo-1544816155-12df9643f363?q=80&w=400"
        }
        return try {
            supabaseClient.storage["photos"].publicUrl(storagePath)
        } catch (_: Exception) {
            supabaseClient.storage["photos"].createSignedUrl(path = storagePath, expiresIn = 3600.seconds)
        }
    }

    /**
     * Fetch photos from v_photo_feed view with pagination and sort order.
     */
    suspend fun fetchPhotoFeed(albumId: String, sortOrder: String = "newest", page: Int = 0, limit: Int = 30): Result<List<Photo>> = runCatching {
        if (DemoData.isDemoMode) {
            return@runCatching DemoData.photos.filter { it.albumId == albumId }
        }
        val orderDir = if (sortOrder == "newest") Order.DESCENDING else Order.ASCENDING
        val offset = page * limit

        supabaseClient.postgrest["v_photo_feed"]
            .select {
                filter {
                    if (!albumId.isNullOrBlank() && albumId != "null") {
                        eq("album_id", albumId)
                    }
                }
                order("created_at", orderDir)
                range(offset.toLong()..(offset + limit - 1).toLong())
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
        if (DemoData.isDemoMode) {
            send(DemoData.comments.filter { it.photoId == photoId })
            awaitClose { }
            return@channelFlow
        }
        val channel = supabaseClient.realtime.channel("comments:$photoId")

        // Load existing comments first
        try {
            val existing = supabaseClient.postgrest["v_comments"].select {
                filter { eq("photo_id", photoId) }
                order("created_at", Order.ASCENDING)
            }.decodeList<Comment>()
            send(existing)
        } catch (_: Exception) {
            send(emptyList())
        }

        // Set up realtime listener
        val changeFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "comments"
            filter = "photo_id=eq.$photoId"
        }

        // Subscribe BEFORE collecting
        channel.subscribe()

        try {
            changeFlow.collect { _ ->
                // Re-fetch all comments on any change
                val current = supabaseClient.postgrest["v_comments"].select {
                    filter { eq("photo_id", photoId) }
                    order("created_at", Order.ASCENDING)
                }.decodeList<Comment>()
                send(current)
            }
        } catch (_: Exception) {
            // Realtime not available — just silently degrade to polling
        }

        // Cleanup
        awaitClose {
            runCatching {
                launch {
                    supabaseClient.realtime.removeChannel(channel)
                }
            }
        }
    }

    /**
     * Add a comment to a photo. Handles comment depth constraint (23514).
     */
    suspend fun addComment(photoId: String, userId: String, text: String, parentId: String? = null): Result<Comment> = runCatching {
        if (DemoData.isDemoMode) {
            val comment = Comment(
                id = "comment-" + System.currentTimeMillis(),
                photoId = photoId,
                userId = userId,
                displayName = DemoData.currentUser.displayName,
                avatarUrl = DemoData.currentUser.avatarUrl,
                content = text,
                createdAt = "2026-06-28T00:00:00Z"
            )
            DemoData.comments.add(comment)
            return@runCatching comment
        }
        try {
            supabaseClient.postgrest["comments"].insert(
                buildJsonObject {
                    put("photo_id", photoId)
                    put("user_id", userId)
                    put("content", text)
                    if (parentId != null) put("parent_id", parentId)
                }
            )
            // Fetch the inserted comment
            supabaseClient.postgrest["v_comments"].select {
                filter {
                    and {
                        eq("photo_id", photoId)
                        eq("user_id", userId)
                    }
                }
                order("created_at", Order.DESCENDING)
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
        if (DemoData.isDemoMode) {
            val id = "photo-" + System.currentTimeMillis()
            val parent = DemoData.photos.firstOrNull { it.id == parentPhotoId }
                ?: throw Exception("Original photo not found")
            val photo = Photo(
                id = id,
                albumId = parent.albumId,
                groupId = parent.groupId,
                uploadedBy = DemoData.currentUser.id,
                storagePath = editedStoragePath,
                url = if (editedStoragePath.startsWith("http")) editedStoragePath else "https://images.unsplash.com/photo-1544816155-12df9643f363?q=80&w=400",
                caption = parent.caption,
                likeCount = 0,
                visibilityMode = parent.visibilityMode,
                activeVersionId = null,
                parentId = parentPhotoId,
                editMetadata = editMetadata,
                createdAt = "2026-06-28T00:00:00Z"
            )
            DemoData.photos.add(0, photo)
            return@runCatching photo
        }
        val newId = java.util.UUID.randomUUID().toString()
        val parent = supabaseClient.postgrest["photos"].select {
            filter { eq("id", parentPhotoId) }
        }.decodeList<Map<String, String>>().firstOrNull()
            ?: throw Exception("Original photo not found")

        supabaseClient.postgrest["photos"].insert(buildJsonObject {
            put("id", newId)
            put("album_id", parent["album_id"] ?: "")
            put("group_id", parent["group_id"] ?: "")
            put("storage_path", editedStoragePath)
            put("uploaded_by", supabaseClient.auth.currentUserOrNull()?.id ?: SupabaseClientProvider.activeUserIdInMemory ?: "")
            put("parent_id", parentPhotoId)
            put("visibility_mode", parent["visibility_mode"] ?: "all_members")
            put("edit_metadata", editMetadata.toString())
        })
        supabaseClient.postgrest["photos"].select {
            filter { eq("id", newId) }
        }.decodeSingle<Photo>()
    }

    /**
     * Set the active version for a photo. If versionId is null, restores the original.
     * Calls the RPC set_active_version which updates the photo's active_version_id.
     */
    suspend fun setActiveVersion(photoId: String, versionId: String?): Result<Unit> = runCatching {
        if (DemoData.isDemoMode) {
            val idx = DemoData.photos.indexOfFirst { it.id == photoId }
            if (idx != -1) {
                DemoData.photos[idx] = DemoData.photos[idx].copy(activeVersionId = versionId)
            }
            return@runCatching Unit
        }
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
        if (DemoData.isDemoMode) return@runCatching Unit
        try {
            supabaseClient.postgrest["photo_tags"].insert(buildJsonObject {
                put("photo_id", photoId)
                put("user_id", targetUserId)
                put("tagged_by", supabaseClient.auth.currentUserOrNull()?.id ?: SupabaseClientProvider.activeUserIdInMemory ?: "")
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
        if (DemoData.isDemoMode) {
            return@runCatching DemoData.photos.filter { it.parentId == photoId }.sortedByDescending { it.createdAt }
        }
        supabaseClient.postgrest["v_photo_feed"].select {
            filter { eq("parent_id", photoId) }
            order("created_at", Order.DESCENDING)
        }.decodeList<Photo>()
    }

    /**
     * Get the list of user IDs who can see a photo when visibility_mode is "select_members".
     * Queries the photo_visibility table.
     */
    suspend fun getPhotoVisibilityMembers(photoId: String): Result<List<String>> = runCatching {
        if (DemoData.isDemoMode) return@runCatching emptyList()
        supabaseClient.postgrest["photo_visibility"].select {
            filter { eq("photo_id", photoId) }
        }.decodeList<Map<String, String>>().map { it["user_id"] ?: "" }
    }

    // ── Location ──────────────────────────────────────────────────────────────────────

    /**
     * Fetch all photos from an album that have embedded GPS coordinates in their edit_metadata.
     * Parses editMetadata as JSON and extracts latitude/longitude.
     * Returns an empty list (not an error) if no location photos are found.
     */
    suspend fun fetchPhotosWithLocation(albumId: String): Result<List<PhotoWithCoordinates>> = runCatching {
        if (DemoData.isDemoMode) return@runCatching emptyList()
        val allPhotos = supabaseClient.postgrest["photos"]
            .select {
                filter {
                    if (!albumId.isNullOrBlank() && albumId != "null") {
                        eq("album_id", albumId)
                    }
                }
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
        if (DemoData.isDemoMode) return@runCatching Unit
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
