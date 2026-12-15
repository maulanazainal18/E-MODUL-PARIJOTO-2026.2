package com.example.data.repository

import com.example.data.remote.AssessmentAnswerKeyDto
import com.example.data.remote.AssessmentAttemptDto
import com.example.data.remote.AssessmentDto
import com.example.data.remote.AttemptAuditEntryDto
import com.example.data.remote.AttitudeObservationDto
import com.example.data.remote.DigitalProjectDto
import com.example.data.remote.FirestoreCollections
import com.example.data.remote.GradeDto
import com.example.data.remote.GradeWeightConfigDto
import com.example.data.remote.OperationType
import com.example.data.remote.QuestionDto
import com.example.data.remote.SkillAssessmentDto
import com.example.data.remote.StudentReflectionDto
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.unwrapFirestoreError
import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentAnswerKey
import com.example.domain.model.AssessmentAttempt
import com.example.domain.model.AssessmentScoringEngine
import com.example.domain.model.AssessmentType
import com.example.domain.model.AttemptAuditEntry
import com.example.domain.model.AttitudeObservation
import com.example.domain.model.DigitalProject
import com.example.domain.model.Grade
import com.example.domain.model.GradeWeightConfig
import com.example.domain.model.ProjectRevisionEntry
import com.example.domain.model.Question
import com.example.domain.model.QuestionType
import com.example.domain.model.SkillAssessment
import com.example.domain.model.Stage7ScoringEngine
import com.example.domain.model.StudentReflection
import com.example.domain.model.SubmissionStatus
import com.example.domain.model.UserRole
import com.example.domain.repository.AssessmentRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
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
                        .sortedBy { it.type.ordinal }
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

    override fun observeTeacherAssessments(moduleId: String, teacherId: String): Flow<List<Assessment>> = flow {
        if (moduleId.isBlank() || teacherId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(FirestoreCollections.ASSESSMENTS)
                .whereEqualTo("moduleId", moduleId)
                .whereEqualTo("teacherId", teacherId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AssessmentDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }
                        .sortedBy { it.type.ordinal }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser?.uid == teacherId) {
                        handleFirestoreError(root, OperationType.LIST, FirestoreCollections.ASSESSMENTS)
                    }
                    throw root
                }
        )
    }

    override fun observeQuestions(assessmentId: String): Flow<List<Question>> = flow {
        if (assessmentId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(FirestoreCollections.ASSESSMENTS)
                .document(assessmentId)
                .collection(FirestoreCollections.QUESTIONS)
                .orderBy("order", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        QuestionDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }
                        .sortedBy { it.order }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(
                            root,
                            OperationType.LIST,
                            "${FirestoreCollections.ASSESSMENTS}/$assessmentId/${FirestoreCollections.QUESTIONS}"
                        )
                    }
                    throw root
                }
        )
    }

    override fun observeAnswerKeys(assessmentId: String, teacherId: String): Flow<AssessmentAnswerKey?> = flow {
        if (assessmentId.isBlank() || teacherId.isBlank() || auth.currentUser?.uid != teacherId) {
            emit(null)
            return@flow
        }
        emitAll(
            db.collection(FirestoreCollections.ASSESSMENT_ANSWER_KEYS)
                .document(assessmentId)
                .snapshots()
                .map { doc ->
                    if (!doc.exists()) null
                    else doc.toObject(
                        AssessmentAnswerKeyDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDomain()
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser?.uid == teacherId) {
                        handleFirestoreError(
                            root,
                            OperationType.GET,
                            "${FirestoreCollections.ASSESSMENT_ANSWER_KEYS}/$assessmentId"
                        )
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

    override fun observeAttemptAuditLogs(attemptId: String): Flow<List<AttemptAuditEntry>> = flow {
        if (attemptId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(FirestoreCollections.ASSESSMENT_ATTEMPTS)
                .document(attemptId)
                .collection(FirestoreCollections.AUDIT_LOGS)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AttemptAuditEntryDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(
                            root,
                            OperationType.LIST,
                            "${FirestoreCollections.ASSESSMENT_ATTEMPTS}/$attemptId/${FirestoreCollections.AUDIT_LOGS}"
                        )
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
        val baseQuery = db.collection(FirestoreCollections.SKILL_ASSESSMENTS).whereEqualTo(field, userId)
        val scopedQuery = if (role == UserRole.STUDENT) baseQuery.whereEqualTo("published", true) else baseQuery
        emitAll(
            scopedQuery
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
        val baseQuery = db.collection(FirestoreCollections.ATTITUDE_OBSERVATIONS).whereEqualTo(field, userId)
        // Wajib selaras dengan aturan Firestore: murid hanya boleh membaca observasi setelah dipublikasikan
        val scopedQuery = if (role == UserRole.STUDENT) baseQuery.whereEqualTo("published", true) else baseQuery
        emitAll(
            scopedQuery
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

    override fun observeDigitalProjects(userId: String, role: UserRole): Flow<List<DigitalProject>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val field = if (role == UserRole.TEACHER) "teacherId" else "studentId"
        emitAll(
            db.collection(FirestoreCollections.DIGITAL_PROJECTS)
                .whereEqualTo(field, userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DigitalProjectDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(root, OperationType.LIST, FirestoreCollections.DIGITAL_PROJECTS)
                    }
                    throw root
                }
        )
    }

    override fun observeReflections(userId: String, role: UserRole): Flow<List<StudentReflection>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val field = if (role == UserRole.TEACHER) "teacherId" else "studentId"
        emitAll(
            db.collection(FirestoreCollections.REFLECTIONS)
                .whereEqualTo(field, userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudentReflectionDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }
                        .sortedByDescending { it.submittedAtMillis }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(root, OperationType.LIST, FirestoreCollections.REFLECTIONS)
                    }
                    throw root
                }
        )
    }

    override fun observeGradeWeightConfig(classId: String): Flow<GradeWeightConfig?> = flow {
        if (classId.isBlank()) {
            emit(null)
            return@flow
        }
        emitAll(
            db.collection(FirestoreCollections.GRADE_CONFIGS)
                .document(classId)
                .snapshots()
                .map { doc ->
                    if (!doc.exists()) null
                    else doc.toObject(
                        GradeWeightConfigDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDomain()
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(root, OperationType.GET, "${FirestoreCollections.GRADE_CONFIGS}/$classId")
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

    override suspend fun saveAssessmentPackage(
        assessment: Assessment,
        questions: List<Question>,
        answerKey: AssessmentAnswerKey
    ): Result<Unit> {
        var docPath = FirestoreCollections.ASSESSMENTS
        return try {
            val uid = requireUserId()
            check(uid == assessment.teacherId) { "Hanya guru pemilik asesmen yang dapat menyiapkan paket soal." }
            val mcCount = questions.count { it.type == QuestionType.MULTIPLE_CHOICE }
            val essayCount = questions.count { it.type == QuestionType.ESSAY }
            val normalizedAssessment = assessment.copy(
                multipleChoiceCount = mcCount,
                essayCount = essayCount,
                allowedUids = (assessment.allowedUids + uid).distinct()
            )
            val assessRef = db.collection(FirestoreCollections.ASSESSMENTS).document(normalizedAssessment.id)
            docPath = assessRef.path
            val keyRef = db.collection(FirestoreCollections.ASSESSMENT_ANSWER_KEYS).document(normalizedAssessment.id)

            db.runBatch { batch ->
                batch.set(assessRef, AssessmentDto.toCreateMap(normalizedAssessment))
                questions.forEach { q ->
                    val normalizedQuestion = q.copy(
                        assessmentId = normalizedAssessment.id,
                        teacherId = uid,
                        allowedUids = normalizedAssessment.allowedUids
                    )
                    batch.set(
                        assessRef.collection(FirestoreCollections.QUESTIONS).document(normalizedQuestion.id),
                        QuestionDto.toCreateMap(normalizedQuestion)
                    )
                }
                batch.set(
                    keyRef,
                    AssessmentAnswerKeyDto.toUpsertMap(
                        answerKey.copy(assessmentId = normalizedAssessment.id, teacherId = uid)
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateAssessmentScheduleAndPolicy(assessment: Assessment): Result<Unit> {
        var docPath = "${FirestoreCollections.ASSESSMENTS}/${assessment.id}"
        return try {
            val uid = requireUserId()
            check(uid == assessment.teacherId) { "Hanya guru pengampu yang dapat mengubah jadwal dan kebijakan asesmen." }
            val assessRef = db.collection(FirestoreCollections.ASSESSMENTS).document(assessment.id)
            docPath = assessRef.path
            val updatedAllowedUids = (assessment.allowedUids + uid).distinct()
            val normalized = assessment.copy(allowedUids = updatedAllowedUids)

            val questionDocs = assessRef.collection(FirestoreCollections.QUESTIONS).get().await()
            db.runBatch { batch ->
                batch.update(assessRef, AssessmentDto.toUpdateMap(normalized))
                questionDocs.documents.forEach { qDoc ->
                    batch.update(
                        qDoc.reference,
                        mapOf(
                            "allowedUids" to updatedAllowedUids,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun upsertQuestionAndKey(
        assessment: Assessment,
        question: Question,
        mcKey: String?,
        essayModelGuide: String?
    ): Result<Unit> {
        var docPath = "${FirestoreCollections.ASSESSMENTS}/${assessment.id}/${FirestoreCollections.QUESTIONS}/${question.id}"
        return try {
            val uid = requireUserId()
            check(uid == assessment.teacherId) { "Hanya guru yang dapat mengelola soal dan kunci jawaban." }
            val assessRef = db.collection(FirestoreCollections.ASSESSMENTS).document(assessment.id)
            val questionRef = assessRef.collection(FirestoreCollections.QUESTIONS).document(question.id)
            docPath = questionRef.path
            val keyRef = db.collection(FirestoreCollections.ASSESSMENT_ANSWER_KEYS).document(assessment.id)
            val existingQuestions = assessRef.collection(FirestoreCollections.QUESTIONS).get().await()
            val existingKeySnap = keyRef.get().await()

            val updatedAllowed = (assessment.allowedUids + uid).distinct()
            val targetQuestion = question.copy(
                assessmentId = assessment.id,
                teacherId = uid,
                allowedUids = updatedAllowed
            )

            // Hitung ulang jumlah PG & Uraian terbaru
            val remainingOthers = existingQuestions.documents
                .filter { it.id != targetQuestion.id }
                .mapNotNull { it.toObject(QuestionDto::class.java)?.toDomain() }
            val allQuestions = remainingOthers + targetQuestion
            val mcCount = allQuestions.count { it.type == QuestionType.MULTIPLE_CHOICE }
            val essayCount = allQuestions.count { it.type == QuestionType.ESSAY }

            val existingKey = existingKeySnap.toObject(AssessmentAnswerKeyDto::class.java)?.toDomain()
            val nextMcKeys = (existingKey?.mcKeys ?: emptyMap()).toMutableMap()
            val nextGuides = (existingKey?.essayModelGuides ?: emptyMap()).toMutableMap()
            if (targetQuestion.type == QuestionType.MULTIPLE_CHOICE && !mcKey.isNullOrBlank()) {
                nextMcKeys[targetQuestion.id] = AssessmentScoringEngine.normalizeOptionAnswer(mcKey)
            } else if (targetQuestion.type == QuestionType.ESSAY) {
                nextMcKeys.remove(targetQuestion.id)
                if (essayModelGuide != null) {
                    nextGuides[targetQuestion.id] = essayModelGuide.trim()
                }
            }

            val qExists = existingQuestions.documents.any { it.id == targetQuestion.id }
            db.runBatch { batch ->
                if (qExists) {
                    batch.update(questionRef, QuestionDto.toUpdateMap(targetQuestion))
                } else {
                    batch.set(questionRef, QuestionDto.toCreateMap(targetQuestion))
                }
                batch.update(
                    assessRef,
                    mapOf(
                        "multipleChoiceCount" to mcCount,
                        "essayCount" to essayCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    keyRef,
                    AssessmentAnswerKeyDto.toUpsertMap(
                        AssessmentAnswerKey(
                            assessmentId = assessment.id,
                            teacherId = uid,
                            mcKeys = nextMcKeys,
                            essayModelGuides = nextGuides
                        )
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteQuestion(assessmentId: String, questionId: String): Result<Unit> {
        var docPath = "${FirestoreCollections.ASSESSMENTS}/$assessmentId/${FirestoreCollections.QUESTIONS}/$questionId"
        return try {
            val uid = requireUserId()
            val assessRef = db.collection(FirestoreCollections.ASSESSMENTS).document(assessmentId)
            val questionRef = assessRef.collection(FirestoreCollections.QUESTIONS).document(questionId)
            docPath = questionRef.path
            val keyRef = db.collection(FirestoreCollections.ASSESSMENT_ANSWER_KEYS).document(assessmentId)

            val remaining = assessRef.collection(FirestoreCollections.QUESTIONS).get().await()
                .documents
                .filter { it.id != questionId }
                .mapNotNull { it.toObject(QuestionDto::class.java)?.toDomain() }
                .sortedBy { it.order }

            val keySnap = keyRef.get().await()
            val existingKey = keySnap.toObject(AssessmentAnswerKeyDto::class.java)?.toDomain()
            val nextMcKeys = (existingKey?.mcKeys ?: emptyMap()) - questionId
            val nextGuides = (existingKey?.essayModelGuides ?: emptyMap()) - questionId

            db.runBatch { batch ->
                batch.delete(questionRef)
                remaining.forEachIndexed { idx, q ->
                    if (q.order != idx + 1) {
                        batch.update(
                            assessRef.collection(FirestoreCollections.QUESTIONS).document(q.id),
                            mapOf("order" to idx + 1, "updatedAt" to FieldValue.serverTimestamp())
                        )
                    }
                }
                batch.update(
                    assessRef,
                    mapOf(
                        "multipleChoiceCount" to remaining.count { it.type == QuestionType.MULTIPLE_CHOICE },
                        "essayCount" to remaining.count { it.type == QuestionType.ESSAY },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (existingKey != null) {
                    batch.set(
                        keyRef,
                        AssessmentAnswerKeyDto.toUpsertMap(
                            existingKey.copy(teacherId = uid, mcKeys = nextMcKeys, essayModelGuides = nextGuides)
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun reorderQuestions(
        assessmentId: String,
        orderedQuestions: List<Question>
    ): Result<Unit> {
        val assessRef = db.collection(FirestoreCollections.ASSESSMENTS).document(assessmentId)
        return try {
            requireUserId()
            db.runBatch { batch ->
                orderedQuestions.forEachIndexed { index, q ->
                    batch.update(
                        assessRef.collection(FirestoreCollections.QUESTIONS).document(q.id),
                        mapOf(
                            "order" to (index + 1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, assessRef.path)
            Result.failure(e)
        }
    }

    override suspend fun saveAttemptDraft(
        assessment: Assessment,
        attempt: AssessmentAttempt,
        actorName: String
    ): Result<Unit> {
        val uid = requireUserId()
        check(uid == attempt.studentId) { "Draf jawaban hanya dapat disimpan oleh murid pemilik percobaan." }
        val attemptId = "${uid}_${assessment.id}"
        val attemptRef = db.collection(FirestoreCollections.ASSESSMENT_ATTEMPTS).document(attemptId)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(attemptRef)
                if (!snap.exists()) {
                    tx.set(
                        attemptRef,
                        AssessmentAttemptDto.toStudentCreateMap(
                            attempt.copy(id = attemptId, studentId = uid, studentName = actorName),
                            isFinalSubmit = false
                        )
                    )
                } else {
                    val existingStatus = SubmissionStatus.fromRaw(snap.getString("status") ?: "DRAFT")
                    val revisionAllowed = snap.getBoolean("revisionAllowed") == true
                    when {
                        existingStatus == SubmissionStatus.DRAFT -> {
                            tx.update(
                                attemptRef,
                                AssessmentAttemptDto.toStudentUpdateMap(
                                    studentName = actorName,
                                    answers = attempt.answers,
                                    nextStatus = SubmissionStatus.DRAFT
                                )
                            )
                        }
                        existingStatus == SubmissionStatus.NEEDS_REVISION && revisionAllowed -> {
                            tx.update(
                                attemptRef,
                                AssessmentAttemptDto.toStudentUpdateMap(
                                    studentName = actorName,
                                    answers = attempt.answers,
                                    nextStatus = SubmissionStatus.NEEDS_REVISION
                                )
                            )
                        }
                        else -> throw IllegalStateException("Asesmen sudah dikumpulkan dan terkunci.")
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isOfflineFirestoreError(e)) {
                return queueAttemptDraftOffline(assessment, attempt, actorName, uid, attemptId)
            }
            handleFirestoreError(e, OperationType.UPDATE, attemptRef.path)
            Result.failure(e)
        }
    }

    private suspend fun queueAttemptDraftOffline(
        assessment: Assessment,
        attempt: AssessmentAttempt,
        actorName: String,
        uid: String,
        attemptId: String
    ): Result<Unit> {
        val attemptRef = db.collection(FirestoreCollections.ASSESSMENT_ATTEMPTS).document(attemptId)
        return try {
            val snap = runCatching { attemptRef.get(Source.CACHE).await() }.getOrNull()
            if (snap == null || !snap.exists()) {
                attemptRef.set(
                    AssessmentAttemptDto.toStudentCreateMap(
                        attempt.copy(id = attemptId, studentId = uid, studentName = actorName),
                        isFinalSubmit = false
                    )
                ).await()
            } else {
                val existingStatus = SubmissionStatus.fromRaw(snap.getString("status") ?: "DRAFT")
                val revisionAllowed = snap.getBoolean("revisionAllowed") == true
                when {
                    existingStatus == SubmissionStatus.DRAFT -> {
                        attemptRef.update(
                            AssessmentAttemptDto.toStudentUpdateMap(
                                studentName = actorName,
                                answers = attempt.answers,
                                nextStatus = SubmissionStatus.DRAFT
                            )
                        ).await()
                    }
                    existingStatus == SubmissionStatus.NEEDS_REVISION && revisionAllowed -> {
                        attemptRef.update(
                            AssessmentAttemptDto.toStudentUpdateMap(
                                studentName = actorName,
                                answers = attempt.answers,
                                nextStatus = SubmissionStatus.NEEDS_REVISION
                            )
                        ).await()
                    }
                    else -> return Result.failure(IllegalStateException("Asesmen sudah dikumpulkan dan terkunci."))
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (offlineErr: Exception) {
            handleFirestoreError(offlineErr, OperationType.UPDATE, attemptRef.path)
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

    override suspend fun submitFinalAttempt(
        assessment: Assessment,
        attempt: AssessmentAttempt,
        actorName: String
    ): Result<Unit> {
        val uid = requireUserId()
        check(uid == attempt.studentId) { "Pengumpulan hanya dapat dilakukan oleh murid pemilik akun." }
        val attemptId = "${uid}_${assessment.id}"
        val attemptRef = db.collection(FirestoreCollections.ASSESSMENT_ATTEMPTS).document(attemptId)
        val auditRef = attemptRef.collection(FirestoreCollections.AUDIT_LOGS).document()
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(attemptRef)
                if (!snap.exists()) {
                    tx.set(
                        attemptRef,
                        AssessmentAttemptDto.toStudentCreateMap(
                            attempt.copy(id = attemptId, studentId = uid, studentName = actorName),
                            isFinalSubmit = true
                        )
                    )
                } else {
                    val existingStatus = SubmissionStatus.fromRaw(snap.getString("status") ?: "DRAFT")
                    val revisionAllowed = snap.getBoolean("revisionAllowed") == true
                    if (existingStatus != SubmissionStatus.DRAFT &&
                        !(existingStatus == SubmissionStatus.NEEDS_REVISION && revisionAllowed)
                    ) {
                        throw IllegalStateException("Pengumpulan ganda dicegah: percobaan ini sudah dikumpulkan.")
                    }
                    tx.update(
                        attemptRef,
                        AssessmentAttemptDto.toStudentUpdateMap(
                            studentName = actorName,
                            answers = attempt.answers,
                            nextStatus = SubmissionStatus.SUBMITTED
                        )
                    )
                }
                tx.set(
                    auditRef,
                    AttemptAuditEntryDto.toCreateMap(
                        AttemptAuditEntry(
                            id = auditRef.id,
                            attemptId = attemptId,
                            assessmentId = assessment.id,
                            actorId = uid,
                            actorName = actorName,
                            actorRole = UserRole.STUDENT,
                            action = "FINAL_SUBMITTED",
                            details = "Mengumpulkan jawaban final (${attempt.answers.size} butir terjawab)."
                        )
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, attemptRef.path)
            Result.failure(e)
        }
    }

    override suspend fun gradeAttemptWithAnswerKeys(
        attempt: AssessmentAttempt,
        assessment: Assessment,
        questions: List<Question>,
        essayRubricScores: Map<String, Int>,
        essayFeedbacks: Map<String, String>,
        overallFeedback: String,
        publishScore: Boolean,
        actorName: String
    ): Result<AssessmentAttempt> {
        val uid = requireUserId()
        check(uid == assessment.teacherId && uid == attempt.teacherId) {
            "Hanya guru pengampu kelas yang dapat menilai dan menerbitkan skor."
        }
        val attemptRef = db.collection(FirestoreCollections.ASSESSMENT_ATTEMPTS).document(attempt.id)
        val keyRef = db.collection(FirestoreCollections.ASSESSMENT_ANSWER_KEYS).document(assessment.id)
        val auditRef = attemptRef.collection(FirestoreCollections.AUDIT_LOGS).document()
        val gradeRef = db.collection(FirestoreCollections.GRADES).document("${attempt.studentId}_${assessment.moduleId}")

        return try {
            val gradedAttempt = db.runTransaction { tx ->
                val attemptSnap = tx.get(attemptRef)
                if (!attemptSnap.exists()) {
                    throw IllegalStateException("Dokumen pengumpulan murid tidak ditemukan.")
                }
                val keySnap = tx.get(keyRef)
                val keyDto = keySnap.toObject(AssessmentAnswerKeyDto::class.java)
                    ?: throw IllegalStateException("Kunci jawaban guru untuk asesmen ini belum tersedia.")
                val liveAttempt = attemptSnap.toObject(AssessmentAttemptDto::class.java)?.toDomain() ?: attempt

                val mcIds = questions.filter { it.type == QuestionType.MULTIPLE_CHOICE }.map { it.id }
                val essayIds = questions.filter { it.type == QuestionType.ESSAY }.map { it.id }

                val mcResult = AssessmentScoringEngine.gradeMultipleChoice(
                    mcQuestionIds = mcIds,
                    studentAnswers = liveAttempt.answers,
                    answerKeys = keyDto.mcKeys
                )
                val normalizedRubric = essayIds.associateWith { qId ->
                    (essayRubricScores[qId] ?: 0).coerceIn(0, 4)
                }
                val essayScorePercent = AssessmentScoringEngine.computeEssayScorePercent(
                    essayQuestionIds = essayIds,
                    rubricScores = normalizedRubric
                )
                val totalScore = AssessmentScoringEngine.computeTotalScore(
                    mcCount = mcIds.size,
                    essayCount = essayIds.size,
                    mcAutoScore = mcResult.mcAutoScore,
                    essayScore = essayScorePercent
                )

                tx.update(
                    attemptRef,
                    AssessmentAttemptDto.toTeacherGradeMap(
                        mcCorrectCount = mcResult.correctCount,
                        mcTotalQuestions = mcResult.totalMcQuestions,
                        mcAutoScore = mcResult.mcAutoScore,
                        essayRubricScores = normalizedRubric,
                        essayFeedbacks = essayFeedbacks.mapValues { it.value.trim() },
                        essayScore = essayScorePercent,
                        totalScore = totalScore,
                        teacherFeedback = overallFeedback,
                        publishScore = publishScore
                    )
                )

                val action = if (publishScore) "SCORE_PUBLISHED" else if (essayIds.isNotEmpty()) "ESSAY_GRADED" else "MC_AUTO_GRADED"
                val detailMsg = buildString {
                    append("PG benar ${mcResult.correctCount}/${mcResult.totalMcQuestions} (${mcResult.mcAutoScore})")
                    if (essayIds.isNotEmpty()) append(", Uraian $essayScorePercent")
                    append(", Total $totalScore")
                    if (publishScore) append(" [Dipublikasikan]")
                }
                tx.set(
                    auditRef,
                    AttemptAuditEntryDto.toCreateMap(
                        AttemptAuditEntry(
                            id = auditRef.id,
                            attemptId = liveAttempt.id,
                            assessmentId = assessment.id,
                            actorId = uid,
                            actorName = actorName,
                            actorRole = UserRole.TEACHER,
                            action = action,
                            details = detailMsg
                        )
                    )
                )

                if (publishScore) {
                    val gradeField = when (assessment.type) {
                        AssessmentType.PRE_TEST -> "preTestScore"
                        AssessmentType.ACTIVITY_1_PRACTICE -> "activity1Score"
                        AssessmentType.ACTIVITY_2_PRACTICE -> "activity2Score"
                        AssessmentType.POST_TEST -> "postTestScore"
                    }
                    tx.set(
                        gradeRef,
                        mapOf(
                            "studentId" to liveAttempt.studentId,
                            "teacherId" to uid,
                            "classId" to liveAttempt.classId,
                            "moduleId" to assessment.moduleId,
                            gradeField to totalScore,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    )
                }

                liveAttempt.copy(
                    mcCorrectCount = mcResult.correctCount,
                    mcTotalQuestions = mcResult.totalMcQuestions,
                    mcAutoScore = mcResult.mcAutoScore,
                    essayRubricScores = normalizedRubric,
                    essayFeedbacks = essayFeedbacks,
                    essayScore = essayScorePercent,
                    totalScore = totalScore,
                    scorePublished = publishScore,
                    revisionAllowed = false,
                    teacherFeedback = overallFeedback.trim(),
                    status = SubmissionStatus.GRADED
                )
            }.await()
            Result.success(gradedAttempt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, attemptRef.path)
            Result.failure(e)
        }
    }

    override suspend fun reopenAttemptForRevision(
        attempt: AssessmentAttempt,
        teacherNote: String,
        actorName: String
    ): Result<Unit> {
        val uid = requireUserId()
        check(uid == attempt.teacherId) { "Hanya guru kelas yang dapat membuka kesempatan revisi." }
        val attemptRef = db.collection(FirestoreCollections.ASSESSMENT_ATTEMPTS).document(attempt.id)
        val auditRef = attemptRef.collection(FirestoreCollections.AUDIT_LOGS).document()
        return try {
            db.runBatch { batch ->
                batch.update(attemptRef, AssessmentAttemptDto.toTeacherRevisionMap(teacherNote))
                batch.set(
                    auditRef,
                    AttemptAuditEntryDto.toCreateMap(
                        AttemptAuditEntry(
                            id = auditRef.id,
                            attemptId = attempt.id,
                            assessmentId = attempt.assessmentId,
                            actorId = uid,
                            actorName = actorName,
                            actorRole = UserRole.TEACHER,
                            action = "REVISION_OPENED",
                            details = teacherNote.ifBlank { "Guru membuka kesempatan revisi untuk murid." }
                        )
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, attemptRef.path)
            Result.failure(e)
        }
    }

    override suspend fun saveSkillAssessment(assessment: SkillAssessment): Result<Unit> {
        val docId = "${assessment.studentId}_${assessment.moduleId.ifBlank { "modul_parijoto_fase_e" }}"
        val skillRef = db.collection(FirestoreCollections.SKILL_ASSESSMENTS).document(docId)
        val gradeRef = db.collection(FirestoreCollections.GRADES).document(docId)
        return try {
            val uid = requireUserId()
            check(uid == assessment.teacherId) { "Hanya guru kelas yang dapat mengisi penilaian keterampilan." }
            val computedAvg = Stage7ScoringEngine.computeSkillScorePercent(
                assessment.inquiryScore,
                assessment.conservationSolutionScore,
                assessment.synthesisConclusionScore
            )
            db.runTransaction { tx ->
                val snap = tx.get(skillRef)
                val data = SkillAssessmentDto.toUpsertMap(assessment.copy(teacherId = uid), isCreate = !snap.exists())
                if (snap.exists()) {
                    tx.update(skillRef, data)
                } else {
                    tx.set(skillRef, data)
                }
                if (assessment.published) {
                    tx.set(
                        gradeRef,
                        mapOf(
                            "studentId" to assessment.studentId,
                            "teacherId" to uid,
                            "classId" to assessment.classId,
                            "moduleId" to assessment.moduleId.ifBlank { "modul_parijoto_fase_e" },
                            "skillAverage" to computedAvg,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    )
                }
                if (assessment.classId.isNotBlank()) {
                    val logRef = db.collection(FirestoreCollections.CLASSES)
                        .document(assessment.classId)
                        .collection(FirestoreCollections.AUDIT_LOGS)
                        .document()
                    tx.set(
                        logRef,
                        buildClassAuditMap(
                            classId = assessment.classId,
                            actorId = uid,
                            actorName = auth.currentUser?.displayName ?: "Guru",
                            actorRole = UserRole.TEACHER,
                            action = if (assessment.published) "SKILL_PUBLISHED" else "SKILL_DRAFT_SAVED",
                            details = "Menyimpan nilai keterampilan ${assessment.studentName.ifBlank { assessment.studentId }} ($computedAvg)"
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, skillRef.path)
            Result.failure(e)
        }
    }

    override suspend fun saveAttitudeObservation(observation: AttitudeObservation): Result<Unit> {
        val docId = "${observation.studentId}_${observation.moduleId.ifBlank { "modul_parijoto_fase_e" }}"
        val obsRef = db.collection(FirestoreCollections.ATTITUDE_OBSERVATIONS).document(docId)
        val gradeRef = db.collection(FirestoreCollections.GRADES).document(docId)
        return try {
            val uid = requireUserId()
            check(uid == observation.teacherId) { "Hanya guru kelas yang dapat mengisi observasi sikap." }
            val computedAvg = Stage7ScoringEngine.computeAttitudePercent(
                observation.collaborationScore,
                observation.natureEthicsFaithScore
            )
            db.runTransaction { tx ->
                val snap = tx.get(obsRef)
                val data = AttitudeObservationDto.toUpsertMap(observation.copy(teacherId = uid), isCreate = !snap.exists())
                if (snap.exists()) {
                    tx.update(obsRef, data)
                } else {
                    tx.set(obsRef, data)
                }
                if (observation.published) {
                    tx.set(
                        gradeRef,
                        mapOf(
                            "studentId" to observation.studentId,
                            "teacherId" to uid,
                            "classId" to observation.classId,
                            "moduleId" to observation.moduleId.ifBlank { "modul_parijoto_fase_e" },
                            "attitudeAverage" to computedAvg,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    )
                }
                if (observation.classId.isNotBlank()) {
                    val logRef = db.collection(FirestoreCollections.CLASSES)
                        .document(observation.classId)
                        .collection(FirestoreCollections.AUDIT_LOGS)
                        .document()
                    tx.set(
                        logRef,
                        buildClassAuditMap(
                            classId = observation.classId,
                            actorId = uid,
                            actorName = auth.currentUser?.displayName ?: "Guru",
                            actorRole = UserRole.TEACHER,
                            action = if (observation.published) "ATTITUDE_PUBLISHED" else "ATTITUDE_DRAFT_SAVED",
                            details = "Menyimpan observasi sikap ${observation.studentName.ifBlank { observation.studentId }} (Kolaborasi ${observation.collaborationScore}/4, Akhlak ${observation.natureEthicsFaithScore}/4)"
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, obsRef.path)
            Result.failure(e)
        }
    }

    override suspend fun saveOrSubmitDigitalProject(
        project: DigitalProject,
        submit: Boolean,
        actorName: String
    ): Result<Unit> {
        val uid = requireUserId()
        check(uid == project.studentId) { "Proyek kampanye hanya dapat disimpan oleh murid pemilik akun." }
        val docId = "${uid}_${project.moduleId.ifBlank { "modul_parijoto_fase_e" }}"
        val projRef = db.collection(FirestoreCollections.DIGITAL_PROJECTS).document(docId)
        return try {
            val nextStatus = if (submit) SubmissionStatus.SUBMITTED else SubmissionStatus.DRAFT
            if (submit) {
                require(project.title.isNotBlank()) { "Judul kampanye wajib diisi sebelum mengirim proyek." }
                require(project.problemStatement.isNotBlank()) { "Permasalahan kampanye wajib diisi." }
                require(project.claimText.isNotBlank() && project.evidenceText.isNotBlank() && project.reasoningText.isNotBlank()) {
                    "Elemen Claim, Evidence, dan Reasoning wajib dilengkapi sebelum mengirim proyek."
                }
                require(project.callToAction.isNotBlank() && project.captionText.isNotBlank()) {
                    "Pesan ajakan dan caption wajib diisi sebelum mengirim proyek."
                }
            }
            db.runTransaction { tx ->
                val snap = tx.get(projRef)
                val nowMillis = System.currentTimeMillis()
                if (!snap.exists()) {
                    val history = if (submit) {
                        listOf(
                            ProjectRevisionEntry(
                                version = 1,
                                actorRole = UserRole.STUDENT,
                                actorName = actorName,
                                actionLabel = "Dikirim Awal",
                                note = "Mengirim proyek kampanye: ${project.title.trim()}",
                                timestampMillis = nowMillis
                            )
                        )
                    } else emptyList()
                    tx.set(
                        projRef,
                        DigitalProjectDto.toStudentCreateMap(
                            project = project.copy(id = docId, studentId = uid, studentName = actorName),
                            nextStatus = nextStatus,
                            history = history
                        )
                    )
                } else {
                    val existing = snap.toObject(DigitalProjectDto::class.java)?.toDomain()
                        ?: throw IllegalStateException("Data proyek tidak valid.")
                    if (existing.status != SubmissionStatus.DRAFT && existing.status != SubmissionStatus.NEEDS_REVISION) {
                        throw IllegalStateException("Proyek sudah dikirim dan sedang ditinjau atau dinilai.")
                    }
                    val targetStatus = if (existing.status == SubmissionStatus.NEEDS_REVISION && !submit) {
                        SubmissionStatus.NEEDS_REVISION
                    } else {
                        nextStatus
                    }
                    val nextHistory = if (submit) {
                        existing.revisionHistory + ProjectRevisionEntry(
                            version = existing.revisionHistory.size + 1,
                            actorRole = UserRole.STUDENT,
                            actorName = actorName,
                            actionLabel = if (existing.status == SubmissionStatus.NEEDS_REVISION) "Kirim Revisi" else "Dikirim",
                            note = "Mengirim proyek kampanye: ${project.title.trim()}",
                            timestampMillis = nowMillis
                        )
                    } else {
                        existing.revisionHistory
                    }
                    tx.update(
                        projRef,
                        DigitalProjectDto.toStudentUpdateMap(
                            project = project.copy(studentName = actorName),
                            nextStatus = targetStatus,
                            history = nextHistory
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, projRef.path)
            Result.failure(e)
        }
    }

    override suspend fun reviewDigitalProject(
        project: DigitalProject,
        status: SubmissionStatus,
        score: Int?,
        scorePublished: Boolean,
        feedback: String,
        actorName: String
    ): Result<Unit> {
        val uid = requireUserId()
        check(uid == project.teacherId) { "Hanya guru kelas yang dapat menilai atau mengembalikan proyek." }
        val projRef = db.collection(FirestoreCollections.DIGITAL_PROJECTS).document(project.id)
        val gradeRef = db.collection(FirestoreCollections.GRADES)
            .document("${project.studentId}_${project.moduleId.ifBlank { "modul_parijoto_fase_e" }}")
        return try {
            require(status == SubmissionStatus.NEEDS_REVISION || status == SubmissionStatus.GRADED) {
                "Status peninjauan proyek hanya boleh NEEDS_REVISION atau GRADED."
            }
            val safeScore = score?.coerceIn(0, 100)
            if (status == SubmissionStatus.GRADED) {
                require(safeScore != null) { "Skor proyek (0–100) wajib diisi saat menandai Selesai Dinilai." }
            }
            db.runTransaction { tx ->
                val snap = tx.get(projRef)
                val existing = snap.toObject(DigitalProjectDto::class.java)?.toDomain()
                    ?: throw IllegalStateException("Proyek murid tidak ditemukan.")
                val nowMillis = System.currentTimeMillis()
                val actionLabel = if (status == SubmissionStatus.NEEDS_REVISION) {
                    "Permintaan Revisi Guru"
                } else if (scorePublished) {
                    "Dinilai & Dipublikasikan ($safeScore)"
                } else {
                    "Dinilai Guru ($safeScore)"
                }
                val nextHistory = existing.revisionHistory + ProjectRevisionEntry(
                    version = existing.revisionHistory.size + 1,
                    actorRole = UserRole.TEACHER,
                    actorName = actorName,
                    actionLabel = actionLabel,
                    note = feedback.trim(),
                    timestampMillis = nowMillis
                )
                tx.update(
                    projRef,
                    DigitalProjectDto.toTeacherReviewMap(
                        status = status,
                        score = if (status == SubmissionStatus.NEEDS_REVISION) null else safeScore,
                        scorePublished = status == SubmissionStatus.GRADED && scorePublished,
                        teacherFeedback = feedback,
                        history = nextHistory
                    )
                )
                if (status == SubmissionStatus.GRADED && scorePublished && safeScore != null) {
                    tx.set(
                        gradeRef,
                        mapOf(
                            "studentId" to existing.studentId,
                            "teacherId" to uid,
                            "classId" to existing.classId,
                            "moduleId" to existing.moduleId,
                            "projectScore" to safeScore,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, projRef.path)
            Result.failure(e)
        }
    }

    override suspend fun saveGradeWeightConfig(config: GradeWeightConfig): Result<Unit> {
        val uid = requireUserId()
        check(uid == config.teacherId) { "Hanya guru kelas yang dapat mengatur bobot nilai akhir." }
        require(config.isValidConfiguration()) {
            "Jumlah keempat bobot penilaian harus tepat 100% (saat ini ${config.totalWeightPercent}%)."
        }
        val configRef = db.collection(FirestoreCollections.GRADE_CONFIGS).document(config.classId)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(configRef)
                if (!snap.exists()) {
                    tx.set(configRef, GradeWeightConfigDto.toCreateMap(config))
                } else {
                    tx.update(configRef, GradeWeightConfigDto.toUpdateMap(config))
                }
                val logRef = db.collection(FirestoreCollections.CLASSES)
                    .document(config.classId)
                    .collection(FirestoreCollections.AUDIT_LOGS)
                    .document()
                tx.set(
                    logRef,
                    buildClassAuditMap(
                        classId = config.classId,
                        actorId = uid,
                        actorName = auth.currentUser?.displayName ?: "Guru",
                        actorRole = UserRole.TEACHER,
                        action = "WEIGHT_CONFIG_SAVED",
                        details = "Bobot nilai kelas: Pengetahuan ${config.knowledgeWeightPercent}%, Keterampilan ${config.skillWeightPercent}%, Proyek ${config.projectWeightPercent}%, Sikap ${config.attitudeWeightPercent}%"
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, configRef.path)
            Result.failure(e)
        }
    }

    override suspend fun saveOrUpdateGradeRecap(grade: Grade): Result<Unit> {
        val uid = requireUserId()
        check(uid == grade.teacherId) { "Hanya guru kelas yang dapat menyimpan rekap nilai akhir." }
        val docId = "${grade.studentId}_${grade.moduleId.ifBlank { "modul_parijoto_fase_e" }}"
        val gradeRef = db.collection(FirestoreCollections.GRADES).document(docId)
        return try {
            db.runBatch { batch ->
                batch.set(gradeRef, GradeDto.toUpsertMap(grade.copy(teacherId = uid)), SetOptions.merge())
                if (grade.classId.isNotBlank()) {
                    val logRef = db.collection(FirestoreCollections.CLASSES)
                        .document(grade.classId)
                        .collection(FirestoreCollections.AUDIT_LOGS)
                        .document()
                    batch.set(
                        logRef,
                        buildClassAuditMap(
                            classId = grade.classId,
                            actorId = uid,
                            actorName = auth.currentUser?.displayName ?: "Guru",
                            actorRole = UserRole.TEACHER,
                            action = "GRADE_RECAP_SAVED",
                            details = "Menyimpan rekap nilai ${grade.studentId} (Akhir: ${grade.finalNumericGrade ?: "-"}, Predikat: ${grade.predicate})"
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, gradeRef.path)
            Result.failure(e)
        }
    }

    override suspend fun submitReflection(reflection: StudentReflection): Result<Unit> {
        var docPath = FirestoreCollections.REFLECTIONS
        return try {
            val uid = requireUserId()
            check(uid == reflection.studentId) { "Refleksi harus dikirim oleh murid pemilik akun." }
            require(reflection.personalReflection.isNotBlank()) { "Refleksi pemahaman baru wajib diisi." }
            require(reflection.realActionCommitment.isNotBlank()) { "Komitmen tindakan nyata wajib diisi." }
            val docId = reflection.id.ifBlank { "${uid}_${reflection.moduleId.ifBlank { "modul_parijoto_fase_e" }}" }
            val docRef = db.collection(FirestoreCollections.REFLECTIONS).document(docId)
            docPath = docRef.path
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) {
                    tx.set(docRef, StudentReflectionDto.toCreateMap(reflection.copy(studentId = uid)))
                } else {
                    tx.update(docRef, StudentReflectionDto.toUpdateMap(reflection.copy(studentId = uid)))
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun recordClassAuditLog(
        classId: String,
        actorId: String,
        actorName: String,
        actorRole: UserRole,
        action: String,
        details: String
    ): Result<Unit> {
        if (classId.isBlank()) return Result.success(Unit)
        val logRef = db.collection(FirestoreCollections.CLASSES)
            .document(classId)
            .collection(FirestoreCollections.AUDIT_LOGS)
            .document()
        return try {
            val uid = requireUserId()
            check(uid == actorId) { "Pelaku audit log harus sama dengan pengguna yang terautentikasi." }
            logRef.set(
                buildClassAuditMap(
                    classId = classId,
                    actorId = uid,
                    actorName = actorName,
                    actorRole = actorRole,
                    action = action,
                    details = details
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, logRef.path)
            Result.failure(e)
        }
    }

    private fun buildClassAuditMap(
        classId: String,
        actorId: String,
        actorName: String,
        actorRole: UserRole,
        action: String,
        details: String
    ): Map<String, Any> = mapOf(
        "classId" to classId,
        "actorId" to actorId,
        "actorName" to actorName.trim().take(120).ifBlank { actorRole.name },
        "actorRole" to actorRole.name,
        "action" to action.trim().take(60),
        "details" to details.trim().take(500),
        "timestamp" to FieldValue.serverTimestamp()
    )
}
