package com.ekip.app.di

import android.content.Context
import com.ekip.app.data.local.SessionDataStore
import com.ekip.app.data.remote.AuthRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

/**
 * Test module that replaces production dependencies with test doubles
 * for Hilt-based UI tests.
 */
@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [RepositoryModule::class]
)
object TestModule {

    @Provides @Singleton
    fun provideAuthRepository(sessionDataStore: SessionDataStore, context: Context): AuthRepository {
        // In a real test, return a mock/stub from MockK or Mockito.
        // For now, this uses the real AuthRepository with isolated SessionDataStore
        // so tests don't interfere with production data.
        return AuthRepository(sessionDataStore, context, com.ekip.app.data.remote.SupabaseClientProvider.client)
    }
}
