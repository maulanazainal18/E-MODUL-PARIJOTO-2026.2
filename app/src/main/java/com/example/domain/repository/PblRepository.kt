package com.example.domain.repository

import com.example.domain.model.ActivitySubmission
import com.example.domain.model.PBLPhaseStatus
import com.example.domain.model.PBLProgress
import com.example.domain.model.PblClassConfig
import com.example.domain.model.PblPrerequisiteMode
import com.example.domain.model.StudentReflection
import com.example.domain.model.SubmissionStatus
import com.example.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface PblRepository {
    fun observeClassConfig(classId: String): Flow<PblClassConfig?>
    fun observeStudentProgress(studentId: String, moduleId: String): Flow<PBLProgress?>
    fun observeTeacherClassProgress(teacherId: String, classId: String): Flow<List<PBLProgress>>
    fun observeSubmissions(userId: String, role: UserRole, moduleId: String): Flow<List<ActivitySubmission>>

    suspend fun saveClassConfig(config: PblClassConfig): Result<Unit>
    suspend fun savePhaseProgress(progress: PBLProgress): Result<Unit>
    suspend fun submitActivity(submission: ActivitySubmission): Result<Unit>
    suspend fun saveStudentPhaseWork(
        progress: PBLProgress,
        submission: ActivitySubmission,
        reflection: StudentReflection? = null
    ): Result<Unit>

    suspend fun reviewSubmissionAndPhase(
        submission: ActivitySubmission,
        newSubmissionStatus: SubmissionStatus,
        newPhaseStatus: PBLPhaseStatus,
        teacherFeedback: String,
        prerequisiteMode: PblPrerequisiteMode
    ): Result<Unit>

    suspend fun reviewPhaseDirectly(
        progress: PBLProgress,
        phaseType: com.example.domain.model.PBLPhaseType,
        newPhaseStatus: PBLPhaseStatus,
        teacherComment: String,
        prerequisiteMode: PblPrerequisiteMode
    ): Result<Unit>
}
