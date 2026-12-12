package com.example.data.repository

import com.example.data.remote.ClassCodeDto
import com.example.data.remote.ClassMemberDto
import com.example.data.remote.ClassRoomDto
import com.example.data.remote.FirestoreCollections
import com.example.data.remote.GroupTaskDto
import com.example.data.remote.OperationType
import com.example.data.remote.StudyGroupDto
import com.example.data.remote.UserDto
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.unwrapFirestoreError
import com.example.domain.model.ClassMember
import com.example.domain.model.ClassRoom
import com.example.domain.model.GroupTask
import com.example.domain.model.GroupTaskStatus
import com.example.domain.model.StudyGroup
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.domain.repository.SchoolClassRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseSchoolClassRepository @Inject constructor(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) : SchoolClassRepository {

    private val random = SecureRandom()

    override fun observeClasses(userId: String, role: UserRole): Flow<List<ClassRoom>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val query: Query = when (role) {
            UserRole.TEACHER -> db.collection(FirestoreCollections.CLASSES)
                .whereEqualTo("teacherId", userId)
            UserRole.STUDENT -> db.collection(FirestoreCollections.CLASSES)
                .whereArrayContains("studentUids", userId)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        mapClassSnapshot(doc)
                    }.sortedByDescending { it.updatedAtMillis ?: it.createdAtMillis ?: 0L }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error) ?: throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(root, OperationType.LIST, FirestoreCollections.CLASSES)
                    }
                    throw root
                }
        )
    }

    override fun observeClassById(classId: String): Flow<ClassRoom?> = flow {
        if (classId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "${FirestoreCollections.CLASSES}/$classId"
        emitAll(
            db.collection(FirestoreCollections.CLASSES)
                .document(classId)
                .snapshots()
                .map { doc ->
                    if (!doc.exists()) null else mapClassSnapshot(doc)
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

    override fun observeStudyGroups(
        classId: String,
        userId: String,
        role: UserRole
    ): Flow<List<StudyGroup>> = flow {
        if (classId.isBlank() || userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "${FirestoreCollections.CLASSES}/$classId/${FirestoreCollections.GROUPS}"
        val baseRef = db.collection(FirestoreCollections.CLASSES)
            .document(classId)
            .collection(FirestoreCollections.GROUPS)
        val query = when (role) {
            UserRole.TEACHER -> baseRef.whereEqualTo("teacherId", userId)
            UserRole.STUDENT -> baseRef.whereArrayContains("memberIds", userId)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudyGroupDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }.sortedBy { it.name.lowercase() }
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

    override fun observeStudyGroupById(classId: String, groupId: String): Flow<StudyGroup?> = flow {
        if (classId.isBlank() || groupId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "${FirestoreCollections.CLASSES}/$classId/${FirestoreCollections.GROUPS}/$groupId"
        emitAll(
            db.collection(FirestoreCollections.CLASSES)
                .document(classId)
                .collection(FirestoreCollections.GROUPS)
                .document(groupId)
                .snapshots()
                .map { doc ->
                    if (!doc.exists()) null
                    else doc.toObject(
                        StudyGroupDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDomain()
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

    override fun observeClassMembers(
        classId: String,
        userId: String,
        role: UserRole
    ): Flow<List<ClassMember>> = flow {
        if (classId.isBlank() || userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "${FirestoreCollections.CLASSES}/$classId/${FirestoreCollections.MEMBERS}"
        val baseRef = db.collection(FirestoreCollections.CLASSES)
            .document(classId)
            .collection(FirestoreCollections.MEMBERS)
        val query = when (role) {
            UserRole.TEACHER -> baseRef.whereEqualTo("teacherId", userId)
            UserRole.STUDENT -> baseRef.whereEqualTo("userId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ClassMemberDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }.sortedBy { it.displayName.lowercase() }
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

    override fun observeGroupTasks(
        classId: String,
        groupId: String,
        userId: String,
        role: UserRole
    ): Flow<List<GroupTask>> = flow {
        if (classId.isBlank() || groupId.isBlank() || userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "${FirestoreCollections.CLASSES}/$classId/${FirestoreCollections.GROUPS}/$groupId/${FirestoreCollections.TASKS}"
        val baseRef = db.collection(FirestoreCollections.CLASSES)
            .document(classId)
            .collection(FirestoreCollections.GROUPS)
            .document(groupId)
            .collection(FirestoreCollections.TASKS)
        val query = when (role) {
            UserRole.TEACHER -> baseRef.whereEqualTo("teacherId", userId)
            UserRole.STUDENT -> baseRef.whereArrayContains("memberIds", userId)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GroupTaskDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }.sortedBy { it.createdAtMillis ?: 0L }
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

    override suspend fun createClass(
        teacher: User,
        name: String,
        description: String,
        gradeLevel: String,
        fase: String,
        academicYear: String
    ): Result<ClassRoom> {
        if (teacher.role != UserRole.TEACHER || !teacher.isApproved) {
            return Result.failure(IllegalStateException("Hanya akun guru terverifikasi yang dapat membuat kelas."))
        }
        val cleanName = name.trim()
        val cleanDescription = description.trim()
        val cleanAcademicYear = academicYear.trim().ifBlank { "2026/2027" }
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Nama kelas wajib diisi."))
        }

        return try {
            val createdClass = runWithUniqueCodeRetry { candidateCode ->
                val classRef = db.collection(FirestoreCollections.CLASSES).document()
                val codeRef = db.collection(FirestoreCollections.CLASS_CODES).document(candidateCode)

                db.runTransaction { transaction ->
                    val codeSnap = transaction.get(codeRef)
                    if (codeSnap.exists()) {
                        throw CodeCollisionException()
                    }
                    val classMap = ClassRoomDto.toCreateMap(
                        schoolId = teacher.schoolId,
                        name = cleanName,
                        description = cleanDescription,
                        classCode = candidateCode,
                        gradeLevel = gradeLevel,
                        fase = fase,
                        teacherId = teacher.uid,
                        teacherName = teacher.displayName,
                        academicYear = cleanAcademicYear
                    )
                    val codeMap = ClassCodeDto.toCreateMap(
                        classId = classRef.id,
                        teacherId = teacher.uid,
                        schoolId = teacher.schoolId,
                        isActive = true
                    )
                    transaction.set(classRef, classMap)
                    transaction.set(codeRef, codeMap)
                    ClassRoom(
                        id = classRef.id,
                        schoolId = teacher.schoolId,
                        name = cleanName,
                        description = cleanDescription,
                        classCode = candidateCode,
                        gradeLevel = gradeLevel.trim(),
                        fase = fase.trim(),
                        teacherId = teacher.uid,
                        teacherName = teacher.displayName,
                        subject = "Biologi",
                        academicYear = cleanAcademicYear,
                        isActive = true,
                        studentCount = 0,
                        studentUids = emptyList(),
                        createdAtMillis = System.currentTimeMillis(),
                        updatedAtMillis = System.currentTimeMillis(),
                        isDemoData = false
                    )
                }.await()
            }
            Result.success(createdClass)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, FirestoreCollections.CLASSES)
            Result.failure(Exception(toIndonesianErrorMessage(e, "Gagal membuat kelas baru.")))
        }
    }

    override suspend fun updateClassDetails(
        classId: String,
        teacherId: String,
        name: String,
        description: String
    ): Result<Unit> {
        val cleanName = name.trim()
        val cleanDescription = description.trim()
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Nama kelas tidak boleh kosong."))
        }
        val path = "${FirestoreCollections.CLASSES}/$classId"
        return try {
            val classRef = db.collection(FirestoreCollections.CLASSES).document(classId)
            db.runTransaction { transaction ->
                val snap = transaction.get(classRef)
                if (!snap.exists()) throw IllegalStateException("Kelas tidak ditemukan.")
                if (snap.getString("teacherId") != teacherId) {
                    throw SecurityException("Anda tidak memiliki izin mengubah kelas ini.")
                }
                transaction.update(
                    classRef,
                    mapOf(
                        "name" to cleanName,
                        "description" to cleanDescription,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(Exception(toIndonesianErrorMessage(e, "Gagal memperbarui data kelas.")))
        }
    }

    override suspend fun setClassActive(
        classId: String,
        teacherId: String,
        isActive: Boolean
    ): Result<Unit> {
        val path = "${FirestoreCollections.CLASSES}/$classId"
        return try {
            val classRef = db.collection(FirestoreCollections.CLASSES).document(classId)
            db.runTransaction { transaction ->
                val snap = transaction.get(classRef)
                if (!snap.exists()) throw IllegalStateException("Kelas tidak ditemukan.")
                if (snap.getString("teacherId") != teacherId) {
                    throw SecurityException("Anda tidak memiliki izin mengubah status kelas ini.")
                }
                val code = snap.getString("classCode").orEmpty().trim().uppercase()
                val codeRef = if (code.isNotBlank()) {
                    db.collection(FirestoreCollections.CLASS_CODES).document(code)
                } else null
                val codeSnap = codeRef?.let { transaction.get(it) }

                transaction.update(
                    classRef,
                    mapOf(
                        "isActive" to isActive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (codeRef != null && codeSnap != null && codeSnap.exists()) {
                    transaction.update(
                        codeRef,
                        mapOf(
                            "isActive" to isActive,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else if (codeRef != null) {
                    transaction.set(
                        codeRef,
                        ClassCodeDto.toCreateMap(
                            classId = classId,
                            teacherId = teacherId,
                            schoolId = snap.getString("schoolId").orEmpty(),
                            isActive = isActive
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(Exception(toIndonesianErrorMessage(e, "Gagal memperbarui status aktif kelas.")))
        }
    }

    override suspend fun regenerateClassCode(
        classId: String,
        teacherId: String
    ): Result<String> {
        val path = "${FirestoreCollections.CLASSES}/$classId"
        return try {
            val newCode = runWithUniqueCodeRetry { candidateCode ->
                val classRef = db.collection(FirestoreCollections.CLASSES).document(classId)
                val newCodeRef = db.collection(FirestoreCollections.CLASS_CODES).document(candidateCode)

                db.runTransaction { transaction ->
                    val classSnap = transaction.get(classRef)
                    if (!classSnap.exists()) throw IllegalStateException("Kelas tidak ditemukan.")
                    if (classSnap.getString("teacherId") != teacherId) {
                        throw SecurityException("Hanya guru pengampu kelas yang dapat membuat ulang kode.")
                    }
                    val newCodeSnap = transaction.get(newCodeRef)
                    if (newCodeSnap.exists()) {
                        throw CodeCollisionException()
                    }
                    val oldCode = classSnap.getString("classCode").orEmpty().trim().uppercase()
                    val oldCodeRef = if (oldCode.isNotBlank() && oldCode != candidateCode) {
                        db.collection(FirestoreCollections.CLASS_CODES).document(oldCode)
                    } else null
                    val oldCodeSnap = oldCodeRef?.let { transaction.get(it) }

                    val schoolId = classSnap.getString("schoolId").orEmpty()
                    val isActive = classSnap.getBoolean("isActive") ?: true

                    transaction.set(
                        newCodeRef,
                        ClassCodeDto.toCreateMap(
                            classId = classId,
                            teacherId = teacherId,
                            schoolId = schoolId,
                            isActive = isActive
                        )
                    )
                    if (oldCodeRef != null && oldCodeSnap != null && oldCodeSnap.exists()) {
                        transaction.delete(oldCodeRef)
                    }
                    transaction.update(
                        classRef,
                        mapOf(
                            "classCode" to candidateCode,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    candidateCode
                }.await()
            }
            Result.success(newCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(Exception(toIndonesianErrorMessage(e, "Gagal membuat kode kelas baru.")))
        }
    }

    override suspend fun joinClassByCode(student: User, rawCode: String): Result<ClassRoom> {
        if (student.role != UserRole.STUDENT || !student.isApproved) {
            return Result.failure(
                SecurityException("Hanya akun murid yang sudah disetujui yang dapat bergabung ke kelas.")
            )
        }
        val cleanCode = normalizeClassCode(rawCode)
        if (cleanCode.length !in 5..12 || !cleanCode.all { it.isLetterOrDigit() }) {
            return Result.failure(
                IllegalArgumentException("Format kode kelas harus terdiri atas 5–12 huruf atau angka.")
            )
        }

        return try {
            val userRef = db.collection(FirestoreCollections.USERS).document(student.uid)
            val codeRef = db.collection(FirestoreCollections.CLASS_CODES).document(cleanCode)

            val joinedClass = db.runTransaction { transaction ->
                val userSnap = transaction.get(userRef)
                val liveUser = userSnap.toObject(UserDto::class.java)
                    ?.toDomain(userSnap.getBoolean("isApproved"))
                if (liveUser == null || liveUser.role != UserRole.STUDENT || !liveUser.isApproved) {
                    throw SecurityException("Akun murid belum disetujui untuk bergabung ke kelas.")
                }

                val codeSnap = transaction.get(codeRef)
                if (!codeSnap.exists()) {
                    throw IllegalArgumentException("Kode kelas tidak ditemukan.")
                }
                val codeActive = codeSnap.getBoolean("isActive") ?: false
                if (!codeActive) {
                    throw IllegalStateException("Kelas dengan kode ini sedang dinonaktifkan oleh guru.")
                }
                val classId = codeSnap.getString("classId").orEmpty()
                if (classId.isBlank()) {
                    throw IllegalStateException("Data kode kelas tidak valid.")
                }

                val classRef = db.collection(FirestoreCollections.CLASSES).document(classId)
                val memberRef = classRef.collection(FirestoreCollections.MEMBERS).document(student.uid)

                val classSnap = transaction.get(classRef)
                if (!classSnap.exists()) {
                    throw IllegalStateException("Kelas tidak ditemukan.")
                }
                val classActive = classSnap.getBoolean("isActive") ?: true
                if (!classActive) {
                    throw IllegalStateException("Kelas sedang nonaktif dan belum menerima murid baru.")
                }
                if (classSnap.getString("classCode")?.trim()?.uppercase() != cleanCode) {
                    throw IllegalStateException("Kode kelas sudah diperbarui oleh guru.")
                }

                val currentClass = mapClassSnapshot(classSnap)
                    ?: throw IllegalStateException("Data kelas tidak valid.")
                val memberSnap = transaction.get(memberRef)
                if (memberSnap.exists() || student.uid in currentClass.studentUids) {
                    throw IllegalStateException("Anda sudah terdaftar di kelas ini.")
                }

                val updatedUids = (currentClass.studentUids + student.uid).distinct()
                val memberMap = ClassMemberDto.toCreateMap(
                    classId = classId,
                    userId = student.uid,
                    teacherId = currentClass.teacherId,
                    displayName = liveUser.displayName,
                    email = liveUser.email,
                    studentNumber = liveUser.studentNumber
                )
                transaction.set(memberRef, memberMap)
                transaction.update(
                    classRef,
                    mapOf(
                        "studentUids" to updatedUids,
                        "studentCount" to updatedUids.size.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                currentClass.copy(
                    studentUids = updatedUids,
                    studentCount = updatedUids.size,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }.await()

            Result.success(joinedClass)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "${FirestoreCollections.CLASS_CODES}/$cleanCode")
            Result.failure(Exception(toIndonesianErrorMessage(e, "Gagal bergabung ke kelas.")))
        }
    }

    override suspend fun removeStudentFromClass(
        classId: String,
        teacherId: String,
        studentUid: String
    ): Result<Unit> {
        val path = "${FirestoreCollections.CLASSES}/$classId/${FirestoreCollections.MEMBERS}/$studentUid"
        return try {
            val classRef = db.collection(FirestoreCollections.CLASSES).document(classId)
            val memberRef = classRef.collection(FirestoreCollections.MEMBERS).document(studentUid)
            val groupSnapshots = classRef.collection(FirestoreCollections.GROUPS)
                .whereEqualTo("teacherId", teacherId)
                .whereArrayContains("memberIds", studentUid)
                .get()
                .await()
            val groupRefs = groupSnapshots.documents.map { it.reference }

            val taskSnapshots = groupRefs.flatMap { groupRef ->
                groupRef.collection(FirestoreCollections.TASKS)
                    .whereEqualTo("teacherId", teacherId)
                    .get()
                    .await()
                    .documents
                    .map { it.reference }
            }

            db.runTransaction { transaction ->
                val classSnap = transaction.get(classRef)
                if (!classSnap.exists()) throw IllegalStateException("Kelas tidak ditemukan.")
                if (classSnap.getString("teacherId") != teacherId) {
                    throw SecurityException("Anda tidak berhak mengeluarkan murid dari kelas ini.")
                }
                val memberSnap = transaction.get(memberRef)
                val groupSnaps = groupRefs.map { transaction.get(it) }
                val taskSnaps = taskSnapshots.map { transaction.get(it) }

                val currentClass = mapClassSnapshot(classSnap)
                    ?: throw IllegalStateException("Data kelas tidak valid.")
                val remainingUids = currentClass.studentUids.filterNot { it == studentUid }

                if (memberSnap.exists()) {
                    transaction.delete(memberRef)
                }
                transaction.update(
                    classRef,
                    mapOf(
                        "studentUids" to remainingUids,
                        "studentCount" to remainingUids.size.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val removedGroupIdsToMembers = mutableMapOf<String, List<String>>()
                groupSnaps.forEach { gSnap ->
                    if (gSnap.exists()) {
                        val dto = gSnap.toObject(StudyGroupDto::class.java)
                        if (dto != null) {
                            val pairs = dto.memberIds.zip(dto.memberNames)
                                .filterNot { (id, _) -> id == studentUid }
                            val newIds = pairs.map { it.first }
                            val newNames = pairs.map { it.second }
                            val nextLeaderId = if (dto.leaderId == studentUid) newIds.firstOrNull().orEmpty() else dto.leaderId
                            val nextLeaderName = if (dto.leaderId == studentUid) newNames.firstOrNull().orEmpty() else dto.leaderName
                            removedGroupIdsToMembers[gSnap.id] = newIds
                            transaction.update(
                                gSnap.reference,
                                mapOf(
                                    "memberIds" to newIds,
                                    "memberNames" to newNames,
                                    "leaderId" to nextLeaderId,
                                    "leaderName" to nextLeaderName,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                }

                taskSnaps.forEach { tSnap ->
                    if (tSnap.exists()) {
                        val taskGroupId = tSnap.getString("groupId").orEmpty()
                        val updatedMembers = removedGroupIdsToMembers[taskGroupId]
                        if (updatedMembers != null) {
                            val assignedId = tSnap.getString("assignedMemberId").orEmpty()
                            val updates = mutableMapOf<String, Any>(
                                "memberIds" to updatedMembers,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                            if (assignedId == studentUid) {
                                updates["assignedMemberId"] = ""
                                updates["assignedMemberName"] = "Belum ditugaskan"
                            }
                            transaction.update(tSnap.reference, updates)
                        }
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(Exception(toIndonesianErrorMessage(e, "Gagal mengeluarkan murid dari kelas.")))
        }
    }

    override suspend fun createStudyGroup(
        classId: String,
        teacherId: String,
        name: String,
        topicFocus: String,
        members: List<ClassMember>,
        leaderId: String
    ): Result<StudyGroup> {
        val cleanName = name.trim()
        val cleanTopic = topicFocus.trim()
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Nama kelompok wajib diisi."))
        }
        val uniqueMembers = members.distinctBy { it.userId }
        val memberIds = uniqueMembers.map { it.userId }
        val memberNames = uniqueMembers.map { it.displayName }
        val resolvedLeader = uniqueMembers.firstOrNull { it.userId == leaderId } ?: uniqueMembers.firstOrNull()
        val resolvedLeaderId = resolvedLeader?.userId.orEmpty()
        val resolvedLeaderName = resolvedLeader?.displayName.orEmpty()

        val path = "${FirestoreCollections.CLASSES}/$classId/${FirestoreCollections.GROUPS}"
        return try {
            val classRef = db.collection(FirestoreCollections.CLASSES).document(classId)
            val groupRef = classRef.collection(FirestoreCollections.GROUPS).document()

            val created = db.runTransaction { transaction ->
                val classSnap = transaction.get(classRef)
                if (!classSnap.exists()) throw IllegalStateException("Kelas tidak ditemukan.")
                if (classSnap.getString("teacherId") != teacherId) {
                    throw SecurityException("Hanya guru pengampu kelas yang dapat membentuk kelompok.")
                }
                val groupMap = StudyGroupDto.toCreateMap(
                    classId = classId,
                    teacherId = teacherId,
                    name = cleanName,
                    topicFocus = cleanTopic,
                    memberIds = memberIds,
                    memberNames = memberNames,
                    leaderId = resolvedLeaderId,
                    leaderName = resolvedLeaderName
                )
                transaction.set(groupRef, groupMap)
                StudyGroup(
                    id = groupRef.id,
                    classId = classId,
                    teacherId = teacherId,
                    name = cleanName,
                    topicFocus = cleanTopic,
                    memberIds = memberIds,
                    memberNames = memberNames,
                    leaderId = resolvedLeaderId,
                    leaderName = resolvedLeaderName,
                    createdAtMillis = System.currentTimeMillis(),
                    updatedAtMillis = System.currentTimeMillis(),
                    isDemoData = false
                )
            }.await()
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(Exception(toIndonesianErrorMessage(e, "Gagal membentuk kelompok belajar.")))
        }
    }

    override suspend fun updateStudyGroupLeaderAndMembers(
        classId: String,
        groupId: String,
        teacherId: String,
        name: String,
        topicFocus: String,
        members: List<ClassMember>,
        leaderId: String
    ): Result<Unit> {
        val cleanName = name.trim()
        val cleanTopic = topicFocus.trim()
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Nama kelompok tidak boleh kosong."))
        }
        val uniqueMembers = members.distinctBy { it.userId }
        val memberIds = uniqueMembers.map { it.userId }
        val memberNames = uniqueMembers.map { it.displayName }
        val resolvedLeader = uniqueMembers.firstOrNull { it.userId == leaderId } ?: uniqueMembers.firstOrNull()
        val resolvedLeaderId = resolvedLeader?.userId.orEmpty()
        val resolvedLeaderName = resolvedLeader?.displayName.orEmpty()

        val path = "${FirestoreCollections.CLASSES}/$classId/${FirestoreCollections.GROUPS}/$groupId"
        return try {
            val groupRef = db.collection(FirestoreCollections.CLASSES)
                .document(classId)
                .collection(FirestoreCollections.GROUPS)
                .document(groupId)
            val taskDocs = groupRef.collection(FirestoreCollections.TASKS)
                .whereEqualTo("teacherId", teacherId)
                .get()
                .await()
                .documents
                .map { it.reference }

            db.runTransaction { transaction ->
                val groupSnap = transaction.get(groupRef)
                if (!groupSnap.exists()) throw IllegalStateException("Kelompok tidak ditemukan.")
                if (groupSnap.getString("teacherId") != teacherId) {
                    throw SecurityException("Hanya guru pengampu yang dapat mengubah kelompok.")
                }
                val taskSnaps = taskDocs.map { transaction.get(it) }

                transaction.update(
                    groupRef,
                    mapOf(
                        "name" to cleanName,
                        "topicFocus" to cleanTopic,
                        "memberIds" to memberIds,
                        "memberNames" to memberNames,
                        "leaderId" to resolvedLeaderId,
                        "leaderName" to resolvedLeaderName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                taskSnaps.forEach { tSnap ->
                    if (tSnap.exists()) {
                        transaction.update(
                            tSnap.reference,
                            mapOf(
                                "memberIds" to memberIds,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(Exception(toIndonesianErrorMessage(e, "Gagal memperbarui anggota kelompok.")))
        }
    }

    override suspend fun moveMemberBetweenGroups(
        classId: String,
        teacherId: String,
        fromGroupId: String,
        toGroupId: String,
        member: ClassMember
    ): Result<Unit> {
        if (fromGroupId == toGroupId) {
            return Result.failure(IllegalArgumentException("Pilih kelompok tujuan yang berbeda."))
        }
        val path = "${FirestoreCollections.CLASSES}/$classId/${FirestoreCollections.GROUPS}"
        return try {
            val groupsRef = db.collection(FirestoreCollections.CLASSES)
                .document(classId)
                .collection(FirestoreCollections.GROUPS)
            val fromRef = groupsRef.document(fromGroupId)
            val toRef = groupsRef.document(toGroupId)

            val fromTasks = fromRef.collection(FirestoreCollections.TASKS)
                .whereEqualTo("teacherId", teacherId)
                .get()
                .await()
                .documents
                .map { it.reference }
            val toTasks = toRef.collection(FirestoreCollections.TASKS)
                .whereEqualTo("teacherId", teacherId)
                .get()
                .await()
                .documents
                .map { it.reference }

            db.runTransaction { transaction ->
                val fromSnap = transaction.get(fromRef)
                val toSnap = transaction.get(toRef)
                if (!fromSnap.exists() || !toSnap.exists()) {
                    throw IllegalStateException("Kelompok asal atau tujuan tidak ditemukan.")
                }
                if (fromSnap.getString("teacherId") != teacherId || toSnap.getString("teacherId") != teacherId) {
                    throw SecurityException("Hanya guru pengampu kelas yang dapat memindahkan anggota.")
                }
                val fromTaskSnaps = fromTasks.map { transaction.get(it) }
                val toTaskSnaps = toTasks.map { transaction.get(it) }

                val fromDto = fromSnap.toObject(StudyGroupDto::class.java)
                    ?: throw IllegalStateException("Data kelompok asal tidak valid.")
                val toDto = toSnap.toObject(StudyGroupDto::class.java)
                    ?: throw IllegalStateException("Data kelompok tujuan tidak valid.")

                val fromPairs = fromDto.memberIds.zip(fromDto.memberNames)
                    .filterNot { (id, _) -> id == member.userId }
                val newFromIds = fromPairs.map { it.first }
                val newFromNames = fromPairs.map { it.second }
                val nextFromLeaderId = if (fromDto.leaderId == member.userId) newFromIds.firstOrNull().orEmpty() else fromDto.leaderId
                val nextFromLeaderName = if (fromDto.leaderId == member.userId) newFromNames.firstOrNull().orEmpty() else fromDto.leaderName

                val existingToPairs = toDto.memberIds.zip(toDto.memberNames)
                val newToPairs = if (member.userId in toDto.memberIds) {
                    existingToPairs
                } else {
                    existingToPairs + (member.userId to member.displayName)
                }
                val newToIds = newToPairs.map { it.first }
                val newToNames = newToPairs.map { it.second }
                val nextToLeaderId = toDto.leaderId.ifBlank { member.userId }
                val nextToLeaderName = toDto.leaderName.ifBlank { member.displayName }

                transaction.update(
                    fromRef,
                    mapOf(
                        "memberIds" to newFromIds,
                        "memberNames" to newFromNames,
                        "leaderId" to nextFromLeaderId,
                        "leaderName" to nextFromLeaderName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.update(
                    toRef,
                    mapOf(
                        "memberIds" to newToIds,
                        "memberNames" to newToNames,
                        "leaderId" to nextToLeaderId,
                        "leaderName" to nextToLeaderName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                fromTaskSnaps.forEach { tSnap ->
                    if (tSnap.exists()) {
                        val updates = mutableMapOf<String, Any>(
                            "memberIds" to newFromIds,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        if (tSnap.getString("assignedMemberId") == member.userId) {
                            updates["assignedMemberId"] = ""
                            updates["assignedMemberName"] = "Belum ditugaskan"
                        }
                        transaction.update(tSnap.reference, updates)
                    }
                }
                toTaskSnaps.forEach { tSnap ->
                    if (tSnap.exists()) {
                        transaction.update(
                            tSnap.reference,
                            mapOf(
                                "memberIds" to newToIds,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(Exception(toIndonesianErrorMessage(e, "Gagal memindahkan anggota kelompok.")))
        }
    }

    override suspend fun createGroupTask(
        classId: String,
        groupId: String,
        teacherId: String,
        title: String,
        description: String,
        assignedMemberId: String,
        assignedMemberName: String,
        memberIds: List<String>
    ): Result<GroupTask> {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) {
            return Result.failure(IllegalArgumentException("Judul tugas kelompok wajib diisi."))
        }
        val path = "${FirestoreCollections.CLASSES}/$classId/${FirestoreCollections.GROUPS}/$groupId/${FirestoreCollections.TASKS}"
        return try {
            val groupRef = db.collection(FirestoreCollections.CLASSES)
                .document(classId)
                .collection(FirestoreCollections.GROUPS)
                .document(groupId)
            val taskRef = groupRef.collection(FirestoreCollections.TASKS).document()

            val created = db.runTransaction { transaction ->
                val groupSnap = transaction.get(groupRef)
                if (!groupSnap.exists()) throw IllegalStateException("Kelompok tidak ditemukan.")
                if (groupSnap.getString("teacherId") != teacherId) {
                    throw SecurityException("Hanya guru pengampu yang dapat membuat aktivitas kelompok.")
                }
                val dto = groupSnap.toObject(StudyGroupDto::class.java)
                val resolvedMemberIds = (dto?.memberIds ?: memberIds).distinct()
                val taskMap = GroupTaskDto.toCreateMap(
                    classId = classId,
                    groupId = groupId,
                    teacherId = teacherId,
                    title = cleanTitle,
                    description = description,
                    assignedMemberId = assignedMemberId,
                    assignedMemberName = assignedMemberName.ifBlank { "Semua Anggota" },
                    memberIds = resolvedMemberIds
                )
                transaction.set(taskRef, taskMap)
                GroupTask(
                    id = taskRef.id,
                    classId = classId,
                    groupId = groupId,
                    teacherId = teacherId,
                    title = cleanTitle,
                    description = description.trim(),
                    assignedMemberId = assignedMemberId,
                    assignedMemberName = assignedMemberName.ifBlank { "Semua Anggota" },
                    memberIds = resolvedMemberIds,
                    status = GroupTaskStatus.TODO,
                    createdAtMillis = System.currentTimeMillis(),
                    updatedAtMillis = System.currentTimeMillis(),
                    isDemoData = false
                )
            }.await()
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(Exception(toIndonesianErrorMessage(e, "Gagal menambahkan aktivitas kelompok.")))
        }
    }

    override suspend fun updateGroupTaskStatus(
        classId: String,
        groupId: String,
        taskId: String,
        newStatus: GroupTaskStatus
    ): Result<Unit> {
        val path = "${FirestoreCollections.CLASSES}/$classId/${FirestoreCollections.GROUPS}/$groupId/${FirestoreCollections.TASKS}/$taskId"
        return try {
            val taskRef = db.collection(FirestoreCollections.CLASSES)
                .document(classId)
                .collection(FirestoreCollections.GROUPS)
                .document(groupId)
                .collection(FirestoreCollections.TASKS)
                .document(taskId)
            taskRef.update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(Exception(toIndonesianErrorMessage(e, "Gagal mengubah status tugas kelompok.")))
        }
    }

    override suspend fun deleteGroupTask(
        classId: String,
        groupId: String,
        taskId: String,
        teacherId: String
    ): Result<Unit> {
        val path = "${FirestoreCollections.CLASSES}/$classId/${FirestoreCollections.GROUPS}/$groupId/${FirestoreCollections.TASKS}/$taskId"
        return try {
            val taskRef = db.collection(FirestoreCollections.CLASSES)
                .document(classId)
                .collection(FirestoreCollections.GROUPS)
                .document(groupId)
                .collection(FirestoreCollections.TASKS)
                .document(taskId)
            db.runTransaction { transaction ->
                val snap = transaction.get(taskRef)
                if (!snap.exists()) return@runTransaction
                if (snap.getString("teacherId") != teacherId) {
                    throw SecurityException("Hanya guru pengampu yang dapat menghapus tugas kelompok.")
                }
                transaction.delete(taskRef)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(Exception(toIndonesianErrorMessage(e, "Gagal menghapus tugas kelompok.")))
        }
    }

    private fun mapClassSnapshot(doc: DocumentSnapshot): ClassRoom? {
        val dto = doc.toObject(
            ClassRoomDto::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        ) ?: return null
        return dto.toDomain(rawIsActive = doc.getBoolean("isActive"))
    }

    private suspend fun <T> runWithUniqueCodeRetry(block: suspend (String) -> T): T {
        repeat(6) {
            val code = generateClassCode()
            try {
                return block(code)
            } catch (_: CodeCollisionException) {
                // Ulangi dengan kandidat kode kelas baru jika terjadi tabrakan kode
            }
        }
        throw IllegalStateException("Tidak dapat menghasilkan kode kelas unik. Silakan coba lagi.")
    }

    private fun generateClassCode(length: Int = 6): String {
        val alphabet = CODE_ALPHABET
        return buildString(length) {
            repeat(length) {
                append(alphabet[random.nextInt(alphabet.length)])
            }
        }
    }

    private fun toIndonesianErrorMessage(error: Exception, fallback: String): String {
        val root = unwrapFirestoreError(error) ?: error
        val message = root.localizedMessage.orEmpty()
        return when {
            root is SecurityException || root is IllegalArgumentException || root is IllegalStateException ->
                message.ifBlank { fallback }
            message.contains("PERMISSION_DENIED", ignoreCase = true) ->
                "Akses ditolak oleh aturan keamanan server. Pastikan akun Anda disetujui dan memiliki hak akses."
            else -> message.ifBlank { fallback }
        }
    }

    private class CodeCollisionException : RuntimeException()

    companion object {
        private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

        fun normalizeClassCode(raw: String): String =
            raw.trim().uppercase().replace(" ", "").replace("-", "")

        fun isValidClassCodeFormat(raw: String): Boolean {
            val clean = normalizeClassCode(raw)
            return clean.length in 5..12 && clean.all { it.isLetterOrDigit() }
        }
    }
}
