package com.example.ui.module

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.demo.DemoParijotoData
import com.example.data.demo.OriginalModuleContentCatalog
import com.example.data.remote.unwrapFirestoreError
import com.example.data.repository.FirebaseModuleRepository
import com.example.domain.model.ClassRoom
import com.example.domain.model.Module
import com.example.domain.model.ModuleChapter
import com.example.domain.model.ModuleContent
import com.example.domain.model.ModuleReadingProgress
import com.example.domain.model.PdfAccessDecision
import com.example.domain.model.User
import com.example.domain.repository.ModuleRepository
import com.example.domain.repository.SchoolClassRepository
import com.example.domain.repository.StorageRepository
import com.example.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class ModuleHomeData(
    val module: Module,
    val contents: List<ModuleContent>,
    val userClasses: List<ClassRoom>,
    val selectedClassId: String?,
    val readingProgress: ModuleReadingProgress,
    val chapters: List<ModuleChapter>,
    val pdfAccessDecision: PdfAccessDecision,
    val isUsingDemoData: Boolean
)

sealed interface PdfViewerUiState {
    data object Idle : PdfViewerUiState
    data class AccessDenied(val decision: PdfAccessDecision.Denied) : PdfViewerUiState
    data class Downloading(val progressPercent: Int, val className: String) : PdfViewerUiState
    data class Ready(
        val file: File,
        val pageCount: Int,
        val currentPage: Int,
        val classId: String,
        val className: String
    ) : PdfViewerUiState
    data class Error(val message: String) : PdfViewerUiState
}

@HiltViewModel
class ModuleViewModel @Inject constructor(
    private val moduleRepository: ModuleRepository,
    private val storageRepository: StorageRepository,
    private val schoolClassRepository: SchoolClassRepository
) : ViewModel() {

    private val activeUser = MutableStateFlow<User?>(null)
    private val selectedClassIdFlow = MutableStateFlow<String?>(null)
    private val localProgressFallback = MutableStateFlow<ModuleReadingProgress?>(null)

    private val _pdfViewerState = MutableStateFlow<PdfViewerUiState>(PdfViewerUiState.Idle)
    val pdfViewerState: StateFlow<PdfViewerUiState> = _pdfViewerState.asStateFlow()

    fun bindUser(user: User) {
        if (activeUser.value?.id != user.id) {
            activeUser.value = user
            localProgressFallback.value = ModuleReadingProgress(
                id = FirebaseModuleRepository.progressDocId(user.id, DemoParijotoData.demoModule.id),
                userId = user.id,
                moduleId = DemoParijotoData.demoModule.id
            )
            _pdfViewerState.value = PdfViewerUiState.Idle
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<ModuleHomeData>> = activeUser
        .flatMapLatest { user ->
            if (user == null || user.id.isBlank()) {
                flowOf(UiState.Loading)
            } else {
                val filterAndLocal = combine(selectedClassIdFlow, localProgressFallback) { clsId, local ->
                    clsId to local
                }
                combine(
                    moduleRepository.observeModules(user.id).catch { emit(emptyList()) },
                    moduleRepository.observeModuleContents(DemoParijotoData.demoModule.id, user.id)
                        .catch { emit(emptyList()) },
                    schoolClassRepository.observeClasses(user.id, user.role).catch { emit(emptyList()) },
                    moduleRepository.observeReadingProgress(user.id, DemoParijotoData.demoModule.id)
                        .catch { emit(null) },
                    filterAndLocal
                ) { modules, contents, classes, remoteProgress, (chosenClassId, localProgress) ->
                    val useDemo = modules.isEmpty()
                    val resolvedModule = modules.firstOrNull() ?: DemoParijotoData.demoModule
                    val realClasses = classes.filter { !it.isDemoData }
                    val resolvedClassId = chosenClassId?.takeIf { id ->
                        realClasses.any { it.id == id }
                    } ?: realClasses.firstOrNull()?.id

                    val resolvedProgress = when {
                        remoteProgress != null && localProgress != null -> {
                            if (localProgress.updatedAtMillis > remoteProgress.updatedAtMillis) {
                                localProgress
                            } else {
                                remoteProgress
                            }
                        }
                        remoteProgress != null -> remoteProgress
                        localProgress != null -> localProgress
                        else -> ModuleReadingProgress(
                            id = FirebaseModuleRepository.progressDocId(user.id, resolvedModule.id),
                            userId = user.id,
                            classId = resolvedClassId.orEmpty(),
                            moduleId = resolvedModule.id
                        )
                    }

                    val accessDecision = FirebaseModuleRepository.evaluatePdfAccess(
                        user = user,
                        module = resolvedModule,
                        userClasses = realClasses,
                        selectedClassId = resolvedClassId
                    )

                    UiState.Success(
                        ModuleHomeData(
                            module = resolvedModule,
                            contents = contents.ifEmpty { DemoParijotoData.demoModule.learningUnits },
                            userClasses = realClasses,
                            selectedClassId = resolvedClassId,
                            readingProgress = resolvedProgress,
                            chapters = OriginalModuleContentCatalog.chapters,
                            pdfAccessDecision = accessDecision,
                            isUsingDemoData = useDemo
                        )
                    ) as UiState<ModuleHomeData>
                }.catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    emit(UiState.Error(root.localizedMessage ?: "Gagal memuat modul."))
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    fun selectClassForModule(classId: String) {
        selectedClassIdFlow.value = classId
        _pdfViewerState.value = PdfViewerUiState.Idle
    }

    /**
     * Memeriksa hak akses kelas & izin tertulis SEBELUM mengunduh PDF dari Firebase Storage.
     * Jika akses ditolak, fungsi berhenti seketika dan tidak memanggil StorageRepository.
     */
    fun loadLicensedPdf(cacheDir: File, overrideStoragePath: String? = null) {
        val user = activeUser.value
        val currentData = (uiState.value as? UiState.Success)?.data
        if (user == null || currentData == null) {
            _pdfViewerState.value = PdfViewerUiState.AccessDenied(
                PdfAccessDecision.Denied(
                    reasonTitle = "Sesi atau Data Modul Belum Siap",
                    reasonMessage = "Tunggu hingga profil dan daftar kelas terverifikasi sebelum mengunduh dokumen PDF.",
                    requiresClassAccess = true
                )
            )
            return
        }

        val effectiveModule = if (!overrideStoragePath.isNullOrBlank() &&
            currentData.module.pdfStoragePath.isNullOrBlank()
        ) {
            currentData.module.copy(pdfStoragePath = overrideStoragePath)
        } else {
            currentData.module
        }

        val decision = FirebaseModuleRepository.evaluatePdfAccess(
            user = user,
            module = effectiveModule,
            userClasses = currentData.userClasses,
            selectedClassId = currentData.selectedClassId
        )

        if (decision is PdfAccessDecision.Denied) {
            _pdfViewerState.value = PdfViewerUiState.AccessDenied(decision)
            return
        }

        val allowed = decision as PdfAccessDecision.Allowed
        _pdfViewerState.value = PdfViewerUiState.Downloading(
            progressPercent = 0,
            className = allowed.className
        )

        viewModelScope.launch {
            val pdfCacheDir = File(cacheDir, "licensed_pdfs")
            val safeKey = "${allowed.classId}_${allowed.storagePath.hashCode().toUInt()}"
            val targetFile = File(pdfCacheDir, "$safeKey.pdf")
            val fileToOpen: File = if (targetFile.exists() && targetFile.length() > 0L) {
                targetFile
            } else {
                val spaceError = withContext(Dispatchers.IO) {
                    evictStaleCachedPdfsIfNeeded(pdfCacheDir, keepFileName = targetFile.name)
                    evaluateFreeSpaceForPdf(cacheDir.usableSpace)
                }
                if (spaceError != null) {
                    _pdfViewerState.value = PdfViewerUiState.Error(spaceError)
                    return@launch
                }
                val downloadResult = storageRepository.downloadLicensedPdfToCache(
                    storagePath = allowed.storagePath,
                    destinationFile = targetFile,
                    onProgress = { pct ->
                        _pdfViewerState.value = PdfViewerUiState.Downloading(
                            progressPercent = pct,
                            className = allowed.className
                        )
                    }
                )
                downloadResult.getOrElse { err ->
                    _pdfViewerState.value = PdfViewerUiState.Error(
                        "Gagal mengunduh PDF berizin (${allowed.storagePath}): " +
                            "${err.localizedMessage ?: "Periksa koneksi internet atau status dokumen di Firebase Storage."}"
                    )
                    return@launch
                }
            }

            val pageCountResult = withContext(Dispatchers.IO) {
                runCatching { countPdfPages(fileToOpen) }
            }
            pageCountResult.fold(
                onSuccess = { count ->
                    if (count <= 0) {
                        fileToOpen.delete()
                        _pdfViewerState.value = PdfViewerUiState.Error(
                            "Berkas PDF tidak memiliki halaman yang dapat dirender."
                        )
                    } else {
                        val savedPage = currentData.readingProgress.lastPdfPage.coerceIn(0, count - 1)
                        _pdfViewerState.value = PdfViewerUiState.Ready(
                            file = fileToOpen,
                            pageCount = count,
                            currentPage = savedPage,
                            classId = allowed.classId,
                            className = allowed.className
                        )
                    }
                },
                onFailure = { err ->
                    fileToOpen.delete()
                    _pdfViewerState.value = PdfViewerUiState.Error(
                        "File PDF rusak atau tidak valid: ${err.localizedMessage ?: "Gagal membuka dokumen"}"
                    )
                }
            )
        }
    }

    fun onPdfPageSelected(pageIndex: Int, totalPages: Int) {
        val currentPdf = _pdfViewerState.value as? PdfViewerUiState.Ready
        val clamped = if (totalPages > 0) pageIndex.coerceIn(0, totalPages - 1) else 0
        if (currentPdf != null) {
            _pdfViewerState.value = currentPdf.copy(currentPage = clamped)
        }
        val user = activeUser.value ?: return
        val data = (uiState.value as? UiState.Success)?.data
        val moduleId = data?.module?.id ?: DemoParijotoData.demoModule.id
        val classId = currentPdf?.classId ?: data?.selectedClassId.orEmpty()
        val prev = data?.readingProgress ?: localProgressFallback.value ?: ModuleReadingProgress(
            id = FirebaseModuleRepository.progressDocId(user.uid, moduleId),
            userId = user.uid,
            classId = classId,
            moduleId = moduleId
        )
        localProgressFallback.value = prev.copy(
            classId = classId,
            lastPdfPage = clamped,
            totalPdfPages = totalPages.coerceAtLeast(0),
            updatedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            moduleRepository.updateLastPdfPage(
                userId = user.uid,
                classId = classId,
                moduleId = moduleId,
                pageIndex = clamped,
                totalPages = totalPages.coerceAtLeast(0)
            )
        }
    }

    fun toggleChapterCompleted(chapterId: String, completed: Boolean) {
        val user = activeUser.value ?: return
        val data = (uiState.value as? UiState.Success)?.data
        val moduleId = data?.module?.id ?: DemoParijotoData.demoModule.id
        val classId = data?.selectedClassId.orEmpty()
        val prev = data?.readingProgress ?: localProgressFallback.value ?: ModuleReadingProgress(
            id = FirebaseModuleRepository.progressDocId(user.uid, moduleId),
            userId = user.uid,
            classId = classId,
            moduleId = moduleId
        )
        val nextIds = prev.completedChapterIds.toMutableList().apply {
            if (completed && chapterId !in this) add(chapterId) else if (!completed) removeAll { it == chapterId }
        }.distinct()
        localProgressFallback.value = prev.copy(
            classId = classId,
            completedChapterIds = nextIds,
            lastChapterId = chapterId,
            updatedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            moduleRepository.markChapterCompleted(
                userId = user.uid,
                classId = classId,
                moduleId = moduleId,
                chapterId = chapterId,
                completed = completed
            )
        }
    }

    fun recordLastChapter(chapterId: String) {
        val user = activeUser.value ?: return
        val data = (uiState.value as? UiState.Success)?.data
        val moduleId = data?.module?.id ?: DemoParijotoData.demoModule.id
        val classId = data?.selectedClassId.orEmpty()
        val prev = data?.readingProgress ?: localProgressFallback.value ?: ModuleReadingProgress(
            id = FirebaseModuleRepository.progressDocId(user.uid, moduleId),
            userId = user.uid,
            classId = classId,
            moduleId = moduleId
        )
        if (prev.lastChapterId == chapterId && prev.updatedAtMillis > 0L) return
        localProgressFallback.value = prev.copy(
            classId = classId,
            lastChapterId = chapterId,
            updatedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            moduleRepository.updateLastChapter(
                userId = user.uid,
                classId = classId,
                moduleId = moduleId,
                chapterId = chapterId
            )
        }
    }

    private fun countPdfPages(file: File): Int {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                return renderer.pageCount
            }
        }
    }

    companion object {
        const val MIN_FREE_BYTES_FOR_PDF: Long = 15L * 1024L * 1024L

        fun evaluateFreeSpaceForPdf(usableBytes: Long): String? {
            return if (usableBytes in 0L until MIN_FREE_BYTES_FOR_PDF) {
                val freeMb = usableBytes / (1024L * 1024L)
                "Ruang penyimpanan perangkat hampir penuh (${freeMb} MB tersisa). Kosongkan minimal 15 MB untuk mengunduh PDF modul."
            } else {
                null
            }
        }

        fun evictStaleCachedPdfsIfNeeded(
            pdfCacheDir: File,
            keepFileName: String,
            maxAgeMillis: Long = 7L * 24L * 60L * 60L * 1000L,
            nowMillis: Long = System.currentTimeMillis()
        ) {
            if (!pdfCacheDir.exists()) return
            val files = pdfCacheDir.listFiles()?.filter { it.isFile && it.name.endsWith(".pdf") }.orEmpty()
            files.forEach { file ->
                if (file.name != keepFileName && (nowMillis - file.lastModified()) > maxAgeMillis) {
                    file.delete()
                }
            }
        }
    }
}
