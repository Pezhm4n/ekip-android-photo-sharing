package com.example.data.remote

import com.example.data.model.UserProfile
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class AuthRepository {

    suspend fun login(email: String, password: String): Result<Unit> = runCatching {
        SupabaseClientProvider.client.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
    }

    suspend fun register(
        email: String,
        password: String,
        username: String,
        displayName: String,
        avatarLetter: String = "",
        fcmToken: String? = null
    ): Result<Unit> = runCatching {
        // Sign up with Supabase Auth
        SupabaseClientProvider.client.auth.signUpWith(Email) {
            this.email = email
            this.password = password
            data = buildJsonObject {
                put("username", username)
                put("display_name", displayName)
                if (fcmToken != null) put("fcm_token", fcmToken)
            }
        }

        // After sign-up, create the user profile in the profiles table
        val userId = SupabaseClientProvider.client.auth.currentUserOrNull()?.id
            ?: throw Exception("Failed to get user ID after registration")

        val profile = buildJsonObject {
            put("id", userId)
            put("username", username)
            put("display_name", displayName)
            put("email", email)
            if (avatarLetter.isNotBlank()) {
                put("avatar_letter", avatarLetter)
            }
            if (fcmToken != null) {
                put("fcm_token", fcmToken)
            }
        }

        SupabaseClientProvider.client.postgrest["profiles"].insert(profile)
    }

    fun currentUser(): io.github.jan.supabase.auth.user.User? {
        return SupabaseClientProvider.client.auth.currentUserOrNull()
    }

    suspend fun logout(): Result<Unit> = runCatching {
        SupabaseClientProvider.client.auth.signOut()
    }
}
