package com.example.ui.assessment

import com.example.domain.model.ActivitySubmission
import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentAttempt
import com.example.domain.model.AssessmentType
import com.example.domain.model.AttitudeObservation
import com.example.domain.model.ClassMember
import com.example.domain.model.DigitalProject
import com.example.domain.model.Grade
import com.example.domain.model.GradeWeightConfig
import com.example.domain.model.PBLPhaseType
import com.example.domain.model.SkillAssessment
import com.example.domain.model.Stage7ScoringEngine
import com.example.domain.model.StudentReflection
import com.example.domain.model.SubmissionStatus
import com.example.domain.model.UserRole
import kotlin.math.roundToInt

data class StudentRecapRow(
    val studentId: String,
    val studentName: String,
    val preTestScore: Int?,
    val activity1Score: Int?,
    val activity2Score: Int?,
    val postTestScore: Int?,
    val knowledgeAverage: Double?,
    val skillAssessment: SkillAssessment?,
    val attitudeObservation: AttitudeObservation?,
    val cerSubmissions: List<ActivitySubmission>,
    val cerStatusLabel: String,
    val digitalProject: DigitalProject?,
    val reflection: StudentReflection?,
    val revisionHistorySummary: List<String>,
    val finalNumericGrade: Double?,
    val finalGradeStatusLabel: String
)

object Stage7RecapBuilder {

    fun buildStudentRecap(
        studentId: String,
        studentName: String,
        assessments: List<Assessment>,
        attempts: List<AssessmentAttempt>,
        skillAssessment: SkillAssessment?,
        attitudeObservation: AttitudeObservation?,
        submissions: List<ActivitySubmission>,
        digitalProject: DigitalProject?,
        reflection: StudentReflection?,
        gradeRecord: Grade?,
        weightConfig: GradeWeightConfig?,
        viewerRole: UserRole
    ): StudentRecapRow {
        val visibleAttitude = if (viewerRole == UserRole.STUDENT) {
            attitudeObservation?.takeIf { it.published }
        } else {
            attitudeObservation
        }
        val visibleSkill = if (viewerRole == UserRole.STUDENT) {
            skillAssessment?.takeIf { it.published }
        } else {
            skillAssessment
        }

        val assessById = assessments.associateBy { it.id }
        val studentAttempts = attempts.filter { it.studentId == studentId }

        fun scoreForType(type: AssessmentType): Int? {
            val attempt = studentAttempts.firstOrNull { assessById[it.assessmentId]?.type == type }
            val fromAttempt = if (attempt != null && (viewerRole == UserRole.TEACHER || attempt.scorePublished)) {
                if (attempt.status == SubmissionStatus.GRADED) attempt.totalScore else null
            } else null
            return fromAttempt ?: when (type) {
                AssessmentType.PRE_TEST -> gradeRecord?.preTestScore
                AssessmentType.ACTIVITY_1_PRACTICE -> gradeRecord?.activity1Score
                AssessmentType.ACTIVITY_2_PRACTICE -> gradeRecord?.activity2Score
                AssessmentType.POST_TEST -> gradeRecord?.postTestScore
            }
        }

        val pre = scoreForType(AssessmentType.PRE_TEST)
        val act1 = scoreForType(AssessmentType.ACTIVITY_1_PRACTICE)
        val act2 = scoreForType(AssessmentType.ACTIVITY_2_PRACTICE)
        val post = scoreForType(AssessmentType.POST_TEST)

        val knowledgeValues = listOfNotNull(pre, act1, act2, post)
        val knowledgeAvg = if (knowledgeValues.isNotEmpty()) {
            ((knowledgeValues.average()) * 10.0).roundToInt() / 10.0
        } else null

        val cerSubs = submissions.filter { sub ->
            sub.studentId == studentId && (
                sub.phaseType == PBLPhaseType.PRESENTATION ||
                    sub.activityId.contains("cer", ignoreCase = true)
                )
        }
        val cerStatusLabel = when {
            cerSubs.isEmpty() -> "Belum dikumpulkan"
            cerSubs.any { it.status == SubmissionStatus.NEEDS_REVISION } -> "Perlu Revisi (${cerSubs.size} berkas)"
            cerSubs.all { it.status == SubmissionStatus.GRADED } -> "Disetujui / Dinilai (${cerSubs.size} berkas)"
            cerSubs.any { it.status == SubmissionStatus.SUBMITTED } -> "Terkumpul, menunggu tinjauan (${cerSubs.size})"
            else -> "Draf (${cerSubs.size})"
        }

        val revisions = buildList {
            cerSubs.forEach { sub ->
                val fb = sub.teacherFeedback
                if (sub.status == SubmissionStatus.NEEDS_REVISION || !fb.isNullOrBlank()) {
                    add("CER (${sub.title}): ${sub.status.labelId}" + if (!fb.isNullOrBlank()) " — $fb" else "")
                }
            }
            digitalProject?.revisionHistory?.forEach { entry ->
                add("Proyek v${entry.version} (${entry.actorName.ifBlank { entry.actorRole.name }}): ${entry.actionLabel}" +
                    if (entry.note.isNotBlank()) " — ${entry.note}" else "")
            }
            studentAttempts.forEach { att ->
                val assessTitle = assessById[att.assessmentId]?.type?.labelId ?: att.assessmentId
                if (att.revisionAllowed || att.status == SubmissionStatus.NEEDS_REVISION || att.teacherFeedback.isNotBlank()) {
                    add("Asesmen $assessTitle: ${att.status.labelId}" + if (att.teacherFeedback.isNotBlank()) " — ${att.teacherFeedback}" else "")
                }
            }
        }

        val skillPercent = visibleSkill?.averageScore ?: gradeRecord?.skillAverage
        val attitudePercent = visibleAttitude?.let {
            Stage7ScoringEngine.computeAttitudePercent(it.collaborationScore, it.natureEthicsFaithScore)
        } ?: gradeRecord?.attitudeAverage
        val projectPercent = digitalProject?.let { proj ->
            if (viewerRole == UserRole.TEACHER || proj.scorePublished) proj.score?.toDouble() else null
        } ?: gradeRecord?.projectScore?.toDouble()

        val computedFinal = Stage7ScoringEngine.computeWeightedFinalGrade(
            config = weightConfig,
            knowledgePercent = knowledgeAvg,
            skillPercent = skillPercent,
            projectPercent = projectPercent,
            attitudePercent = attitudePercent
        )

        val finalLabel = when {
            weightConfig == null || !weightConfig.isValidConfiguration() -> "Belum ditentukan (bobot nilai akhir belum diatur guru)"
            computedFinal == null -> "Menunggu seluruh komponen berbobot dinilai"
            else -> "$computedFinal (${computePredicate(computedFinal)})"
        }

        return StudentRecapRow(
            studentId = studentId,
            studentName = studentName,
            preTestScore = pre,
            activity1Score = act1,
            activity2Score = act2,
            postTestScore = post,
            knowledgeAverage = knowledgeAvg,
            skillAssessment = visibleSkill,
            attitudeObservation = visibleAttitude,
            cerSubmissions = cerSubs,
            cerStatusLabel = cerStatusLabel,
            digitalProject = digitalProject,
            reflection = reflection,
            revisionHistorySummary = revisions,
            finalNumericGrade = computedFinal,
            finalGradeStatusLabel = finalLabel
        )
    }

    fun buildClassRecap(
        members: List<ClassMember>,
        assessments: List<Assessment>,
        attempts: List<AssessmentAttempt>,
        skillAssessments: List<SkillAssessment>,
        attitudeObservations: List<AttitudeObservation>,
        submissions: List<ActivitySubmission>,
        digitalProjects: List<DigitalProject>,
        reflections: List<StudentReflection>,
        grades: List<Grade>,
        weightConfig: GradeWeightConfig?
    ): List<StudentRecapRow> {
        val studentMap = linkedMapOf<String, String>()
        members.filter { it.role == UserRole.STUDENT }.forEach { m ->
            studentMap[m.userId] = m.displayName.ifBlank { m.email }
        }
        skillAssessments.forEach { if (it.studentId.isNotBlank()) studentMap.putIfAbsent(it.studentId, it.studentName.ifBlank { it.studentId }) }
        attitudeObservations.forEach { if (it.studentId.isNotBlank()) studentMap.putIfAbsent(it.studentId, it.studentName.ifBlank { it.studentId }) }
        digitalProjects.forEach { if (it.studentId.isNotBlank()) studentMap.putIfAbsent(it.studentId, it.studentName.ifBlank { it.studentId }) }
        attempts.forEach { if (it.studentId.isNotBlank()) studentMap.putIfAbsent(it.studentId, it.studentName.ifBlank { it.studentId }) }

        return studentMap.entries.map { (sid, name) ->
            buildStudentRecap(
                studentId = sid,
                studentName = name,
                assessments = assessments,
                attempts = attempts,
                skillAssessment = skillAssessments.firstOrNull { it.studentId == sid },
                attitudeObservation = attitudeObservations.firstOrNull { it.studentId == sid },
                submissions = submissions,
                digitalProject = digitalProjects.firstOrNull { it.studentId == sid },
                reflection = reflections.firstOrNull { it.studentId == sid },
                gradeRecord = grades.firstOrNull { it.studentId == sid },
                weightConfig = weightConfig,
                viewerRole = UserRole.TEACHER
            )
        }.sortedBy { it.studentName.lowercase() }
    }

    fun computePredicate(score: Double): String = when {
        score >= 90.0 -> "A (Sangat Baik)"
        score >= 80.0 -> "B (Baik)"
        score >= 70.0 -> "C (Cukup)"
        else -> "D (Perlu Bimbingan)"
    }
}
