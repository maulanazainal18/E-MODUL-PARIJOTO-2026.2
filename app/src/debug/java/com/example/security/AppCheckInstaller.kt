package com.example.security

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Konfigurasi App Check khusus varian debug menggunakan DebugAppCheckProviderFactory.
 * Token debug dicatat oleh SDK di Logcat agar dapat didaftarkan di Firebase Console tanpa enforcement.
 */
object AppCheckInstaller {
    private const val TAG = "AppCheckInstaller"

    fun install(context: Context) {
        val apps = FirebaseApp.getApps(context)
        val app = if (apps.isEmpty()) FirebaseApp.initializeApp(context) else apps.firstOrNull()
        if (app == null) {
            Log.w(TAG, "FirebaseApp belum terinisialisasi; melewati pemasangan App Check Debug.")
            return
        }
        val appCheck = FirebaseAppCheck.getInstance(app)
        appCheck.installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )
        Log.i(TAG, "Firebase App Check (Debug Provider) aktif tanpa enforcement.")
    }
}
