package com.example.data.repository

import com.example.data.remote.ActivitySubmissionDto
import com.example.data.remote.FirestoreCollections
import com.example.data.remote.OperationType
import com.example.data.remote.PBLProgressDto
import com.example.data.remote.PblClassConfigDto
import com.example.data.remote.StudentReflectionDto
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.unwrapFirestoreError
import com.example.domain.model.ActivitySubmission
import com.example.domain.model.PBLPhaseStatus
import com.example.domain.model.PBLProgress
import com.example.domain.model.PblClassConfig
import com.example.domain.model.PblPrerequisiteMode
import com.example.domain.model.PblStateMachine
import com.example.domain.model.StudentReflection
import com.example.domain.model.SubmissionStatus
import com.example.domain.model.UserRole
import com.example.domain.repository.PblRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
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
class FirebasePblRepository @Inject constructor(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) : PblRepository {

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna wajib masuk dengan Google terlebih dahulu.")

    override fun observeClassConfig(classId: String): Flow<PblClassConfig?> = flow {
        if (classId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "${FirestoreCollections.PBL_CONFIGS}/$classId"
        emitAll(
            db.collection(FirestoreCollections.PBL_CONFIGS)
                .document(classId)
                .snapshots()
                .map { doc ->
                    if (doc.exists()) {
                        doc.toObject(
                            PblClassConfigDto::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.toDomain()
                    } else null
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(root, OperationType.GET, path)
                    }
                    throw root
                }
        )
    }

    override suspend fun saveClassConfig(config: PblClassConfig): Result<Unit> {
        val path = "${FirestoreCollections.PBL_CONFIGS}/${config.classId}"
        return try {
            val uid = requireUserId()
            check(uid == config.teacherId) { "Hanya guru pengampu kelas yang dapat mengubah aturan PBL." }
            require(config.classId.isNotBlank()) { "ID kelas wajib diisi." }
            val docRef = db.collection(FirestoreCollections.PBL_CONFIGS).document(config.classId)
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) {
                    tx.set(docRef, PblClassConfigDto.toWriteMap(config, includeCreatedAt = true))
                } else {
                    tx.update(docRef, PblClassConfigDto.toWriteMap(config, includeCreatedAt = false))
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

    override fun observeStudentProgress(studentId: String, moduleId: String): Flow<PBLProgress?> = flow {
        if (studentId.isBlank() || moduleId.isBlank()) {
            emit(null)
            return@flow
        }
        val docId = "${studentId}_$moduleId"
        val path = "${FirestoreCollections.PBL_PROGRESS}/$docId"
        emitAll(
            db.collection(FirestoreCollections.PBL_PROGRESS)
                .document(docId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PBLProgressDto::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.toDomain()
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser?.uid == studentId) {
                        handleFirestoreError(root, OperationType.GET, path)
                    }
                    throw root
                }
        )
    }

    override fun observeTeacherClassProgress(teacherId: String, classId: String): Flow<List<PBLProgress>> = flow {
        if (teacherId.isBlank() || classId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(FirestoreCollections.PBL_PROGRESS)
                .whereEqualTo("teacherId", teacherId)
                .whereEqualTo("classId", classId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PBLProgressDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser?.uid == teacherId) {
                        handleFirestoreError(root, OperationType.LIST, FirestoreCollections.PBL_PROGRESS)
                    }
                    throw root
                }
        )
    }

    override fun observeSubmissions(
        userId: String,
        role: UserRole,
        moduleId: String
    ): Flow<List<ActivitySubmission>> = flow {
        if (userId.isBlank() || moduleId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val base = db.collection(FirestoreCollections.SUBMISSIONS)
        val query = when (role) {
            UserRole.TEACHER -> base.whereEqualTo("teacherId", userId).whereEqualTo("moduleId", moduleId)
            UserRole.STUDENT -> base.whereEqualTo("studentId", userId).whereEqualTo("moduleId", moduleId)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ActivitySubmissionDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(root, OperationType.LIST, FirestoreCollections.SUBMISSIONS)
                    }
                    throw root
                }
        )
    }

    override suspend fun savePhaseProgress(progress: PBLProgress): Result<Unit> {
        val docId = "${progress.studentId}_${progress.moduleId}"
        val path = "${FirestoreCollections.PBL_PROGRESS}/$docId"
        return try {
            val uid = requireUserId()
            check(uid == progress.studentId) { "Hanya pemilik progres yang dapat memperbarui progres PBL." }
            val docRef = db.collection(FirestoreCollections.PBL_PROGRESS).document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(PBLProgressDto.toUpdateMap(progress)).await()
            } else {
                docRef.set(PBLProgressDto.toCreateMap(progress)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun submitActivity(submission: ActivitySubmission): Result<Unit> {
        var docPath = FirestoreCollections.SUBMISSIONS
        return try {
            val uid = requireUserId()
            check(uid == submission.studentId) { "UID pengirim tidak sesuai." }
            require(submission.title.isNotBlank()) { "Judul pengumpulan wajib diisi." }
            val docId = submission.id.ifBlank {
                "${submission.studentId}_${submission.moduleId}_${submission.activityId}"
            }
            val docRef = db.collection(FirestoreCollections.SUBMISSIONS).document(docId)
            docPath = docRef.path
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) {
                    tx.set(docRef, ActivitySubmissionDto.toCreateMap(submission))
                } else {
                    tx.update(docRef, ActivitySubmissionDto.toStudentUpdateMap(submission))
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveStudentPhaseWork(
        progress: PBLProgress,
        submission: ActivitySubmission,
        reflection: StudentReflection?
    ): Result<Unit> {
        val progDocId = "${progress.studentId}_${progress.moduleId}"
        val subDocId = submission.id.ifBlank {
            "${submission.studentId}_${submission.moduleId}_${submission.activityId}"
        }
        val path = "${FirestoreCollections.SUBMISSIONS}/$subDocId"
        return try {
            val uid = requireUserId()
            check(uid == progress.studentId && uid == submission.studentId) {
                "Hanya murid pemilik yang dapat menyimpan pengerjaan fase PBL."
            }
            require(submission.title.isNotBlank()) { "Judul pengumpulan wajib diisi." }

            val progRef = db.collection(FirestoreCollections.PBL_PROGRESS).document(progDocId)
            val subRef = db.collection(FirestoreCollections.SUBMISSIONS).document(subDocId)
            val reflRef = if (reflection != null && submission.status == SubmissionStatus.SUBMITTED) {
                db.collection(FirestoreCollections.REFLECTIONS)
                    .document("${progress.studentId}_${progress.moduleId}_${System.currentTimeMillis()}")
            } else null

            db.runTransaction { tx ->
                val progSnap = tx.get(progRef)
                val subSnap = tx.get(subRef)

                if (!subSnap.exists()) {
                    tx.set(subRef, ActivitySubmissionDto.toCreateMap(submission))
                } else {
                    tx.update(subRef, ActivitySubmissionDto.toStudentUpdateMap(submission))
                }

                if (!progSnap.exists()) {
                    tx.set(progRef, PBLProgressDto.toCreateMap(progress))
                } else {
                    tx.update(progRef, PBLProgressDto.toUpdateMap(progress))
                }

                if (reflRef != null && reflection != null) {
                    tx.set(reflRef, StudentReflectionDto.toCreateMap(reflection))
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isOfflineFirestoreError(e)) {
                return queueStudentPhaseWorkOffline(progress, submission, reflection, path)
            }
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun queueStudentPhaseWorkOffline(
        progress: PBLProgress,
        submission: ActivitySubmission,
        reflection: StudentReflection?,
        path: String
    ): Result<Unit> {
        return try {
            val progDocId = "${progress.studentId}_${progress.moduleId}"
            val subDocId = submission.id.ifBlank {
                "${submission.studentId}_${submission.moduleId}_${submission.activityId}"
            }
            val progRef = db.collection(FirestoreCollections.PBL_PROGRESS).document(progDocId)
            val subRef = db.collection(FirestoreCollections.SUBMISSIONS).document(subDocId)
            val progSnap = runCatching { progRef.get(Source.CACHE).await() }.getOrNull()
            val subSnap = runCatching { subRef.get(Source.CACHE).await() }.getOrNull()

            val batch = db.batch()
            if (subSnap != null && subSnap.exists()) {
                batch.update(subRef, ActivitySubmissionDto.toStudentUpdateMap(submission))
            } else {
                batch.set(subRef, ActivitySubmissionDto.toCreateMap(submission))
            }
            if (progSnap != null && progSnap.exists()) {
                batch.update(progRef, PBLProgressDto.toUpdateMap(progress))
            } else {
                batch.set(progRef, PBLProgressDto.toCreateMap(progress))
            }
            if (reflection != null && submission.status == SubmissionStatus.SUBMITTED) {
                val reflRef = db.collection(FirestoreCollections.REFLECTIONS)
                    .document("${progress.studentId}_${progress.moduleId}_${System.currentTimeMillis()}")
                batch.set(reflRef, StudentReflectionDto.toCreateMap(reflection))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (offlineErr: Exception) {
            handleFirestoreError(offlineErr, OperationType.WRITE, path)
            Result.failure(offlineErr)
        }
    }

    private fun isOfflineFirestoreError(error: Throwable): Boolean {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .any {
                it.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                    it.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
            }
    }

    override suspend fun reviewSubmissionAndPhase(
        submission: ActivitySubmission,
        newSubmissionStatus: SubmissionStatus,
        newPhaseStatus: PBLPhaseStatus,
        teacherFeedback: String,
        prerequisiteMode: PblPrerequisiteMode
    ): Result<Unit> {
        val progDocId = "${submission.studentId}_${submission.moduleId}"
        val subDocId = submission.id
        val path = "${FirestoreCollections.SUBMISSIONS}/$subDocId"
        return try {
            val uid = requireUserId()
            check(uid == submission.teacherId) {
                "Hanya guru pengampu yang dapat menilai atau mengembalikan fase PBL."
            }
            require(subDocId.isNotBlank()) { "ID pengumpulan wajib tersedia untuk ditinjau." }

            val subRef = db.collection(FirestoreCollections.SUBMISSIONS).document(subDocId)
            val progRef = db.collection(FirestoreCollections.PBL_PROGRESS).document(progDocId)
            val cleanFeedback = teacherFeedback.trim()

            db.runTransaction { tx ->
                val subSnap = tx.get(subRef)
                val progSnap = tx.get(progRef)

                if (subSnap.exists()) {
                    tx.update(
                        subRef,
                        mapOf(
                            "status" to newSubmissionStatus.name,
                            "teacherFeedback" to cleanFeedback,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val existingProgress = if (progSnap.exists()) {
                    progSnap.toObject(PBLProgressDto::class.java)?.toDomain()
                } else null

                val baseMap = (existingProgress?.phaseStatuses
                    ?: PblStateMachine.initialStatuses()).toMutableMap()
                baseMap[submission.phaseType] = newPhaseStatus

                val recalculated = PblStateMachine.recalculatePhaseStatuses(
                    rawStatuses = baseMap,
                    prerequisiteMode = prerequisiteMode
                )
                val completion = PblStateMachine.calculateCompletionPercent(recalculated)
                val currentPhase = PblStateMachine.resolveCurrentPhase(recalculated)

                if (progSnap.exists()) {
                    val updateMap = buildMap<String, Any> {
                        put("phaseStatuses", recalculated.entries.associate { it.key.name to it.value.name })
                        put("currentPhase", currentPhase.name)
                        put("completionPercent", completion.toLong())
                        if (cleanFeedback.isNotBlank()) {
                            put("teacherComment", cleanFeedback)
                        }
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    tx.update(progRef, updateMap)
                } else {
                    val created = PBLProgress(
                        id = progDocId,
                        studentId = submission.studentId,
                        teacherId = submission.teacherId,
                        classId = submission.classId,
                        moduleId = submission.moduleId,
                        groupId = submission.groupId,
                        currentPhase = currentPhase,
                        phaseStatuses = recalculated,
                        completionPercent = completion,
                        teacherComment = cleanFeedback.ifBlank { null }
                    )
                    tx.set(progRef, PBLProgressDto.toCreateMap(created))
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

    override suspend fun reviewPhaseDirectly(
        progress: PBLProgress,
        phaseType: com.example.domain.model.PBLPhaseType,
        newPhaseStatus: PBLPhaseStatus,
        teacherComment: String,
        prerequisiteMode: PblPrerequisiteMode
    ): Result<Unit> {
        val progDocId = "${progress.studentId}_${progress.moduleId}"
        val path = "${FirestoreCollections.PBL_PROGRESS}/$progDocId"
        return try {
            val uid = requireUserId()
            check(uid == progress.teacherId) {
                "Hanya guru pengampu kelas yang dapat memperbarui status fase murid."
            }
            val progRef = db.collection(FirestoreCollections.PBL_PROGRESS).document(progDocId)
            val cleanComment = teacherComment.trim()
            db.runTransaction { tx ->
                val snap = tx.get(progRef)
                val existing = if (snap.exists()) {
                    snap.toObject(PBLProgressDto::class.java)?.toDomain()
                } else null
                val baseMap = (existing?.phaseStatuses ?: progress.phaseStatuses).toMutableMap()
                baseMap[phaseType] = newPhaseStatus

                val recalculated = PblStateMachine.recalculatePhaseStatuses(
                    rawStatuses = baseMap,
                    prerequisiteMode = prerequisiteMode
                )
                val completion = PblStateMachine.calculateCompletionPercent(recalculated)
                val currentPhase = PblStateMachine.resolveCurrentPhase(recalculated)

                if (snap.exists()) {
                    val updateMap = buildMap<String, Any> {
                        put("phaseStatuses", recalculated.entries.associate { it.key.name to it.value.name })
                        put("currentPhase", currentPhase.name)
                        put("completionPercent", completion.toLong())
                        if (cleanComment.isNotBlank()) {
                            put("teacherComment", cleanComment)
                        }
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    tx.update(progRef, updateMap)
                } else {
                    val created = progress.copy(
                        id = progDocId,
                        currentPhase = currentPhase,
                        phaseStatuses = recalculated,
                        completionPercent = completion,
                        teacherComment = cleanComment.ifBlank { null }
                    )
                    tx.set(progRef, PBLProgressDto.toCreateMap(created))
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
}
