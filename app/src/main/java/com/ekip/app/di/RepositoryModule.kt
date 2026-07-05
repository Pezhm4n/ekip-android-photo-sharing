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
        return AuthRepository(sessionDataStore, context)
    }

    @Provides @Singleton
    fun provideGroupRepository(): GroupRepository {
        return GroupRepository()
    }

    @Provides @Singleton
    fun provideAlbumRepository(): AlbumRepository {
        return AlbumRepository()
    }

    @Provides @Singleton
    fun providePhotoRepository(): PhotoRepository {
        return PhotoRepository()
    }

    @Provides @Singleton
    fun provideProfileRepository(): ProfileRepository {
        return ProfileRepository()
    }

    @Provides @Singleton
    fun provideNotificationRepository(): NotificationRepository {
        return NotificationRepository()
    }

    @Provides @Singleton
    fun provideEkipDatabase(@ApplicationContext context: Context): EkipDatabase {
        return EkipDatabase.getInstance(context)
    }
}
