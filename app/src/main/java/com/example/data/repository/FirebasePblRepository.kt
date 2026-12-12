package com.example.data.repository

import com.example.data.remote.ActivitySubmissionDto
import com.example.data.remote.FirestoreCollections
import com.example.data.remote.OperationType
import com.example.data.remote.PBLProgressDto
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.unwrapFirestoreError
import com.example.domain.model.ActivitySubmission
import com.example.domain.model.PBLProgress
import com.example.domain.model.UserRole
import com.example.domain.repository.PblRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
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
class FirebasePblRepository @Inject constructor(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) : PblRepository {

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna wajib masuk dengan Google terlebih dahulu.")

    override fun observeStudentProgress(studentId: String, moduleId: String): Flow<PBLProgress?> = flow {
        if (studentId.isBlank() || moduleId.isBlank()) {
            emit(null)
            return@flow
        }
        val docId = "${studentId}_${moduleId}"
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
            val docRef = if (submission.id.isNotBlank()) {
                db.collection(FirestoreCollections.SUBMISSIONS).document(submission.id)
            } else {
                db.collection(FirestoreCollections.SUBMISSIONS).document()
            }
            docPath = docRef.path
            docRef.set(ActivitySubmissionDto.toCreateMap(submission)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
