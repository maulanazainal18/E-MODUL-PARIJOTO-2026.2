package com.example.domain.repository

import com.example.domain.model.ActivitySubmission
import com.example.domain.model.PBLProgress
import com.example.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface PblRepository {
    fun observeStudentProgress(studentId: String, moduleId: String): Flow<PBLProgress?>
    fun observeTeacherClassProgress(teacherId: String, classId: String): Flow<List<PBLProgress>>
    fun observeSubmissions(userId: String, role: UserRole, moduleId: String): Flow<List<ActivitySubmission>>
    suspend fun savePhaseProgress(progress: PBLProgress): Result<Unit>
    suspend fun submitActivity(submission: ActivitySubmission): Result<Unit>
}
