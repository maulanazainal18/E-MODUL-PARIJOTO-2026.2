package com.example.data.remote

import androidx.annotation.Keep
import com.example.domain.model.ActivitySubmission
import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentAttempt
import com.example.domain.model.AssessmentType
import com.example.domain.model.AttitudeObservation
import com.example.domain.model.ClassMember
import com.example.domain.model.ClassRoom
import com.example.domain.model.ContentFormat
import com.example.domain.model.Grade
import com.example.domain.model.GroupTask
import com.example.domain.model.GroupTaskStatus
import com.example.domain.model.Module
import com.example.domain.model.ModuleContent
import com.example.domain.model.ModuleReadingProgress
import com.example.domain.model.PBLPhaseStatus
import com.example.domain.model.PBLPhaseType
import com.example.domain.model.PBLProgress
import com.example.domain.model.PblClassConfig
import com.example.domain.model.PblPrerequisiteMode
import com.example.domain.model.SkillAssessment
import com.example.domain.model.SourceAttribution
import com.example.domain.model.StudentReflection
import com.example.domain.model.StudyGroup
import com.example.domain.model.SubmissionStatus
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class ApprovedEmailDto(
    @DocumentId val id: String = "",
    val email: String = "",
    val role: String = "",
    val schoolId: String = "",
    val schoolName: String = "",
    val displayName: String = "",
    val classIds: List<String> = emptyList(),
    val active: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class UserDto(
    @DocumentId val docId: String = "",
    val uid: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val role: String = "",
    val schoolId: String = "",
    val schoolName: String = "",
    val studentNumber: String? = null,
    val teacherNumber: String? = null,
    val classIds: List<String> = emptyList(),
    @get:PropertyName("isApproved")
    @field:PropertyName("isApproved")
    val approved: Boolean = false,
    val active: Boolean? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(rawIsApproved: Boolean? = null): User? {
        val resolvedUid = uid.ifBlank { userId }.ifBlank { docId }
        if (resolvedUid.isBlank()) return null
        val parsedRole = UserRole.fromRaw(role) ?: return null
        val resolvedApproved = rawIsApproved ?: active ?: approved
        return User(
            id = resolvedUid,
            email = email,
            displayName = displayName,
            photoUrl = photoUrl,
            role = parsedRole,
            schoolId = schoolId,
            schoolName = schoolName,
            studentNumber = studentNumber?.takeIf { it.isNotBlank() },
            teacherNumber = teacherNumber?.takeIf { it.isNotBlank() },
            classIds = classIds,
            isApproved = resolvedApproved,
            createdAtMillis = createdAt?.toDate()?.time,
            updatedAtMillis = updatedAt?.toDate()?.time
        )
    }

    companion object {
        fun toProfileUpdateMap(
            displayName: String,
            photoUrl: String?
        ): Map<String, Any> = buildMap<String, Any?> {
            put("displayName", displayName.trim())
            put("photoUrl", photoUrl?.takeIf { it.isNotBlank() })
            put("updatedAt", FieldValue.serverTimestamp())
        }.filterValues { it != null }.mapValues { it.value!! }
    }
}

@Keep
@IgnoreExtraProperties
data class ClassRoomDto(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val name: String = "",
    val description: String = "",
    val classCode: String = "",
    val gradeLevel: String = "Kelas X",
    val fase: String = "Fase E",
    val teacherId: String = "",
    val teacherName: String = "",
    val subject: String = "Biologi",
    val academicYear: String = "",
    @get:PropertyName("isActive")
    @field:PropertyName("isActive")
    val active: Boolean = true,
    val studentCount: Long = 0L,
    val studentUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(rawIsActive: Boolean? = null): ClassRoom = ClassRoom(
        id = id,
        schoolId = schoolId,
        name = name,
        description = description,
        classCode = classCode,
        gradeLevel = gradeLevel,
        fase = fase,
        teacherId = teacherId,
        teacherName = teacherName,
        subject = subject,
        academicYear = academicYear,
        isActive = rawIsActive ?: active,
        studentCount = studentCount.toInt(),
        studentUids = studentUids,
        createdAtMillis = createdAt?.toDate()?.time,
        updatedAtMillis = updatedAt?.toDate()?.time,
        isDemoData = false
    )

    companion object {
        fun toCreateMap(
            schoolId: String,
            name: String,
            description: String,
            classCode: String,
            gradeLevel: String,
            fase: String,
            teacherId: String,
            teacherName: String,
            academicYear: String
        ): Map<String, Any> = mapOf(
            "schoolId" to schoolId,
            "name" to name.trim(),
            "description" to description.trim(),
            "classCode" to classCode.trim().uppercase(),
            "gradeLevel" to gradeLevel.trim(),
            "fase" to fase.trim(),
            "teacherId" to teacherId,
            "teacherName" to teacherName.trim(),
            "subject" to "Biologi",
            "academicYear" to academicYear.trim(),
            "isActive" to true,
            "studentCount" to 0L,
            "studentUids" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class ClassCodeDto(
    @DocumentId val code: String = "",
    val classId: String = "",
    val teacherId: String = "",
    val schoolId: String = "",
    @get:PropertyName("isActive")
    @field:PropertyName("isActive")
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        fun toCreateMap(
            classId: String,
            teacherId: String,
            schoolId: String,
            isActive: Boolean = true
        ): Map<String, Any> = mapOf(
            "classId" to classId,
            "teacherId" to teacherId,
            "schoolId" to schoolId,
            "isActive" to isActive,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class ClassMemberDto(
    @DocumentId val id: String = "",
    val classId: String = "",
    val userId: String = "",
    val teacherId: String = "",
    val displayName: String = "",
    val email: String = "",
    val studentNumber: String? = null,
    val role: String = "STUDENT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): ClassMember = ClassMember(
        id = id,
        classId = classId,
        userId = userId,
        teacherId = teacherId,
        displayName = displayName,
        email = email,
        studentNumber = studentNumber?.takeIf { it.isNotBlank() },
        role = UserRole.fromRaw(role) ?: UserRole.STUDENT,
        joinedAtMillis = createdAt?.toDate()?.time ?: 0L
    )

    companion object {
        fun toCreateMap(
            classId: String,
            userId: String,
            teacherId: String,
            displayName: String,
            email: String,
            studentNumber: String?
        ): Map<String, Any> = buildMap<String, Any?> {
            put("classId", classId)
            put("userId", userId)
            put("teacherId", teacherId)
            put("displayName", displayName.trim())
            put("email", email.trim())
            put("studentNumber", studentNumber?.takeIf { it.isNotBlank() })
            put("role", UserRole.STUDENT.name)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }.filterValues { it != null }.mapValues { it.value!! }
    }
}

@Keep
@IgnoreExtraProperties
data class StudyGroupDto(
    @DocumentId val id: String = "",
    val classId: String = "",
    val teacherId: String = "",
    val name: String = "",
    val topicFocus: String = "",
    val memberIds: List<String> = emptyList(),
    val memberNames: List<String> = emptyList(),
    val leaderId: String = "",
    val leaderName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): StudyGroup = StudyGroup(
        id = id,
        classId = classId,
        teacherId = teacherId,
        name = name,
        topicFocus = topicFocus,
        memberIds = memberIds,
        memberNames = memberNames,
        leaderId = leaderId,
        leaderName = leaderName,
        createdAtMillis = createdAt?.toDate()?.time,
        updatedAtMillis = updatedAt?.toDate()?.time,
        isDemoData = false
    )

    companion object {
        fun toCreateMap(
            classId: String,
            teacherId: String,
            name: String,
            topicFocus: String,
            memberIds: List<String>,
            memberNames: List<String>,
            leaderId: String,
            leaderName: String
        ): Map<String, Any> = mapOf(
            "classId" to classId,
            "teacherId" to teacherId,
            "name" to name.trim(),
            "topicFocus" to topicFocus.trim(),
            "memberIds" to memberIds,
            "memberNames" to memberNames,
            "leaderId" to leaderId,
            "leaderName" to leaderName.trim(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class GroupTaskDto(
    @DocumentId val id: String = "",
    val classId: String = "",
    val groupId: String = "",
    val teacherId: String = "",
    val title: String = "",
    val description: String = "",
    val assignedMemberId: String = "",
    val assignedMemberName: String = "",
    val memberIds: List<String> = emptyList(),
    val status: String = GroupTaskStatus.TODO.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): GroupTask = GroupTask(
        id = id,
        classId = classId,
        groupId = groupId,
        teacherId = teacherId,
        title = title,
        description = description,
        assignedMemberId = assignedMemberId,
        assignedMemberName = assignedMemberName,
        memberIds = memberIds,
        status = GroupTaskStatus.fromRaw(status),
        createdAtMillis = createdAt?.toDate()?.time,
        updatedAtMillis = updatedAt?.toDate()?.time,
        isDemoData = false
    )

    companion object {
        fun toCreateMap(
            classId: String,
            groupId: String,
            teacherId: String,
            title: String,
            description: String,
            assignedMemberId: String,
            assignedMemberName: String,
            memberIds: List<String>
        ): Map<String, Any> = mapOf(
            "classId" to classId,
            "groupId" to groupId,
            "teacherId" to teacherId,
            "title" to title.trim(),
            "description" to description.trim(),
            "assignedMemberId" to assignedMemberId,
            "assignedMemberName" to assignedMemberName.trim(),
            "memberIds" to memberIds,
            "status" to GroupTaskStatus.TODO.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class ModuleDto(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val subject: String = "Biologi",
    val gradeLevel: String = "Kelas X",
    val fase: String = "Fase E",
    val totalJp: Long = 4L,
    val jpMinutesEach: Long = 45L,
    val meetingsCount: Long = 2L,
    val pdfStoragePath: String? = null,
    val sourceDocumentTitle: String = "",
    val authorCredit: String = "",
    val copyrightNotice: String = "",
    val writtenPermission: Boolean = false,
    val allowedUids: List<String> = emptyList(),
    val allowedClassIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toDomain(): Module = Module(
        id = id,
        schoolId = schoolId,
        title = title,
        subtitle = subtitle,
        subject = subject,
        gradeLevel = gradeLevel,
        fase = fase,
        totalJp = totalJp.toInt(),
        jpMinutesEach = jpMinutesEach.toInt(),
        meetingsCount = meetingsCount.toInt(),
        pdfStoragePath = pdfStoragePath,
        allowedClassIds = allowedClassIds,
        attribution = SourceAttribution(
            sourceDocumentTitle = sourceDocumentTitle,
            authorCredit = authorCredit,
            copyrightNotice = copyrightNotice,
            hasWrittenPermission = writtenPermission
        ),
        isDemoData = false
    )
}

@Keep
@IgnoreExtraProperties
data class ModuleReadingProgressDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val classId: String = "",
    val moduleId: String = "modul_parijoto_fase_e",
    val completedChapterIds: List<String> = emptyList(),
    val lastChapterId: String = "bab_01_pendahuluan",
    val lastPdfPage: Long = 0L,
    val totalPdfPages: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): ModuleReadingProgress = ModuleReadingProgress(
        id = id,
        userId = userId,
        classId = classId,
        moduleId = moduleId,
        completedChapterIds = completedChapterIds,
        lastChapterId = lastChapterId,
        lastPdfPage = lastPdfPage.toInt().coerceAtLeast(0),
        totalPdfPages = totalPdfPages.toInt().coerceAtLeast(0),
        updatedAtMillis = (updatedAt ?: createdAt)?.toDate()?.time ?: 0L
    )

    companion object {
        fun toCreateMap(progress: ModuleReadingProgress): Map<String, Any> = mapOf(
            "userId" to progress.userId,
            "classId" to progress.classId,
            "moduleId" to progress.moduleId,
            "completedChapterIds" to progress.completedChapterIds.distinct(),
            "lastChapterId" to progress.lastChapterId,
            "lastPdfPage" to progress.lastPdfPage.toLong().coerceAtLeast(0L),
            "totalPdfPages" to progress.totalPdfPages.toLong().coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class ModuleContentDto(
    @DocumentId val id: String = "",
    val moduleId: String = "",
    val activityNumber: Long = 1L,
    val title: String = "",
    val summary: String = "",
    val format: String = ContentFormat.INTERACTIVE_DIGITAL.name,
    val keyTopics: List<String> = emptyList(),
    val keyTerms: List<String> = emptyList(),
    val storagePath: String? = null,
    val estimatedMinutes: Long = 90L,
    val writtenPermission: Boolean = false,
    val allowedUids: List<String> = emptyList()
) {
    fun toDomain(): ModuleContent = ModuleContent(
        id = id,
        moduleId = moduleId,
        activityNumber = activityNumber.toInt(),
        title = title,
        summary = summary,
        format = ContentFormat.entries.firstOrNull { it.name == format } ?: ContentFormat.INTERACTIVE_DIGITAL,
        keyTopics = keyTopics,
        keyTerms = keyTerms,
        storagePath = storagePath,
        estimatedMinutes = estimatedMinutes.toInt(),
        hasWrittenPermission = writtenPermission,
        isDemoData = false
    )
}

@Keep
@IgnoreExtraProperties
data class PblClassConfigDto(
    @DocumentId val classId: String = "",
    val teacherId: String = "",
    val moduleId: String = "modul_parijoto_fase_e",
    val prerequisiteMode: String = PblPrerequisiteMode.REQUIRE_TEACHER_APPROVAL.name,
    val activePhase3DatasetId: String = "elkm_aktivitas_2",
    val evaluationDatasetValidated: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): PblClassConfig = PblClassConfig(
        classId = classId,
        teacherId = teacherId,
        moduleId = moduleId,
        prerequisiteMode = PblPrerequisiteMode.fromRaw(prerequisiteMode),
        activePhase3DatasetId = activePhase3DatasetId.ifBlank { "elkm_aktivitas_2" },
        evaluationDatasetValidated = evaluationDatasetValidated,
        updatedAtMillis = (updatedAt ?: createdAt)?.toDate()?.time ?: 0L
    )

    companion object {
        fun toWriteMap(config: PblClassConfig, includeCreatedAt: Boolean): Map<String, Any> = buildMap {
            put("classId", config.classId)
            put("teacherId", config.teacherId)
            put("moduleId", config.moduleId)
            put("prerequisiteMode", config.prerequisiteMode.name)
            put("activePhase3DatasetId", config.activePhase3DatasetId)
            put("evaluationDatasetValidated", config.evaluationDatasetValidated)
            if (includeCreatedAt) {
                put("createdAt", FieldValue.serverTimestamp())
            }
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }
}

@Keep
@IgnoreExtraProperties
data class PBLProgressDto(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val teacherId: String = "",
    val classId: String = "",
    val moduleId: String = "",
    val studentName: String = "",
    val groupId: String? = null,
    val groupName: String? = null,
    val currentPhase: String = PBLPhaseType.ORIENTATION.name,
    val phaseStatuses: Map<String, String> = emptyMap(),
    val completionPercent: Long = 0L,
    val teacherComment: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): PBLProgress = PBLProgress(
        id = id,
        studentId = studentId,
        teacherId = teacherId,
        classId = classId,
        moduleId = moduleId,
        studentName = studentName,
        groupId = groupId?.takeIf { it.isNotBlank() },
        groupName = groupName?.takeIf { it.isNotBlank() },
        currentPhase = PBLPhaseType.fromRaw(currentPhase),
        phaseStatuses = phaseStatuses.entries.associate { (k, v) ->
            PBLPhaseType.fromRaw(k) to PBLPhaseStatus.fromRaw(v)
        },
        completionPercent = completionPercent.toInt(),
        teacherComment = teacherComment?.takeIf { it.isNotBlank() },
        updatedAtMillis = (updatedAt ?: createdAt)?.toDate()?.time ?: 0L,
        isDemoData = false
    )

    companion object {
        fun toCreateMap(progress: PBLProgress): Map<String, Any> = buildMap<String, Any?> {
            put("studentId", progress.studentId)
            put("teacherId", progress.teacherId)
            put("classId", progress.classId)
            put("moduleId", progress.moduleId)
            put("studentName", progress.studentName.takeIf { it.isNotBlank() })
            put("groupId", progress.groupId?.takeIf { it.isNotBlank() })
            put("groupName", progress.groupName?.takeIf { it.isNotBlank() })
            put("currentPhase", progress.currentPhase.name)
            put("phaseStatuses", progress.phaseStatuses.entries.associate { it.key.name to it.value.name })
            put("completionPercent", progress.completionPercent.toLong())
            put("teacherComment", progress.teacherComment?.takeIf { it.isNotBlank() })
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }.filterValues { it != null }.mapValues { it.value!! }

        fun toUpdateMap(progress: PBLProgress): Map<String, Any> = buildMap<String, Any?> {
            put("studentName", progress.studentName.takeIf { it.isNotBlank() })
            put("groupId", progress.groupId?.takeIf { it.isNotBlank() })
            put("groupName", progress.groupName?.takeIf { it.isNotBlank() })
            put("currentPhase", progress.currentPhase.name)
            put("phaseStatuses", progress.phaseStatuses.entries.associate { it.key.name to it.value.name })
            put("completionPercent", progress.completionPercent.toLong())
            put("updatedAt", FieldValue.serverTimestamp())
        }.filterValues { it != null }.mapValues { it.value!! }
    }
}

@Keep
@IgnoreExtraProperties
data class ActivitySubmissionDto(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val teacherId: String = "",
    val groupId: String? = null,
    val classId: String = "",
    val moduleId: String = "",
    val phaseType: String = PBLPhaseType.ORIENTATION.name,
    val activityId: String = "",
    val title: String = "",
    val contentSummary: String = "",
    val evidenceStoragePath: String? = null,
    val claimText: String? = null,
    val evidenceText: String? = null,
    val reasoningText: String? = null,
    val presentationLink: String? = null,
    val datasetId: String? = null,
    val datasetSourceSection: String? = null,
    val datasetSourcePage: String? = null,
    val workDurationSeconds: Long = 0L,
    val structuredResponses: Map<String, String> = emptyMap(),
    val status: String = SubmissionStatus.SUBMITTED.name,
    val teacherFeedback: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): ActivitySubmission = ActivitySubmission(
        id = id,
        studentId = studentId,
        teacherId = teacherId,
        groupId = groupId?.takeIf { it.isNotBlank() },
        classId = classId,
        moduleId = moduleId,
        phaseType = PBLPhaseType.fromRaw(phaseType),
        activityId = activityId,
        title = title,
        contentSummary = contentSummary,
        evidenceStoragePath = evidenceStoragePath?.takeIf { it.isNotBlank() },
        claimText = claimText?.takeIf { it.isNotBlank() },
        evidenceText = evidenceText?.takeIf { it.isNotBlank() },
        reasoningText = reasoningText?.takeIf { it.isNotBlank() },
        presentationLink = presentationLink?.takeIf { it.isNotBlank() },
        datasetId = datasetId?.takeIf { it.isNotBlank() },
        datasetSourceSection = datasetSourceSection?.takeIf { it.isNotBlank() },
        datasetSourcePage = datasetSourcePage?.takeIf { it.isNotBlank() },
        workDurationSeconds = workDurationSeconds.coerceAtLeast(0L),
        structuredResponses = structuredResponses,
        status = SubmissionStatus.fromRaw(status),
        teacherFeedback = teacherFeedback?.takeIf { it.isNotBlank() },
        submittedAtMillis = (updatedAt ?: createdAt)?.toDate()?.time ?: 0L,
        isDemoData = false
    )

    companion object {
        fun toCreateMap(submission: ActivitySubmission): Map<String, Any> = buildMap<String, Any?> {
            put("studentId", submission.studentId)
            put("teacherId", submission.teacherId)
            put("groupId", submission.groupId?.takeIf { it.isNotBlank() })
            put("classId", submission.classId)
            put("moduleId", submission.moduleId)
            put("phaseType", submission.phaseType.name)
            put("activityId", submission.activityId)
            put("title", submission.title.trim())
            put("contentSummary", submission.contentSummary.trim())
            put("evidenceStoragePath", submission.evidenceStoragePath?.takeIf { it.isNotBlank() })
            put("claimText", submission.claimText?.takeIf { it.isNotBlank() })
            put("evidenceText", submission.evidenceText?.takeIf { it.isNotBlank() })
            put("reasoningText", submission.reasoningText?.takeIf { it.isNotBlank() })
            put("presentationLink", submission.presentationLink?.takeIf { it.isNotBlank() })
            put("datasetId", submission.datasetId?.takeIf { it.isNotBlank() })
            put("datasetSourceSection", submission.datasetSourceSection?.takeIf { it.isNotBlank() })
            put("datasetSourcePage", submission.datasetSourcePage?.takeIf { it.isNotBlank() })
            put("workDurationSeconds", submission.workDurationSeconds.coerceAtLeast(0L))
            if (submission.structuredResponses.isNotEmpty()) {
                put("structuredResponses", submission.structuredResponses)
            }
            put("status", submission.status.name)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }.filterValues { it != null }.mapValues { it.value!! }

        fun toStudentUpdateMap(submission: ActivitySubmission): Map<String, Any> = buildMap<String, Any?> {
            put("groupId", submission.groupId?.takeIf { it.isNotBlank() })
            put("title", submission.title.trim())
            put("contentSummary", submission.contentSummary.trim())
            put("evidenceStoragePath", submission.evidenceStoragePath?.takeIf { it.isNotBlank() })
            put("claimText", submission.claimText?.takeIf { it.isNotBlank() })
            put("evidenceText", submission.evidenceText?.takeIf { it.isNotBlank() })
            put("reasoningText", submission.reasoningText?.takeIf { it.isNotBlank() })
            put("presentationLink", submission.presentationLink?.takeIf { it.isNotBlank() })
            put("datasetId", submission.datasetId?.takeIf { it.isNotBlank() })
            put("datasetSourceSection", submission.datasetSourceSection?.takeIf { it.isNotBlank() })
            put("datasetSourcePage", submission.datasetSourcePage?.takeIf { it.isNotBlank() })
            put("workDurationSeconds", submission.workDurationSeconds.coerceAtLeast(0L))
            put("structuredResponses", submission.structuredResponses)
            put("status", submission.status.name)
            put("updatedAt", FieldValue.serverTimestamp())
        }.filterValues { it != null }.mapValues { it.value!! }
    }
}

@Keep
@IgnoreExtraProperties
data class AssessmentDto(
    @DocumentId val id: String = "",
    val moduleId: String = "",
    val title: String = "",
    val type: String = AssessmentType.PRE_TEST.name,
    val description: String = "",
    val multipleChoiceCount: Long = 10L,
    val essayCount: Long = 2L,
    val durationMinutes: Long = 30L,
    val published: Boolean = true,
    val allowedUids: List<String> = emptyList()
) {
    fun toDomain(): Assessment = Assessment(
        id = id,
        moduleId = moduleId,
        title = title,
        type = AssessmentType.fromRaw(type),
        description = description,
        multipleChoiceCount = multipleChoiceCount.toInt(),
        essayCount = essayCount.toInt(),
        durationMinutes = durationMinutes.toInt(),
        published = published,
        isDemoData = false
    )
}

@Keep
@IgnoreExtraProperties
data class AssessmentAttemptDto(
    @DocumentId val id: String = "",
    val assessmentId: String = "",
    val studentId: String = "",
    val teacherId: String = "",
    val classId: String = "",
    val answers: Map<String, String> = emptyMap(),
    val mcAutoScore: Long = 0L,
    val essayScore: Long = 0L,
    val totalScore: Long = 0L,
    val status: String = SubmissionStatus.SUBMITTED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): AssessmentAttempt = AssessmentAttempt(
        id = id,
        assessmentId = assessmentId,
        studentId = studentId,
        teacherId = teacherId,
        classId = classId,
        answers = answers,
        mcAutoScore = mcAutoScore.toInt(),
        essayScore = essayScore.toInt(),
        totalScore = totalScore.toInt(),
        status = SubmissionStatus.fromRaw(status),
        submittedAtMillis = (updatedAt ?: createdAt)?.toDate()?.time ?: 0L,
        isDemoData = false
    )
}

@Keep
@IgnoreExtraProperties
data class SkillAssessmentDto(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val teacherId: String = "",
    val classId: String = "",
    val inquiryScore: Long = 1L,
    val cerScore: Long = 1L,
    val campaignScore: Long = 1L,
    val averageScore: Double = 1.0,
    val feedback: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): SkillAssessment = SkillAssessment(
        id = id,
        studentId = studentId,
        teacherId = teacherId,
        classId = classId,
        inquiryScore = inquiryScore.toInt(),
        cerScore = cerScore.toInt(),
        campaignScore = campaignScore.toInt(),
        averageScore = averageScore,
        feedback = feedback,
        isDemoData = false
    )
}

@Keep
@IgnoreExtraProperties
data class AttitudeObservationDto(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val teacherId: String = "",
    val classId: String = "",
    val collaborationScore: Long = 1L,
    val natureEthicsFaithScore: Long = 1L,
    val observationNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): AttitudeObservation = AttitudeObservation(
        id = id,
        studentId = studentId,
        teacherId = teacherId,
        classId = classId,
        collaborationScore = collaborationScore.toInt(),
        natureEthicsFaithScore = natureEthicsFaithScore.toInt(),
        observationNote = observationNote,
        isDemoData = false
    )
}

@Keep
@IgnoreExtraProperties
data class StudentReflectionDto(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val teacherId: String = "",
    val classId: String = "",
    val moduleId: String = "",
    val synthesisSummary: String = "",
    val personalReflection: String = "",
    val realActionCommitment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): StudentReflection = StudentReflection(
        id = id,
        studentId = studentId,
        teacherId = teacherId,
        classId = classId,
        moduleId = moduleId,
        synthesisSummary = synthesisSummary,
        personalReflection = personalReflection,
        realActionCommitment = realActionCommitment,
        submittedAtMillis = (updatedAt ?: createdAt)?.toDate()?.time ?: 0L,
        isDemoData = false
    )

    companion object {
        fun toCreateMap(reflection: StudentReflection): Map<String, Any> = mapOf(
            "studentId" to reflection.studentId,
            "teacherId" to reflection.teacherId,
            "classId" to reflection.classId,
            "moduleId" to reflection.moduleId,
            "synthesisSummary" to reflection.synthesisSummary,
            "personalReflection" to reflection.personalReflection,
            "realActionCommitment" to reflection.realActionCommitment,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class GradeDto(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val teacherId: String = "",
    val classId: String = "",
    val moduleId: String = "",
    val preTestScore: Long? = null,
    val activity1Score: Long? = null,
    val activity2Score: Long? = null,
    val postTestScore: Long? = null,
    val skillAverage: Double? = null,
    val attitudeAverage: Double? = null,
    val projectScore: Long? = null,
    val finalNumericGrade: Double? = null,
    val predicate: String = "",
    val teacherNote: String = ""
) {
    fun toDomain(): Grade = Grade(
        id = id,
        studentId = studentId,
        teacherId = teacherId,
        classId = classId,
        moduleId = moduleId,
        preTestScore = preTestScore?.toInt(),
        activity1Score = activity1Score?.toInt(),
        activity2Score = activity2Score?.toInt(),
        postTestScore = postTestScore?.toInt(),
        skillAverage = skillAverage,
        attitudeAverage = attitudeAverage,
        projectScore = projectScore?.toInt(),
        finalNumericGrade = finalNumericGrade,
        predicate = predicate,
        teacherNote = teacherNote,
        isDemoData = false
    )
}
