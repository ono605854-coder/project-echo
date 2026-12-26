package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.LearningEpisode
import com.example.model.LessonQaMessage
import com.example.model.StudyFolder
import com.example.model.UserProfile
import com.example.model.toMap
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class EchoRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun handleStreamError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // ---- User Profile ----

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        var path = "users/unknown"
        return try {
            val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
            val uid = user.uid
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val displayName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Learner").take(100)
                val email = user.email.orEmpty().take(200)
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", displayName)
                    put("email", email)
                    user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.let {
                        put("photoUrl", it.take(1024))
                    }
                    put("themeMode", "DARK")
                    put("defaultLanguage", "English")
                    put("defaultDifficulty", "Intermediate")
                    put("defaultDurationMinutes", 5L)
                    put("episodesGenerated", 0L)
                    put("totalStudyMinutes", 0L)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        displayName: String? = null,
        themeMode: String? = null,
        defaultLanguage: String? = null,
        defaultDifficulty: String? = null,
        defaultDurationMinutes: Long? = null
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            displayName?.trim()?.takeIf { it.isNotEmpty() }?.let { updates["displayName"] = it.take(100) }
            themeMode?.takeIf { it in setOf("DARK", "LIGHT", "SYSTEM") }?.let { updates["themeMode"] = it }
            defaultLanguage?.trim()?.takeIf { it.isNotEmpty() }?.let { updates["defaultLanguage"] = it.take(40) }
            defaultDifficulty?.trim()?.takeIf { it.isNotEmpty() }?.let { updates["defaultDifficulty"] = it.take(40) }
            defaultDurationMinutes?.let { updates["defaultDurationMinutes"] = it.coerceIn(1L, 30L) }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Folders ----

    fun observeFolders(): Flow<List<StudyFolder>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/folders"
        emitAll(
            db.collection("users").document(uid).collection("folders")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StudyFolder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun createFolder(name: String, accentHex: String): Result<String> {
        var path = "users/unknown/folders"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(60)
            require(cleanName.isNotEmpty()) { "Folder name cannot be empty." }
            val docRef = db.collection("users").document(uid).collection("folders").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "accentHex" to accentHex.take(10).ifBlank { "#7C5CFF" },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFolder(folderId: String): Result<Unit> {
        var path = "users/unknown/folders/$folderId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("folders").document(folderId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Episodes ----

    fun observeEpisodes(): Flow<List<LearningEpisode>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/episodes"
        emitAll(
            db.collection("users").document(uid).collection("episodes")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LearningEpisode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveNewEpisode(episode: LearningEpisode): Result<String> {
        var path = "users/unknown/episodes"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("episodes").document()
            path = docRef.path
            val safeSourceType = if (episode.sourceType in setOf("PDF", "IMAGE", "TXT", "PASTE")) episode.sourceType else "PASTE"
            val safeOutputMode = if (episode.outputMode in setOf("PODCAST", "VIDEO", "BOTH")) episode.outputMode else "BOTH"
            val safeStatus = if (episode.status in setOf("ANALYZING", "SCRIPT_READY", "READY", "FAILED")) episode.status else "READY"
            val safeResolution = if (episode.videoResolution in setOf("720p", "1080p", "4K")) episode.videoResolution else "1080p"

            val payload = buildMap<String, Any> {
                put("userId", uid)
                episode.folderId?.takeIf { it.isNotBlank() }?.let { put("folderId", it) }
                put("title", episode.title.trim().ifBlank { "Untitled Lesson" }.take(160))
                put("sourceFileName", episode.sourceFileName.trim().ifBlank { "study_notes.txt" }.take(200))
                put("sourceType", safeSourceType)
                put("language", episode.language.ifBlank { "English" }.take(40))
                put("difficulty", episode.difficulty.ifBlank { "Intermediate" }.take(40))
                put("tone", episode.tone.ifBlank { "Conversational" }.take(40))
                put("durationMinutes", episode.durationMinutes.coerceIn(1L, 30L))
                put("outputMode", safeOutputMode)
                put("status", safeStatus)
                put("progressPercent", episode.progressPercent.coerceIn(0L, 100L))
                put("summary", episode.summary.take(6000))
                put("keyTakeaways", episode.keyTakeaways.take(30).map { it.take(500) })
                put("uncertainFlags", episode.uncertainFlags.take(20).map { it.take(400) })
                put("definitions", episode.definitions.take(40).map { it.toMap() })
                put("formulas", episode.formulas.take(30).map { it.toMap() })
                put("scriptTurns", episode.scriptTurns.take(80).map { it.toMap() })
                put("scenes", episode.scenes.take(24).map { it.toMap() })
                put("flashcards", episode.flashcards.take(40).map { it.toMap() })
                put("quizQuestions", episode.quizQuestions.take(25).map { it.toMap() })
                put("rawSourceExcerpt", episode.rawSourceExcerpt.take(20000))
                put("hostAName", episode.hostAName.ifBlank { "Dr. Nova" }.take(60))
                put("hostBName", episode.hostBName.ifBlank { "Kai" }.take(60))
                put("videoResolution", safeResolution)
                put("lastPositionMs", episode.lastPositionMs.coerceAtLeast(0L))
                put("favorite", episode.favorite)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()

            // Increment user profile usage counters safely
            try {
                db.collection("users").document(uid).update(
                    mapOf(
                        "episodesGenerated" to FieldValue.increment(1L),
                        "totalStudyMinutes" to FieldValue.increment(episode.durationMinutes.coerceIn(1L, 30L)),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            }

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateEpisodeFields(
        episodeId: String,
        fields: Map<String, Any>
    ): Result<Unit> {
        var path = "users/unknown/episodes/$episodeId"
        return try {
            val uid = requireUserId()
            require(episodeId.isNotBlank()) { "Episode ID is required." }
            val docRef = db.collection("users").document(uid).collection("episodes").document(episodeId)
            path = docRef.path
            val safeUpdates = fields.toMutableMap().apply {
                remove("id")
                remove("userId")
                remove("createdAt")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEpisode(episodeId: String): Result<Unit> {
        var path = "users/unknown/episodes/$episodeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("episodes").document(episodeId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Lesson Q&A Messages ----

    fun observeQaMessages(episodeId: String): Flow<List<LessonQaMessage>> = flow {
        val uid = requireUserId()
        if (episodeId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/episodes/$episodeId/qaMessages"
        emitAll(
            db.collection("users").document(uid)
                .collection("episodes").document(episodeId)
                .collection("qaMessages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LessonQaMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun addQaMessage(
        episodeId: String,
        role: String,
        text: String,
        sourceCitation: String,
        groundedInSource: Boolean
    ): Result<Unit> {
        var path = "users/unknown/episodes/$episodeId/qaMessages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(5000)
            require(cleanText.isNotEmpty()) { "Message text cannot be empty." }
            val docRef = db.collection("users").document(uid)
                .collection("episodes").document(episodeId)
                .collection("qaMessages").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "role" to if (role == "ASSISTANT") "ASSISTANT" else "USER",
                    "text" to cleanText,
                    "sourceCitation" to sourceCitation.take(500),
                    "groundedInSource" to groundedInSource,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
