package com.example.domain.model

enum class PblPrerequisiteMode(val labelId: String, val description: String) {
    REQUIRE_TEACHER_APPROVAL(
        labelId = "Persetujuan Guru Tiap Fase",
        description = "Fase berikutnya terbuka hanya setelah guru menyetujui (APPROVED) penyelesaian fase sebelumnya."
    ),
    REQUIRE_SUBMISSION(
        labelId = "Setelah Pengumpulan Murid",
        description = "Fase berikutnya langsung terbuka (AVAILABLE) setelah murid mengumpulkan fase sebelumnya atau disetujui guru."
    );

    companion object {
        fun fromRaw(raw: String?): PblPrerequisiteMode =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
                ?: REQUIRE_TEACHER_APPROVAL
    }
}

data class PblClassConfig(
    val classId: String = "",
    val teacherId: String = "",
    val moduleId: String = "modul_parijoto_fase_e",
    val prerequisiteMode: PblPrerequisiteMode = PblPrerequisiteMode.REQUIRE_TEACHER_APPROVAL,
    val activePhase3DatasetId: String = "elkm_aktivitas_2",
    val evaluationDatasetValidated: Boolean = false,
    val updatedAtMillis: Long = 0L
)

data class MicroclimateDataPoint(
    val yearLabel: String,
    val canopyCoverHa: Double?,
    val wildParijotoDensityPerHa: Double?,
    val airHumidityPercent: Double?,
    val note: String = ""
)

data class MicroclimateDataset(
    val id: String,
    val title: String,
    val sourceSection: String,
    val sourcePage: String,
    val description: String,
    val isValidatedByTeacher: Boolean,
    val rows: List<MicroclimateDataPoint>
)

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
    val status: PBLPhaseStatus = PBLPhaseStatus.AVAILABLE,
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
    val studentName: String = "",
    val groupId: String? = null,
    val groupName: String? = null,
    val currentPhase: PBLPhaseType = PBLPhaseType.ORIENTATION,
    val phaseStatuses: Map<PBLPhaseType, PBLPhaseStatus> = emptyMap(),
    val completionPercent: Int = 0,
    val teacherComment: String? = null,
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
    val presentationLink: String? = null,
    val datasetId: String? = null,
    val datasetSourceSection: String? = null,
    val datasetSourcePage: String? = null,
    val workDurationSeconds: Long = 0L,
    val structuredResponses: Map<String, String> = emptyMap(),
    val status: SubmissionStatus = SubmissionStatus.DRAFT,
    val teacherFeedback: String? = null,
    val submittedAtMillis: Long = 0L,
    val isDemoData: Boolean = false
)

/**
 * Mesin aturan prasyarat lima fase PBL yang terstruktur.
 * Status yang didukung: LOCKED, AVAILABLE, IN_PROGRESS, SUBMITTED, NEEDS_REVISION, APPROVED.
 */
object PblStateMachine {

    val orderedPhases: List<PBLPhaseType> = listOf(
        PBLPhaseType.ORIENTATION,
        PBLPhaseType.ORGANIZATION,
        PBLPhaseType.INVESTIGATION,
        PBLPhaseType.PRESENTATION,
        PBLPhaseType.EVALUATION
    )

    fun initialStatuses(): Map<PBLPhaseType, PBLPhaseStatus> = mapOf(
        PBLPhaseType.ORIENTATION to PBLPhaseStatus.AVAILABLE,
        PBLPhaseType.ORGANIZATION to PBLPhaseStatus.LOCKED,
        PBLPhaseType.INVESTIGATION to PBLPhaseStatus.LOCKED,
        PBLPhaseType.PRESENTATION to PBLPhaseStatus.LOCKED,
        PBLPhaseType.EVALUATION to PBLPhaseStatus.LOCKED
    )

    fun recalculatePhaseStatuses(
        rawStatuses: Map<PBLPhaseType, PBLPhaseStatus>,
        prerequisiteMode: PblPrerequisiteMode
    ): Map<PBLPhaseType, PBLPhaseStatus> {
        val result = linkedMapOf<PBLPhaseType, PBLPhaseStatus>()
        var previousUnlockedNext = true

        orderedPhases.forEachIndexed { index, phase ->
            val current = rawStatuses[phase]
                ?: if (index == 0) PBLPhaseStatus.AVAILABLE else PBLPhaseStatus.LOCKED

            val normalized = if (index == 0) {
                if (current == PBLPhaseStatus.LOCKED) PBLPhaseStatus.AVAILABLE else current
            } else {
                if (!previousUnlockedNext) {
                    if (current == PBLPhaseStatus.APPROVED ||
                        current == PBLPhaseStatus.SUBMITTED ||
                        current == PBLPhaseStatus.NEEDS_REVISION ||
                        current == PBLPhaseStatus.IN_PROGRESS
                    ) {
                        current
                    } else {
                        PBLPhaseStatus.LOCKED
                    }
                } else {
                    if (current == PBLPhaseStatus.LOCKED) PBLPhaseStatus.AVAILABLE else current
                }
            }
            result[phase] = normalized

            previousUnlockedNext = when (prerequisiteMode) {
                PblPrerequisiteMode.REQUIRE_TEACHER_APPROVAL ->
                    normalized == PBLPhaseStatus.APPROVED
                PblPrerequisiteMode.REQUIRE_SUBMISSION ->
                    normalized == PBLPhaseStatus.SUBMITTED || normalized == PBLPhaseStatus.APPROVED
            }
        }
        return result
    }

    fun calculateCompletionPercent(statuses: Map<PBLPhaseType, PBLPhaseStatus>): Int {
        var score = 0
        orderedPhases.forEach { phase ->
            when (statuses[phase]) {
                PBLPhaseStatus.APPROVED -> score += 20
                PBLPhaseStatus.SUBMITTED -> score += 14
                PBLPhaseStatus.NEEDS_REVISION -> score += 10
                PBLPhaseStatus.IN_PROGRESS -> score += 6
                else -> Unit
            }
        }
        return score.coerceIn(0, 100)
    }

    fun resolveCurrentPhase(statuses: Map<PBLPhaseType, PBLPhaseStatus>): PBLPhaseType {
        return orderedPhases.firstOrNull { phase ->
            val st = statuses[phase] ?: PBLPhaseStatus.LOCKED
            st != PBLPhaseStatus.APPROVED && st != PBLPhaseStatus.LOCKED
        } ?: orderedPhases.last()
    }
}
