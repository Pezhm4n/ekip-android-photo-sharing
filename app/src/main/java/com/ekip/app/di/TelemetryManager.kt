package com.ekip.app.di

import android.util.Log
import com.ekip.app.util.EkipError
import com.ekip.app.util.mapSupabaseException
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Central telemetry manager for Ekip.
 * Handles crash reporting, error logging, and performance tracking.
 * Injects into [SupabaseExceptionMapper] to automatically report backend errors.
 */
@Singleton
class TelemetryManager @Inject constructor() {

    /**
     * Log a non-fatal exception with context.
     */
    fun logException(tag: String, message: String, throwable: Throwable? = null) {
        Timber.tag(tag).w(throwable, message)
        // TODO: Integrate Firebase Crashlytics here when enabled
        // FirebaseCrashlytics.getInstance().recordException(throwable ?: Exception(message))
    }

    /**
     * Log a parsed [EkipError] from any repository or ViewModel.
     */
    fun logEkipError(tag: String, error: EkipError, throwable: Throwable? = null) {
        Timber.tag(tag).w(throwable, "EkipError: $error")
        // TODO: Record as non-fatal Firebase Crashlytics event
        // FirebaseCrashlytics.getInstance().recordException(
        //     throwable ?: RuntimeException("EkipError: ${error::class.simpleName} — ${error.message}")
        // )
    }

    /**
     * Log a user action for analytics.
     */
    fun logUserAction(action: String, metadata: Map<String, Any> = emptyMap()) {
        Timber.tag("Analytics").d("UserAction: $action $metadata")
        // TODO: Send to Firebase Analytics
        // firebaseAnalytics.logEvent(action, metadata.toBundle())
    }

    /**
     * Set user properties for crash reporting context.
     */
    fun setUserProperty(key: String, value: String) {
        Timber.tag("Analytics").d("UserProperty: $key = $value")
        // TODO: FirebaseCrashlytics.getInstance().setCustomKey(key, value)
    }

    /**
     * Set user identifier for crash reporting (anonymized).
     */
    fun setUserId(userId: String) {
        Timber.tag("Analytics").d("UserId set: ${userId.take(8)}...")
        // TODO: FirebaseCrashlytics.getInstance().setUserId(userId)
    }

    companion object {
        const val TAG = "Telemetry"
    }
}
