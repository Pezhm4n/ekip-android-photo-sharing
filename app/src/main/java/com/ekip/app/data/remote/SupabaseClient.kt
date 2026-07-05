package com.ekip.app.data.remote

import io.github.jan.supabase.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage

object SupabaseClientProvider {
    private var customClient: SupabaseClient? = null
    var activeUserIdInMemory: String? = null

    val client: SupabaseClient
        get() {
            customClient?.let { return it }

            val url = com.ekip.app.BuildConfig.SUPABASE_URL
            val key = com.ekip.app.BuildConfig.SUPABASE_ANON_KEY

            val c = createSupabaseClient(
                supabaseUrl = url,
                supabaseKey = key
            ) {
                defaultSerializer = io.github.jan.supabase.serializer.KotlinXSerializer(kotlinx.serialization.json.Json {
                    ignoreUnknownKeys = true
                    coerceInputValues = true
                    encodeDefaults = true
                })
                install(Auth)
                install(Postgrest)
                install(Storage)
                install(Realtime)
            }
            customClient = c
            return c
        }

    fun resetClient() {
        customClient = null
    }
}
