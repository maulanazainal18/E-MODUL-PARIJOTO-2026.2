package com.example

import android.app.Application
import android.util.Log
import com.example.security.AppCheckInstaller
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class ParijotoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching {
            AppCheckInstaller.install(this)
        }.onFailure { error ->
            Log.w("ParijotoApp", "App Check belum dapat dipasang pada environment ini: ${error.message}")
        }
    }
}
