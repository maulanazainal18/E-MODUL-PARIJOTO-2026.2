package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

interface DraftKeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
    fun keys(): Set<String>
}

class InMemoryDraftKeyValueStore : DraftKeyValueStore {
    private val map = linkedMapOf<String, String>()

    @Synchronized
    override fun getString(key: String): String? = map[key]

    @Synchronized
    override fun putString(key: String, value: String) {
        map[key] = value
    }

    @Synchronized
    override fun remove(key: String) {
        map.remove(key)
    }

    @Synchronized
    override fun keys(): Set<String> = map.keys.toSet()
}

class SharedPreferencesDraftKeyValueStore(context: Context) : DraftKeyValueStore {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("parijoto_offline_drafts", Context.MODE_PRIVATE)

    override fun getString(key: String): String? = prefs.getString(key, null)

    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    override fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }

    override fun keys(): Set<String> = prefs.all.keys.toSet()
}

@Serializable
data class LocalPblDraft(
    val userId: String,
    val classId: String,
    val moduleId: String,
    val phaseTypeName: String,
    val activityId: String,
    val title: String,
    val summary: String,
    val claim: String? = null,
    val evidence: String? = null,
    val reasoning: String? = null,
    val presentationLink: String? = null,
    val evidenceStoragePath: String? = null,
    val datasetId: String? = null,
    val datasetSourceSection: String? = null,
    val datasetSourcePage: String? = null,
    val workDurationSeconds: Long = 0L,
    val structuredResponses: Map<String, String> = emptyMap(),
    val submitRequested: Boolean = false,
    val reflectionSynthesis: String? = null,
    val reflectionPersonal: String? = null,
    val reflectionCommitment: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = true
)

@Serializable
data class LocalAssessmentDraft(
    val userId: String,
    val assessmentId: String,
    val answers: Map<String, String> = emptyMap(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val pendingSync: Boolean = true
)

/**
 * Penyimpan draf lokal untuk mencegah kehilangan isian E-LKM maupun jawaban asesmen
 * ketika koneksi terputus atau aplikasi ditutup mendadak.
 */
@Singleton
class OfflineDraftStore(
    private val store: DraftKeyValueStore
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(SharedPreferencesDraftKeyValueStore(context))

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun pblKey(userId: String, activityId: String): String = "pbl_${userId}_${activityId}"

    private fun assessmentKey(userId: String, assessmentId: String): String =
        "assess_${userId}_${assessmentId}"

    fun savePblDraft(draft: LocalPblDraft) {
        if (draft.userId.isBlank() || draft.activityId.isBlank()) return
        store.putString(pblKey(draft.userId, draft.activityId), json.encodeToString(draft))
    }

    fun getPblDraft(userId: String, activityId: String): LocalPblDraft? {
        val raw = store.getString(pblKey(userId, activityId)) ?: return null
        return runCatching { json.decodeFromString<LocalPblDraft>(raw) }.getOrNull()
    }

    fun getPendingPblDrafts(userId: String): List<LocalPblDraft> {
        val prefix = "pbl_${userId}_"
        return store.keys()
            .filter { it.startsWith(prefix) }
            .mapNotNull { key ->
                store.getString(key)?.let { raw ->
                    runCatching { json.decodeFromString<LocalPblDraft>(raw) }.getOrNull()
                }
            }
            .filter { it.pendingSync }
            .sortedBy { it.updatedAtMillis }
    }

    fun markPblDraftSynced(userId: String, activityId: String) {
        val existing = getPblDraft(userId, activityId) ?: return
        savePblDraft(existing.copy(pendingSync = false))
    }

    fun clearPblDraft(userId: String, activityId: String) {
        store.remove(pblKey(userId, activityId))
    }

    fun saveAssessmentDraft(draft: LocalAssessmentDraft) {
        if (draft.userId.isBlank() || draft.assessmentId.isBlank()) return
        store.putString(
            assessmentKey(draft.userId, draft.assessmentId),
            json.encodeToString(draft)
        )
    }

    fun getAssessmentDraft(userId: String, assessmentId: String): LocalAssessmentDraft? {
        val raw = store.getString(assessmentKey(userId, assessmentId)) ?: return null
        return runCatching { json.decodeFromString<LocalAssessmentDraft>(raw) }.getOrNull()
    }

    fun getPendingAssessmentDrafts(userId: String): List<LocalAssessmentDraft> {
        val prefix = "assess_${userId}_"
        return store.keys()
            .filter { it.startsWith(prefix) }
            .mapNotNull { key ->
                store.getString(key)?.let { raw ->
                    runCatching { json.decodeFromString<LocalAssessmentDraft>(raw) }.getOrNull()
                }
            }
            .filter { it.pendingSync }
            .sortedBy { it.updatedAtMillis }
    }

    fun markAssessmentDraftSynced(userId: String, assessmentId: String) {
        val existing = getAssessmentDraft(userId, assessmentId) ?: return
        saveAssessmentDraft(existing.copy(pendingSync = false))
    }

    fun clearAssessmentDraft(userId: String, assessmentId: String) {
        store.remove(assessmentKey(userId, assessmentId))
    }
}
