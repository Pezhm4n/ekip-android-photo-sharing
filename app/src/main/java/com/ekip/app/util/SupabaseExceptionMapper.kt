package com.ekip.app.util

import com.ekip.app.di.TelemetryManager
import timber.log.Timber

/**
 * Sealed interface representing all possible errors in the Ekip app.
 * Provides a typed way to handle errors across ViewModels and UI.
 */
sealed interface EkipError {
    /** Network connectivity issues or timeout */
    data class Network(val message: String, val cause: Throwable? = null) : EkipError

    /** Authentication errors (expired session, invalid credentials) */
    data class Auth(val message: String, val requiresRelogin: Boolean = false) : EkipError

    /** Input validation errors */
    data class Validation(val message: String, val field: String? = null) : EkipError

    /** Permission denied (RLS violation 42501) */
    data class Permission(val message: String) : EkipError

    /** Resource not found (404) */
    data class NotFound(val message: String, val entityType: String? = null) : EkipError

    /** Database constraint errors (23514, unique violations) */
    data class Database(val message: String, val code: String? = null) : EkipError

    /** Storage upload/retrieval errors */
    data class Storage(val message: String) : EkipError

    /** Catch-all for unknown errors */
    data class Unknown(val message: String) : EkipError
}

/**
 * Maps Supabase/Ktor exceptions to typed [EkipError] instances.
 * Checks error messages for known patterns from Supabase Postgrest/Auth/Storage.
 *
 * Usage:
 * ```
 * runCatching { ... }
 *     .mapError { mapSupabaseException(it) }
 * ```
 */
object SupabaseExceptionMapper {

    private var telemetry: TelemetryManager? = null

    /**
     * Initialize the mapper with a [TelemetryManager] instance for error reporting.
     * Called once from [com.ekip.app.EkipApplication.onCreate].
     */
    fun init(telemetryManager: TelemetryManager) {
        telemetry = telemetryManager
        Timber.d("SupabaseExceptionMapper initialized with TelemetryManager")
    }

    /**
     * Maps a [Throwable] to a typed [EkipError], logging via TelemetryManager.
     */
    fun map(error: Throwable): EkipError {
        val mapped = mapSupabaseException(error)
        telemetry?.let { tm ->
            tm.logEkipError("Mapper", mapped, error)
        }
        return mapped
    }

    /**
     * Converts [EkipError] to a user-friendly bilingual display string.
     */
    fun toUserMessage(error: EkipError): String = when (error) {
        is EkipError.Network -> "خطای شبکه | Network error: ${error.message}"
        is EkipError.Auth -> "خطای احراز هویت | Auth error: ${error.message}"
        is EkipError.Validation -> "خطای اعتبارسنجی | Validation: ${error.message}"
        is EkipError.Permission -> "دسترسی محدود | Permission denied: ${error.message}"
        is EkipError.NotFound -> "یافت نشد | Not found: ${error.message}"
        is EkipError.Database -> "خطای پایگاه داده | Database error: ${error.message}"
        is EkipError.Storage -> "خطای ذخیره‌سازی | Storage error: ${error.message}"
        is EkipError.Unknown -> "خطای ناشناخته | Unknown error: ${error.message}"
    }
}

/**
 * Extension function on [Result] to transform the error side.
 * Enables clean chaining: `runCatching { ... }.mapError { mapSupabaseException(it) }`
 */
fun <T> Result<T>.mapError(transform: (Throwable) -> Throwable): Result<T> {
    return this.fold(
        onSuccess = { Result.success(it) },
        onFailure = { Result.failure(transform(it)) }
    )
}

fun mapSupabaseException(error: Throwable): EkipError {
    val msg = error.message ?: ""

    return when {
        // ── Rate Limits ───────────────────────────────────────────────
        msg.contains("rate limit", ignoreCase = true) || msg.contains("rate_limit", ignoreCase = true) ->
            EkipError.Auth(
                message = "تعداد درخواست‌های شما بیش از حد مجاز است. لطفاً چند دقیقه دیگر مجدداً تلاش کنید. | Too many requests. Please wait a few minutes and try again."
            )

        // ── Email Confirmation Required ───────────────────────────────
        msg.contains("EMAIL_CONFIRMATION_REQUIRED") || msg.contains("Email not confirmed") || 
            msg.contains("confirm your email") || msg.contains("email_not_confirmed") ->
            EkipError.Auth(
                message = "تایید ایمیل در سوبابیس شما فعال است. برای ورود بدون تایید ایمیل، لطفاً به پنل سوبابیس خود (Authentication -> Providers -> Email) بروید و گزینه 'Confirm email' را غیرفعال (خاموش) کنید. | Email confirmation is enabled. Please disable 'Confirm email' in Supabase Dashboard under Authentication -> Providers -> Email to log in directly without verification."
            )

        // ── Invalid Credentials ───────────────────────────────────────
        msg.contains("invalid login", ignoreCase = true) || msg.contains("invalid_credentials", ignoreCase = true) || 
            msg.contains("Invalid login credentials", ignoreCase = true) ->
            EkipError.Auth(
                message = "نام کاربری یا رمز عبور اشتباه است. | Incorrect username or password."
            )

        // ── Permission / RLS ──────────────────────────────────────────
        msg.contains("42501") || msg.contains("P0001") ->
            EkipError.Permission(
                when {
                    msg.contains("insert") || msg.contains("INSERT") ->
                        "You don't have permission to add this resource"
                    msg.contains("delete") || msg.contains("DELETE") ->
                        "You don't have permission to delete this resource"
                    msg.contains("update") || msg.contains("UPDATE") ->
                        "You don't have permission to update this resource"
                    else -> "Permission denied"
                }
            )

        // ── Authentication / JWT ──────────────────────────────────────
        msg.contains("401") || msg.contains("JWT") || msg.contains("jwt") ->
            EkipError.Auth(
                message = if (msg.contains("expired")) {
                    "Session expired. Please log in again."
                } else {
                    "Authentication failed. Please log in again."
                },
                requiresRelogin = true
            )

        // ── Not Found ─────────────────────────────────────────────────
        msg.contains("404") || (msg.contains("not found") && !msg.contains("constraint")) ->
            EkipError.NotFound(
                message = "The requested resource was not found",
                entityType = when {
                    msg.contains("photo", ignoreCase = true) -> "photo"
                    msg.contains("album", ignoreCase = true) -> "album"
                    msg.contains("group", ignoreCase = true) -> "group"
                    msg.contains("profile", ignoreCase = true) -> "profile"
                    else -> null
                }
            )

        // ── Database constraints ──────────────────────────────────────
        msg.contains("23514") ->
            EkipError.Database("Database constraint violated", code = "23514")
        msg.contains("23505") ->
            EkipError.Database("This resource already exists", code = "23505")

        // ── Network ───────────────────────────────────────────────────
        msg.contains("timeout", ignoreCase = true) || msg.contains("timed out", ignoreCase = true) ->
            EkipError.Network("Connection timed out. Please check your internet.", error)
        msg.contains("network", ignoreCase = true) || msg.contains("resolve", ignoreCase = true) ||
            msg.contains("Unable to resolve host", ignoreCase = true) ||
            msg.contains("Failed to connect", ignoreCase = true) ->
            EkipError.Network("No internet connection. Please try again.", error)

        // ── Storage ───────────────────────────────────────────────────
        msg.contains("storage", ignoreCase = true) || msg.contains("upload", ignoreCase = true) ->
            EkipError.Storage("File operation failed. Please try again.")

        // ── Validation ────────────────────────────────────────────────
        msg.contains("constraint") || msg.contains("validation") ->
            EkipError.Validation(msg)

        // ── Fallback ──────────────────────────────────────────────────
        else -> EkipError.Unknown(msg)
    }
}
