package com.example.domain.repository

import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentAnswerKey
import com.example.domain.model.AssessmentAttempt
import com.example.domain.model.AttemptAuditEntry
import com.example.domain.model.AttitudeObservation
import com.example.domain.model.DigitalProject
import com.example.domain.model.Grade
import com.example.domain.model.GradeWeightConfig
import com.example.domain.model.Question
import com.example.domain.model.SkillAssessment
import com.example.domain.model.StudentReflection
import com.example.domain.model.SubmissionStatus
import com.example.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface AssessmentRepository {
    fun observeAssessments(moduleId: String, userId: String): Flow<List<Assessment>>
    fun observeTeacherAssessments(moduleId: String, teacherId: String): Flow<List<Assessment>>
    fun observeQuestions(assessmentId: String): Flow<List<Question>>
    fun observeAnswerKeys(assessmentId: String, teacherId: String): Flow<AssessmentAnswerKey?>
    fun observeAttempts(userId: String, role: UserRole): Flow<List<AssessmentAttempt>>
    fun observeAttemptAuditLogs(attemptId: String): Flow<List<AttemptAuditEntry>>
    fun observeSkillAssessments(userId: String, role: UserRole): Flow<List<SkillAssessment>>
    fun observeAttitudeObservations(userId: String, role: UserRole): Flow<List<AttitudeObservation>>
    fun observeDigitalProjects(userId: String, role: UserRole): Flow<List<DigitalProject>>
    fun observeReflections(userId: String, role: UserRole): Flow<List<StudentReflection>>
    fun observeGradeWeightConfig(classId: String): Flow<GradeWeightConfig?>
    fun observeGrades(userId: String, role: UserRole): Flow<List<Grade>>

    suspend fun saveAssessmentPackage(
        assessment: Assessment,
        questions: List<Question>,
        answerKey: AssessmentAnswerKey
    ): Result<Unit>

    suspend fun updateAssessmentScheduleAndPolicy(assessment: Assessment): Result<Unit>

    suspend fun upsertQuestionAndKey(
        assessment: Assessment,
        question: Question,
        mcKey: String?,
        essayModelGuide: String?
    ): Result<Unit>

    suspend fun deleteQuestion(assessmentId: String, questionId: String): Result<Unit>

    suspend fun reorderQuestions(
        assessmentId: String,
        orderedQuestions: List<Question>
    ): Result<Unit>

    suspend fun saveAttemptDraft(
        assessment: Assessment,
        attempt: AssessmentAttempt,
        actorName: String
    ): Result<Unit>

    suspend fun submitFinalAttempt(
        assessment: Assessment,
        attempt: AssessmentAttempt,
        actorName: String
    ): Result<Unit>

    suspend fun gradeAttemptWithAnswerKeys(
        attempt: AssessmentAttempt,
        assessment: Assessment,
        questions: List<Question>,
        essayRubricScores: Map<String, Int>,
        essayFeedbacks: Map<String, String>,
        overallFeedback: String,
        publishScore: Boolean,
        actorName: String
    ): Result<AssessmentAttempt>

    suspend fun reopenAttemptForRevision(
        attempt: AssessmentAttempt,
        teacherNote: String,
        actorName: String
    ): Result<Unit>

    suspend fun saveSkillAssessment(assessment: SkillAssessment): Result<Unit>

    suspend fun saveAttitudeObservation(observation: AttitudeObservation): Result<Unit>

    suspend fun saveOrSubmitDigitalProject(
        project: DigitalProject,
        submit: Boolean,
        actorName: String
    ): Result<Unit>

    suspend fun reviewDigitalProject(
        project: DigitalProject,
        status: SubmissionStatus,
        score: Int?,
        scorePublished: Boolean,
        feedback: String,
        actorName: String
    ): Result<Unit>

    suspend fun saveGradeWeightConfig(config: GradeWeightConfig): Result<Unit>

    suspend fun saveOrUpdateGradeRecap(grade: Grade): Result<Unit>

    suspend fun submitReflection(reflection: StudentReflection): Result<Unit>

    suspend fun recordClassAuditLog(
        classId: String,
        actorId: String,
        actorName: String,
        actorRole: UserRole,
        action: String,
        details: String
    ): Result<Unit> = Result.success(Unit)
}
