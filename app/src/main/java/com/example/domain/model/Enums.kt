package com.example.domain.model

/**
 * Peran pengguna yang diizinkan dalam sistem E-Modul Parijoto.
 * Sesuai spesifikasi: hanya TEACHER dan STUDENT, tanpa peran ADMIN.
 */
enum class UserRole(val labelId: String) {
    TEACHER("Guru Biologi"),
    STUDENT("Murid Fase E");

    companion object {
        fun fromRaw(raw: String?): UserRole? =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}

/**
 * Lima fase wajib model Problem Based Learning (PBL).
 */
enum class PBLPhaseType(
    val phaseNumber: Int,
    val title: String,
    val shortTitle: String,
    val summary: String
) {
    ORIENTATION(
        phaseNumber = 1,
        title = "Orientasi Murid pada Masalah",
        shortTitle = "Orientasi Masalah",
        summary = "Menelaah narasi permasalahan Parijoto di Pegunungan Muria, fenomena etnosains mitoni/mapati, dan merumuskan identifikasi masalah."
    ),
    ORGANIZATION(
        phaseNumber = 2,
        title = "Mengorganisasikan Murid untuk Belajar",
        shortTitle = "Organisasi Belajar",
        summary = "Pembentukan kelompok belajar, pembagian peran, perumusan pertanyaan penyelidikan, dan penyusunan rencana kerja kelompok."
    ),
    INVESTIGATION(
        phaseNumber = 3,
        title = "Membimbing Penyelidikan Individu & Kelompok",
        shortTitle = "Penyelidikan",
        summary = "Analisis data kuantitatif mikroklimat, interpretasi hubungan tutupan kanopi, kelembapan, dan populasi Parijoto, serta evaluasi validitas bukti ilmiah."
    ),
    PRESENTATION(
        phaseNumber = 4,
        title = "Mengembangkan & Menyajikan Hasil Karya",
        shortTitle = "Hasil Karya & CER",
        summary = "Menyusun argumentasi Claim–Evidence–Reasoning (CER) validasi etnosains serta CER solusi ekologi/konservasi, dan proyek kampanye digital."
    ),
    EVALUATION(
        phaseNumber = 5,
        title = "Menganalisis & Mengevaluasi Pemecahan Masalah",
        shortTitle = "Evaluasi & Refleksi",
        summary = "Menyusun kesimpulan sintesis kelompok, menuliskan refleksi individu, dan menetapkan komitmen aksi nyata konservasi."
    );

    companion object {
        fun fromRaw(raw: String?): PBLPhaseType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: ORIENTATION
    }
}

enum class PBLPhaseStatus(val labelId: String) {
    LOCKED("Terkunci"),
    AVAILABLE("Tersedia"),
    IN_PROGRESS("Sedang Berjalan"),
    SUBMITTED("Dikumpulkan"),
    NEEDS_REVISION("Perlu Revisi"),
    APPROVED("Disetujui");

    companion object {
        fun fromRaw(raw: String?): PBLPhaseStatus = when (raw?.trim()?.uppercase()) {
            "LOCKED" -> LOCKED
            "AVAILABLE", "NOT_STARTED" -> AVAILABLE
            "IN_PROGRESS" -> IN_PROGRESS
            "SUBMITTED" -> SUBMITTED
            "NEEDS_REVISION", "REVIEWED" -> NEEDS_REVISION
            "APPROVED", "COMPLETED" -> APPROVED
            else -> AVAILABLE
        }
    }
}

enum class ActivityType(val labelId: String) {
    PROBLEM_ORIENTATION("Orientasi Masalah"),
    ETHNOSCIENCE_OBSERVATION("Observasi Etnosains"),
    GROUP_PLANNING("Rencana Kerja Kelompok"),
    QUANTITATIVE_ANALYSIS("Analisis Data Kuantitatif"),
    EVIDENCE_EVALUATION("Evaluasi Bukti Ilmiah"),
    CER_ARGUMENTATION("Argumentasi CER"),
    DIGITAL_CAMPAIGN("Kampanye Digital"),
    SYNTHESIS_REFLECTION("Sintesis & Refleksi")
}

enum class ContentFormat(val labelId: String) {
    PDF_STORAGE("PDF Modul Berizin"),
    INTERACTIVE_DIGITAL("Materi Digital Interaktif")
}

enum class AssessmentType(val labelId: String) {
    PRE_TEST("Pre-Test"),
    ACTIVITY_1_PRACTICE("Latihan Aktivitas 1"),
    ACTIVITY_2_PRACTICE("Latihan Aktivitas 2"),
    POST_TEST("Post-Test");

    companion object {
        fun fromRaw(raw: String?): AssessmentType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: PRE_TEST
    }
}

enum class QuestionType(val labelId: String) {
    MULTIPLE_CHOICE("Pilihan Ganda"),
    ESSAY("Uraian");

    companion object {
        fun fromRaw(raw: String?): QuestionType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: MULTIPLE_CHOICE
    }
}

enum class SubmissionStatus(val labelId: String) {
    DRAFT("Draf"),
    SUBMITTED("Dikumpulkan"),
    NEEDS_REVISION("Perlu Revisi"),
    GRADED("Sudah Dinilai");

    companion object {
        fun fromRaw(raw: String?): SubmissionStatus =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: DRAFT
    }
}

enum class SkillAspect(val title: String, val maxScale: Int = 4) {
    INQUIRY_AND_DATA_ANALYSIS("Penyelidikan & Analisis Data Mikroklimat"),
    CER_SCIENTIFIC_ARGUMENTATION("Argumentasi Ilmiah Claim–Evidence–Reasoning"),
    CONSERVATION_CAMPAIGN_DESIGN("Pengembangan Proyek Kampanye Digital")
}

enum class AttitudeIndicator(val title: String, val maxScale: Int = 4) {
    COLLABORATION("Kolaborasi dalam Kelompok PBL"),
    FAITH_AND_PIETY_NATURE_ETHICS("Keimanan, Ketakwaan & Akhlak terhadap Alam")
}
