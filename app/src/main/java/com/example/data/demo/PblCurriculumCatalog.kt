package com.example.data.demo

import com.example.domain.model.MicroclimateDataPoint
import com.example.domain.model.MicroclimateDataset

/**
 * Konten pemantik orisinal dan dataset penyelidikan Fase 3 untuk mesin PBL E-Modul Parijoto.
 * KETENTUAN:
 * - Tidak menyalin narasi/soal dari MODUL WAK JAMIK (4).pdf.
 * - Dataset E-LKM Aktivitas 2 dan Dataset Evaluasi disimpan terpisah dengan sourceSection & sourcePage masing-masing.
 * - Nilai E-LKM Aktivitas 2 TIDAK digabungkan atau diubah dengan dataset evaluasi.
 */
object PblCurriculumCatalog {

    const val PHASE1_ETHNOSCIENCE_NARRATIVE =
        "Di lereng Pegunungan Muria, tumbuhan Parijoto (Medinilla speciosa) tumbuh pada ekosistem hutan pegunungan lembap bertutupan kanopi rapat. " +
            "Bagi masyarakat lokal sekitar Muria, buah Parijoto memiliki nilai tradisi yang erat dengan kearifan budaya setempat."

    const val PHASE1_MURIA_PHENOMENON =
        "Fenomena Tradisi Lokal Muria: Dalam tradisi mapati (empat bulan kehamilan) dan mitoni (tujuh bulan kehamilan), buah Parijoto sering dihadirkan sebagai simbol doa dan harapan kebaikan bagi keluarga. " +
            "Seiring meningkatnya minat wisata dan bioprospeksi, permintaan buah serta bibit Parijoto di pasar sekitar Muria terus meningkat."

    const val PHASE1_SCIENTIFIC_DILEMMA =
        "Masalah Pengetahuan Lokal vs Pembuktian Ilmiah: Masyarakat mengenal Parijoto melalui tradisi turun-temurun, sementara kajian botani dan fitokimia melaporkan kandungan senyawa β-sitosterol, flavonoid, saponin, dan tanin pada tumbuhan ini. " +
            "Diperlukan kajian objektif untuk membedakan nilai simbolik budaya dari bukti ilmiah yang terukur tanpa membuat klaim medis yang belum terbukti secara klinis."

    const val PHASE1_CONSERVATION_TRIGGER =
        "Pemantik Masalah Konservasi: Tingginya pemanenan liar untuk kebutuhan bioprospeksi (paradoks konservasi) ditambah pembukaan tutupan kanopi hutan (deforestasi) mengubah mikroklimat habitat asli Parijoto dan mengancam kelestariannya di alam."

    const val PHASE1_GUIDING_QUESTION =
        "Bagaimana menjelaskan hubungan antara pengetahuan lokal masyarakat Muria tentang Parijoto dengan bukti ilmiah biologi, serta bagaimana dampak perubahan mikroklimat akibat penurunan kanopi terhadap kelestarian populasinya?"

    val DATASET_ELKM_AKTIVITAS_2 = MicroclimateDataset(
        id = "elkm_aktivitas_2",
        title = "Dataset E-LKM Aktivitas 2",
        sourceSection = "E-LKM Aktivitas 2 — Penyelidikan Ekofisiologi & Populasi Parijoto",
        sourcePage = "Bagian E-LKM Aktivitas 2 (Tabel Sumber E-LKM)",
        description = "Data simulasi terpisah untuk penyelidikan E-LKM Aktivitas 2 mengenai tren tutupan kanopi (ha), kepadatan Parijoto liar (rumpun/ha), dan kelembapan udara (%).",
        isValidatedByTeacher = true,
        rows = listOf(
            MicroclimateDataPoint(
                yearLabel = "2019",
                canopyCoverHa = 479.0,
                wildParijotoDensityPerHa = 125.0,
                airHumidityPercent = 85.0,
                note = "Tutupan kanopi rapat, mikroklimat lembap optimal."
            ),
            MicroclimateDataPoint(
                yearLabel = "2021",
                canopyCoverHa = 315.0,
                wildParijotoDensityPerHa = 70.0,
                airHumidityPercent = 60.0,
                note = "Penurunan kanopi dan kelembapan mulai memicu cekaman cahaya dan defisit air."
            ),
            MicroclimateDataPoint(
                yearLabel = "2023",
                canopyCoverHa = 180.0,
                wildParijotoDensityPerHa = 15.0,
                airHumidityPercent = 45.0,
                note = "Degradasi kanopi tajam menurunkan kepadatan populasi Parijoto liar secara drastis."
            )
        )
    )

    val DATASET_EVALUASI_TERPISAH = MicroclimateDataset(
        id = "evaluasi_validasi_guru",
        title = "Dataset Evaluasi (Terpisah • Menunggu Validasi Guru)",
        sourceSection = "Bagian Evaluasi Akhir — Tabel Sumber Evaluasi",
        sourcePage = "Bagian Evaluasi (Halaman Sumber Evaluasi Terpisah)",
        description = "Dataset khusus bagian evaluasi yang disimpan terpisah dari E-LKM Aktivitas 2. Nilai tidak digabungkan dan menunggu validasi guru sebelum diaktifkan untuk kelas.",
        isValidatedByTeacher = false,
        rows = listOf(
            MicroclimateDataPoint(
                yearLabel = "Periode Awal (Tabel Evaluasi)",
                canopyCoverHa = null,
                wildParijotoDensityPerHa = null,
                airHumidityPercent = null,
                note = "Menunggu validasi guru terhadap angka tabel sumber evaluasi."
            ),
            MicroclimateDataPoint(
                yearLabel = "Periode Menengah (Tabel Evaluasi)",
                canopyCoverHa = null,
                wildParijotoDensityPerHa = null,
                airHumidityPercent = null,
                note = "Menunggu validasi guru terhadap angka tabel sumber evaluasi."
            ),
            MicroclimateDataPoint(
                yearLabel = "Periode Akhir (Tabel Evaluasi)",
                canopyCoverHa = null,
                wildParijotoDensityPerHa = null,
                airHumidityPercent = null,
                note = "Menunggu validasi guru terhadap angka tabel sumber evaluasi."
            )
        )
    )

    val allPhase3Datasets: List<MicroclimateDataset> = listOf(
        DATASET_ELKM_AKTIVITAS_2,
        DATASET_EVALUASI_TERPISAH
    )

    val defaultGroupRoleOptions: List<String> = listOf(
        "Ketua & Koordinator Sintesis",
        "Analis Data Mikroklimat",
        "Penelaah Etnosains & Fitokimia",
        "Perancang Solusi & Kampanye Konservasi"
    )
}
