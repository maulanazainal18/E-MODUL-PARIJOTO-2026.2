package com.example.domain.model

data class User(
    val id: String,
    val email: String,
    val displayName: String,
    val photoUrl: String? = null,
    val role: UserRole,
    val schoolId: String,
    val schoolName: String = "",
    val studentNumber: String? = null,
    val teacherNumber: String? = null,
    val classIds: List<String> = emptyList(),
    val isApproved: Boolean = false,
    val createdAtMillis: Long? = null,
    val updatedAtMillis: Long? = null
) {
    val uid: String get() = id
    val activeAccount: Boolean get() = isApproved
}

data class School(
    val id: String,
    val name: String,
    val npsn: String,
    val regency: String,
    val academicYear: String
)

data class ClassRoom(
    val id: String,
    val schoolId: String,
    val name: String,
    val description: String = "",
    val classCode: String = "",
    val gradeLevel: String = "Kelas X",
    val fase: String = "Fase E",
    val teacherId: String,
    val teacherName: String,
    val subject: String = "Biologi",
    val academicYear: String = "",
    val isActive: Boolean = true,
    val studentCount: Int = 0,
    val studentUids: List<String> = emptyList(),
    val createdAtMillis: Long? = null,
    val updatedAtMillis: Long? = null,
    val isDemoData: Boolean = false
)

data class ClassMember(
    val id: String,
    val classId: String,
    val userId: String,
    val teacherId: String = "",
    val displayName: String,
    val email: String,
    val studentNumber: String? = null,
    val role: UserRole,
    val joinedAtMillis: Long = 0L
)

data class StudyGroup(
    val id: String,
    val classId: String,
    val teacherId: String,
    val name: String,
    val topicFocus: String,
    val memberIds: List<String> = emptyList(),
    val memberNames: List<String> = emptyList(),
    val leaderId: String = "",
    val leaderName: String = "",
    val createdAtMillis: Long? = null,
    val updatedAtMillis: Long? = null,
    val isDemoData: Boolean = false
)

enum class GroupTaskStatus(val labelId: String) {
    TODO("Belum Dikerjakan"),
    IN_PROGRESS("Sedang Berjalan"),
    COMPLETED("Selesai");

    companion object {
        fun fromRaw(raw: String?): GroupTaskStatus =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: TODO
    }
}

data class GroupTask(
    val id: String,
    val classId: String,
    val groupId: String,
    val teacherId: String,
    val title: String,
    val description: String = "",
    val assignedMemberId: String = "",
    val assignedMemberName: String = "",
    val memberIds: List<String> = emptyList(),
    val status: GroupTaskStatus = GroupTaskStatus.TODO,
    val createdAtMillis: Long? = null,
    val updatedAtMillis: Long? = null,
    val isDemoData: Boolean = false
)
