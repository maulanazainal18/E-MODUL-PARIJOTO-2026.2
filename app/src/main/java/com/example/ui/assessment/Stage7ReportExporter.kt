package com.example.ui.assessment

import com.example.domain.model.GradeWeightConfig

object Stage7ReportExporter {

    private val formulaTriggerChars = charArrayOf('=', '+', '-', '@', '\t', '\r')

    /**
     * Menetralkan potensi CSV formula injection dan melakukan escaping kutip ganda sesuai RFC 4180.
     */
    fun sanitizeCsvCell(raw: String): String {
        val normalized = raw.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
        val trimmedStart = normalized.trimStart()
        val safeValue = if (trimmedStart.isNotEmpty() && trimmedStart[0] in formulaTriggerChars) {
            "'$normalized"
        } else {
            normalized
        }
        val escaped = safeValue.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun buildClassCsvReport(
        className: String,
        classCode: String,
        weightConfig: GradeWeightConfig?,
        rows: List<StudentRecapRow>
    ): String {
        val sb = StringBuilder()
        sb.append('\uFEFF')

        val headers = listOf(
            "Kelas",
            "Kode Kelas",
            "ID Murid",
            "Nama Murid",
            "Pre-Test",
            "Latihan 1",
            "Latihan 2",
            "Post-Test",
            "Rata-rata Pengetahuan",
            "Skor Keterampilan (/12)",
            "Nilai Keterampilan",
            "Sikap Kolaborasi (1-4)",
            "Sikap Akhlak Alam (1-4)",
            "Status Publikasi Sikap",
            "Status CER",
            "Judul Kampanye Digital",
            "Status Kampanye",
            "Skor Kampanye",
            "Status Refleksi",
            "Nilai Akhir",
            "Status Nilai Akhir",
            "Konfigurasi Bobot"
        )
        sb.appendLine(headers.joinToString(",") { sanitizeCsvCell(it) })

        val weightSummary = if (weightConfig != null && weightConfig.isValidConfiguration()) {
            "Pengetahuan ${weightConfig.knowledgeWeightPercent}% | Keterampilan ${weightConfig.skillWeightPercent}% | Kampanye ${weightConfig.projectWeightPercent}% | Sikap ${weightConfig.attitudeWeightPercent}%"
        } else {
            "Bobot belum ditentukan"
        }

        rows.forEach { row ->
            val cells = listOf(
                className,
                classCode,
                row.studentId,
                row.studentName,
                row.preTestScore?.toString() ?: "-",
                row.activity1Score?.toString() ?: "-",
                row.activity2Score?.toString() ?: "-",
                row.postTestScore?.toString() ?: "-",
                row.knowledgeAverage?.toString() ?: "-",
                row.skillAssessment?.totalRawScore?.toString() ?: "-",
                row.skillAssessment?.averageScore?.toString() ?: "-",
                row.attitudeObservation?.collaborationScore?.toString() ?: "-",
                row.attitudeObservation?.natureEthicsFaithScore?.toString() ?: "-",
                row.attitudeObservation?.let { if (it.published) "Terpublikasi" else "Draf" } ?: "-",
                row.cerStatusLabel,
                row.digitalProject?.title?.ifBlank { "-" } ?: "-",
                row.digitalProject?.status?.labelId ?: "Belum dibuat",
                row.digitalProject?.score?.toString() ?: "-",
                if (row.reflection != null) "Tersimpan" else "Belum diisi",
                row.finalNumericGrade?.toString() ?: "-",
                row.finalGradeStatusLabel,
                weightSummary
            )
            sb.appendLine(cells.joinToString(",") { sanitizeCsvCell(it) })
        }

        return sb.toString()
    }
}
