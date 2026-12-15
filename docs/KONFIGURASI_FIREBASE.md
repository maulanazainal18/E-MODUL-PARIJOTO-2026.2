# Panduan Konfigurasi Firebase — E-Modul Parijoto

## 1. Komponen Firebase yang Digunakan
1. **Firebase Authentication** (hanya penyedia **Google Sign-In**).
2. **Cloud Firestore** (database bernama `ai-studio-android-emodulpa-8894a454-7b33-438f-8c89-7421efd0c33d` sesuai `app/src/main/res/values/firebase_applet_config.xml`).
3. **Cloud Functions for Firebase v2** (`/functions/index.js`) untuk penilaian otomatis pilihan ganda dan penulisan log audit tepercaya.
4. **Firebase Storage** untuk dokumen PDF berizin, lampiran bukti CER Fase 4, dan media poster kampanye digital.
5. **Firebase App Check** (opsional/disarankan untuk rilis produksi via Play Integrity).

## 2. Konfigurasi Firebase Authentication & SHA Fingerprints
1. Buka **Firebase Console → Authentication → Sign-in method**.
2. Aktifkan hanya **Google**. Pastikan Anonymous Auth dan Email/Password tetap **nonaktif**.
3. Daftarkan fingerprint **SHA-1** dan **SHA-256** untuk:
   - Sertifikat `debug.keystore` (untuk pengujian lokal), dan
   - Sertifikat **upload/Play App Signing** (untuk build release).
4. Unduh `google-services.json` terbaru ke `app/google-services.json` dan pastikan ID Web Client Google (`default_web_client_id`) tercantum di dalamnya.

## 3. Pendaftaran Akun Sekolah (`approved_emails` & `users/{uid}`)
Aplikasi menerapkan kebijakan **zero auto-provisioning**: berhasil login Google tidak otomatis membuat akun guru atau murid.
1. Tambahkan dokumen daftar putih email sekolah di `/approved_emails/{email_lowercase}`:
   ```json
   {
     "email": "guru.biologi@sekolah.sch.id",
     "role": "TEACHER",
     "schoolId": "sman_1_kudus",
     "schoolName": "SMA Negeri 1 Kudus",
     "displayName": "Ibu Sari, S.Pd.",
     "active": true
   }
   ```
2. Atau buat langsung dokumen profil `/users/{uid}` dengan field wajib:
   - `uid`, `email`, `displayName`, `photoUrl`
   - `role`: `"TEACHER"` atau `"STUDENT"` (tidak ada `ADMIN`)
   - `schoolId`, `schoolName`, `teacherNumber` / `studentNumber`
   - `isApproved`: `true`
   - `createdAt`, `updatedAt` (Firestore Timestamp)

## 4. Deploy Rules & Cloud Functions
1. Deploy `firestore.rules` dan indeks sesuai `firebase.json`:
   ```bash
   firebase deploy --only firestore:rules
   ```
2. Deploy fungsi server-side (`/functions/index.js`) agar koreksi PG berjalan otomatis saat murid menekan *Kumpulkan Final*:
   ```bash
   cd functions && npm install && cd ..
   firebase deploy --only functions
   ```
   Pastikan `DATABASE_ID` pada `functions/index.js` sama dengan `R.string.firestore_database_id`.

## 5. Konfigurasi Firebase Storage & PDF Berizin
1. Aktifkan **Firebase Storage** di Firebase Console.
2. Terapkan isi `storage.rules` pada tab **Storage → Rules** di Firebase Console.
   - *Catatan*: Periksa dukungan referensi lintas-database `firestore.exists(/databases/.../documents/...)` di konsol Firebase Anda. Jika bucket Storage proyek Anda hanya mendukung referensi ke database `(default)`, sesuaikan path database atau sinkronkan izin akses modul sebelum mengunggah PDF berizin.
3. Setelah izin tertulis pemegang hak cipta `MODUL WAK JAMIK (4).pdf` terbit:
   - Unggah berkas PDF ke Storage path `modules/modul_parijoto_fase_e/MODUL_WAK_JAMIK_LICENSED.pdf`.
   - Pada Firestore `/modules/modul_parijoto_fase_e`, isi `writtenPermission: true`, `pdfStoragePath`, `allowedClassIds`, dan `allowedUids`.

## 6. Rekomendasi Firebase App Check untuk Rilis Produksi
Saat aplikasi siap dipublikasikan ke Google Play Store:
1. Aktifkan **App Check** di Firebase Console dengan provider **Play Integrity** untuk aplikasi Android.
2. Aktifkan dependensi `libs.firebase.appcheck.playintegrity` pada varian release (`releaseImplementation`) dan `libs.firebase.appcheck.debug` hanya pada `debugImplementation` agar konfigurasi debug **tidak pernah ikut ke build release**.
3. Daftarkan **SHA-256 Play App Signing** pada pengaturan App Check sebelum menyalakan mode *Enforce* untuk Firestore dan Storage.
