package com.example.domain.model

data class PBLPhase(
    val id: String,
    val moduleId: String,
    val phaseType: PBLPhaseType,
    val order: Int,
    val title: String,
    val description: String,
    val learningObjectives: List<String>,
    val activities: List<PBLActivity>,
    val requiredDeliverable: String,
    val status: PBLPhaseStatus = PBLPhaseStatus.NOT_STARTED,
    val isDemoData: Boolean = false
)

data class PBLActivity(
    val id: String,
    val phaseType: PBLPhaseType,
    val title: String,
    val instruction: String,
    val activityType: ActivityType,
    val groupActivity: Boolean = true,
    val deliverableLabel: String,
    val completed: Boolean = false
)

data class PBLProgress(
    val id: String,
    val studentId: String,
    val teacherId: String,
    val classId: String,
    val moduleId: String,
    val currentPhase: PBLPhaseType = PBLPhaseType.ORIENTATION,
    val phaseStatuses: Map<PBLPhaseType, PBLPhaseStatus> = emptyMap(),
    val completionPercent: Int = 0,
    val updatedAtMillis: Long = 0L,
    val isDemoData: Boolean = false
)

data class ActivitySubmission(
    val id: String,
    val studentId: String,
    val teacherId: String,
    val groupId: String? = null,
    val classId: String,
    val moduleId: String,
    val phaseType: PBLPhaseType,
    val activityId: String,
    val title: String,
    val contentSummary: String,
    val evidenceStoragePath: String? = null,
    val claimText: String? = null,
    val evidenceText: String? = null,
    val reasoningText: String? = null,
    val status: SubmissionStatus = SubmissionStatus.DRAFT,
    val teacherFeedback: String? = null,
    val submittedAtMillis: Long = 0L,
    val isDemoData: Boolean = false
)
