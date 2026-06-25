package com.example.data.remote

import com.example.data.model.Comment
import com.example.data.model.Photo
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.FilterOperator
import io.github.jan.supabase.realtime.RealtimePostgresChangeAction
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class PhotoRepository {

    /**
     * Upload raw bytes to Supabase Storage and return the public URL.
     */
    suspend fun uploadPhoto(bytes: ByteArray, storagePath: String): Result<String> = runCatching {
        SupabaseClientProvider.client.storage["photos"].upload(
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

        SupabaseClientProvider.client.postgrest["photos"].insert(json) {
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

        SupabaseClientProvider.client.postgrest["v_photo_feed"]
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
        val photo = SupabaseClientProvider.client.postgrest["photos"]
            .select {
                filter { eq("id" to photoId) }
            }
            .decodeSingle<Photo>()

        // Delete from storage
        SupabaseClientProvider.client.storage["photos"].delete(photo.storagePath)

        // Delete from database
        SupabaseClientProvider.client.postgrest["photos"]
            .delete {
                filter { eq("id" to photoId) }
            }
    }

    /**
     * Toggle like on a photo. Returns the new liked state (true = liked).
     */
    suspend fun toggleLike(photoId: String, userId: String): Result<Boolean> = runCatching {
        // Check if like already exists
        val existingLikes = SupabaseClientProvider.client.postgrest["likes"]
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
            SupabaseClientProvider.client.postgrest["likes"]
                .delete {
                    filter {
                        and {
                            eq("photo_id" to photoId)
                            eq("user_id" to userId)
                        }
                    }
                }

            // Decrement like count
            val photo = SupabaseClientProvider.client.postgrest["photos"]
                .select { filter { eq("id" to photoId) } }
                .decodeSingle<Photo>()

            SupabaseClientProvider.client.postgrest["photos"].update({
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
            SupabaseClientProvider.client.postgrest["likes"].insert(likeJson)

            // Increment like count
            val photo = SupabaseClientProvider.client.postgrest["photos"]
                .select { filter { eq("id" to photoId) } }
                .decodeSingle<Photo>()

            SupabaseClientProvider.client.postgrest["photos"].update({
                buildJsonObject { put("like_count", photo.likeCount + 1) }
            }) {
                filter { eq("id" to photoId) }
            }

            true // now liked
        }
    }

    /**
     * Get the public URL of a photo from Supabase Storage.
     */
    fun getPhotoUrl(storagePath: String): String {
        return SupabaseClientProvider.client.storage["photos"].publicUrl(storagePath)
    }

    /**
     * Fetch photos from v_photo_feed view with pagination and sort order.
     */
    suspend fun fetchPhotoFeed(albumId: String, sortOrder: String = "newest", page: Int = 0, limit: Int = 30): Result<List<Photo>> = runCatching {
        val orderDir = if (sortOrder == "newest") Order.DESCENDING else Order.ASCENDING
        val offset = page * limit

        SupabaseClientProvider.client.postgrest["v_photo_feed"]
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
        val channel = SupabaseClientProvider.client.realtime.createChannel("comments:$photoId")

        // Load existing comments first
        try {
            val existing = SupabaseClientProvider.client.postgrest["comments"].select {
                filter { eq("photo_id" to photoId) }
                order("created_at" to Order.ASCENDING)
            }.decodeList<Comment>()
            send(existing)
        } catch (_: Exception) {
            send(emptyList())
        }

        // Subscribe to new inserts
        try {
            channel.postgresChangeFlow<RealtimePostgresChangeAction>(schema = "public", table = "comments") {
                filter("photo_id", FilterOperator.EQ, photoId)
            }.collect { _ ->
                // Re-fetch all comments on any change
                val current = SupabaseClientProvider.client.postgrest["comments"].select {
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
            runCatching { SupabaseClientProvider.client.realtime.closeChannel("comments:$photoId") }
        }
    }

    /**
     * Add a comment to a photo. Handles comment depth constraint (23514).
     */
    suspend fun addComment(photoId: String, userId: String, text: String, parentId: String? = null): Result<Comment> = runCatching {
        try {
            SupabaseClientProvider.client.postgrest["comments"].insert(
                buildJsonObject {
                    put("photo_id", photoId)
                    put("user_id", userId)
                    put("text", text)
                    if (parentId != null) put("parent_id", parentId)
                }
            )
            // Fetch the inserted comment
            SupabaseClientProvider.client.postgrest["comments"].select {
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

    @kotlinx.serialization.Serializable
    private data class LikeRecord(
        val id: String = "",
        @kotlinx.serialization.SerialName("photo_id") val photoId: String = "",
        @kotlinx.serialization.SerialName("user_id") val userId: String = ""
    )
}
