package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ColcoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Devi accedere con Google per salvare i dati.")
        if (!expectedUserId.isNullOrBlank() && uid != expectedUserId) {
            throw IllegalStateException("Sessione utente modificata. Riprova.")
        }
        return uid
    }

    private fun <T> observeCollection(
        userId: String,
        collectionName: String,
        clazz: Class<T>,
        sorter: (List<T>) -> List<T>
    ): Flow<List<T>> = flow {
        val path = "users/$userId/$collectionName"
        emitAll(
            db.collection("users").document(userId).collection(collectionName)
                .snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(
                        clazz,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    sorter(items)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // ---- TASKS ----

    fun observeTasks(userId: String): Flow<List<BusinessTask>> =
        observeCollection(userId, "tasks", BusinessTask::class.java) { list ->
            list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    suspend fun addTask(
        userId: String,
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        category: String,
        assignee: String?,
        dueDate: String?
    ): Result<String> {
        var docPath = "users/$userId/tasks"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Inserisci un titolo per il task." }
            val docRef = db.collection("users").document(uid).collection("tasks").document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "description" to description.trim().take(1000),
                "status" to status.name,
                "priority" to priority.name,
                "category" to category.trim().ifBlank { "Strategia" }.take(50),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            assignee?.trim()?.take(80)?.takeIf { it.isNotEmpty() }?.let {
                payload["assignee"] = it
            }
            dueDate?.trim()?.take(40)?.takeIf { it.isNotEmpty() }?.let {
                payload["dueDate"] = it
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTask(
        userId: String,
        taskId: String,
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        category: String,
        assignee: String?,
        dueDate: String?
    ): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "ID task non valido." }
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Inserisci un titolo per il task." }
            val updates = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "description" to description.trim().take(1000),
                "status" to status.name,
                "priority" to priority.name,
                "category" to category.trim().ifBlank { "Strategia" }.take(50),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanAssignee = assignee?.trim()?.take(80)
            updates["assignee"] = if (cleanAssignee.isNullOrEmpty()) FieldValue.delete() else cleanAssignee
            val cleanDueDate = dueDate?.trim()?.take(40)
            updates["dueDate"] = if (cleanDueDate.isNullOrEmpty()) FieldValue.delete() else cleanDueDate

            db.collection("users").document(uid).collection("tasks").document(taskId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTaskStatus(
        userId: String,
        taskId: String,
        newStatus: TaskStatus
    ): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "ID task non valido." }
            db.collection("users").document(uid).collection("tasks").document(taskId)
                .update(
                    mapOf(
                        "status" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "ID task non valido." }
            db.collection("users").document(uid).collection("tasks").document(taskId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---- GAMES ----

    fun observeGames(userId: String): Flow<List<GeneratedGame>> =
        observeCollection(userId, "games", GeneratedGame::class.java) { list ->
            list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    suspend fun addGame(userId: String, draft: AiGameDraft): Result<String> {
        var docPath = "users/$userId/games"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("games").document()
            docPath = docRef.path
            val safePrimary = normalizeHex(draft.primaryHex, "#22D3EE")
            val safeAccent = normalizeHex(draft.accentHex, "#818CF8")
            val payload = mapOf<String, Any>(
                "title" to draft.title.trim().ifBlank { "Nuovo Gioco" }.take(80),
                "genre" to draft.genre.trim().ifBlank { "Arcade" }.take(40),
                "template" to draft.template.name,
                "pitch" to draft.pitch.trim().ifBlank { "Mini-gioco creato da Colcore." }.take(600),
                "rules" to draft.rules.trim().ifBlank { "Accumula punti e supera il punteggio obiettivo." }.take(1500),
                "difficulty" to draft.difficulty.name,
                "speedLevel" to draft.speedLevel.coerceIn(1, 5).toLong(),
                "targetScore" to draft.targetScore.coerceIn(10, 5000).toLong(),
                "highScore" to 0L,
                "primaryHex" to safePrimary,
                "accentHex" to safeAccent,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordGameHighScore(
        userId: String,
        gameId: String,
        previousHighScore: Long,
        newScore: Long
    ): Result<Boolean> {
        val docPath = "users/$userId/games/$gameId"
        return try {
            val uid = requireUserId(userId)
            val boundedScore = newScore.coerceIn(0L, 100000L)
            if (boundedScore <= previousHighScore) {
                return Result.success(false)
            }
            db.collection("users").document(uid).collection("games").document(gameId)
                .update(
                    mapOf(
                        "highScore" to boundedScore,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteGame(userId: String, gameId: String): Result<Unit> {
        val docPath = "users/$userId/games/$gameId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("games").document(gameId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---- CODEX SNIPPETS ----

    fun observeSnippets(userId: String): Flow<List<CodexSnippet>> =
        observeCollection(userId, "codex_snippets", CodexSnippet::class.java) { list ->
            list.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
        }

    suspend fun saveSnippet(
        userId: String,
        title: String,
        language: String,
        mode: CodexMode,
        prompt: String,
        code: String,
        notes: String?
    ): Result<String> {
        var docPath = "users/$userId/codex_snippets"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().ifBlank { "Snippet $language" }.take(100)
            val cleanPrompt = prompt.trim().ifBlank { "Generazione Codex" }.take(1500)
            val cleanCode = code.trim().take(25000)
            require(cleanCode.isNotEmpty()) { "Il codice da salvare non può essere vuoto." }
            val docRef = db.collection("users").document(uid).collection("codex_snippets").document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "language" to language.trim().ifBlank { "Kotlin" }.take(40),
                "mode" to mode.name,
                "prompt" to cleanPrompt,
                "code" to cleanCode,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            notes?.trim()?.take(5000)?.takeIf { it.isNotEmpty() }?.let {
                payload["notes"] = it
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSnippet(userId: String, snippetId: String): Result<Unit> {
        val docPath = "users/$userId/codex_snippets/$snippetId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("codex_snippets").document(snippetId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---- AGENT MESSAGES ----

    fun observeMessages(userId: String): Flow<List<AgentMessage>> =
        observeCollection(userId, "messages", AgentMessage::class.java) { list ->
            list.sortedBy { it.createdAt ?: Timestamp(0, 0) }
        }

    suspend fun addMessage(
        userId: String,
        role: String,
        text: String,
        actionType: String? = null
    ): Result<String> {
        var docPath = "users/$userId/messages"
        return try {
            val uid = requireUserId(userId)
            val safeRole = if (role == "model") "model" else "user"
            val cleanText = text.trim().take(15000)
            require(cleanText.isNotEmpty()) { "Il messaggio non può essere vuoto." }
            val docRef = db.collection("users").document(uid).collection("messages").document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "role" to safeRole,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            actionType?.trim()?.take(40)?.takeIf { it.isNotEmpty() }?.let {
                payload["actionType"] = it
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearMessages(userId: String, messageIds: List<String>): Result<Unit> {
        val collectionPath = "users/$userId/messages"
        return try {
            val uid = requireUserId(userId)
            if (messageIds.isEmpty()) return Result.success(Unit)
            val col = db.collection("users").document(uid).collection("messages")
            messageIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id -> batch.delete(col.document(id)) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, collectionPath)
            Result.failure(e)
        }
    }

    private fun normalizeHex(raw: String, fallback: String): String {
        val trimmed = raw.trim()
        val withHash = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
        return if (Regex("^#[0-9A-Fa-f]{6}$").matches(withHash)) withHash.uppercase() else fallback
    }
}
