# Panduan Instalasi & Build — E-Modul Parijoto

## 1. Prasyarat Lingkungan Pengembangan
- **Android Studio**: Narwhal / Koala atau versi kompatibel AGP `9.1.1`
- **JDK**: Java 17 atau Java 21 (kompilasi target `JavaVersion.VERSION_11`)
- **Android SDK**: `compileSdk = 36`, `targetSdk = 36`, `minSdk = 24`
- **Gradle Wrapper**: Gunakan `./gradlew` yang tersedia di root proyek (jangan membuat atau mengubah `local.properties` secara manual bila variabel `ANDROID_SDK_ROOT` sudah disetel di CI/container).

## 2. Langkah Instalasi dari Source Code
1. Pastikan file konfigurasi Firebase `app/google-services.json` dan `app/src/main/res/values/firebase_applet_config.xml` tersedia sesuai proyek Firebase Anda.
2. Periksa `.env.example` jika menggunakan variabel build tambahan. Jangan menyimpan kunci rahasia atau password di repository.
3. Sinkronkan proyek dan kompilasi versi debug:
   ```bash
   ./gradlew :app:assembleDebug
   ```
   Hasil APK debug berada di:
   `app/build/outputs/apk/debug/app-debug.apk`

## 3. Pengujian & Pemeriksaan Kualitas
- **Unit & Integration Test (JVM + Robolectric)**:
  ```bash
  ./gradlew :app:testDebugUnitTest
  ```
- **Android Lint**:
  ```bash
  ./gradlew :app:lintDebug
  ```

## 4. Konfigurasi Signing Release yang Aman
Konfigurasi `signingConfigs.release` pada `app/build.gradle.kts` membaca kredensial secara dinamis dari **environment variables**, sehingga **tidak ada password atau keystore produksi yang disimpan di source code**:
- `KEYSTORE_PATH`: Path file keystore upload `.jks` (default fallback lokal: `${rootDir}/my-upload-key.jks`)
- `STORE_PASSWORD`: Password keystore
- `KEY_PASSWORD`: Password key dengan alias `upload`

### Cara Menyiapkan Keystore & Build Release
1. Buat upload keystore di luar repositori (simpan salinannya di brankas kredensial tim):
   ```bash
   keytool -genkeypair -v -keystore ~/keys/parijoto-upload-key.jks \
     -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
2. Ekspor variabel lingkungan pada terminal/CI sebelum menjalankan build release (jangan commit file keystore maupun password ke Git):
   ```bash
   export KEYSTORE_PATH="$HOME/keys/parijoto-upload-key.jks"
   export STORE_PASSWORD="<isi_dari_secret_manager>"
   export KEY_PASSWORD="<isi_dari_secret_manager>"
   ./gradlew :app:assembleRelease
   ```
3. Untuk distribusi Google Play Store, bangun Android App Bundle (`.aab`):
   ```bash
   ./gradlew :app:bundleRelease
   ```
4. Daftarkan **SHA-1** dan **SHA-256** dari sertifikat signing release ke **Firebase Console → Project Settings → Your Apps** agar Google Sign-In melalui Credential Manager tetap berfungsi pada APK/AAB release.
