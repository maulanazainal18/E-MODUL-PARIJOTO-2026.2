package com.example.domain.model

data class EssayRubricCriterion(
    val scoreLevel: Int,
    val label: String,
    val descriptor: String
)

data class Assessment(
    val id: String,
    val moduleId: String,
    val title: String,
    val type: AssessmentType,
    val description: String,
    val multipleChoiceCount: Int,
    val essayCount: Int,
    val durationMinutes: Int,
    val published: Boolean = true,
    val rubricCriteria: List<EssayRubricCriterion> = emptyList(),
    val isDemoData: Boolean = false
)

/**
 * Model pertanyaan untuk klien murid/guru.
 * PENTING: Kunci jawaban pilihan ganda TIDAK boleh ada pada model yang dapat dibaca aplikasi murid.
 */
data class Question(
    val id: String,
    val assessmentId: String,
    val order: Int,
    val type: QuestionType,
    val prompt: String,
    val options: List<String> = emptyList(),
    val topicTag: String,
    val maxScore: Int
)

data class AssessmentAttempt(
    val id: String,
    val assessmentId: String,
    val studentId: String,
    val teacherId: String,
    val classId: String,
    val answers: Map<String, String> = emptyMap(),
    val mcAutoScore: Int = 0,
    val essayScore: Int = 0,
    val totalScore: Int = 0,
    val status: SubmissionStatus = SubmissionStatus.SUBMITTED,
    val submittedAtMillis: Long = 0L,
    val isDemoData: Boolean = false
)

/**
 * Penilaian keterampilan: tiga aspek, skala 1-4.
 */
data class SkillAssessment(
    val id: String,
    val studentId: String,
    val teacherId: String,
    val classId: String,
    val inquiryScore: Int,
    val cerScore: Int,
    val campaignScore: Int,
    val averageScore: Double,
    val feedback: String = "",
    val isDemoData: Boolean = false
)

/**
 * Penilaian sikap: kolaborasi dan keimanan/ketakwaan (akhlak terhadap alam), skala 1-4.
 */
data class AttitudeObservation(
    val id: String,
    val studentId: String,
    val teacherId: String,
    val classId: String,
    val collaborationScore: Int,
    val natureEthicsFaithScore: Int,
    val observationNote: String = "",
    val isDemoData: Boolean = false
)

data class DigitalProject(
    val id: String,
    val groupId: String,
    val studentId: String,
    val teacherId: String,
    val classId: String,
    val title: String,
    val mediaType: String,
    val storagePath: String? = null,
    val externalLink: String? = null,
    val conservationTopic: String,
    val status: SubmissionStatus = SubmissionStatus.DRAFT,
    val score: Int? = null,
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
    val predicate: String = "",
    val teacherNote: String = "",
    val isDemoData: Boolean = false
)
