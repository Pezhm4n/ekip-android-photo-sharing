# ── Ekip ProGuard / R8 Rules ──────────────────────────────────────────────
# This file contains all rules needed for the Ekip Android app.
# Keep Jetpack Compose, Kotlin Serialization, Ktor, Supabase, Room, Coil, and Hilt.

# ── Kotlin ─────────────────────────────────────────────────────────────
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-dontwarn kotlin.**

# ── Kotlinx Serialization ───────────────────────────────────────────────
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.ekip.app.**$$serializer { *; }
-keepclassmembers class com.ekip.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.ekip.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# ── Kotlinx Coroutines ─────────────────────────────────────────────────
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**
-dontwarn kotlinx.coroutines.debug.**

# ── Jetpack Compose ────────────────────────────────────────────────────
-keep,allowobfuscation class androidx.compose.** { *; }
-dontwarn androidx.compose.**
-keep class * extends androidx.compose.ui.text.font.Font { *; }
-dontusemixedcaseclassnames

# ── Room ───────────────────────────────────────────────────────────────
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao class *
-dontwarn androidx.room.paging.**

# ── Hilt / Dagger ─────────────────────────────────────────────────────
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }
-dontwarn dagger.hilt.**
-dontwarn javax.inject.**

# ── Ktor ───────────────────────────────────────────────────────────────
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-dontwarn org.slf4j.**

# ── Supabase ───────────────────────────────────────────────────────────
-keep class io.github.jan.supabase.** { *; }
-dontwarn io.github.jan.supabase.**

# ── Coil ───────────────────────────────────────────────────────────────
-keep class coil.** { *; }
-dontwarn coil.**
-dontwarn okhttp3.internal.platform.**
-dontwarn com.bumptech.glide.**

# ── OkHttp ─────────────────────────────────────────────────────────────
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }

# ── Firebase ───────────────────────────────────────────────────────────
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.android.gms.**

# ── Retrofit / Moshi ──────────────────────────────────────────────────
-keepattributes Signature
-keepattributes *Annotation*
-keep class retrofit2.** { *; }
-dontwarn retrofit2.**
-keep class com.squareup.moshi.** { *; }
-dontwarn com.squareup.moshi.**

# ── CameraX ────────────────────────────────────────────────────────────
-keep class androidx.camera.** { *; }
-dontwarn androidx.camera.**

# ── ML Kit ─────────────────────────────────────────────────────────────
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**

# ── Play Services ──────────────────────────────────────────────────────
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.android.gms.**

# ── Timber ─────────────────────────────────────────────────────────────
-keep class timber.log.Timber { *; }
-dontwarn timber.log.Timber

# ── Ekip App Models ────────────────────────────────────────────────────
-keep class com.ekip.app.data.model.** { *; }
-keep class com.ekip.app.data.local.** { *; }
-keep class com.ekip.app.util.EkipError { *; }
-keep class com.ekip.app.di.** { *; }
