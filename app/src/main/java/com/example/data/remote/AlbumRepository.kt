package com.example.data.remote

import com.example.data.model.Album
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class AlbumRepository {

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

        SupabaseClientProvider.client.postgrest["albums"].insert(json) {
            select()
        }.decodeSingle<Album>()
    }

    suspend fun fetchAlbums(groupId: String): Result<List<Album>> = runCatching {
        SupabaseClientProvider.client.postgrest["v_album_with_cover"]
            .select {
                filter { eq("group_id" to groupId) }
                order("is_default" to Order.DESCENDING) // default albums first
                order("created_at" to Order.DESCENDING)
            }
            .decodeList<Album>()
    }

    suspend fun deleteAlbum(albumId: String): Result<Unit> = runCatching {
        SupabaseClientProvider.client.postgrest["albums"]
            .delete {
                filter { eq("id" to albumId) }
            }
    }
}
