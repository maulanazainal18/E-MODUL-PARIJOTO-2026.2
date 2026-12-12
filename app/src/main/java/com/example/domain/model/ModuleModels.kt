package com.example.domain.model

data class SourceAttribution(
    val sourceDocumentTitle: String,
    val authorCredit: String,
    val copyrightNotice: String,
    val hasWrittenPermission: Boolean = false
)

data class Module(
    val id: String,
    val schoolId: String,
    val title: String,
    val subtitle: String,
    val subject: String = "Biologi",
    val gradeLevel: String = "Kelas X",
    val fase: String = "Fase E",
    val totalJp: Int = 4,
    val jpMinutesEach: Int = 45,
    val meetingsCount: Int = 2,
    val pdfStoragePath: String? = null,
    val allowedClassIds: List<String> = emptyList(),
    val attribution: SourceAttribution,
    val learningUnits: List<ModuleContent> = emptyList(),
    val isDemoData: Boolean = false
)

data class ModuleContent(
    val id: String,
    val moduleId: String,
    val activityNumber: Int,
    val title: String,
    val summary: String,
    val format: ContentFormat,
    val keyTopics: List<String>,
    val keyTerms: List<String>,
    val storagePath: String? = null,
    val estimatedMinutes: Int = 90,
    val hasWrittenPermission: Boolean = false,
    val isDemoData: Boolean = false
)

enum class ModuleChapterType(val order: Int, val shortTitle: String) {
    INTRODUCTION(1, "Pendahuluan"),
    LEARNING_OUTCOMES(2, "Capaian Pembelajaran"),
    LEARNING_OBJECTIVES(3, "Tujuan Pembelajaran"),
    MODULE_DESCRIPTION(4, "Deskripsi Modul"),
    TIME_ALLOCATION(5, "Alokasi Waktu"),
    PREREQUISITES(6, "Prasyarat"),
    USAGE_GUIDE(7, "Petunjuk Penggunaan"),
    GLOSSARY(8, "Glosarium"),
    CONCEPT_MAP(9, "Peta Konsep"),
    ACTIVITY_1_ETHNOSCIENCE(10, "KP 1: Etnosains Parijoto"),
    ACTIVITY_2_CONSERVATION(11, "KP 2: Konservasi Parijoto"),
    SUMMARY(12, "Rangkuman"),
    PRACTICE_REFLECTION(13, "Latihan & Refleksi")
}

data class CulturalVsScientificCallout(
    val traditionalContextTitle: String,
    val traditionalContextText: String,
    val scientificEvidenceTitle: String,
    val scientificEvidenceText: String,
    val nonMedicalDisclaimer: String
)

data class IllustrationCredit(
    val drawableKey: String,
    val title: String,
    val caption: String,
    val attributionText: String,
    val isOriginalPlaceholder: Boolean = true
)

data class GlossaryTerm(
    val id: String,
    val term: String,
    val shortDefinition: String,
    val scientificContext: String,
    val relatedChapterId: String
)

data class ConceptMapNode(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val targetChapterId: String,
    val connectedToIds: List<String>
)

data class ScientificReference(
    val id: String,
    val citation: String,
    val topicArea: String
)

data class PracticeQuestionItem(
    val id: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

enum class RelatedActivityTarget {
    NONE,
    PBL_FLOW,
    ASSESSMENT
}

data class ModuleChapter(
    val id: String,
    val type: ModuleChapterType,
    val title: String,
    val subtitle: String,
    val estimatedMinutes: Int,
    val paragraphs: List<String>,
    val highlights: List<String> = emptyList(),
    val separationCallout: CulturalVsScientificCallout? = null,
    val keyTermIds: List<String> = emptyList(),
    val illustration: IllustrationCredit? = null,
    val relatedActivityLabel: String? = null,
    val relatedTarget: RelatedActivityTarget = RelatedActivityTarget.NONE
)

data class ModuleReadingProgress(
    val id: String = "",
    val userId: String = "",
    val classId: String = "",
    val moduleId: String = "modul_parijoto_fase_e",
    val completedChapterIds: List<String> = emptyList(),
    val lastChapterId: String = "bab_01_pendahuluan",
    val lastPdfPage: Int = 0,
    val totalPdfPages: Int = 0,
    val updatedAtMillis: Long = 0L
) {
    fun progressPercent(totalChapters: Int): Int {
        if (totalChapters <= 0) return 0
        return ((completedChapterIds.distinct().size * 100f) / totalChapters).toInt().coerceIn(0, 100)
    }
}

sealed interface PdfAccessDecision {
    data class Allowed(
        val storagePath: String,
        val classId: String,
        val className: String
    ) : PdfAccessDecision

    data class Denied(
        val reasonTitle: String,
        val reasonMessage: String,
        val requiresClassAccess: Boolean = false,
        val requiresWrittenPermission: Boolean = false
    ) : PdfAccessDecision
}
