# Dokumentasi Arsitektur & Konfigurasi Firebase — E-Modul Parijoto

## 1. Struktur Package (`com.example`)
- `ParijotoApp.kt` & `MainActivity.kt` — Entry point Hilt (`@HiltAndroidApp`, `@AndroidEntryPoint`) dengan `enableEdgeToEdge()`.
- `domain/model/` — Enum (`UserRole` hanya `TEACHER` dan `STUDENT`, `PBLPhaseType` 5 fase, `GroupTaskStatus`, `AssessmentType`, dll.) serta model domain `User`, `ClassRoom`, `ClassMember`, `StudyGroup`, `GroupTask`.
- `domain/repository/` — Antarmuka repositori (`AuthRepository`, `UserRepository`, `SchoolClassRepository`, `ModuleRepository`, `PblRepository`, `AssessmentRepository`, `StorageRepository`).
- `data/remote/` — DTO Firestore (`@Keep`, `@IgnoreExtraProperties`, `@DocumentId`, `@ServerTimestamp`), konstanta koleksi (`CLASS_CODES`, `CLASSES`, `MEMBERS`, `GROUPS`, `TASKS`, dll.), dan `handleFirestoreError`.
- `data/repository/` — Implementasi `FirebaseAuthRepository`, `FirebaseUserRepository`, dan `FirebaseSchoolClassRepository` (transaksi Firestore untuk pembuatan kelas & kode unik, aktivasi/penonaktifan, regenerasi kode, bergabung kelas anti-duplikasi, penghapusan murid beserta pembersihan kelompok, pemindahan anggota antarkelompok, dan pengelolaan tugas kelompok).
- `data/demo/` — `DemoParijotoData` berisi struktur demonstrasi tanpa menyalin konten berhak cipta dari PDF sumber.
- `di/` — Modul Hilt (`FirebaseModule`, `RepositoryModule`).
- `ui/` — Tema (`ForestGreenPrimary`, `NaturalWhiteBackground`, `SoftGoldTertiary`), navigasi type-safe (`@Serializable`), layar autentikasi, dashboard, pembelajaran, serta 8 halaman Manajemen Kelas & Kelompok:
  - `ClassListScreen`, `CreateClassScreen`, `ClassDetailScreen`, `JoinClassScreen`, `StudentRosterScreen`, `GroupManagementScreen`, `GroupDetailScreen`, `GroupTaskScreen`.

## 2. Konfigurasi Firebase & Keamanan (`users/{uid}`, `class_codes/{code}`, `classes/{classId}`)
1. **Database Firestore Terprovision**: Aplikasi terhubung ke `R.string.firestore_database_id` (bukan `(default)`).
2. **Pendaftaran Akun Sekolah (`users/{uid}`)**:
   - Aplikasi tidak pernah membuat akun guru/murid secara otomatis setelah Google Sign-In.
   - `role` hanya `"TEACHER"` atau `"STUDENT"` (tanpa `ADMIN`) dan tidak dapat diubah dari klien.
3. **Manajemen Kelas & Kelompok (Tahap 3)**:
   - `/class_codes/{code}` menyimpan indeks kode kelas unik (`classId`, `teacherId`, `schoolId`, `isActive`) dengan `allow list: if false` sehingga kode tidak dapat di-scrape dan validasi bergabung berjalan di backend (`firestore.rules`).
   - Isolasi multi-guru: seluruh query dan rules pada `/classes/{classId}`, `/members/{memberId}`, `/groups/{groupId}`, dan `/tasks/{taskId}` memastikan guru hanya dapat membaca dan mengubah kelas miliknya (`teacherId == request.auth.uid`).
   - Murid hanya bisa bergabung jika `isApproved == true`, kelas & kode aktif, dan belum menjadi anggota (`!(request.auth.uid in existing().studentUids)` + `members/{uid}`).
4. **E-Modul PDF & Materi Digital Interaktif (Tahap 4)**:
   - **Pembaca PDF Berizin (`PdfViewerScreen`)**: Menggunakan `PdfRenderer` bawaan Android dalam aplikasi (zoom, pan, navigasi halaman, lompat nomor halaman, status loading/error, dan penanda halaman terakhir di `module_progress`). `ModuleViewModel.loadLicensedPdf` memeriksa `FirebaseModuleRepository.evaluatePdfAccess` terlebih dahulu dan **tidak mengunduh berkas** dari Firebase Storage bila izin kelas atau `writtenPermission` belum aktif.
   - **Materi Digital 13 Bagian (`OriginalModuleContentCatalog` & `InteractiveMaterialScreen`)**: Daftar isi 13 bagian, progres baca tersinkronisasi, penanda materi selesai, glosarium yang dapat diketuk, peta konsep Canvas, kredit gambar placeholder orisinal, pemisahan eksplisit klaim tradisional (*mitoni*/*mapati*) vs bukti ilmiah tanpa klaim medis baru, referensi ilmiah, latihan formatif orisinal, serta tombol lanjut ke PBL dan Asesmen.
5. **Mesin Pembelajaran Lima Fase PBL (Tahap 5)**:
   - **Status & Prasyarat (`PblStateMachine`, `/pbl_configs/{classId}`, `/pbl_progress/{progressId}`)**: Mendukung status `LOCKED`, `AVAILABLE`, `IN_PROGRESS`, `SUBMITTED`, `NEEDS_REVISION`, dan `APPROVED` dengan aturan prasyarat kelas yang diatur guru (`REQUIRE_TEACHER_APPROVAL` atau `REQUIRE_SUBMISSION`). `firestore.rules` memblokir *self-approval* oleh murid; hanya guru pengampu kelas yang dapat menetapkan status `APPROVED` atau mengembalikan revisi (`NEEDS_REVISION`). Akses materi ajar terkait tetap terbuka sepanjang waktu melalui tombol `"Buka Materi Terkait"`.
   - **Alur 5 Fase Terintegrasi (`ui/pbl/`)**:
     1. *Fase 1*: Narasi etnosains Parijoto, tradisi *mitoni*/*mapati* Muria, masalah pengetahuan lokal vs pembuktian ilmiah, pemantik konservasi, pencatat durasi pengerjaan, dan jawaban awal individu.
     2. *Fase 2*: Tampilan kelompok belajar (`StudyGroup`), pembagian peran cepat anggota, pertanyaan penyelidikan, informasi dibutuhkan, rencana kerja, dan pengajuan persetujuan guru.
     3. *Fase 3*: Tabel interaktif & grafik `Canvas` ekofisiologi (fotoinhibisi, defisit air, turgor, plasmolisis, desikasi) dengan pemisahan ketat `DATASET_ELKM_AKTIVITAS_2` (2019: 479 ha, 125/ha, 85%; 2021: 315 ha, 70/ha, 60%; 2023: 180 ha, 15/ha, 45%) vs `DATASET_EVALUASI_TERPISAH` (memiliki `sourceSection` dan `sourcePage` terpisah serta memerlukan validasi guru).
     4. *Fase 4*: Dua lembar CER terpisah (*CER 1: Validasi Etnosains* & *CER 2: Solusi Ekologi & Konservasi*), catatan kolaborasi, pengunggahan lampiran gambar via `PickVisualMedia` ke Firebase Storage (`pbl_evidence/...`), tautan presentasi, serta revisi.
     5. *Fase 5*: Sintesis kelompok ekosistem Hutan Muria, dua pertanyaan refleksi individu, dan komitmen aksi nyata (`submissions` + `reflections`).
6. **Firebase Storage (Manual Console Setup)**:
   - Aktifkan Firebase Storage di Firebase Console, unggah file PDF `MODUL WAK JAMIK (4).pdf` berizin ke `modules/modul_parijoto_fase_e/MODUL_WAK_JAMIK_LICENSED.pdf`, atur `writtenPermission: true` dan `allowedClassIds` pada dokumen `modules/{moduleId}` setelah izin tertulis terbit, dan batasi aturan baca Storage hanya untuk pengguna terautentikasi (termasuk unggahan bukti karya PBL di `pbl_evidence/{classId}/{studentId}/...`).


