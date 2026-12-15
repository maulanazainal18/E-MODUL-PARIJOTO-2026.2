# Panduan Backup dan Pemulihan Data — E-Modul Parijoto

## 1. Backup Data Cloud Firestore (Server-Side)
Seluruh data pembelajaran sekolah (kelas, kelompok, progres PBL, E-LKM, asesmen, nilai keterampilan, observasi sikap, kampanye digital, dan refleksi) disimpan pada database Cloud Firestore `ai-studio-android-emodulpa-8894a454-7b33-438f-8c89-7421efd0c33d`.

### Langkah Backup Terjadwal via `gcloud`
1. Siapkan bucket Google Cloud Storage khusus arsip di wilayah yang sama dengan Firestore.
2. Jalankan ekspor database Firestore secara berkala:
   ```bash
   gcloud firestore export gs://<NAMA_BUCKET_BACKUP>/firestore-$(date +%Y%m%d) \
     --database="ai-studio-android-emodulpa-8894a454-7b33-438f-8c89-7421efd0c33d"
   ```
3. Untuk memulihkan hasil ekspor ke database tujuan:
   ```bash
   gcloud firestore import gs://<NAMA_BUCKET_BACKUP>/firestore-YYYYMMDD \
     --database="ai-studio-android-emodulpa-8894a454-7b33-438f-8c89-7421efd0c33d"
   ```

## 2. Backup Laporan Kelas oleh Guru (Ekspor CSV)
Guru dapat membuat arsip nilai kelas secara mandiri langsung dari aplikasi:
1. Buka tab **Asesmen → Rekap & Bobot**.
2. Pastikan bobot gabungan telah disimpan (100%) atau nilai setiap komponen telah tersedia.
3. Ketuk tombol **Ekspor Laporan CSV**. File CSV akan dibuat melalui `Stage7ReportExporter` dan dapat dibagikan atau disimpan ke folder dokumen sekolah.

## 3. Penyimpanan Draf Offline & Keamanan Backup Perangkat
- Ketika murid mengisi E-LKM PBL atau asesmen saat koneksi terputus, aplikasi menyimpan draf sementara di `SharedPreferences` lokal (`parijoto_offline_drafts`) melalui `OfflineDraftStore`.
- Begitu koneksi tersedia, aplikasi menyinkronkan draf tersebut ke Cloud Firestore dan menandainya selesai sinkron.
- Demi keamanan privasi akun sekolah, `android:allowBackup="false"` diaktifkan pada `AndroidManifest.xml`, serta `backup_rules.xml` dan `data_extraction_rules.xml` mengecualikan `parijoto_offline_drafts.xml` dari cadangan perangkat ADB/cloud agar draf lokal tidak dapat diekstrak secara tidak sah.

## 4. Backup Berkas Firebase Storage
Untuk arsip media lampiran (`/pbl_evidence`, `/digital_campaigns`) dan PDF modul berizin (`/modules`), gunakan `gsutil` / `gcloud storage`:
```bash
gcloud storage rsync -r gs://<STORAGE_BUCKET> gs://<NAMA_BUCKET_BACKUP>/storage-backup
```
