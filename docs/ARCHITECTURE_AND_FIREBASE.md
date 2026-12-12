# Dokumentasi Arsitektur & Konfigurasi Firebase — E-Modul Parijoto

## 1. Struktur Package (`com.example`)
- `ParijotoApp.kt` & `MainActivity.kt` — Entry point Hilt (`@HiltAndroidApp`, `@AndroidEntryPoint`) dengan `enableEdgeToEdge()`.
- `domain/model/` — Enum (`UserRole` hanya `TEACHER` dan `STUDENT`, `PBLPhaseType` 5 fase, `AssessmentType`, dll.) dan model domain lengkap termasuk `User` (`uid`, `email`, `displayName`, `photoUrl`, `role`, `schoolId`, `studentNumber`/`teacherNumber`, `isApproved`, `createdAtMillis`, `updatedAtMillis`).
- `domain/repository/` — Antarmuka repositori (`AuthRepository`, `UserRepository`, `SchoolClassRepository`, `ModuleRepository`, `PblRepository`, `AssessmentRepository`, `StorageRepository`).
- `data/remote/` — DTO Firestore (`@Keep`, `@IgnoreExtraProperties`, `@DocumentId`, `@ServerTimestamp`), konstanta koleksi, dan `handleFirestoreError`.
- `data/repository/` — Implementasi Firebase Auth + Credential Manager (`FirebaseAuthRepository`), `FirebaseUserRepository`, Cloud Firestore (menggunakan `R.string.firestore_database_id`), dan Firebase Storage.
- `data/demo/` — `DemoParijotoData` berisi struktur demonstrasi tanpa menyalin konten berhak cipta dari PDF sumber.
- `di/` — Modul Hilt (`FirebaseModule`, `RepositoryModule`).
- `ui/` — Tema (`ForestGreenPrimary`, `NaturalWhiteBackground`, `SoftGoldTertiary`), komponen reusable, navigasi type-safe (`@Serializable`), serta layar `SplashScreen` (Loading), `LoginScreen`, `AccessDeniedScreen`, `ProfileScreen`, `TeacherDashboardScreen`, `StudentDashboardScreen`, `ClassScreen`, `ModuleHomeScreen`, `PdfViewerScreen`, `InteractiveMaterialScreen`, `PblLearningFlowScreen`, dan `AssessmentHomeScreen`.

## 2. Konfigurasi Firebase & Keamanan (`users/{uid}`)
1. **Database Firestore Terprovision**: Aplikasi terhubung ke `R.string.firestore_database_id` (bukan `(default)`).
2. **Pendaftaran Akun Sekolah (`users/{uid}`)**:
   - Aplikasi tidak pernah membuat akun guru/murid secara otomatis setelah Google Sign-In.
   - Tambahkan dokumen pengguna di Firestore Console pada koleksi `users/{uid}` dengan field:
     ```json
     {
       "uid": "<FIREBASE_AUTH_UID>",
       "email": "guru@sekolah.sch.id",
       "displayName": "Ibu Sari, S.Pd.",
       "photoUrl": "https://...",
       "role": "TEACHER",
       "schoolId": "sma_mitra_muria",
       "teacherNumber": "198501012010012001",
       "isApproved": true,
       "createdAt": "<ServerTimestamp>",
       "updatedAt": "<ServerTimestamp>"
     }
     ```
   - Untuk murid, isi `"role": "STUDENT"` dan gunakan `"studentNumber"` (NISN/NIS).
   - `role` hanya `"TEACHER"` atau `"STUDENT"` (tanpa `ADMIN`) dan tidak dapat diubah dari klien.
3. **Firebase Storage (Manual Console Setup)**:
   - Aktifkan Firebase Storage di Firebase Console, unggah file PDF `MODUL WAK JAMIK (4).pdf` berizin ke `modules/modul_parijoto_fase_e/MODUL_WAK_JAMIK_LICENSED.pdf`, dan batasi aturan baca hanya untuk pengguna terautentikasi.
