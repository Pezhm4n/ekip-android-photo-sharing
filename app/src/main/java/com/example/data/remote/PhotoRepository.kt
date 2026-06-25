package com.example.data.remote

import com.example.data.model.Photo
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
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
     * Insert a photo record into the photos table.
     */
    suspend fun insertPhoto(
        albumId: String,
        groupId: String,
        storagePath: String,
        caption: String?,
        uploadedBy: String
    ): Result<Photo> = runCatching {
        val json = buildJsonObject {
            put("album_id", albumId)
            put("group_id", groupId)
            put("storage_path", storagePath)
            put("uploader_id", uploadedBy)
            put("caption", caption ?: "")
            put("like_count", 0)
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

    @kotlinx.serialization.Serializable
    private data class LikeRecord(
        val id: String = "",
        @kotlinx.serialization.SerialName("photo_id") val photoId: String = "",
        @kotlinx.serialization.SerialName("user_id") val userId: String = ""
    )
}
