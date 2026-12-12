package com.example.data.repository

import com.example.data.remote.FirestoreCollections
import com.example.data.remote.ModuleContentDto
import com.example.data.remote.ModuleDto
import com.example.data.remote.ModuleReadingProgressDto
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.unwrapFirestoreError
import com.example.domain.model.ClassRoom
import com.example.domain.model.Module
import com.example.domain.model.ModuleContent
import com.example.domain.model.ModuleReadingProgress
import com.example.domain.model.PdfAccessDecision
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.domain.repository.ModuleRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseModuleRepository @Inject constructor(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) : ModuleRepository {

    override fun observeModules(userId: String): Flow<List<Module>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(FirestoreCollections.MODULES)
                .whereArrayContains("allowedUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ModuleDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(root, OperationType.LIST, FirestoreCollections.MODULES)
                    }
                    throw root
                }
        )
    }

    override fun observeModuleContents(moduleId: String, userId: String): Flow<List<ModuleContent>> = flow {
        if (moduleId.isBlank() || userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "${FirestoreCollections.MODULES}/$moduleId/${FirestoreCollections.CONTENTS}"
        emitAll(
            db.collection(FirestoreCollections.MODULES)
                .document(moduleId)
                .collection(FirestoreCollections.CONTENTS)
                .whereArrayContains("allowedUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ModuleContentDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }.sortedBy { it.activityNumber }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(root, OperationType.LIST, path)
                    }
                    throw root
                }
        )
    }

    override fun observeReadingProgress(
        userId: String,
        moduleId: String
    ): Flow<ModuleReadingProgress?> = flow {
        if (userId.isBlank() || moduleId.isBlank()) {
            emit(null)
            return@flow
        }
        val docId = progressDocId(userId, moduleId)
        val path = "${FirestoreCollections.MODULE_PROGRESS}/$docId"
        emitAll(
            db.collection(FirestoreCollections.MODULE_PROGRESS)
                .document(docId)
                .snapshots()
                .map { doc ->
                    if (!doc.exists()) null
                    else doc.toObject(
                        ModuleReadingProgressDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDomain()
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(root, OperationType.GET, path)
                    }
                    throw root
                }
        )
    }

    override suspend fun markChapterCompleted(
        userId: String,
        classId: String,
        moduleId: String,
        chapterId: String,
        completed: Boolean
    ): Result<ModuleReadingProgress> {
        val docId = progressDocId(userId, moduleId)
        val path = "${FirestoreCollections.MODULE_PROGRESS}/$docId"
        return try {
            val docRef = db.collection(FirestoreCollections.MODULE_PROGRESS).document(docId)
            val saved = db.runTransaction { transaction ->
                val snap = transaction.get(docRef)
                val current = if (snap.exists()) {
                    snap.toObject(ModuleReadingProgressDto::class.java)?.toDomain()
                } else null
                val currentIds = current?.completedChapterIds.orEmpty().toMutableList()
                if (completed && chapterId !in currentIds) {
                    currentIds.add(chapterId)
                } else if (!completed) {
                    currentIds.removeAll { it == chapterId }
                }
                val resolvedClassId = classId.ifBlank { current?.classId.orEmpty() }
                if (!snap.exists()) {
                    val created = ModuleReadingProgress(
                        id = docId,
                        userId = userId,
                        classId = resolvedClassId,
                        moduleId = moduleId,
                        completedChapterIds = currentIds.distinct(),
                        lastChapterId = chapterId,
                        lastPdfPage = 0,
                        totalPdfPages = 0,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    transaction.set(docRef, ModuleReadingProgressDto.toCreateMap(created))
                    created
                } else {
                    transaction.update(
                        docRef,
                        mapOf(
                            "classId" to resolvedClassId,
                            "completedChapterIds" to currentIds.distinct(),
                            "lastChapterId" to chapterId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    (current ?: ModuleReadingProgress(id = docId, userId = userId, moduleId = moduleId)).copy(
                        classId = resolvedClassId,
                        completedChapterIds = currentIds.distinct(),
                        lastChapterId = chapterId,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                }
            }.await()
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateLastChapter(
        userId: String,
        classId: String,
        moduleId: String,
        chapterId: String
    ): Result<Unit> {
        val docId = progressDocId(userId, moduleId)
        val path = "${FirestoreCollections.MODULE_PROGRESS}/$docId"
        return try {
            val docRef = db.collection(FirestoreCollections.MODULE_PROGRESS).document(docId)
            db.runTransaction { transaction ->
                val snap = transaction.get(docRef)
                if (!snap.exists()) {
                    val created = ModuleReadingProgress(
                        id = docId,
                        userId = userId,
                        classId = classId,
                        moduleId = moduleId,
                        completedChapterIds = emptyList(),
                        lastChapterId = chapterId,
                        lastPdfPage = 0,
                        totalPdfPages = 0
                    )
                    transaction.set(docRef, ModuleReadingProgressDto.toCreateMap(created))
                } else {
                    val existingClassId = snap.getString("classId").orEmpty()
                    transaction.update(
                        docRef,
                        mapOf(
                            "classId" to classId.ifBlank { existingClassId },
                            "lastChapterId" to chapterId,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateLastPdfPage(
        userId: String,
        classId: String,
        moduleId: String,
        pageIndex: Int,
        totalPages: Int
    ): Result<Unit> {
        val docId = progressDocId(userId, moduleId)
        val path = "${FirestoreCollections.MODULE_PROGRESS}/$docId"
        val safePage = pageIndex.coerceAtLeast(0)
        val safeTotal = totalPages.coerceAtLeast(0)
        return try {
            val docRef = db.collection(FirestoreCollections.MODULE_PROGRESS).document(docId)
            db.runTransaction { transaction ->
                val snap = transaction.get(docRef)
                if (!snap.exists()) {
                    val created = ModuleReadingProgress(
                        id = docId,
                        userId = userId,
                        classId = classId,
                        moduleId = moduleId,
                        completedChapterIds = emptyList(),
                        lastChapterId = "bab_01_pendahuluan",
                        lastPdfPage = safePage,
                        totalPdfPages = safeTotal
                    )
                    transaction.set(docRef, ModuleReadingProgressDto.toCreateMap(created))
                } else {
                    val existingClassId = snap.getString("classId").orEmpty()
                    transaction.update(
                        docRef,
                        mapOf(
                            "classId" to classId.ifBlank { existingClassId },
                            "lastPdfPage" to safePage.toLong(),
                            "totalPdfPages" to safeTotal.toLong(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    companion object {
        fun progressDocId(userId: String, moduleId: String): String =
            "${userId.trim()}_${moduleId.trim()}"

        /**
         * Evaluasi hak akses unduhan PDF berizin berdasarkan akun, keanggotaan kelas aktif,
         * daftar kelas yang diizinkan modul, dan status izin tertulis pemegang hak cipta.
         * Aplikasi TIDAK BOLEH mengunduh file dari Firebase Storage bila hasil evaluasi Denied.
         */
        fun evaluatePdfAccess(
            user: User,
            module: Module,
            userClasses: List<ClassRoom>,
            selectedClassId: String? = null
        ): PdfAccessDecision {
            if (!user.isApproved) {
                return PdfAccessDecision.Denied(
                    reasonTitle = "Akun Belum Disetujui",
                    reasonMessage = "Dokumen PDF modul tidak diunduh karena akun sekolah Anda belum berstatus disetujui.",
                    requiresClassAccess = true
                )
            }
            if (module.isDemoData || !module.attribution.hasWrittenPermission) {
                return PdfAccessDecision.Denied(
                    reasonTitle = "Izin Tertulis & Unggah Produksi Belum Tersedia",
                    reasonMessage = "Sesuai ketentuan hak cipta, file MODUL WAK JAMIK (4).pdf tidak dibundel atau diunduh sebelum izin tertulis pemegang hak cipta diaktifkan pada modul produksi. Gunakan Materi Digital Interaktif sementara.",
                    requiresWrittenPermission = true
                )
            }
            val storagePath = module.pdfStoragePath.orEmpty().trim()
            if (storagePath.isBlank()) {
                return PdfAccessDecision.Denied(
                    reasonTitle = "Path PDF Storage Belum Dikonfigurasi",
                    reasonMessage = "Guru atau pengelola sekolah belum menautkan lokasi dokumen PDF berizin di Firebase Storage.",
                    requiresWrittenPermission = true
                )
            }

            val eligibleClasses = userClasses.filter { room ->
                !room.isDemoData &&
                    when (user.role) {
                        UserRole.TEACHER -> room.teacherId == user.uid
                        UserRole.STUDENT -> room.isActive && user.uid in room.studentUids
                    }
            }
            if (eligibleClasses.isEmpty()) {
                val hint = if (user.role == UserRole.TEACHER) {
                    "Buat kelas nyata terlebih dahulu agar akses dokumen PDF berdasarkan kelas dapat diverifikasi."
                } else {
                    "Anda harus bergabung ke kelas Biologi yang aktif menggunakan kode kelas sebelum mengunduh PDF."
                }
                return PdfAccessDecision.Denied(
                    reasonTitle = "Akses Kelas Diperlukan",
                    reasonMessage = hint,
                    requiresClassAccess = true
                )
            }

            val chosenClass = selectedClassId?.let { id ->
                eligibleClasses.firstOrNull { it.id == id }
            } ?: eligibleClasses.first()

            val classAllowedByModule = module.allowedClassIds.isEmpty() ||
                chosenClass.id in module.allowedClassIds

            if (!classAllowedByModule) {
                return PdfAccessDecision.Denied(
                    reasonTitle = "Kelas Belum Memiliki Izin Akses PDF",
                    reasonMessage = "Kelas ${chosenClass.name} belum tercantum dalam daftar akses modul berizin (allowedClassIds). File PDF tidak diunduh.",
                    requiresClassAccess = true
                )
            }

            return PdfAccessDecision.Allowed(
                storagePath = storagePath,
                classId = chosenClass.id,
                className = chosenClass.name
            )
        }
    }
}
