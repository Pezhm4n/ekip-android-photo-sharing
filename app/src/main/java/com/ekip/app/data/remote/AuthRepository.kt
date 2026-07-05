package com.ekip.app.data.remote

import android.content.Context
import com.ekip.app.data.local.SessionDataStore
import com.ekip.app.data.model.UserProfile
import com.ekip.app.util.EkipError
import com.ekip.app.util.mapSupabaseException
import com.ekip.app.util.retryWithBackoff
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val sessionStore: SessionDataStore,
    private val context: Context,
    private val supabaseClient: io.github.jan.supabase.SupabaseClient
) {

    suspend fun signInWithEmail(email: String, password: String): Result<UserProfile> = runCatching {
        val response = supabaseClient.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
        val userId = response.user?.id ?: throw Exception("Login failed")
        val accessToken = supabaseClient.auth.currentSessionOrNull()?.accessToken
            ?: throw Exception("No session token")

        sessionStore.saveSession(
            accessToken = accessToken,
            refreshToken = supabaseClient.auth.currentSessionOrNull()?.refreshToken,
            userId = userId
        )

        supabaseClient.postgrest["profiles"].select {
            eq("id", userId)
        }.decodeSingle<UserProfile>()
    }

    suspend fun signUpWithEmail(
        email: String, password: String, username: String,
        displayName: String, avatarLetter: String, fcmToken: String? = null
    ): Result<UserProfile> = runCatching {
        val response = supabaseClient.auth.signUpWith(Email) {
            this.email = email
            this.password = password
            data = buildJsonObject {
                put("username", username)
                put("display_name", displayName)
                put("avatar_letter", avatarLetter)
            }
        }
        val userId = response.user?.id ?: throw Exception("Registration failed")
        val accessToken = supabaseClient.auth.currentSessionOrNull()?.accessToken
            ?: throw Exception("No session token")

        sessionStore.saveSession(
            accessToken = accessToken,
            refreshToken = supabaseClient.auth.currentSessionOrNull()?.refreshToken,
            userId = userId
        )

        // fn_handle_new_user DB trigger creates profile asynchronously.
        // Retry with exponential backoff until profile exists.
        val profile = retryWithBackoff(
            maxAttempts = 6,
            initialDelayMs = 200L
        ) {
            runCatching {
                supabaseClient.postgrest["profiles"].select {
                    eq("id", userId)
                }.decodeSingle<UserProfile>()
            }.getOrNull()
        } ?: throw Exception("Profile creation timed out. Please try logging in again.")

        profile
    }

    suspend fun restoreSession(): Result<UserProfile> = runCatching {
        val token = sessionStore.accessToken.first() ?: throw Exception("No saved session")
        val userId = sessionStore.userId.first() ?: throw Exception("No saved user ID")
        supabaseClient.auth.setSession(token)
        // Verify session is valid by fetching profile
        supabaseClient.postgrest["profiles"].select {
            eq("id", userId)
        }.decodeSingle<UserProfile>()
    }

    suspend fun signOut() {
        runCatching { supabaseClient.auth.signOut() }
        sessionStore.clearSession()
    }

    suspend fun isLoggedIn(): Boolean = sessionStore.isLoggedIn()

    // Handle Supabase errors using typed EkipError mapper
    private fun handleSupabaseError(error: Throwable): Throwable {
        val ekipError = mapSupabaseException(error)
        return when (ekipError) {
            is EkipError.Permission -> Exception(ekipError.message)
            is EkipError.Auth -> Exception(ekipError.message)
            is EkipError.Database -> Exception(ekipError.message)
            is EkipError.Network -> Exception(ekipError.message)
            is EkipError.NotFound -> Exception(ekipError.message)
            is EkipError.Storage -> Exception(ekipError.message)
            is EkipError.Validation -> Exception(ekipError.message)
            is EkipError.Unknown -> error // pass through original
        }
    }
}
