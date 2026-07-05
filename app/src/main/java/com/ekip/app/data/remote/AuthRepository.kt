package com.ekip.app.data.remote

import android.content.Context
import com.ekip.app.data.local.SessionDataStore
import com.ekip.app.data.model.UserProfile
import com.ekip.app.util.EkipError
import com.ekip.app.util.mapSupabaseException
import com.ekip.app.util.retryWithBackoff
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val sessionStore: SessionDataStore,
    private val context: Context
) {
    private val supabaseClient: io.github.jan.supabase.SupabaseClient
        get() = SupabaseClientProvider.client

    suspend fun signInWithEmail(email: String, password: String): Result<UserProfile> = runCatching {
        DemoData.forceDemoMode = false
        var targetEmail = email.trim()
        if (!targetEmail.contains("@")) {
            try {
                // Ensure there is no stale or invalid session token attached before querying anonymously
                try {
                    supabaseClient.auth.signOut()
                } catch (_: Exception) {}
                
                val profile = try {
                    supabaseClient.postgrest["profiles"].select {
                        filter {
                            ilike("username", targetEmail)
                        }
                    }.decodeSingle<UserProfile>()
                } catch (e: Exception) {
                    val errMsg = e.message ?: ""
                    if (errMsg.contains("email", ignoreCase = true) && errMsg.contains("column", ignoreCase = true)) {
                        // Let's see if the profile exists at all
                        try {
                            supabaseClient.postgrest["profiles"].select(columns = io.github.jan.supabase.postgrest.query.Columns.raw("id, username, display_name")) {
                                filter {
                                    ilike("username", targetEmail)
                                }
                            }.decodeSingle<UserProfile>()
                            throw Exception("ستون ایمیل در جدول پروفایل‌ها یافت نشد. به دلیل نقص دیتابیس، لطفاً با ایمیل خود وارد شوید. | The email column is missing from the profiles table. Due to database mismatch, please log in with your email directly.")
                        } catch (e2: Exception) {
                            if (e2.message?.contains("ستون ایمیل") == true) {
                                throw e2
                            }
                            throw Exception("کاربری با این نام کاربری یافت نشد: $targetEmail | No user found with this username: $targetEmail")
                        }
                    } else {
                        throw e
                    }
                }
                
                if (profile.email.isBlank()) {
                    throw Exception("ایمیل برای این نام کاربری ثبت نشده است. لطفا با ایمیل خود وارد شوید. | This username does not have a registered email address. Please log in using your email instead.")
                }
                
                targetEmail = profile.email
            } catch (e: Exception) {
                val errMsg = e.message ?: ""
                if (errMsg.contains("does not have a registered email", ignoreCase = true) || 
                    errMsg.contains("ایمیل برای این", ignoreCase = true) ||
                    errMsg.contains("The email column is missing", ignoreCase = true) ||
                    errMsg.contains("ستون ایمیل در جدول", ignoreCase = true)) {
                    throw e
                }
                throw Exception("کاربری با این نام کاربری یافت نشد یا خطایی در دیتابیس رخ داده است: ${e.message} | No user found with this username: $targetEmail. Error: ${e.message}")
            }
        }
        supabaseClient.auth.signInWith(Email) {
            this.email = targetEmail
            this.password = password
        }
        val userId = supabaseClient.auth.currentUserOrNull()?.id ?: throw Exception("Login failed")
        val accessToken = supabaseClient.auth.currentSessionOrNull()?.accessToken
            ?: throw Exception("No session token")

        SupabaseClientProvider.activeUserIdInMemory = userId

        sessionStore.saveSession(
            accessToken = accessToken,
            refreshToken = supabaseClient.auth.currentSessionOrNull()?.refreshToken,
            userId = userId
        )

        ensureProfileExists(
            userId = userId,
            email = targetEmail,
            username = targetEmail.substringBefore("@"),
            displayName = targetEmail.substringBefore("@")
        )
    }

    suspend fun signInAsDemo(): Result<UserProfile> = runCatching {
        DemoData.forceDemoMode = true
        sessionStore.saveSession("demo-token", "demo-refresh", "demo-user-123")
        DemoData.currentUser
    }

    suspend fun signUpWithEmail(
        email: String, password: String, username: String,
        displayName: String, avatarLetter: String, fcmToken: String? = null
    ): Result<UserProfile> = runCatching {
        DemoData.forceDemoMode = false
        
        // 1. Attempt to sign up the user
        var response: io.github.jan.supabase.gotrue.user.UserInfo? = null
        var signUpError: Throwable? = null
        try {
            response = supabaseClient.auth.signUpWith(Email) {
                this.email = email
                this.password = password
                data = buildJsonObject {
                    put("username", username)
                    put("display_name", displayName)
                    put("avatar_letter", avatarLetter)
                }
            }
        } catch (e: Exception) {
            signUpError = e
            val errorMsg = e.message ?: ""
            if (errorMsg.contains("already registered", ignoreCase = true) || 
                errorMsg.contains("already exists", ignoreCase = true)) {
                // We'll try silent login below
            } else {
                throw e
            }
        }

        // 2. Retrieve userId and accessToken
        var userId = response?.id
        var currentSession = supabaseClient.auth.currentSessionOrNull()
        var accessToken = currentSession?.accessToken

        // 3. If userId is null, session is null, or signup threw "already registered", attempt immediate login!
        if (userId == null || accessToken == null || signUpError != null) {
            try {
                supabaseClient.auth.signInWith(Email) {
                    this.email = email
                    this.password = password
                }
                val activeSession = supabaseClient.auth.currentSessionOrNull()
                accessToken = activeSession?.accessToken
                userId = supabaseClient.auth.currentUserOrNull()?.id
            } catch (signInError: Exception) {
                // If login also fails, throw the original signup error or a clean message
                if (signUpError != null) {
                    val errorMsg = signUpError.message ?: ""
                    if (errorMsg.contains("already registered", ignoreCase = true) || 
                        errorMsg.contains("already exists", ignoreCase = true)) {
                        throw Exception("این کاربر یا ایمیل قبلاً ثبت‌نام شده است. لطفا وارد حساب کاربری خود شوید یا از ایمیل دیگری استفاده کنید. | This user or email is already registered. Please log in or use a different email.")
                    }
                    throw signUpError
                }
                throw Exception("ثبت‌نام با خطا مواجه شد. لطفاً نام کاربری و رمز عبور را بررسی کرده و دوباره تلاش کنید. | Registration failed. Please check your credentials and try again.")
            }
        }

        val finalUserId = userId ?: throw Exception("ثبت‌نام با خطا مواجه شد. لطفاً نام کاربری و رمز عبور را بررسی کرده و دوباره تلاش کنید. | Registration failed. Please check your credentials and try again.")
        val finalAccessToken = accessToken ?: throw Exception("ثبت‌نام با موفقیت انجام شد اما وارد کردن حساب با خطا مواجه شد. لطفاً به صفحه ورود رفته و با ایمیل و رمز خود وارد شوید. | Registration successful! However, automatic login failed. Please go to the Login screen and sign in.")

        SupabaseClientProvider.activeUserIdInMemory = finalUserId

        // 4. Save session
        sessionStore.saveSession(
            accessToken = finalAccessToken,
            refreshToken = supabaseClient.auth.currentSessionOrNull()?.refreshToken,
            userId = finalUserId
        )

        // 5. Retrieve or wait for profile creation
        // fn_handle_new_user DB trigger creates profile asynchronously.
        // Retry with exponential backoff until profile exists.
        var profile = retryWithBackoff(
            maxAttempts = 3,
            initialDelayMs = 250L
        ) {
            runCatching {
                try {
                    supabaseClient.postgrest["profiles"].select {
                        filter {
                            eq("id", finalUserId)
                        }
                    }.decodeSingle<UserProfile>()
                } catch (e: Exception) {
                    val errMsg = e.message ?: ""
                    if (errMsg.contains("email", ignoreCase = true) && errMsg.contains("column", ignoreCase = true)) {
                        supabaseClient.postgrest["profiles"].select(columns = io.github.jan.supabase.postgrest.query.Columns.raw("id, username, display_name, bio, avatar_url, avatar_letter, avatar_color, language_pref, fcm_token, username_changed_at, created_at, updated_at")) {
                            filter {
                                eq("id", finalUserId)
                            }
                        }.decodeSingle<UserProfile>()
                    } else {
                        throw e
                    }
                }
            }.getOrNull()
        }

        if (profile != null) {
            var needsUpdate = false
            val updateJson = buildJsonObject {
                if (profile.email.isBlank() && email.isNotBlank()) {
                    put("email", email)
                    needsUpdate = true
                }
                if ((profile.username.startsWith("user_") || profile.username != username) && username.isNotBlank()) {
                    put("username", username)
                    needsUpdate = true
                }
                if ((profile.displayName.startsWith("user_") || profile.displayName != displayName) && displayName.isNotBlank()) {
                    put("display_name", displayName)
                    needsUpdate = true
                }
                if (profile.avatarLetter != avatarLetter && avatarLetter.isNotBlank()) {
                    put("avatar_letter", avatarLetter)
                    needsUpdate = true
                }
                if (profile.languagePref != "FA") {
                    put("language_pref", "FA")
                    needsUpdate = true
                }
            }
            if (needsUpdate) {
                try {
                    supabaseClient.postgrest["profiles"].update(updateJson) {
                        filter {
                            eq("id", finalUserId)
                        }
                    }
                    // Refetch profile to make sure everything is synchronized
                    profile = try {
                        supabaseClient.postgrest["profiles"].select {
                            filter {
                                eq("id", finalUserId)
                            }
                        }.decodeSingle<UserProfile>()
                    } catch (e: Exception) {
                        supabaseClient.postgrest["profiles"].select(columns = io.github.jan.supabase.postgrest.query.Columns.raw("id, username, display_name, bio, avatar_url, avatar_letter, avatar_color, language_pref, fcm_token, username_changed_at, created_at, updated_at")) {
                            filter {
                                eq("id", finalUserId)
                            }
                        }.decodeSingle<UserProfile>()
                    }
                } catch (updateErr: Exception) {
                    val msg = updateErr.message ?: ""
                    if (msg.contains("email", ignoreCase = true) && msg.contains("column", ignoreCase = true)) {
                        // Email column might not exist or be writable, try updating without email
                        val safeUpdateJson = buildJsonObject {
                            if ((profile.username.startsWith("user_") || profile.username != username) && username.isNotBlank()) {
                                put("username", username)
                            }
                            if ((profile.displayName.startsWith("user_") || profile.displayName != displayName) && displayName.isNotBlank()) {
                                put("display_name", displayName)
                            }
                            if (profile.avatarLetter != avatarLetter && avatarLetter.isNotBlank()) {
                                put("avatar_letter", avatarLetter)
                            }
                            put("language_pref", "FA")
                        }
                        try {
                            supabaseClient.postgrest["profiles"].update(safeUpdateJson) {
                                filter {
                                    eq("id", finalUserId)
                                }
                            }
                            profile = try {
                                supabaseClient.postgrest["profiles"].select {
                                    filter {
                                        eq("id", finalUserId)
                                    }
                                }.decodeSingle<UserProfile>()
                            } catch (e: Exception) {
                                supabaseClient.postgrest["profiles"].select(columns = io.github.jan.supabase.postgrest.query.Columns.raw("id, username, display_name, bio, avatar_url, avatar_letter, avatar_color, language_pref, fcm_token, username_changed_at, created_at, updated_at")) {
                                    filter {
                                        eq("id", finalUserId)
                                    }
                                }.decodeSingle<UserProfile>()
                            }
                        } catch (finalErr: Exception) {
                            timber.log.Timber.e(finalErr, "Failed to update profile details without email")
                        }
                    } else {
                        timber.log.Timber.e(updateErr, "Failed to update profile details")
                    }
                }
            }
        } else {
            profile = ensureProfileExists(
                userId = finalUserId,
                email = email,
                username = username,
                displayName = displayName
            )
        }

        profile
    }

    suspend fun restoreSession(): Result<UserProfile> = runCatching {
        if (DemoData.isDemoMode) {
            return@runCatching DemoData.currentUser
        }
        val token = sessionStore.accessToken.first() ?: throw Exception("No saved session")
        val userId = sessionStore.userId.first() ?: throw Exception("No saved user ID")
        val refreshToken = sessionStore.refreshToken.first() ?: ""
        val session = io.github.jan.supabase.gotrue.user.UserSession(
            accessToken = token,
            refreshToken = refreshToken,
            expiresIn = 3600L,
            tokenType = "bearer",
            user = null
        )
        supabaseClient.auth.importSession(session = session)
        SupabaseClientProvider.activeUserIdInMemory = userId
        // Verify session is valid by fetching profile
        ensureProfileExists(
            userId = userId,
            email = "",
            username = "user_" + userId.take(4),
            displayName = "User " + userId.take(4)
        )
    }.recoverCatching { error ->
        if (DemoData.isDemoMode) {
            DemoData.currentUser
        } else {
            throw error
        }
    }

    suspend fun signOut() {
        DemoData.forceDemoMode = false
        runCatching { supabaseClient.auth.signOut() }
        sessionStore.clearSession()
        runCatching { DemoData.resetToDefaults() }
    }

    suspend fun isLoggedIn(): Boolean = sessionStore.isLoggedIn()

    private suspend fun ensureProfileExists(
        userId: String,
        email: String,
        username: String,
        displayName: String
    ): UserProfile {
        val existingProfile = try {
            try {
                supabaseClient.postgrest["profiles"].select {
                    filter {
                        eq("id", userId)
                    }
                }.decodeSingle<UserProfile>()
            } catch (e: Exception) {
                val errMsg = e.message ?: ""
                if (errMsg.contains("email", ignoreCase = true) && errMsg.contains("column", ignoreCase = true)) {
                    supabaseClient.postgrest["profiles"].select(columns = io.github.jan.supabase.postgrest.query.Columns.raw("id, username, display_name, bio, avatar_url, avatar_letter, avatar_color, language_pref, fcm_token, username_changed_at, created_at, updated_at")) {
                        filter {
                            eq("id", userId)
                        }
                    }.decodeSingle<UserProfile>()
                } else {
                    throw e
                }
            }
        } catch (e: Exception) {
            null
        }

        if (existingProfile != null) {
            if (existingProfile.email.isBlank() && email.isNotBlank()) {
                try {
                    supabaseClient.postgrest["profiles"].update({
                        set("email", email)
                    }) {
                        filter {
                            eq("id", userId)
                        }
                    }
                    return existingProfile.copy(email = email)
                } catch (updateErr: Exception) {
                    val msg = updateErr.message ?: ""
                    if (!msg.contains("email", ignoreCase = true) || !msg.contains("column", ignoreCase = true)) {
                        Timber.e(updateErr, "Failed to update profile email in ensureProfileExists")
                    }
                }
            }
            return existingProfile
        }

        // Profile is missing from database! Let's insert it.
        val insertJson = buildJsonObject {
            put("id", userId)
            put("username", username)
            put("display_name", displayName)
            put("email", email)
            put("bio", "")
            put("language_pref", "FA")
        }
        try {
            supabaseClient.postgrest["profiles"].insert(insertJson)
        } catch (insertError: Exception) {
            val errMsg = insertError.message ?: ""
            val randomUsername = username + "_" + (1000..9999).random()
            if (errMsg.contains("email", ignoreCase = true) && errMsg.contains("column", ignoreCase = true)) {
                val insertJsonNoEmail = buildJsonObject {
                    put("id", userId)
                    put("username", username)
                    put("display_name", displayName)
                    put("bio", "")
                    put("language_pref", "FA")
                }
                try {
                    supabaseClient.postgrest["profiles"].insert(insertJsonNoEmail)
                } catch (insertError2: Exception) {
                    val safeJsonNoEmail = buildJsonObject {
                        put("id", userId)
                        put("username", randomUsername)
                        put("display_name", displayName)
                        put("bio", "")
                        put("language_pref", "FA")
                    }
                    supabaseClient.postgrest["profiles"].insert(safeJsonNoEmail)
                }
            } else {
                // If unique username violation, try with random suffix
                val safeJson = buildJsonObject {
                    put("id", userId)
                    put("username", randomUsername)
                    put("display_name", displayName)
                    put("email", email)
                    put("bio", "")
                    put("language_pref", "FA")
                }
                try {
                    supabaseClient.postgrest["profiles"].insert(safeJson)
                } catch (insertError3: Exception) {
                    val errMsg3 = insertError3.message ?: ""
                    if (errMsg3.contains("email", ignoreCase = true) && errMsg3.contains("column", ignoreCase = true)) {
                        val safeJsonNoEmail = buildJsonObject {
                            put("id", userId)
                            put("username", randomUsername)
                            put("display_name", displayName)
                            put("bio", "")
                            put("language_pref", "FA")
                        }
                        supabaseClient.postgrest["profiles"].insert(safeJsonNoEmail)
                    } else {
                        throw insertError3
                    }
                }
            }
        }
        
        // Fetch and return the newly created profile
        return try {
            supabaseClient.postgrest["profiles"].select {
                filter {
                    eq("id", userId)
                }
            }.decodeSingle<UserProfile>()
        } catch (e: Exception) {
            supabaseClient.postgrest["profiles"].select(columns = io.github.jan.supabase.postgrest.query.Columns.raw("id, username, display_name, bio, avatar_url, avatar_letter, avatar_color, language_pref, fcm_token, username_changed_at, created_at, updated_at")) {
                filter {
                    eq("id", userId)
                }
            }.decodeSingle<UserProfile>()
        }
    }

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
