# Catatan Versi Aplikasi — E-Modul Parijoto

## Versi 1.0 (`versionCode = 1`)
- **Application ID**: `com.aistudio.emodulparijoto.kxmpzq`
- **Target & Compile SDK**: Android API 36 (`minSdk = 24`)
- **Status Rilis**: Kandidat Rilis Final (lulus uji Tahap 1–9; build release menanti upload keystore produksi)

### Ringkasan Rilis Tahap 1–10
- **Identitas & Antarmuka**: Tema Hijau Hutan (`#1B4332`), Putih Natural (`#FAFBF7`), dan Emas Lembut (`#B6891B`); ikon adaptif Parijoto (`ic_parijoto_emblem`), splash screen bermerek, halaman **Tentang Aplikasi**, dan atribusi sumber modul `MODUL WAK JAMIK (4).pdf`.
- **Autentikasi & Role**: Google Sign-In via Credential Manager (`TEACHER` dan `STUDENT`, tanpa role `ADMIN`, tanpa pilihan role di layar login, tanpa auto-provisioning akun).
- **Manajemen Kelas & Kelompok**: Pembuatan kelas bertransaksi, kode kelas unik, daftar murid, pengeluaran murid berkonfirmasi, pembentukan kelompok, ketua, dan tugas kelompok.
- **E-Modul Dua Format**: Pembaca PDF berizin (`PdfRenderer` dengan proteksi pra-unduh) dan Materi Digital Interaktif 13 bagian lengkap dengan glosarium dan peta konsep.
- **Mesin Pembelajaran 5 Fase PBL**: Orientasi, Organisasi Belajar, Penyelidikan Kuantitatif (2 dataset terpisah), CER Ganda & Kampanye Digital, dan Sintesis/Refleksi dengan dukungan draf offline.
- **Asesmen Pengetahuan**: Pre-Test (10 PG + 2 Uraian), Latihan 1 (5 PG), Latihan 2 (5 PG), Post-Test (10 PG + 2 Uraian), isolasi kunci jawaban di server/guru, penilaian PG otomatis melalui Cloud Functions, rubrik uraian 0–4, dan jejak audit abadi.
- **Penilaian Keterampilan, Sikap, Proyek & Rekap**: Rumus keterampilan `(skor/12) × 100`, observasi sikap tersembunyi hingga dipublikasikan, proyek kampanye digital beserta revisi, pengaturan bobot 100%, dan ekspor laporan CSV.
- **Keamanan & Kualitas**: Zero-trust `firestore.rules` telah dideploy, `storage.rules` diselaraskan dengan database proyek & field `writtenPermission`, backup perangkat lokal dibatasi (`allowBackup="false"` + pengecualian `parijoto_offline_drafts.xml`), serta lulus rangkaian unit test, integrasi, dan Robolectric UI.
