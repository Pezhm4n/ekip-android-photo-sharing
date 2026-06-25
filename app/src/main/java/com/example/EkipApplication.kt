package com.example

import android.app.Application
import com.example.di.TelemetryManager
import com.example.util.SupabaseExceptionMapper
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber
import javax.inject.Inject

@HiltAndroidApp
class EkipApplication : Application() {

    @Inject lateinit var telemetryManager: TelemetryManager

    override fun onCreate() {
        super.onCreate()
        instance = this
        SupabaseExceptionMapper.init(telemetryManager)
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
    }

    companion object {
        lateinit var instance: EkipApplication
            private set
    }
}
