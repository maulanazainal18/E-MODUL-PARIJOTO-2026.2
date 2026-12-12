package com.example.domain.repository

import com.example.domain.model.ClassMember
import com.example.domain.model.ClassRoom
import com.example.domain.model.StudyGroup
import com.example.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface SchoolClassRepository {
    fun observeClasses(userId: String, role: UserRole): Flow<List<ClassRoom>>
    fun observeStudyGroups(classId: String, userId: String, role: UserRole): Flow<List<StudyGroup>>
    fun observeClassMembers(classId: String, userId: String, role: UserRole): Flow<List<ClassMember>>
}
