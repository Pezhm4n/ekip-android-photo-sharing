package com.example.data.remote

import android.content.Context
import com.example.data.local.SessionDataStore
import com.example.data.model.UserProfile
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class AuthRepository(private val context: Context) {

    private val sessionStore = SessionDataStore(context)

    suspend fun signInWithEmail(email: String, password: String): Result<UserProfile> = runCatching {
        val response = SupabaseClientProvider.client.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
        val userId = response.user?.id ?: throw Exception("Login failed")
        val accessToken = SupabaseClientProvider.client.auth.currentSessionOrNull()?.accessToken
            ?: throw Exception("No session token")

        sessionStore.saveSession(
            accessToken = accessToken,
            refreshToken = SupabaseClientProvider.client.auth.currentSessionOrNull()?.refreshToken,
            userId = userId
        )

        SupabaseClientProvider.client.postgrest["profiles"].select {
            eq("id", userId)
        }.decodeSingle<UserProfile>()
    }

    suspend fun signUpWithEmail(
        email: String, password: String, username: String,
        displayName: String, avatarLetter: String, fcmToken: String? = null
    ): Result<UserProfile> = runCatching {
        val response = SupabaseClientProvider.client.auth.signUpWith(Email) {
            this.email = email
            this.password = password
            data = buildJsonObject {
                put("username", username)
                put("display_name", displayName)
                put("avatar_letter", avatarLetter)
            }
        }
        val userId = response.user?.id ?: throw Exception("Registration failed")
        val accessToken = SupabaseClientProvider.client.auth.currentSessionOrNull()?.accessToken
            ?: throw Exception("No session token")

        sessionStore.saveSession(
            accessToken = accessToken,
            refreshToken = SupabaseClientProvider.client.auth.currentSessionOrNull()?.refreshToken,
            userId = userId
        )

        // fn_handle_new_user DB trigger handles profile creation; wait briefly then fetch
        kotlinx.coroutines.delay(500)
        SupabaseClientProvider.client.postgrest["profiles"].select {
            eq("id", userId)
        }.decodeSingle<UserProfile>()
    }

    suspend fun restoreSession(): Result<UserProfile> = runCatching {
        val token = sessionStore.accessToken.first() ?: throw Exception("No saved session")
        val userId = sessionStore.userId.first() ?: throw Exception("No saved user ID")
        SupabaseClientProvider.client.auth.setSession(token)
        // Verify session is valid by fetching profile
        SupabaseClientProvider.client.postgrest["profiles"].select {
            eq("id", userId)
        }.decodeSingle<UserProfile>()
    }

    suspend fun signOut() {
        runCatching { SupabaseClientProvider.client.auth.signOut() }
        sessionStore.clearSession()
    }

    suspend fun isLoggedIn(): Boolean = sessionStore.isLoggedIn()

    // Handle RLS violations (42501)
    private fun handleSupabaseError(error: Throwable): Throwable {
        val message = error.message ?: ""
        return when {
            message.contains("42501") -> Exception("Permission denied: You don't have access to this resource")
            message.contains("23514") -> Exception("Database constraint violated")
            else -> error
        }
    }
}
