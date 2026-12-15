# Daftar Firebase Security Rules — E-Modul Parijoto

## 1. Cloud Firestore (`firestore.rules`)
Prinsip dasar: **Default-Deny** pada root (`match /{document=**} { allow read, write: if false; }`), validasi skema ketat, pembatasan timestamp server (`<= request.time`), dan pemisahan role **TEACHER** vs **STUDENT** tanpa `ADMIN`.

| Cakupan Path | Hak Baca (`get` / `list`) | Hak Tulis (`create` / `update` / `delete`) |
|---|---|---|
| `/approved_emails/{emailKey}` | `get`: hanya pemilik email terverifikasi; `list`: ditolak (`false`) | `write`: ditolak dari klien (`false`) — dikelola admin sekolah/backend |
| `/users/{userId}` | Hanya `request.auth.uid == userId` (guru di kelas terkait dapat membaca profil dasar bila diizinkan) | `role` & `isApproved` tidak dapat dimodifikasi dari klien; tidak ada auto-create bebas |
| `/class_codes/{code}` | `get`: pengguna disetujui (`isApproved`); `list`: ditolak (`false`) agar kode tidak di-scrape | `create`/`update`: hanya guru pemilik kelas; `delete`: `false` |
| `/classes/{classId}` | Guru pemilik atau murid terdaftar (`studentUids`) atau pendaftar aktif saat join | Guru hanya mengelola kelas miliknya (`teacherId == uid`); murid hanya boleh melakukan transaksi bergabung diri sendiri bila `isApproved` & kelas aktif |
| `/classes/.../members`, `groups`, `tasks` | Guru pemilik kelas dan anggota kelompok/kelas terkait | Guru mengelola penuh anggota/kelompok/tugas; murid tidak dapat mengubah anggota/ketua dan hanya boleh memperbarui status tugas yang ditugaskan kepadanya |
| `/modules/{moduleId}` & `contents` | Pengguna disetujui yang terdaftar pada `allowedUids` | `write`: `false` (hanya pihak berwenang di backend) |
| `/module_progress/{progressId}` | Hanya pemilik (`userId == uid`) | Pemilik memperbarui progres baca & penanda halaman PDF; `delete`: `false` |
| `/pbl_configs/{classId}` | Guru pemilik kelas dan murid anggota kelas (`get` saja) | Hanya guru pemilik kelas; `delete`: `false` |
| `/pbl_progress/{progressId}` | Murid pemilik atau guru pengampu | Murid dapat memperbarui progres dirinya **tanpa self-approve** (`APPROVED` / `teacherComment` diblokir); hanya guru yang dapat menyetujui/revisi |
| `/submissions/{submissionId}` | Murid pemilik atau guru pengampu | Murid menulis draf/kumpul selama belum `GRADED`; guru memperbarui status & `teacherFeedback` |
| `/assessments/{assessmentId}` & `questions` | Guru pemilik atau pengguna dalam `allowedUids` | Hanya guru pemilik kelas; aturan skema menolak penyimpanan kunci jawaban pada koleksi ini |
| `/assessment_answer_keys/{assessmentId}` | **Hanya guru pemilik** (`isApprovedTeacher() && existing().teacherId == uid`) — murid ditolak total | Hanya guru pemilik; `delete`: `false` |
| `/assessment_attempts/{attemptId}` | Murid pemilik atau guru pengampu | ID wajib `${uid}_${assessmentId}` (1 percobaan); skor saat create wajib `0`; terkunci setelah `SUBMITTED` kecuali guru membuka `NEEDS_REVISION`; nilai diperbarui guru/Cloud Function |
| `/assessment_attempts/.../audit_logs` | Murid pemilik atau guru pengampu | *Append-only* (`update, delete: if false`) |
| `/skill_assessments/{skillId}` & `/attitude_observations/{obsId}` | Guru pengampu setiap saat; murid **hanya jika `published == true`** | Hanya guru pengampu kelas yang valid; `delete`: `false` |
| `/digital_projects/{projectId}` | Murid pemilik atau guru pengampu | Murid menulis draf/revisi saat status `DRAFT`/`NEEDS_REVISION` tanpa menyentuh skor; guru menilai, memberi umpan balik, atau meminta revisi |
| `/grade_configs/{classId}` & `/grades/{gradeId}` | `grade_configs` (`get` oleh guru/anggota kelas); `grades` oleh murid pemilik atau guru | Hanya guru pengampu kelas; bobot harus valid; `delete`: `false` |
| `/reflections/{reflectionId}` | Murid pemilik atau guru pengampu | Hanya murid pemilik kelas untuk dokumen miliknya; `delete`: `false` |

## 2. Firebase Storage (`storage.rules`)
Prinsip dasar: **Default-Deny** (`match /{allPaths=**} { allow read, write: if false; }`) dan validasi lintas-dokumen Firestore (`ai-studio-android-emodulpa-8894a454-7b33-438f-8c89-7421efd0c33d`).

| Path Storage | Aturan Baca (`read`) | Aturan Tulis (`write`) |
|---|---|---|
| `/modules/{moduleId}/{fileName}` | Hanya pengguna `isApproved == true`, terdaftar di `modules/{moduleId}.allowedUids`, dan `writtenPermission == true` | `false` (hanya diunggah pengelola melalui Console/Admin setelah izin tertulis) |
| `/pbl_evidence/{classId}/{studentUid}/{fileName}` | Hanya anggota kelas atau guru pengampu (`isApprovedUser() && isClassMemberOrTeacher(classId)`) | Hanya `studentUid` itu sendiri yang tergabung di kelas, tipe gambar (`jpeg/jpg/png/webp`), ukuran `1 B – 5 MB` |
| `/digital_campaigns/{classId}/{studentUid}/{fileName}` | Hanya anggota kelas atau guru pengampu (`isApprovedUser() && isClassMemberOrTeacher(classId)`) | Hanya `studentUid` itu sendiri yang tergabung di kelas, tipe gambar (`jpeg/jpg/png/webp`), ukuran `1 B – 5 MB` |
