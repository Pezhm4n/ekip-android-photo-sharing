package com.example.data.remote

import com.example.data.model.Album
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlbumRepository @Inject constructor(
    private val supabaseClient: io.github.jan.supabase.SupabaseClient = supabaseClient
) {

    suspend fun createAlbum(
        groupId: String,
        name: String,
        description: String?,
        visibility: String
    ): Result<Album> = runCatching {
        val json = buildJsonObject {
            put("group_id", groupId)
            put("title", name)
            if (description != null) put("description", description)
            put("photo_count", 0)
        }

        supabaseClient.postgrest["albums"].insert(json) {
            select()
        }.decodeSingle<Album>()
    }

    suspend fun fetchAlbums(groupId: String): Result<List<Album>> = runCatching {
        supabaseClient.postgrest["v_album_with_cover"]
            .select {
                filter { eq("group_id" to groupId) }
                order("is_default" to Order.DESCENDING) // default albums first
                order("created_at" to Order.DESCENDING)
            }
            .decodeList<Album>()
    }

    suspend fun deleteAlbum(albumId: String): Result<Unit> = runCatching {
        supabaseClient.postgrest["albums"]
            .delete {
                filter { eq("id" to albumId) }
            }
    }

    // ── Cover Upload ───────────────────────────────────────────────────────────────

    /**
     * Upload an album cover image to Supabase Storage and update the album's cover_url.
     */
    suspend fun uploadAlbumCover(albumId: String, imageBytes: ByteArray): Result<String> = runCatching {
        val path = "albums/$albumId/cover.jpg"
        supabaseClient.storage.from("covers")
            .upload(path, imageBytes) {
                upsert = true
            }

        val publicUrl = supabaseClient.storage.from("covers")
            .publicUrl(path)

        supabaseClient.postgrest["albums"].update(
            buildJsonObject { put("cover_url", publicUrl) }
        ) {
            filter { eq("id" to albumId) }
        }

        publicUrl
    }

    // ── Cached Albums ──────────────────────────────────────────────────────────────

    /**
     * Fetch albums from the v_album_with_cover view. The [forceRefresh] parameter
     * is a placeholder for future cache invalidation (e.g. skipping Room cache).
     */
    suspend fun getAlbumsCached(
        groupId: String,
        forceRefresh: Boolean = false
    ): Result<List<Album>> = runCatching {
        supabaseClient.postgrest["v_album_with_cover"]
            .select {
                filter { eq("group_id" to groupId) }
                order("is_default" to Order.DESCENDING)
                order("created_at" to Order.DESCENDING)
            }
            .decodeList<Album>()
    }
}
