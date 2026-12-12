package com.example.data.repository

import com.example.data.remote.AssessmentAttemptDto
import com.example.data.remote.AssessmentDto
import com.example.data.remote.AttitudeObservationDto
import com.example.data.remote.FirestoreCollections
import com.example.data.remote.GradeDto
import com.example.data.remote.OperationType
import com.example.data.remote.SkillAssessmentDto
import com.example.data.remote.StudentReflectionDto
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.unwrapFirestoreError
import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentAttempt
import com.example.domain.model.AttitudeObservation
import com.example.domain.model.Grade
import com.example.domain.model.SkillAssessment
import com.example.domain.model.StudentReflection
import com.example.domain.model.UserRole
import com.example.domain.repository.AssessmentRepository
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
class FirebaseAssessmentRepository @Inject constructor(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) : AssessmentRepository {

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna wajib masuk dengan Google terlebih dahulu.")

    override fun observeAssessments(moduleId: String, userId: String): Flow<List<Assessment>> = flow {
        if (moduleId.isBlank() || userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(FirestoreCollections.ASSESSMENTS)
                .whereEqualTo("moduleId", moduleId)
                .whereArrayContains("allowedUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AssessmentDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(root, OperationType.LIST, FirestoreCollections.ASSESSMENTS)
                    }
                    throw root
                }
        )
    }

    override fun observeAttempts(userId: String, role: UserRole): Flow<List<AssessmentAttempt>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val field = if (role == UserRole.TEACHER) "teacherId" else "studentId"
        emitAll(
            db.collection(FirestoreCollections.ASSESSMENT_ATTEMPTS)
                .whereEqualTo(field, userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AssessmentAttemptDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(root, OperationType.LIST, FirestoreCollections.ASSESSMENT_ATTEMPTS)
                    }
                    throw root
                }
        )
    }

    override fun observeSkillAssessments(userId: String, role: UserRole): Flow<List<SkillAssessment>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val field = if (role == UserRole.TEACHER) "teacherId" else "studentId"
        emitAll(
            db.collection(FirestoreCollections.SKILL_ASSESSMENTS)
                .whereEqualTo(field, userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SkillAssessmentDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(root, OperationType.LIST, FirestoreCollections.SKILL_ASSESSMENTS)
                    }
                    throw root
                }
        )
    }

    override fun observeAttitudeObservations(userId: String, role: UserRole): Flow<List<AttitudeObservation>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val field = if (role == UserRole.TEACHER) "teacherId" else "studentId"
        emitAll(
            db.collection(FirestoreCollections.ATTITUDE_OBSERVATIONS)
                .whereEqualTo(field, userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AttitudeObservationDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(root, OperationType.LIST, FirestoreCollections.ATTITUDE_OBSERVATIONS)
                    }
                    throw root
                }
        )
    }

    override fun observeGrades(userId: String, role: UserRole): Flow<List<Grade>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val field = if (role == UserRole.TEACHER) "teacherId" else "studentId"
        emitAll(
            db.collection(FirestoreCollections.GRADES)
                .whereEqualTo(field, userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GradeDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(root, OperationType.LIST, FirestoreCollections.GRADES)
                    }
                    throw root
                }
        )
    }

    override suspend fun submitReflection(reflection: StudentReflection): Result<Unit> {
        var docPath = FirestoreCollections.REFLECTIONS
        return try {
            val uid = requireUserId()
            check(uid == reflection.studentId) { "Refleksi harus dikirim oleh murid pemilik akun." }
            require(reflection.personalReflection.isNotBlank()) { "Refleksi individu wajib diisi." }
            val docRef = db.collection(FirestoreCollections.REFLECTIONS).document()
            docPath = docRef.path
            docRef.set(StudentReflectionDto.toCreateMap(reflection)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
