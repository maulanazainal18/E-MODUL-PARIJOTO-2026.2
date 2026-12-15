# Panduan Guru — E-Modul Parijoto

## 1. Masuk ke Aplikasi
1. Buka aplikasi **E-Modul Parijoto**.
2. Ketuk **Masuk dengan Google** dan pilih akun Google sekolah Anda yang telah disetujui pihak sekolah dengan peran `TEACHER`.
3. Jika muncul layar *Akses Ditolak*, hubungi pengelola sekolah untuk memastikan dokumen `/users/{uid}` atau `/approved_emails` berstatus `isApproved: true`.

## 2. Mengelola Kelas & Kelompok Belajar
1. Buka tab **Kelas → Buat Kelas Baru**.
2. Isi nama kelas (misal: `X-1 Fase E`), deskripsi, tingkat, dan tahun ajaran. Sistem menghasilkan **kode kelas unik** secara otomatis.
3. Bagikan kode kelas kepada murid. Guru dapat mengubah deskripsi, mengaktifkan/menonaktifkan kelas, membuat ulang kode kelas, atau mengeluarkan murid dari menu **Daftar Murid** (dengan dialog konfirmasi).
4. Buka **Kelompok Belajar** untuk membentuk kelompok, menentukan ketua kelompok, memindahkan anggota antarkelompok, dan menetapkan pembagian tugas per anggota.

## 3. Materi & Pengaturan 5 Fase PBL
1. Pada tab **Modul**, guru dapat memeriksa **Materi Digital Interaktif 13 bagian** dan **PDF Berizin** (aktif apabila dokumen modul pada Firestore sudah memiliki izin tertulis dan daftar kelas).
2. Pada tab **PBL**:
   - Pilih mode prasyarat antar-fase: **Wajib Persetujuan Guru** atau **Terbuka Setelah Kumpul**.
   - Pada **Fase 3 (Penyelidikan)**, pilih dataset aktif (`Dataset E-LKM Aktivitas 2` atau `Dataset Evaluasi Terpisah`) dan nyalakan validasi dataset bila memakai dataset evaluasi.
   - Tinjau kiriman E-LKM murid dari Fase 1 hingga Fase 5, berikan komentar, lalu pilih **Setujui Fase** atau **Minta Revisi**.

## 4. Mengelola & Menilai Asesmen Pengetahuan
1. Buka tab **Asesmen** untuk mengelola **Pre-Test**, **Latihan Aktivitas 1**, **Latihan Aktivitas 2**, dan **Post-Test**.
2. Guru dapat menambah/menyunting soal PG (opsi A–E) dan Uraian, mengatur urutan soal, menulis rubrik uraian, menetapkan kunci jawaban (tersimpan terpisah di `/assessment_answer_keys`), serta mengatur jadwal buka/tutup.
3. Setelah murid mengumpulkan jawaban:
   - Pilihan ganda dinilai otomatis oleh backend/fungsi tepercaya.
   - Buka daftar peserta untuk menilai soal uraian memakai **rubrik skor 0–4** beserta umpan balik per soal.
   - Aktifkan **Publikasikan Nilai** agar murid dapat melihat skor dan umpan balik. Jika diperlukan perbaikan, guru dapat membuka status **Revisi**.

## 5. Penilaian Keterampilan, Sikap, Proyek & Ekspor Laporan
1. **Keterampilan**: Berikan skor skala `1–4` pada 3 aspek (*Keterampilan Penyelidikan*, *Rumusan Solusi Konservasi*, *Sintesis & Kesimpulan*) serta catatan per aspek. Nilai dihitung otomatis dengan rumus `(skor perolehan / 12) × 100`.
2. **Observasi Sikap**: Isi skor `1–4` (*1 = Tidak Pernah* hingga *4 = Selalu*) untuk aspek **Kolaborasi** dan **Keimanan & Ketakwaan (Akhlak terhadap Alam)**. Murid hanya dapat melihat hasil setelah Anda menekan **Publikasikan Observasi Sikap**.
3. **Proyek Kampanye Digital**: Tinjau proposal CER, poster/media, ajakan, caption, dan sumber referensi murid; beri umpan balik, minta revisi, atau berikan nilai akhir proyek.
4. **Rekap Bobot & Ekspor CSV**: Atur bobot gabungan Pengetahuan, Keterampilan, Proyek, dan Sikap hingga totalnya **tepat 100%**, lalu gunakan tombol **Ekspor Laporan CSV** untuk mengunduh rekap nilai kelas.
