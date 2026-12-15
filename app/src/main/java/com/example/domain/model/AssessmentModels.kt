package com.example.domain.model

import kotlin.math.roundToInt

data class EssayRubricCriterion(
    val scoreLevel: Int,
    val label: String,
    val descriptor: String
)

data class Assessment(
    val id: String,
    val moduleId: String,
    val classId: String = "",
    val teacherId: String = "",
    val title: String,
    val type: AssessmentType,
    val description: String,
    val instructions: String = "Baca setiap soal dengan cermat. Jawaban tersimpan otomatis sebagai draf hingga Anda menekan tombol Kumpulkan Final.",
    val multipleChoiceCount: Int,
    val essayCount: Int,
    val durationMinutes: Int,
    val timerEnabled: Boolean = true,
    val published: Boolean = true,
    val openAtMillis: Long? = null,
    val closeAtMillis: Long? = null,
    val allowRevision: Boolean = false,
    val singleAttemptOnly: Boolean = true,
    val allowedUids: List<String> = emptyList(),
    val rubricCriteria: List<EssayRubricCriterion> = emptyList(),
    val isDemoData: Boolean = false
) {
    fun isCurrentlyOpen(nowMillis: Long): Boolean {
        if (!published) return false
        val afterOpen = openAtMillis == null || nowMillis >= openAtMillis
        val beforeClose = closeAtMillis == null || nowMillis <= closeAtMillis
        return afterOpen && beforeClose
    }
}

/**
 * Model pertanyaan untuk klien murid/guru.
 * PENTING: Kunci jawaban pilihan ganda TIDAK boleh ada pada model yang dapat dibaca aplikasi murid.
 */
data class Question(
    val id: String,
    val assessmentId: String,
    val teacherId: String = "",
    val order: Int,
    val type: QuestionType,
    val prompt: String,
    val options: List<String> = emptyList(),
    val essayRubricText: String = "",
    val topicTag: String,
    val maxScore: Int,
    val allowedUids: List<String> = emptyList()
)

/**
 * Dokumen kunci jawaban khusus koleksi teacher-only `assessment_answer_keys`.
 * Murid DILARANG keras membaca dokumen ini.
 */
data class AssessmentAnswerKey(
    val assessmentId: String,
    val teacherId: String,
    val mcKeys: Map<String, String> = emptyMap(),
    val essayModelGuides: Map<String, String> = emptyMap(),
    val updatedAtMillis: Long = 0L
)

data class AttemptAuditEntry(
    val id: String = "",
    val attemptId: String = "",
    val assessmentId: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actorRole: UserRole = UserRole.STUDENT,
    val action: String = "",
    val details: String = "",
    val timestampMillis: Long = 0L
)

data class AssessmentAttempt(
    val id: String,
    val assessmentId: String,
    val studentId: String,
    val studentName: String = "",
    val teacherId: String,
    val classId: String,
    val answers: Map<String, String> = emptyMap(),
    val essayRubricScores: Map<String, Int> = emptyMap(),
    val essayFeedbacks: Map<String, String> = emptyMap(),
    val mcCorrectCount: Int = 0,
    val mcTotalQuestions: Int = 0,
    val mcAutoScore: Int = 0,
    val essayScore: Int = 0,
    val totalScore: Int = 0,
    val scorePublished: Boolean = false,
    val status: SubmissionStatus = SubmissionStatus.DRAFT,
    val teacherFeedback: String = "",
    val startedAtMillis: Long = 0L,
    val submittedAtMillis: Long = 0L,
    val gradedAtMillis: Long = 0L,
    val publishedAtMillis: Long = 0L,
    val revisionAllowed: Boolean = false,
    val auditTrail: List<AttemptAuditEntry> = emptyList(),
    val isDemoData: Boolean = false
)

data class McGradingResult(
    val correctCount: Int,
    val totalMcQuestions: Int,
    val mcAutoScore: Int
)

/**
 * Mesin hitung nilai deterministik untuk sisi backend/guru tepercaya.
 * Pilihan ganda dinilai otomatis dari kunci jawaban; uraian dinilai guru memakai rubrik 0–4.
 */
object AssessmentScoringEngine {

    private val optionLabels = listOf("A", "B", "C", "D", "E")

    fun normalizeOptionAnswer(raw: String?): String {
        val trimmed = raw?.trim()?.uppercase().orEmpty()
        if (trimmed in optionLabels) return trimmed
        return trimmed.firstOrNull()?.takeIf { it.toString() in optionLabels }?.toString().orEmpty()
    }

    fun gradeMultipleChoice(
        mcQuestionIds: List<String>,
        studentAnswers: Map<String, String>,
        answerKeys: Map<String, String>
    ): McGradingResult {
        if (mcQuestionIds.isEmpty()) {
            return McGradingResult(correctCount = 0, totalMcQuestions = 0, mcAutoScore = 0)
        }
        var correct = 0
        mcQuestionIds.forEach { qId ->
            val expected = normalizeOptionAnswer(answerKeys[qId])
            val actual = normalizeOptionAnswer(studentAnswers[qId])
            if (expected.isNotBlank() && expected == actual) {
                correct++
            }
        }
        val mcPercent = ((correct * 100.0) / mcQuestionIds.size).roundToInt().coerceIn(0, 100)
        return McGradingResult(
            correctCount = correct,
            totalMcQuestions = mcQuestionIds.size,
            mcAutoScore = mcPercent
        )
    }

    fun computeEssayScorePercent(
        essayQuestionIds: List<String>,
        rubricScores: Map<String, Int>
    ): Int {
        if (essayQuestionIds.isEmpty()) return 0
        val maxTotal = essayQuestionIds.size * 4
        val obtained = essayQuestionIds.sumOf { qId ->
            (rubricScores[qId] ?: 0).coerceIn(0, 4)
        }
        return ((obtained * 100.0) / maxTotal).roundToInt().coerceIn(0, 100)
    }

    fun computeTotalScore(
        mcCount: Int,
        essayCount: Int,
        mcAutoScore: Int,
        essayScore: Int
    ): Int {
        val safeMc = mcAutoScore.coerceIn(0, 100)
        val safeEssay = essayScore.coerceIn(0, 100)
        return when {
            mcCount <= 0 && essayCount <= 0 -> 0
            essayCount <= 0 -> safeMc
            mcCount <= 0 -> safeEssay
            else -> ((safeMc * 0.60) + (safeEssay * 0.40)).roundToInt().coerceIn(0, 100)
        }
    }
}

/**
 * Penilaian keterampilan: 3 aspek sumber, masing-masing skala 1–4.
 * Rumus resmi: (skor perolehan / 12) × 100.
 */
data class SkillAssessment(
    val id: String,
    val studentId: String,
    val studentName: String = "",
    val teacherId: String,
    val classId: String,
    val moduleId: String = "modul_parijoto_fase_e",
    val inquiryScore: Int,
    val inquiryNote: String = "",
    val conservationSolutionScore: Int,
    val conservationSolutionNote: String = "",
    val synthesisConclusionScore: Int,
    val synthesisConclusionNote: String = "",
    val totalRawScore: Int = inquiryScore + conservationSolutionScore + synthesisConclusionScore,
    val averageScore: Double = ((inquiryScore + conservationSolutionScore + synthesisConclusionScore) / 12.0) * 100.0,
    val feedback: String = "",
    val published: Boolean = true,
    val updatedAtMillis: Long = 0L,
    val isDemoData: Boolean = false
)

/**
 * Penilaian sikap: 2 aspek sumber, skala 1 (Tidak Pernah) – 4 (Selalu).
 * Murid hanya dapat melihat hasil setelah dipublikasikan oleh guru.
 */
data class AttitudeObservation(
    val id: String,
    val studentId: String,
    val studentName: String = "",
    val teacherId: String,
    val classId: String,
    val moduleId: String = "modul_parijoto_fase_e",
    val collaborationScore: Int,
    val collaborationNote: String = "",
    val natureEthicsFaithScore: Int,
    val natureEthicsFaithNote: String = "",
    val observationNote: String = "",
    val published: Boolean = false,
    val publishedAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
    val isDemoData: Boolean = false
)

data class ProjectRevisionEntry(
    val version: Int = 1,
    val actorRole: UserRole = UserRole.STUDENT,
    val actorName: String = "",
    val actionLabel: String = "",
    val note: String = "",
    val timestampMillis: Long = 0L
)

data class DigitalProject(
    val id: String,
    val groupId: String = "",
    val studentId: String,
    val studentName: String = "",
    val teacherId: String,
    val classId: String,
    val moduleId: String = "modul_parijoto_fase_e",
    val title: String,
    val problemStatement: String = "",
    val claimText: String = "",
    val evidenceText: String = "",
    val reasoningText: String = "",
    val callToAction: String = "",
    val captionText: String = "",
    val mediaType: String = "Poster / Infografis Digital",
    val storagePath: String? = null,
    val externalLink: String? = null,
    val referenceSources: String = "",
    val conservationTopic: String = "Pelestarian Parijoto Muria",
    val status: SubmissionStatus = SubmissionStatus.DRAFT,
    val score: Int? = null,
    val scorePublished: Boolean = false,
    val teacherFeedback: String = "",
    val revisionHistory: List<ProjectRevisionEntry> = emptyList(),
    val updatedAtMillis: Long = 0L,
    val isDemoData: Boolean = false
)

data class StudentReflection(
    val id: String,
    val studentId: String,
    val teacherId: String,
    val classId: String,
    val moduleId: String,
    val synthesisSummary: String,
    val personalReflection: String,
    val realActionCommitment: String,
    val submittedAtMillis: Long = 0L,
    val isDemoData: Boolean = false
)

/**
 * Konfigurasi bobot gabungan nilai akhir per kelas yang diatur oleh guru.
 * Tidak menetapkan bobot bawaan sebelum guru mengaturnya (isConfigured == false).
 */
data class GradeWeightConfig(
    val classId: String,
    val teacherId: String,
    val moduleId: String,
    val isConfigured: Boolean = false,
    val knowledgeWeightPercent: Int = 0,
    val skillWeightPercent: Int = 0,
    val projectWeightPercent: Int = 0,
    val attitudeWeightPercent: Int = 0,
    val updatedAtMillis: Long = 0L
) {
    val totalWeightPercent: Int
        get() = knowledgeWeightPercent + skillWeightPercent + projectWeightPercent + attitudeWeightPercent

    fun isValidConfiguration(): Boolean =
        isConfigured &&
            knowledgeWeightPercent in 0..100 &&
            skillWeightPercent in 0..100 &&
            projectWeightPercent in 0..100 &&
            attitudeWeightPercent in 0..100 &&
            totalWeightPercent == 100
}

object Stage7ScoringEngine {
    fun validateSkillAspectScore(score: Int): Int {
        require(score in 1..4) { "Skor setiap aspek keterampilan harus berada pada skala 1–4." }
        return score
    }

    fun computeSkillScorePercent(
        inquiryScore: Int,
        conservationSolutionScore: Int,
        synthesisConclusionScore: Int
    ): Double {
        val s1 = validateSkillAspectScore(inquiryScore)
        val s2 = validateSkillAspectScore(conservationSolutionScore)
        val s3 = validateSkillAspectScore(synthesisConclusionScore)
        val raw = ((s1 + s2 + s3) / 12.0) * 100.0
        return (raw * 10.0).roundToInt() / 10.0
    }

    fun validateAttitudeScore(score: Int): Int {
        require(score in 1..4) { "Skor observasi sikap harus berada pada skala 1–4." }
        return score
    }

    fun computeAttitudePercent(collaborationScore: Int, natureEthicsFaithScore: Int): Double {
        val c = validateAttitudeScore(collaborationScore)
        val f = validateAttitudeScore(natureEthicsFaithScore)
        val raw = ((c + f) / 8.0) * 100.0
        return (raw * 10.0).roundToInt() / 10.0
    }

    fun computeWeightedFinalGrade(
        config: GradeWeightConfig?,
        knowledgePercent: Double?,
        skillPercent: Double?,
        projectPercent: Double?,
        attitudePercent: Double?
    ): Double? {
        if (config == null || !config.isValidConfiguration()) return null
        if (config.knowledgeWeightPercent > 0 && knowledgePercent == null) return null
        if (config.skillWeightPercent > 0 && skillPercent == null) return null
        if (config.projectWeightPercent > 0 && projectPercent == null) return null
        if (config.attitudeWeightPercent > 0 && attitudePercent == null) return null

        val weighted =
            ((knowledgePercent ?: 0.0) * config.knowledgeWeightPercent +
                (skillPercent ?: 0.0) * config.skillWeightPercent +
                (projectPercent ?: 0.0) * config.projectWeightPercent +
                (attitudePercent ?: 0.0) * config.attitudeWeightPercent) / 100.0
        return (weighted * 10.0).roundToInt() / 10.0
    }
}

data class Grade(
    val id: String,
    val studentId: String,
    val teacherId: String,
    val classId: String,
    val moduleId: String,
    val preTestScore: Int? = null,
    val activity1Score: Int? = null,
    val activity2Score: Int? = null,
    val postTestScore: Int? = null,
    val skillAverage: Double? = null,
    val attitudeAverage: Double? = null,
    val projectScore: Int? = null,
    val finalNumericGrade: Double? = null,
    val predicate: String = "Bobot belum ditentukan guru",
    val teacherNote: String = "",
    val isDemoData: Boolean = false
)
