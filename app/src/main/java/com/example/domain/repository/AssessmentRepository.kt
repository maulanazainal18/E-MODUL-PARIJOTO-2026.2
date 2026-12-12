package com.example.domain.repository

import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentAttempt
import com.example.domain.model.AttitudeObservation
import com.example.domain.model.Grade
import com.example.domain.model.SkillAssessment
import com.example.domain.model.StudentReflection
import com.example.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface AssessmentRepository {
    fun observeAssessments(moduleId: String, userId: String): Flow<List<Assessment>>
    fun observeAttempts(userId: String, role: UserRole): Flow<List<AssessmentAttempt>>
    fun observeSkillAssessments(userId: String, role: UserRole): Flow<List<SkillAssessment>>
    fun observeAttitudeObservations(userId: String, role: UserRole): Flow<List<AttitudeObservation>>
    fun observeGrades(userId: String, role: UserRole): Flow<List<Grade>>
    suspend fun submitReflection(reflection: StudentReflection): Result<Unit>
}
