# E-Modul Parijoto — Biologi SMA Kelas X Fase E

Aplikasi Android pembelajaran Biologi SMA berbahasa Indonesia yang mengintegrasikan **etnosains _Medinilla speciosa_ (Parijoto) Pegunungan Muria** dengan **model Problem Based Learning (PBL) lima fase**, asesmen pengetahuan berkeamanan *zero-trust*, penilaian keterampilan, observasi sikap, proyek kampanye digital, dan rekap nilai terpadu.

## Identitas Aplikasi
- **Nama Aplikasi**: E-Modul Parijoto
- **Application ID**: `com.aistudio.emodulparijoto.kxmpzq`
- **Versi**: `1.0` (`versionCode = 1`)
- **Jenjang / Fase**: SMA Kelas X • Fase E (Kurikulum Merdeka)
- **Mata Pelajaran**: Biologi (*Keanekaragaman Hayati, Etnosains, Ekofisiologi & Konservasi*)
- **Alokasi Waktu Modul**: 4 JP (`4 × 45 menit`) / 2 Pertemuan
- **Identitas Visual**: Hijau Hutan (`#1B4332`), Putih Natural (`#FAFBF7`), dan Aksen Emas Lembut (`#B6891B` / `#D4A338`)
- **Sumber & Atribusi Modul**: `MODUL WAK JAMIK (4).pdf` — kredit penyusun modul dipertahankan sesuai izin tertulis pemegang hak cipta sebelum unggah produksi ke Firebase Storage.

## Fitur Utama
1. **Autentikasi & Otorisasi Sekolah**: Login Google melalui Android Credential Manager tanpa pemilihan role bebas pada layar login; role hanya `TEACHER` atau `STUDENT` yang diverifikasi dari Firestore (`users/{uid}` dan `approved_emails`).
2. **Manajemen Kelas & Kelompok Real-Time**: Pembuatan kelas dan kode unik berbasis transaksi Firestore, aktivasi kelas, penerimaan/pengeluaran murid, pembentukan kelompok belajar, penunjukan ketua, serta pembagian tugas kelompok.
3. **Materi Dua Format**:
   - **PDF Berizin (`PdfViewerScreen`)**: Menggunakan `PdfRenderer` Android dengan zoom, pan, navigasi halaman, status loading/error, penanda halaman terakhir, serta pemblokiran unduhan bila izin kelas atau `writtenPermission` belum aktif.
   - **Materi Digital Interaktif (`InteractiveMaterialScreen`)**: 13 bagian lengkap (Pendahuluan hingga Latihan & Refleksi), glosarium interaktif, peta konsep Canvas, serta pemisahan tegas klaim tradisi *mitoni*/*mapati* vs bukti ilmiah.
4. **Mesin Pembelajaran 5 Fase PBL**:
   - Fase 1 (Orientasi Masalah & Hipotesis Awal + pencatat waktu kerja)
   - Fase 2 (Organisasi Belajar, Peran Kelompok, Rencana Penyelidikan, Persetujuan Guru)
   - Fase 3 (Penyelidikan Kuantitatif Grafik & Tabel Mikroklimat Muria + validasi dataset guru)
   - Fase 4 (Lembar CER Ganda: Validasi Etnosains & Solusi Konservasi + unggah bukti gambar)
   - Fase 5 (Sintesis Kelompok, Refleksi Individu & Komitmen Aksi Nyata)
   - Dilengkapi penyimpanan draf offline (`OfflineDraftStore`) dengan sinkronisasi otomatis saat jaringan kembali tersedia.
5. **Sistem Asesmen Pengetahuan**: Pre-Test (10 PG + 2 Uraian), Latihan Aktivitas 1 (5 PG), Latihan Aktivitas 2 (5 PG), dan Post-Test (10 PG + 2 Uraian) dengan kunci jawaban terisolasi eksklusif untuk guru/server (`assessment_answer_keys`), timer/jadwal buka-tutup, simpan otomatis, konfirmasi final, rubrik uraian 0–4, dan audit log abadi.
6. **Penilaian Keterampilan, Sikap, Proyek Kampanye Digital & Rekap**:
   - Keterampilan 3 aspek skala 1–4 dengan rumus `(skor perolehan / 12) × 100`.
   - Observasi sikap (Kolaborasi & Akhlak terhadap Alam) tersembunyi dari murid sampai dipublikasikan guru.
   - Proyek Kampanye Digital berbasis CER, unggah poster melalui Android Photo Picker, umpan balik, dan revisi.
   - Konfigurasi bobot nilai akhir kelas tepat 100% dan ekspor laporan CSV (`Stage7ReportExporter`).

## Indeks Dokumentasi
- [Panduan Instalasi & Build](docs/PANDUAN_INSTALASI.md)
- [Panduan Konfigurasi Firebase](docs/KONFIGURASI_FIREBASE.md)
- [Panduan Penggunaan Guru](docs/PANDUAN_GURU.md)
- [Panduan Penggunaan Murid](docs/PANDUAN_MURID.md)
- [Struktur Database Firestore](docs/STRUKTUR_FIRESTORE.md)
- [Daftar Firebase Security Rules](docs/FIREBASE_SECURITY_RULES.md)
- [Daftar Dependency & Versi](docs/DAFTAR_DEPENDENCY.md)
- [Panduan Backup & Pemulihan Data](docs/PANDUAN_BACKUP_PEMULIHAN.md)
- [Catatan Versi Aplikasi](docs/CATATAN_VERSI.md)
- [Arsitektur Teknis Tahap 1–9](docs/ARCHITECTURE_AND_FIREBASE.md)
