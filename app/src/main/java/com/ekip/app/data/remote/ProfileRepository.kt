package com.ekip.app.data.remote

import com.ekip.app.data.model.UserProfile
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepository @Inject constructor(
    private val supabaseClient: io.github.jan.supabase.SupabaseClient = SupabaseClientProvider.client
) {

    suspend fun getProfile(userId: String): Result<UserProfile> = runCatching {
        supabaseClient.postgrest["profiles"]
            .select {
                filter { eq("id" to userId) }
            }
            .decodeSingle<UserProfile>()
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String? = null,
        bio: String? = null,
        avatarUrl: String? = null,
        fcmToken: String? = null,
        languagePref: String? = null
    ): Result<Unit> = runCatching {
        val json = buildJsonObject {
            if (displayName != null) put("display_name", displayName)
            if (bio != null) put("bio", bio)
            if (avatarUrl != null) put("avatar_url", avatarUrl)
            if (fcmToken != null) put("fcm_token", fcmToken)
            if (languagePref != null) put("language_pref", languagePref)
        }

        if (json.isNotEmpty()) {
            supabaseClient.postgrest["profiles"].update(json) {
                filter { eq("id" to userId) }
            }
        }
    }

    suspend fun changeUsername(userId: String, newUsername: String): Result<Unit> = runCatching {
        supabaseClient.postgrest.rpc(
            "change_username",
            buildJsonObject {
                put("p_new_username", newUsername)
            }
        )
    }

    /**
     * Update the user's FCM push notification token.
     * Called from EkipMessagingService.onNewToken().
     */
    suspend fun updateFcmToken(token: String): Result<Unit> = runCatching {
        val currentUser = supabaseClient.auth.currentUserOrNull()
            ?: throw Exception("User not authenticated")
        updateProfile(userId = currentUser.id, fcmToken = token)
    }

    suspend fun uploadAvatar(bytes: ByteArray, userId: String): Result<String> = runCatching {
        val path = "${userId}/avatar.jpg"
        supabaseClient.storage["avatars"].upload(
            path = path,
            data = bytes,
            upsert = true
        )
        supabaseClient.storage["avatars"].publicUrl(path)
    }

    suspend fun searchUsers(query: String): Result<List<UserProfile>> = runCatching {
        supabaseClient.postgrest["profiles"]
            .select {
                filter {
                    or {
                        ilike("username" to "%$query%")
                        ilike("display_name" to "%$query%")
                    }
                }
                order("display_name" to Order.ASCENDING)
            }
            .decodeList<UserProfile>()
    }
}
