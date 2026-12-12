package com.example.data.repository

import com.example.data.remote.ClassMemberDto
import com.example.data.remote.ClassRoomDto
import com.example.data.remote.FirestoreCollections
import com.example.data.remote.OperationType
import com.example.data.remote.StudyGroupDto
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.unwrapFirestoreError
import com.example.domain.model.ClassMember
import com.example.domain.model.ClassRoom
import com.example.domain.model.StudyGroup
import com.example.domain.model.UserRole
import com.example.domain.repository.SchoolClassRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseSchoolClassRepository @Inject constructor(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) : SchoolClassRepository {

    override fun observeClasses(userId: String, role: UserRole): Flow<List<ClassRoom>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val query = when (role) {
            UserRole.TEACHER -> db.collection(FirestoreCollections.CLASSES)
                .whereEqualTo("teacherId", userId)
            UserRole.STUDENT -> db.collection(FirestoreCollections.CLASSES)
                .whereArrayContains("studentUids", userId)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ClassRoomDto::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }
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
                    ).map { it.toDomain() }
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
                    ).map { it.toDomain() }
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
}
