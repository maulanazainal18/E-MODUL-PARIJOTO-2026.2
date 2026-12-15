# Daftar Dependency & Plugin — E-Modul Parijoto

Seluruh versi dikelola terpusat melalui Version Catalog (`gradle/libs.versions.toml`) dan diaktifkan seperlunya di `app/build.gradle.kts` (dependensi tidak terpakai telah dinonaktifkan untuk menjaga ukuran APK dan kecepatan kompilasi).

## 1. Gradle Plugins & Build Toolchain
| Komponen | Versi | Keterangan |
|---|---|---|
| Android Gradle Plugin (`com.android.application`) | `9.1.1` | Toolchain build Android (compileSdk 36, targetSdk 36, minSdk 24) |
| Kotlin Compose Compiler (`org.jetbrains.kotlin.plugin.compose`) | `2.4.21` | Kompilasi Jetpack Compose |
| Kotlin Serialization (`org.jetbrains.kotlin.plugin.serialization`) | `2.4.21` | Rute navigasi type-safe & serialisasi draf lokal (`OfflineDraftStore`) |
| Google DevTools KSP (`com.google.devtools.ksp`) | `2.3.14` | Pemrosesan anotasi Hilt |
| Hilt Android (`com.google.dagger.hilt.android`) | `2.61` | Dependency Injection |
| Google Services (`com.google.gms.google-services`) | `4.5.0` | Integrasi `google-services.json` |
| Secrets Gradle Plugin | `2.0.1` | Pengelolaan konfigurasi lingkungan berbasis `.env` / `.env.example` |

## 2. Library Produksi (`implementation`)
| Library | Versi / BoM | Fungsi dalam Aplikasi |
|---|---|---|
| `androidx.compose.bom` (`ui`, `ui-graphics`, `material3`, `material-icons-core`, `material-icons-extended`, `ui-tooling-preview`) | `2024.09.00` | Antarmuka Material Design 3 dan ikonografi |
| `androidx.core:core-ktx` | `1.18.0` | Ekstensi inti Android & `PdfRenderer` / sistem |
| `androidx.activity:activity-compose` | `1.10.1` | `enableEdgeToEdge()`, `BackHandler`, `PickVisualMedia` |
| `androidx.lifecycle` (`runtime-ktx`, `runtime-compose`, `viewmodel-compose`) | `2.8.7` | `ViewModel`, `StateFlow`, `collectAsStateWithLifecycle` |
| `androidx.navigation:navigation-compose` | `2.8.9` | Navigasi antar layar type-safe (`@Serializable`) |
| `androidx.hilt:hilt-navigation-compose` & `com.google.dagger:hilt-android` | `1.2.0` / `2.61` | Injeksi `ViewModel` dan repositori Firebase |
| `com.google.firebase:firebase-bom` | `35.1.0` | Penyelarasan versi Firebase SDK |
| `firebase-auth` | Mengikuti `firebase-bom` | Autentikasi akun Google Firebase |
| `firebase-firestore` | Mengikuti `firebase-bom` | Penyimpanan & sinkronisasi real-time Cloud Firestore |
| `firebase-storage` | Mengikuti `firebase-bom` | Akses PDF modul berizin & unggah lampiran gambar |
| `androidx.credentials` & `credentials-play-services-auth` | `1.5.0` | Android Credential Manager untuk Google Sign-In |
| `com.google.android.libraries.identity.googleid:googleid` | `1.1.1` | `GetSignInWithGoogleOption` & `GetGoogleIdOption` |
| `io.coil-kt:coil-compose` | `2.7.0` | Pemuatan foto profil pengguna |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android` & `core` | `1.10.2` | Konkurensi asinkron & `Flow` |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | `1.10.0` | Serialisasi JSON draf lokal & navigasi |

## 3. Library Pengujian (`testImplementation` & `debugImplementation`)
- `junit:junit` (`4.13.2`), `androidx.test:core` (`1.6.1`), `androidx.test.ext:junit` (`1.3.0`)
- `org.jetbrains.kotlinx:kotlinx-coroutines-test` (`1.10.2`)
- `org.robolectric:robolectric` (`4.16.1`) & `androidx.compose.ui:ui-test-junit4`
- `androidx.compose.ui:ui-test-manifest` & `androidx.compose.ui:ui-tooling` (khusus build debug)
