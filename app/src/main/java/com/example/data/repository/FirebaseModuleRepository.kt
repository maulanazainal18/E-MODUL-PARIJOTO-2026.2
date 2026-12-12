package com.example.data.repository

import com.example.data.remote.FirestoreCollections
import com.example.data.remote.ModuleContentDto
import com.example.data.remote.ModuleDto
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.data.remote.unwrapFirestoreError
import com.example.domain.model.Module
import com.example.domain.model.ModuleContent
import com.example.domain.repository.ModuleRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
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
}
