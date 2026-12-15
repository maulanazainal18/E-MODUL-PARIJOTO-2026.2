package com.example.security

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/**
 * Konfigurasi App Check khusus varian release menggunakan PlayIntegrityAppCheckProviderFactory.
 * Enforcement di Firebase Console/backend tetap dimatikan hingga pengujian rilis selesai.
 */
object AppCheckInstaller {
    private const val TAG = "AppCheckInstaller"

    fun install(context: Context) {
        val apps = FirebaseApp.getApps(context)
        val app = if (apps.isEmpty()) FirebaseApp.initializeApp(context) else apps.firstOrNull()
        if (app == null) {
            Log.w(TAG, "FirebaseApp belum terinisialisasi; melewati pemasangan App Check Play Integrity.")
            return
        }
        val appCheck = FirebaseAppCheck.getInstance(app)
        appCheck.installAppCheckProviderFactory(
            PlayIntegrityAppCheckProviderFactory.getInstance()
        )
        Log.i(TAG, "Firebase App Check (Play Integrity Provider) aktif tanpa enforcement.")
    }
}
