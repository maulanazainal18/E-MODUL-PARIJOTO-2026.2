package com.example.domain.repository

import com.example.domain.model.ClassMember
import com.example.domain.model.ClassRoom
import com.example.domain.model.GroupTask
import com.example.domain.model.GroupTaskStatus
import com.example.domain.model.StudyGroup
import com.example.domain.model.User
import com.example.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface SchoolClassRepository {
    fun observeClasses(userId: String, role: UserRole): Flow<List<ClassRoom>>
    fun observeClassById(classId: String): Flow<ClassRoom?>
    fun observeStudyGroups(classId: String, userId: String, role: UserRole): Flow<List<StudyGroup>>
    fun observeStudyGroupById(classId: String, groupId: String): Flow<StudyGroup?>
    fun observeClassMembers(classId: String, userId: String, role: UserRole): Flow<List<ClassMember>>
    fun observeGroupTasks(classId: String, groupId: String, userId: String, role: UserRole): Flow<List<GroupTask>>

    suspend fun createClass(
        teacher: User,
        name: String,
        description: String,
        gradeLevel: String,
        fase: String,
        academicYear: String
    ): Result<ClassRoom>

    suspend fun updateClassDetails(
        classId: String,
        teacherId: String,
        name: String,
        description: String
    ): Result<Unit>

    suspend fun setClassActive(
        classId: String,
        teacherId: String,
        isActive: Boolean
    ): Result<Unit>

    suspend fun regenerateClassCode(
        classId: String,
        teacherId: String
    ): Result<String>

    suspend fun joinClassByCode(
        student: User,
        rawCode: String
    ): Result<ClassRoom>

    suspend fun removeStudentFromClass(
        classId: String,
        teacherId: String,
        studentUid: String
    ): Result<Unit>

    suspend fun createStudyGroup(
        classId: String,
        teacherId: String,
        name: String,
        topicFocus: String,
        members: List<ClassMember>,
        leaderId: String
    ): Result<StudyGroup>

    suspend fun updateStudyGroupLeaderAndMembers(
        classId: String,
        groupId: String,
        teacherId: String,
        name: String,
        topicFocus: String,
        members: List<ClassMember>,
        leaderId: String
    ): Result<Unit>

    suspend fun moveMemberBetweenGroups(
        classId: String,
        teacherId: String,
        fromGroupId: String,
        toGroupId: String,
        member: ClassMember
    ): Result<Unit>

    suspend fun createGroupTask(
        classId: String,
        groupId: String,
        teacherId: String,
        title: String,
        description: String,
        assignedMemberId: String,
        assignedMemberName: String,
        memberIds: List<String>
    ): Result<GroupTask>

    suspend fun updateGroupTaskStatus(
        classId: String,
        groupId: String,
        taskId: String,
        newStatus: GroupTaskStatus
    ): Result<Unit>

    suspend fun deleteGroupTask(
        classId: String,
        groupId: String,
        taskId: String,
        teacherId: String
    ): Result<Unit>
}
