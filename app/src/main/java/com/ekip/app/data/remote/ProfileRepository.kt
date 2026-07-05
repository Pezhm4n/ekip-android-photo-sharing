package com.ekip.app.data.remote

import com.ekip.app.data.model.UserProfile
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepository @Inject constructor() {
    private val supabaseClient: io.github.jan.supabase.SupabaseClient
        get() = SupabaseClientProvider.client

    suspend fun getProfile(userId: String): Result<UserProfile> = runCatching {
        if (DemoData.isDemoMode) {
            if (userId == DemoData.currentUser.id) {
                return@runCatching DemoData.currentUser
            }
            if (userId == "user-alice") {
                return@runCatching UserProfile(
                    id = "user-alice",
                    displayName = "الیس | Alice",
                    username = "alice",
                    email = "alice@ekip.com",
                    bio = "علاقه‌مند به عکاسی",
                    avatarLetter = "A",
                    avatarUrl = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?q=80&w=150",
                    languagePref = "fa"
                )
            }
            if (userId == "user-bob") {
                return@runCatching UserProfile(
                    id = "user-bob",
                    displayName = "باب | Bob",
                    username = "bob",
                    email = "bob@ekip.com",
                    bio = "هنرمند و عکاس",
                    avatarLetter = "B",
                    avatarUrl = null,
                    languagePref = "fa"
                )
            }
            return@runCatching UserProfile(
                id = userId,
                displayName = "کاربر تستی",
                username = "test_user",
                email = "test@ekip.com",
                bio = "",
                avatarLetter = "T",
                avatarUrl = null,
                languagePref = "fa"
            )
        }
        try {
            supabaseClient.postgrest["profiles"]
                .select {
                    filter { eq("id", userId) }
                }
                .decodeSingle<UserProfile>()
        } catch (e: Exception) {
            val errMsg = e.message ?: ""
            if (errMsg.contains("email", ignoreCase = true) && errMsg.contains("column", ignoreCase = true)) {
                supabaseClient.postgrest["profiles"]
                    .select(columns = Columns.raw("id, username, display_name, bio, avatar_url, avatar_letter, avatar_color, language_pref, fcm_token, username_changed_at, created_at, updated_at")) {
                        filter { eq("id", userId) }
                    }
                    .decodeSingle<UserProfile>()
            } else {
                throw e
            }
        }
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String? = null,
        bio: String? = null,
        avatarUrl: String? = null,
        fcmToken: String? = null,
        languagePref: String? = null
    ): Result<Unit> = runCatching {
        if (DemoData.isDemoMode) {
            if (userId == DemoData.currentUser.id) {
                DemoData.currentUser = DemoData.currentUser.copy(
                    displayName = displayName ?: DemoData.currentUser.displayName,
                    bio = bio ?: DemoData.currentUser.bio,
                    avatarUrl = avatarUrl ?: DemoData.currentUser.avatarUrl,
                    languagePref = languagePref ?: DemoData.currentUser.languagePref
                )
            }
            return@runCatching Unit
        }
        val json = buildJsonObject {
            if (displayName != null) put("display_name", displayName)
            if (bio != null) put("bio", bio)
            if (avatarUrl != null) put("avatar_url", avatarUrl)
            if (fcmToken != null) put("fcm_token", fcmToken)
            if (languagePref != null) put("language_pref", languagePref.uppercase())
        }

        if (json.isNotEmpty()) {
            supabaseClient.postgrest["profiles"].update(json) {
                filter { eq("id", userId) }
            }
        }
    }

    suspend fun changeUsername(userId: String, newUsername: String): Result<Unit> = runCatching {
        if (DemoData.isDemoMode) {
            if (userId == DemoData.currentUser.id) {
                DemoData.currentUser = DemoData.currentUser.copy(username = newUsername)
            }
            return@runCatching Unit
        }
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
        if (DemoData.isDemoMode) return@runCatching Unit
        val currentUser = supabaseClient.auth.currentUserOrNull()
            ?: throw Exception("User not authenticated")
        updateProfile(userId = currentUser.id, fcmToken = token)
    }

    suspend fun uploadAvatar(bytes: ByteArray, userId: String): Result<String> = runCatching {
        if (DemoData.isDemoMode) {
            val mockUrl = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?q=80&w=150"
            if (userId == DemoData.currentUser.id) {
                DemoData.currentUser = DemoData.currentUser.copy(avatarUrl = mockUrl)
            }
            return@runCatching mockUrl
        }
        val path = "${userId}/avatar.jpg"
        supabaseClient.storage["avatars"].upload(
            path = path,
            data = bytes,
            upsert = true
        )
        supabaseClient.storage["avatars"].publicUrl(path)
    }

    suspend fun getProfiles(userIds: List<String>): Result<List<UserProfile>> = runCatching {
        if (DemoData.isDemoMode) {
            return@runCatching userIds.map { id -> getProfile(id).getOrDefault(UserProfile(id = id, displayName = if (id == "demo-user-123") "علی کریمی" else "سارا محمدی", username = id)) }
        }
        if (userIds.isEmpty()) return@runCatching emptyList()
        try {
            supabaseClient.postgrest["profiles"]
                .select {
                    filter {
                        isIn("id", userIds)
                    }
                }
                .decodeList<UserProfile>()
        } catch (e: Exception) {
            val errMsg = e.message ?: ""
            if (errMsg.contains("email", ignoreCase = true) && errMsg.contains("column", ignoreCase = true)) {
                supabaseClient.postgrest["profiles"]
                    .select(columns = Columns.raw("id, username, display_name, bio, avatar_url, avatar_letter, avatar_color, language_pref, fcm_token, username_changed_at, created_at, updated_at")) {
                        filter {
                            isIn("id", userIds)
                        }
                    }
                    .decodeList<UserProfile>()
            } else {
                throw e
            }
        }
    }

    suspend fun searchUsers(query: String): Result<List<UserProfile>> = runCatching {
        if (DemoData.isDemoMode) {
            val list = listOf(
                DemoData.currentUser,
                UserProfile(
                    id = "user-alice",
                    displayName = "الیس | Alice",
                    username = "alice",
                    email = "alice@ekip.com",
                    bio = "علاقه‌مند به عکاسی",
                    avatarLetter = "A",
                    avatarUrl = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?q=80&w=150",
                    languagePref = "fa"
                ),
                UserProfile(
                    id = "user-bob",
                    displayName = "باب | Bob",
                    username = "bob",
                    email = "bob@ekip.com",
                    bio = "هنرمند و عکاس",
                    avatarLetter = "B",
                    avatarUrl = null,
                    languagePref = "fa"
                )
            )
            return@runCatching list.filter {
                it.username.contains(query, ignoreCase = true) || it.displayName.contains(query, ignoreCase = true)
            }
        }
        try {
            supabaseClient.postgrest["profiles"]
                .select {
                    filter {
                        or {
                            ilike("username", "%$query%")
                            ilike("display_name", "%$query%")
                        }
                    }
                    order("display_name", Order.ASCENDING)
                }
                .decodeList<UserProfile>()
        } catch (e: Exception) {
            val errMsg = e.message ?: ""
            if (errMsg.contains("email", ignoreCase = true) && errMsg.contains("column", ignoreCase = true)) {
                supabaseClient.postgrest["profiles"]
                    .select(columns = Columns.raw("id, username, display_name, bio, avatar_url, avatar_letter, avatar_color, language_pref, fcm_token, username_changed_at, created_at, updated_at")) {
                        filter {
                            or {
                                ilike("username", "%$query%")
                                ilike("display_name", "%$query%")
                            }
                        }
                        order("display_name", Order.ASCENDING)
                    }
                    .decodeList<UserProfile>()
            } else {
                throw e
            }
        }
    }
}
