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
