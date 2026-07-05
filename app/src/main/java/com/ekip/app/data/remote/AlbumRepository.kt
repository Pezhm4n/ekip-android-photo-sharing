package com.ekip.app.data.remote

import com.ekip.app.data.model.Album
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlbumRepository @Inject constructor() {
    private val supabaseClient: io.github.jan.supabase.SupabaseClient
        get() = SupabaseClientProvider.client

    private val _albumChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val albumChanges: SharedFlow<Unit> = _albumChanges.asSharedFlow()

    suspend fun createAlbum(
        groupId: String,
        name: String,
        description: String?,
        visibility: String
    ): Result<Album> = runCatching {
        if (DemoData.isDemoMode) {
            val album = Album(
                id = "album-" + System.currentTimeMillis(),
                groupId = groupId,
                title = name,
                description = description ?: "",
                coverUrl = "https://images.unsplash.com/photo-1544816155-12df9643f363?q=80&w=400",
                photoCount = 0,
                isDefault = false,
                createdAt = "2026-06-28T00:00:00Z",
                updatedAt = "2026-06-28T00:00:00Z"
            )
            DemoData.albums.add(0, album)
            _albumChanges.tryEmit(Unit)
            return@runCatching album
        }
        val json = buildJsonObject {
            put("group_id", groupId)
            put("title", name)
            if (description != null) put("description", description)
            put("photo_count", 0)
        }

        val result = supabaseClient.postgrest["albums"].insert(json) {
            select()
        }.decodeSingle<Album>()
        _albumChanges.tryEmit(Unit)
        result
    }

    suspend fun fetchAlbums(groupId: String): Result<List<Album>> = runCatching {
        if (DemoData.isDemoMode) {
            return@runCatching DemoData.albums.filter { it.groupId == groupId }
        }
        supabaseClient.postgrest["v_album_with_cover"]
            .select {
                filter { eq("group_id", groupId) }
                order("is_default", Order.DESCENDING) // default albums first
                order("created_at", Order.DESCENDING)
            }
            .decodeList<Album>()
    }

    suspend fun deleteAlbum(albumId: String): Result<Unit> = runCatching {
        if (DemoData.isDemoMode) {
            DemoData.albums.removeAll { it.id == albumId }
            _albumChanges.tryEmit(Unit)
            return@runCatching Unit
        }
        supabaseClient.postgrest["albums"]
            .delete {
                filter { eq("id", albumId) }
            }
        _albumChanges.tryEmit(Unit)
    }

    // ── Cover Upload ───────────────────────────────────────────────────────────────

    /**
     * Upload an album cover image to Supabase Storage and update the album's cover_url.
     */
    suspend fun uploadAlbumCover(albumId: String, imageBytes: ByteArray): Result<String> = runCatching {
        if (DemoData.isDemoMode) {
            val mockUrl = "https://images.unsplash.com/photo-1544816155-12df9643f363?q=80&w=400"
            val idx = DemoData.albums.indexOfFirst { it.id == albumId }
            if (idx != -1) {
                DemoData.albums[idx] = DemoData.albums[idx].copy(coverUrl = mockUrl)
            }
            return@runCatching mockUrl
        }
        val path = "albums/$albumId/cover.jpg"
        supabaseClient.storage.from("covers")
            .upload(path, imageBytes, upsert = true)

        val publicUrl = supabaseClient.storage.from("covers")
            .publicUrl(path)

        supabaseClient.postgrest["albums"].update(
            buildJsonObject { put("cover_url", publicUrl) }
        ) {
            filter { eq("id", albumId) }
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
        if (DemoData.isDemoMode) {
            return@runCatching DemoData.albums.filter { it.groupId == groupId }
        }
        supabaseClient.postgrest["v_album_with_cover"]
            .select {
                filter { eq("group_id", groupId) }
                order("is_default", Order.DESCENDING)
                order("created_at", Order.DESCENDING)
            }
            .decodeList<Album>()
    }
}
