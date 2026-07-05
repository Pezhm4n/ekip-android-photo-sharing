package com.ekip.app.di

import android.content.Context
import com.ekip.app.data.local.EkipDatabase
import com.ekip.app.data.local.SessionDataStore
import com.ekip.app.data.remote.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides @Singleton
    fun provideSessionDataStore(@ApplicationContext context: Context): SessionDataStore {
        return SessionDataStore(context)
    }

    @Provides @Singleton
    fun provideAuthRepository(
        @ApplicationContext context: Context,
        sessionDataStore: SessionDataStore
    ): AuthRepository {
        return AuthRepository(context, sessionDataStore)
    }

    @Provides @Singleton
    fun provideGroupRepository(
        supabaseClient: SupabaseClient,
        sessionDataStore: SessionDataStore
    ): GroupRepository {
        return GroupRepository(supabaseClient, sessionDataStore)
    }

    @Provides @Singleton
    fun provideAlbumRepository(
        supabaseClient: SupabaseClient,
        sessionDataStore: SessionDataStore
    ): AlbumRepository {
        return AlbumRepository(supabaseClient, sessionDataStore)
    }

    @Provides @Singleton
    fun providePhotoRepository(
        supabaseClient: SupabaseClient,
        sessionDataStore: SessionDataStore
    ): PhotoRepository {
        return PhotoRepository(supabaseClient, sessionDataStore)
    }

    @Provides @Singleton
    fun provideProfileRepository(
        supabaseClient: SupabaseClient,
        sessionDataStore: SessionDataStore
    ): ProfileRepository {
        return ProfileRepository(supabaseClient, sessionDataStore)
    }

    @Provides @Singleton
    fun provideNotificationRepository(
        supabaseClient: SupabaseClient,
        sessionDataStore: SessionDataStore
    ): NotificationRepository {
        return NotificationRepository(supabaseClient, sessionDataStore)
    }

    @Provides @Singleton
    fun provideEkipDatabase(@ApplicationContext context: Context): EkipDatabase {
        return EkipDatabase.getInstance(context)
    }
}
