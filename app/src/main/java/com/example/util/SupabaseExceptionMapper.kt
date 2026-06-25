package com.example.util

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
fun mapSupabaseException(error: Throwable): EkipError {
    val msg = error.message ?: ""

    return when {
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
