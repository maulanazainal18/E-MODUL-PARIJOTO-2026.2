package com.example.data.remote

import androidx.annotation.Keep
import com.example.domain.model.ActivitySubmission
import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentAnswerKey
import com.example.domain.model.AssessmentAttempt
import com.example.domain.model.AssessmentType
import com.example.domain.model.AttemptAuditEntry
import com.example.domain.model.AttitudeObservation
import com.example.domain.model.ClassMember
import com.example.domain.model.ClassRoom
import com.example.domain.model.ContentFormat
import com.example.domain.model.DigitalProject
import com.example.domain.model.Grade
import com.example.domain.model.GradeWeightConfig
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
import com.example.domain.model.ProjectRevisionEntry
import com.example.domain.model.Question
import com.example.domain.model.QuestionType
import com.example.domain.model.SkillAssessment
import com.example.domain.model.SourceAttribution
import com.example.domain.model.Stage7ScoringEngine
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
import java.util.Date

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
    val classId: String = "",
    val teacherId: String = "",
    val title: String = "",
    val type: String = AssessmentType.PRE_TEST.name,
    val description: String = "",
    val instructions: String = "",
    val multipleChoiceCount: Long = 10L,
    val essayCount: Long = 2L,
    val durationMinutes: Long = 30L,
    val timerEnabled: Boolean = true,
    val published: Boolean = true,
    val openAt: Timestamp? = null,
    val closeAt: Timestamp? = null,
    val allowRevision: Boolean = false,
    val singleAttemptOnly: Boolean = true,
    val allowedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): Assessment = Assessment(
        id = id,
        moduleId = moduleId,
        classId = classId,
        teacherId = teacherId,
        title = title,
        type = AssessmentType.fromRaw(type),
        description = description,
        instructions = instructions.ifBlank {
            "Baca setiap soal dengan cermat. Jawaban tersimpan otomatis sebagai draf hingga Anda menekan tombol Kumpulkan Final."
        },
        multipleChoiceCount = multipleChoiceCount.toInt(),
        essayCount = essayCount.toInt(),
        durationMinutes = durationMinutes.toInt(),
        timerEnabled = timerEnabled,
        published = published,
        openAtMillis = openAt?.toDate()?.time,
        closeAtMillis = closeAt?.toDate()?.time,
        allowRevision = allowRevision,
        singleAttemptOnly = singleAttemptOnly,
        allowedUids = allowedUids,
        isDemoData = false
    )

    companion object {
        fun toCreateMap(assessment: Assessment): Map<String, Any?> = mapOf(
            "moduleId" to assessment.moduleId,
            "classId" to assessment.classId,
            "teacherId" to assessment.teacherId,
            "title" to assessment.title.trim(),
            "type" to assessment.type.name,
            "description" to assessment.description.trim(),
            "instructions" to assessment.instructions.trim(),
            "multipleChoiceCount" to assessment.multipleChoiceCount,
            "essayCount" to assessment.essayCount,
            "durationMinutes" to assessment.durationMinutes,
            "timerEnabled" to assessment.timerEnabled,
            "published" to assessment.published,
            "openAt" to assessment.openAtMillis?.let { Timestamp(Date(it)) },
            "closeAt" to assessment.closeAtMillis?.let { Timestamp(Date(it)) },
            "allowRevision" to assessment.allowRevision,
            "singleAttemptOnly" to assessment.singleAttemptOnly,
            "allowedUids" to assessment.allowedUids.distinct(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        fun toUpdateMap(assessment: Assessment): Map<String, Any?> = mapOf(
            "title" to assessment.title.trim(),
            "type" to assessment.type.name,
            "description" to assessment.description.trim(),
            "instructions" to assessment.instructions.trim(),
            "multipleChoiceCount" to assessment.multipleChoiceCount,
            "essayCount" to assessment.essayCount,
            "durationMinutes" to assessment.durationMinutes,
            "timerEnabled" to assessment.timerEnabled,
            "published" to assessment.published,
            "openAt" to assessment.openAtMillis?.let { Timestamp(Date(it)) },
            "closeAt" to assessment.closeAtMillis?.let { Timestamp(Date(it)) },
            "allowRevision" to assessment.allowRevision,
            "singleAttemptOnly" to assessment.singleAttemptOnly,
            "allowedUids" to assessment.allowedUids.distinct(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class QuestionDto(
    @DocumentId val id: String = "",
    val assessmentId: String = "",
    val teacherId: String = "",
    val order: Long = 1L,
    val type: String = QuestionType.MULTIPLE_CHOICE.name,
    val prompt: String = "",
    val options: List<String> = emptyList(),
    val essayRubricText: String = "",
    val topicTag: String = "",
    val maxScore: Long = 10L,
    val allowedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): Question = Question(
        id = id,
        assessmentId = assessmentId,
        teacherId = teacherId,
        order = order.toInt(),
        type = QuestionType.fromRaw(type),
        prompt = prompt,
        options = options,
        essayRubricText = essayRubricText,
        topicTag = topicTag,
        maxScore = maxScore.toInt(),
        allowedUids = allowedUids
    )

    companion object {
        fun toCreateMap(question: Question): Map<String, Any> = mapOf(
            "assessmentId" to question.assessmentId,
            "teacherId" to question.teacherId,
            "order" to question.order,
            "type" to question.type.name,
            "prompt" to question.prompt.trim(),
            "options" to question.options.take(5),
            "essayRubricText" to question.essayRubricText.trim(),
            "topicTag" to question.topicTag.trim(),
            "maxScore" to question.maxScore,
            "allowedUids" to question.allowedUids.distinct(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        fun toUpdateMap(question: Question): Map<String, Any> = mapOf(
            "order" to question.order,
            "type" to question.type.name,
            "prompt" to question.prompt.trim(),
            "options" to question.options.take(5),
            "essayRubricText" to question.essayRubricText.trim(),
            "topicTag" to question.topicTag.trim(),
            "maxScore" to question.maxScore,
            "allowedUids" to question.allowedUids.distinct(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class AssessmentAnswerKeyDto(
    @DocumentId val id: String = "",
    val assessmentId: String = "",
    val teacherId: String = "",
    val mcKeys: Map<String, String> = emptyMap(),
    val essayModelGuides: Map<String, String> = emptyMap(),
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): AssessmentAnswerKey = AssessmentAnswerKey(
        assessmentId = assessmentId.ifBlank { id },
        teacherId = teacherId,
        mcKeys = mcKeys,
        essayModelGuides = essayModelGuides,
        updatedAtMillis = updatedAt?.toDate()?.time ?: 0L
    )

    companion object {
        fun toUpsertMap(answerKey: AssessmentAnswerKey): Map<String, Any> = mapOf(
            "assessmentId" to answerKey.assessmentId,
            "teacherId" to answerKey.teacherId,
            "mcKeys" to answerKey.mcKeys,
            "essayModelGuides" to answerKey.essayModelGuides,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class AttemptAuditEntryDto(
    @DocumentId val id: String = "",
    val attemptId: String = "",
    val assessmentId: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actorRole: String = UserRole.STUDENT.name,
    val action: String = "",
    val details: String = "",
    @ServerTimestamp val timestamp: Timestamp? = null
) {
    fun toDomain(): AttemptAuditEntry = AttemptAuditEntry(
        id = id,
        attemptId = attemptId,
        assessmentId = assessmentId,
        actorId = actorId,
        actorName = actorName,
        actorRole = UserRole.fromRaw(actorRole) ?: UserRole.STUDENT,
        action = action,
        details = details,
        timestampMillis = timestamp?.toDate()?.time ?: 0L
    )

    companion object {
        fun toCreateMap(entry: AttemptAuditEntry): Map<String, Any> = mapOf(
            "attemptId" to entry.attemptId,
            "assessmentId" to entry.assessmentId,
            "actorId" to entry.actorId,
            "actorName" to entry.actorName.trim(),
            "actorRole" to entry.actorRole.name,
            "action" to entry.action,
            "details" to entry.details.trim().take(500),
            "timestamp" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class AssessmentAttemptDto(
    @DocumentId val id: String = "",
    val assessmentId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val teacherId: String = "",
    val classId: String = "",
    val answers: Map<String, String> = emptyMap(),
    val essayRubricScores: Map<String, Long> = emptyMap(),
    val essayFeedbacks: Map<String, String> = emptyMap(),
    val mcCorrectCount: Long = 0L,
    val mcTotalQuestions: Long = 0L,
    val mcAutoScore: Long = 0L,
    val essayScore: Long = 0L,
    val totalScore: Long = 0L,
    val scorePublished: Boolean = false,
    val revisionAllowed: Boolean = false,
    val teacherFeedback: String = "",
    val status: String = SubmissionStatus.DRAFT.name,
    val startedAt: Timestamp? = null,
    val submittedAt: Timestamp? = null,
    val gradedAt: Timestamp? = null,
    val publishedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): AssessmentAttempt = AssessmentAttempt(
        id = id,
        assessmentId = assessmentId,
        studentId = studentId,
        studentName = studentName,
        teacherId = teacherId,
        classId = classId,
        answers = answers,
        essayRubricScores = essayRubricScores.mapValues { it.value.toInt() },
        essayFeedbacks = essayFeedbacks,
        mcCorrectCount = mcCorrectCount.toInt(),
        mcTotalQuestions = mcTotalQuestions.toInt(),
        mcAutoScore = mcAutoScore.toInt(),
        essayScore = essayScore.toInt(),
        totalScore = totalScore.toInt(),
        scorePublished = scorePublished,
        status = SubmissionStatus.fromRaw(status),
        teacherFeedback = teacherFeedback,
        startedAtMillis = (startedAt ?: createdAt)?.toDate()?.time ?: 0L,
        submittedAtMillis = (submittedAt ?: updatedAt ?: createdAt)?.toDate()?.time ?: 0L,
        gradedAtMillis = gradedAt?.toDate()?.time ?: 0L,
        publishedAtMillis = publishedAt?.toDate()?.time ?: 0L,
        revisionAllowed = revisionAllowed,
        isDemoData = false
    )

    companion object {
        fun toStudentCreateMap(attempt: AssessmentAttempt, isFinalSubmit: Boolean): Map<String, Any> = buildMap {
            put("assessmentId", attempt.assessmentId)
            put("studentId", attempt.studentId)
            put("studentName", attempt.studentName.trim())
            put("teacherId", attempt.teacherId)
            put("classId", attempt.classId)
            put("answers", attempt.answers)
            put("essayRubricScores", emptyMap<String, Long>())
            put("essayFeedbacks", emptyMap<String, String>())
            put("mcCorrectCount", 0)
            put("mcTotalQuestions", 0)
            put("mcAutoScore", 0)
            put("essayScore", 0)
            put("totalScore", 0)
            put("scorePublished", false)
            put("revisionAllowed", false)
            put("teacherFeedback", "")
            put("status", if (isFinalSubmit) SubmissionStatus.SUBMITTED.name else SubmissionStatus.DRAFT.name)
            if (isFinalSubmit) {
                put("submittedAt", FieldValue.serverTimestamp())
            }
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }

        fun toStudentUpdateMap(
            studentName: String,
            answers: Map<String, String>,
            nextStatus: SubmissionStatus
        ): Map<String, Any> = buildMap {
            put("studentName", studentName.trim())
            put("answers", answers)
            put("status", nextStatus.name)
            if (nextStatus == SubmissionStatus.SUBMITTED) {
                put("submittedAt", FieldValue.serverTimestamp())
            }
            put("updatedAt", FieldValue.serverTimestamp())
        }

        fun toTeacherGradeMap(
            mcCorrectCount: Int,
            mcTotalQuestions: Int,
            mcAutoScore: Int,
            essayRubricScores: Map<String, Int>,
            essayFeedbacks: Map<String, String>,
            essayScore: Int,
            totalScore: Int,
            teacherFeedback: String,
            publishScore: Boolean
        ): Map<String, Any> = buildMap {
            put("mcCorrectCount", mcCorrectCount)
            put("mcTotalQuestions", mcTotalQuestions)
            put("mcAutoScore", mcAutoScore)
            put("essayRubricScores", essayRubricScores)
            put("essayFeedbacks", essayFeedbacks)
            put("essayScore", essayScore)
            put("totalScore", totalScore)
            put("scorePublished", publishScore)
            put("revisionAllowed", false)
            put("teacherFeedback", teacherFeedback.trim())
            put("status", SubmissionStatus.GRADED.name)
            put("gradedAt", FieldValue.serverTimestamp())
            if (publishScore) {
                put("publishedAt", FieldValue.serverTimestamp())
            }
            put("updatedAt", FieldValue.serverTimestamp())
        }

        fun toTeacherRevisionMap(teacherNote: String): Map<String, Any> = mapOf(
            "status" to SubmissionStatus.NEEDS_REVISION.name,
            "revisionAllowed" to true,
            "scorePublished" to false,
            "teacherFeedback" to teacherNote.trim(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class SkillAssessmentDto(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val teacherId: String = "",
    val classId: String = "",
    val moduleId: String = "modul_parijoto_fase_e",
    val inquiryScore: Long = 1L,
    val inquiryNote: String = "",
    val conservationSolutionScore: Long = 1L,
    val conservationSolutionNote: String = "",
    val synthesisConclusionScore: Long = 1L,
    val synthesisConclusionNote: String = "",
    val totalRawScore: Long = 3L,
    val averageScore: Double = 25.0,
    val feedback: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): SkillAssessment {
        val s1 = inquiryScore.toInt().coerceIn(1, 4)
        val s2 = conservationSolutionScore.toInt().coerceIn(1, 4)
        val s3 = synthesisConclusionScore.toInt().coerceIn(1, 4)
        val computedTotal = s1 + s2 + s3
        val computedAverage = Stage7ScoringEngine.computeSkillScorePercent(s1, s2, s3)
        return SkillAssessment(
            id = id,
            studentId = studentId,
            studentName = studentName,
            teacherId = teacherId,
            classId = classId,
            moduleId = moduleId.ifBlank { "modul_parijoto_fase_e" },
            inquiryScore = s1,
            inquiryNote = inquiryNote,
            conservationSolutionScore = s2,
            conservationSolutionNote = conservationSolutionNote,
            synthesisConclusionScore = s3,
            synthesisConclusionNote = synthesisConclusionNote,
            totalRawScore = if (totalRawScore > 0) totalRawScore.toInt() else computedTotal,
            averageScore = if (averageScore >= 25.0) averageScore else computedAverage,
            feedback = feedback,
            published = published,
            updatedAtMillis = (updatedAt ?: createdAt)?.toDate()?.time ?: 0L,
            isDemoData = false
        )
    }

    companion object {
        fun toUpsertMap(assessment: SkillAssessment, isCreate: Boolean): Map<String, Any> = buildMap {
            val s1 = Stage7ScoringEngine.validateSkillAspectScore(assessment.inquiryScore)
            val s2 = Stage7ScoringEngine.validateSkillAspectScore(assessment.conservationSolutionScore)
            val s3 = Stage7ScoringEngine.validateSkillAspectScore(assessment.synthesisConclusionScore)
            val total = s1 + s2 + s3
            val avg = Stage7ScoringEngine.computeSkillScorePercent(s1, s2, s3)

            put("studentId", assessment.studentId)
            put("studentName", assessment.studentName.trim())
            put("teacherId", assessment.teacherId)
            put("classId", assessment.classId)
            put("moduleId", assessment.moduleId.ifBlank { "modul_parijoto_fase_e" })
            put("inquiryScore", s1)
            put("inquiryNote", assessment.inquiryNote.trim())
            put("conservationSolutionScore", s2)
            put("conservationSolutionNote", assessment.conservationSolutionNote.trim())
            put("synthesisConclusionScore", s3)
            put("synthesisConclusionNote", assessment.synthesisConclusionNote.trim())
            put("totalRawScore", total)
            put("averageScore", avg)
            put("feedback", assessment.feedback.trim())
            put("published", assessment.published)
            if (isCreate) {
                put("createdAt", FieldValue.serverTimestamp())
            }
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }
}

@Keep
@IgnoreExtraProperties
data class AttitudeObservationDto(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val teacherId: String = "",
    val classId: String = "",
    val moduleId: String = "modul_parijoto_fase_e",
    val collaborationScore: Long = 1L,
    val collaborationNote: String = "",
    val natureEthicsFaithScore: Long = 1L,
    val natureEthicsFaithNote: String = "",
    val observationNote: String = "",
    val published: Boolean = false,
    val publishedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): AttitudeObservation = AttitudeObservation(
        id = id,
        studentId = studentId,
        studentName = studentName,
        teacherId = teacherId,
        classId = classId,
        moduleId = moduleId.ifBlank { "modul_parijoto_fase_e" },
        collaborationScore = collaborationScore.toInt().coerceIn(1, 4),
        collaborationNote = collaborationNote,
        natureEthicsFaithScore = natureEthicsFaithScore.toInt().coerceIn(1, 4),
        natureEthicsFaithNote = natureEthicsFaithNote,
        observationNote = observationNote,
        published = published,
        publishedAtMillis = publishedAt?.toDate()?.time ?: 0L,
        updatedAtMillis = (updatedAt ?: createdAt)?.toDate()?.time ?: 0L,
        isDemoData = false
    )

    companion object {
        fun toUpsertMap(obs: AttitudeObservation, isCreate: Boolean): Map<String, Any> = buildMap {
            val c = Stage7ScoringEngine.validateAttitudeScore(obs.collaborationScore)
            val f = Stage7ScoringEngine.validateAttitudeScore(obs.natureEthicsFaithScore)
            put("studentId", obs.studentId)
            put("studentName", obs.studentName.trim())
            put("teacherId", obs.teacherId)
            put("classId", obs.classId)
            put("moduleId", obs.moduleId.ifBlank { "modul_parijoto_fase_e" })
            put("collaborationScore", c)
            put("collaborationNote", obs.collaborationNote.trim())
            put("natureEthicsFaithScore", f)
            put("natureEthicsFaithNote", obs.natureEthicsFaithNote.trim())
            put("observationNote", obs.observationNote.trim())
            put("published", obs.published)
            if (obs.published) {
                put("publishedAt", FieldValue.serverTimestamp())
            }
            if (isCreate) {
                put("createdAt", FieldValue.serverTimestamp())
            }
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }
}

@Keep
@IgnoreExtraProperties
data class DigitalProjectDto(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val teacherId: String = "",
    val classId: String = "",
    val moduleId: String = "modul_parijoto_fase_e",
    val title: String = "",
    val problemStatement: String = "",
    val claimText: String = "",
    val evidenceText: String = "",
    val reasoningText: String = "",
    val callToAction: String = "",
    val captionText: String = "",
    val mediaType: String = "Poster / Infografis Digital",
    val storagePath: String = "",
    val externalLink: String = "",
    val referenceSources: String = "",
    val status: String = SubmissionStatus.DRAFT.name,
    val score: Long? = null,
    val scorePublished: Boolean = false,
    val teacherFeedback: String = "",
    val revisionHistory: List<Map<String, Any?>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): DigitalProject = DigitalProject(
        id = id,
        studentId = studentId,
        studentName = studentName,
        teacherId = teacherId,
        classId = classId,
        moduleId = moduleId.ifBlank { "modul_parijoto_fase_e" },
        title = title,
        problemStatement = problemStatement,
        claimText = claimText,
        evidenceText = evidenceText,
        reasoningText = reasoningText,
        callToAction = callToAction,
        captionText = captionText,
        mediaType = mediaType.ifBlank { "Poster / Infografis Digital" },
        storagePath = storagePath.ifBlank { null },
        externalLink = externalLink.ifBlank { null },
        referenceSources = referenceSources,
        status = SubmissionStatus.fromRaw(status),
        score = score?.toInt(),
        scorePublished = scorePublished,
        teacherFeedback = teacherFeedback,
        revisionHistory = revisionHistory.mapIndexed { idx, raw ->
            ProjectRevisionEntry(
                version = (raw["version"] as? Number)?.toInt() ?: (idx + 1),
                actorRole = if ((raw["actorRole"] as? String) == UserRole.TEACHER.name) UserRole.TEACHER else UserRole.STUDENT,
                actorName = (raw["actorName"] as? String).orEmpty(),
                actionLabel = (raw["actionLabel"] as? String) ?: (raw["action"] as? String).orEmpty(),
                note = (raw["note"] as? String).orEmpty(),
                timestampMillis = (raw["timestampMillis"] as? Number)?.toLong() ?: 0L
            )
        },
        updatedAtMillis = (updatedAt ?: createdAt)?.toDate()?.time ?: 0L,
        isDemoData = false
    )

    companion object {
        fun revisionListToMaps(entries: List<ProjectRevisionEntry>): List<Map<String, Any>> =
            entries.takeLast(25).map { entry ->
                mapOf(
                    "version" to entry.version,
                    "actorRole" to entry.actorRole.name,
                    "actorName" to entry.actorName.trim(),
                    "actionLabel" to entry.actionLabel.trim(),
                    "note" to entry.note.trim(),
                    "timestampMillis" to entry.timestampMillis
                )
            }

        fun toStudentCreateMap(
            project: DigitalProject,
            nextStatus: SubmissionStatus,
            history: List<ProjectRevisionEntry>
        ): Map<String, Any> = buildMap {
            put("studentId", project.studentId)
            put("studentName", project.studentName.trim())
            put("teacherId", project.teacherId)
            put("classId", project.classId)
            put("moduleId", project.moduleId.ifBlank { "modul_parijoto_fase_e" })
            put("title", project.title.trim())
            put("problemStatement", project.problemStatement.trim())
            put("claimText", project.claimText.trim())
            put("evidenceText", project.evidenceText.trim())
            put("reasoningText", project.reasoningText.trim())
            put("callToAction", project.callToAction.trim())
            put("captionText", project.captionText.trim())
            put("mediaType", project.mediaType.trim().ifBlank { "Poster / Infografis Digital" })
            put("storagePath", project.storagePath.orEmpty().trim())
            put("externalLink", project.externalLink.orEmpty().trim())
            put("referenceSources", project.referenceSources.trim())
            put("status", nextStatus.name)
            put("scorePublished", false)
            put("teacherFeedback", "")
            put("revisionHistory", revisionListToMaps(history))
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }

        fun toStudentUpdateMap(
            project: DigitalProject,
            nextStatus: SubmissionStatus,
            history: List<ProjectRevisionEntry>
        ): Map<String, Any> = mapOf(
            "studentName" to project.studentName.trim(),
            "title" to project.title.trim(),
            "problemStatement" to project.problemStatement.trim(),
            "claimText" to project.claimText.trim(),
            "evidenceText" to project.evidenceText.trim(),
            "reasoningText" to project.reasoningText.trim(),
            "callToAction" to project.callToAction.trim(),
            "captionText" to project.captionText.trim(),
            "mediaType" to project.mediaType.trim().ifBlank { "Poster / Infografis Digital" },
            "storagePath" to project.storagePath.orEmpty().trim(),
            "externalLink" to project.externalLink.orEmpty().trim(),
            "referenceSources" to project.referenceSources.trim(),
            "status" to nextStatus.name,
            "revisionHistory" to revisionListToMaps(history),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        fun toTeacherReviewMap(
            status: SubmissionStatus,
            score: Int?,
            scorePublished: Boolean,
            teacherFeedback: String,
            history: List<ProjectRevisionEntry>
        ): Map<String, Any?> = mapOf(
            "status" to status.name,
            "score" to score,
            "scorePublished" to scorePublished,
            "teacherFeedback" to teacherFeedback.trim(),
            "revisionHistory" to revisionListToMaps(history),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class GradeWeightConfigDto(
    @DocumentId val id: String = "",
    val classId: String = "",
    val teacherId: String = "",
    val moduleId: String = "modul_parijoto_fase_e",
    @get:PropertyName("isConfigured") @set:PropertyName("isConfigured")
    var isConfigured: Boolean = false,
    val knowledgeWeightPercent: Long = 0L,
    val skillWeightPercent: Long = 0L,
    val projectWeightPercent: Long = 0L,
    val attitudeWeightPercent: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): GradeWeightConfig = GradeWeightConfig(
        classId = classId.ifBlank { id },
        teacherId = teacherId,
        moduleId = moduleId.ifBlank { "modul_parijoto_fase_e" },
        isConfigured = isConfigured,
        knowledgeWeightPercent = knowledgeWeightPercent.toInt(),
        skillWeightPercent = skillWeightPercent.toInt(),
        projectWeightPercent = projectWeightPercent.toInt(),
        attitudeWeightPercent = attitudeWeightPercent.toInt(),
        updatedAtMillis = (updatedAt ?: createdAt)?.toDate()?.time ?: 0L
    )

    companion object {
        fun toCreateMap(config: GradeWeightConfig): Map<String, Any> = mapOf(
            "classId" to config.classId,
            "teacherId" to config.teacherId,
            "moduleId" to config.moduleId,
            "isConfigured" to config.isConfigured,
            "knowledgeWeightPercent" to config.knowledgeWeightPercent,
            "skillWeightPercent" to config.skillWeightPercent,
            "projectWeightPercent" to config.projectWeightPercent,
            "attitudeWeightPercent" to config.attitudeWeightPercent,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        fun toUpdateMap(config: GradeWeightConfig): Map<String, Any> = mapOf(
            "isConfigured" to config.isConfigured,
            "knowledgeWeightPercent" to config.knowledgeWeightPercent,
            "skillWeightPercent" to config.skillWeightPercent,
            "projectWeightPercent" to config.projectWeightPercent,
            "attitudeWeightPercent" to config.attitudeWeightPercent,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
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

        fun toUpdateMap(reflection: StudentReflection): Map<String, Any> = mapOf(
            "synthesisSummary" to reflection.synthesisSummary,
            "personalReflection" to reflection.personalReflection,
            "realActionCommitment" to reflection.realActionCommitment,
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
        predicate = predicate.ifBlank { "Bobot belum ditentukan guru" },
        teacherNote = teacherNote,
        isDemoData = false
    )

    companion object {
        fun computePredicate(score: Double): String = when {
            score >= 90.0 -> "A (Sangat Baik)"
            score >= 80.0 -> "B (Baik)"
            score >= 70.0 -> "C (Cukup)"
            else -> "D (Perlu Bimbingan)"
        }

        fun toUpsertMap(grade: Grade): Map<String, Any?> = buildMap {
            put("studentId", grade.studentId)
            put("teacherId", grade.teacherId)
            put("classId", grade.classId)
            put("moduleId", grade.moduleId)
            if (grade.preTestScore != null) put("preTestScore", grade.preTestScore)
            if (grade.activity1Score != null) put("activity1Score", grade.activity1Score)
            if (grade.activity2Score != null) put("activity2Score", grade.activity2Score)
            if (grade.postTestScore != null) put("postTestScore", grade.postTestScore)
            if (grade.skillAverage != null) put("skillAverage", grade.skillAverage)
            if (grade.attitudeAverage != null) put("attitudeAverage", grade.attitudeAverage)
            if (grade.projectScore != null) put("projectScore", grade.projectScore)
            put("finalNumericGrade", grade.finalNumericGrade)
            put("predicate", grade.predicate)
            put("teacherNote", grade.teacherNote.trim())
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }
}
