package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AgentMessage
import com.example.data.AiGameDraft
import com.example.data.AiTaskDraft
import com.example.data.BusinessTask
import com.example.data.CodexMode
import com.example.data.CodexSnippet
import com.example.data.ColcoreAiService
import com.example.data.ColcoreRepository
import com.example.data.GameTemplate
import com.example.data.GeneratedGame
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ColcoreViewModel"
private const val STOP_TIMEOUT_MILLIS = 5000L

sealed interface AgentGenerationState {
    data object Idle : AgentGenerationState
    data object Thinking : AgentGenerationState
    data class Streaming(val partialText: String) : AgentGenerationState
    data class Error(val message: String) : AgentGenerationState
}

sealed interface CodexGenerationState {
    data object Idle : CodexGenerationState
    data object Loading : CodexGenerationState
    data class Streaming(val output: String) : CodexGenerationState
    data class Success(val output: String, val codeBlock: String, val notes: String) : CodexGenerationState
    data class Error(val message: String) : CodexGenerationState
}

sealed interface TaskAiState {
    data object Idle : TaskAiState
    data object Generating : TaskAiState
    data class Preview(val drafts: List<AiTaskDraft>) : TaskAiState
    data class Error(val message: String) : TaskAiState
}

sealed interface GameAiState {
    data object Idle : GameAiState
    data object Generating : GameAiState
    data class Error(val message: String) : GameAiState
}

class ColcoreViewModel(
    private val repository: ColcoreRepository,
    private val aiService: ColcoreAiService,
    private val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<List<T>>.asUiState(label: String): StateFlow<UiState<List<T>>> =
        this.map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Errore durante il caricamento di $label."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val tasksState: StateFlow<UiState<List<BusinessTask>>> =
        repository.observeTasks(currentUserId).asUiState("task")

    val gamesState: StateFlow<UiState<List<GeneratedGame>>> =
        repository.observeGames(currentUserId).asUiState("giochi")

    val snippetsState: StateFlow<UiState<List<CodexSnippet>>> =
        repository.observeSnippets(currentUserId).asUiState("Codex")

    val messagesState: StateFlow<UiState<List<AgentMessage>>> =
        repository.observeMessages(currentUserId).asUiState("messaggi")

    private val _agentGenState = MutableStateFlow<AgentGenerationState>(AgentGenerationState.Idle)
    val agentGenState: StateFlow<AgentGenerationState> = _agentGenState.asStateFlow()

    private val _codexGenState = MutableStateFlow<CodexGenerationState>(CodexGenerationState.Idle)
    val codexGenState: StateFlow<CodexGenerationState> = _codexGenState.asStateFlow()

    private val _taskAiState = MutableStateFlow<TaskAiState>(TaskAiState.Idle)
    val taskAiState: StateFlow<TaskAiState> = _taskAiState.asStateFlow()

    private val _gameAiState = MutableStateFlow<GameAiState>(GameAiState.Idle)
    val gameAiState: StateFlow<GameAiState> = _gameAiState.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private fun notify(message: String) {
        _snackbarMessages.tryEmit(message)
    }

    // ---- AGENT CHAT ----

    fun sendAgentMessage(rawText: String, actionType: String = "CHAT") {
        val prompt = rawText.trim()
        if (prompt.isEmpty() || _agentGenState.value is AgentGenerationState.Thinking ||
            _agentGenState.value is AgentGenerationState.Streaming
        ) return

        val history = (messagesState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _agentGenState.value = AgentGenerationState.Thinking
            val userSave = repository.addMessage(currentUserId, "user", prompt, actionType)
            if (userSave.isFailure) {
                val msg = userSave.exceptionOrNull()?.message ?: "Impossibile inviare il messaggio."
                _agentGenState.value = AgentGenerationState.Error(msg)
                notify(msg)
                return@launch
            }
            try {
                val reply = aiService.streamAgentReply(history, prompt) { partial ->
                    _agentGenState.value = AgentGenerationState.Streaming(partial)
                }
                if (reply.isNotBlank()) {
                    repository.addMessage(currentUserId, "model", reply, actionType)
                    _agentGenState.value = AgentGenerationState.Idle
                } else {
                    _agentGenState.value = AgentGenerationState.Error("Colcore non ha restituito testo.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Agent reply timed out", e)
                _agentGenState.value = AgentGenerationState.Error(
                    "Tempo scaduto durante la risposta di Colcore. Riprova."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Agent reply failed", e)
                _agentGenState.value = AgentGenerationState.Error(
                    e.localizedMessage ?: "Errore durante la generazione AI."
                )
            }
        }
    }

    fun dismissAgentError() {
        if (_agentGenState.value is AgentGenerationState.Error) {
            _agentGenState.value = AgentGenerationState.Idle
        }
    }

    fun clearChatHistory() {
        val ids = (messagesState.value as? UiState.Success)?.data?.map { it.id }.orEmpty()
        viewModelScope.launch {
            val res = repository.clearMessages(currentUserId, ids)
            if (res.isSuccess) {
                notify("Conversazione svuotata.")
            } else {
                notify(res.exceptionOrNull()?.message ?: "Impossibile svuotare la chat.")
            }
        }
    }

    // ---- TASKS ----

    fun createTask(
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        category: String,
        assignee: String?,
        dueDate: String?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.addTask(
                currentUserId, title, description, status, priority, category, assignee, dueDate
            )
            if (res.isSuccess) {
                notify("Task creato.")
                onDone()
            } else {
                notify(res.exceptionOrNull()?.message ?: "Errore nel salvataggio del task.")
            }
        }
    }

    fun updateTask(
        taskId: String,
        title: String,
        description: String,
        status: TaskStatus,
        priority: TaskPriority,
        category: String,
        assignee: String?,
        dueDate: String?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.updateTask(
                currentUserId, taskId, title, description, status, priority, category, assignee, dueDate
            )
            if (res.isSuccess) {
                notify("Task aggiornato.")
                onDone()
            } else {
                notify(res.exceptionOrNull()?.message ?: "Errore nell'aggiornamento del task.")
            }
        }
    }

    fun toggleTaskDone(task: BusinessTask) {
        val next = if (TaskStatus.fromRaw(task.status) == TaskStatus.DONE) {
            TaskStatus.TODO
        } else {
            TaskStatus.DONE
        }
        viewModelScope.launch {
            val res = repository.updateTaskStatus(currentUserId, task.id, next)
            if (res.isFailure) {
                notify(res.exceptionOrNull()?.message ?: "Errore aggiornamento stato.")
            }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            val res = repository.deleteTask(currentUserId, taskId)
            if (res.isSuccess) notify("Task eliminato.")
            else notify(res.exceptionOrNull()?.message ?: "Errore nell'eliminazione.")
        }
    }

    fun generateTasksWithAi(goal: String) {
        val trimmed = goal.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _taskAiState.value = TaskAiState.Generating
            try {
                val drafts = aiService.generateTasksFromGoal(trimmed)
                if (drafts.isEmpty()) {
                    _taskAiState.value = TaskAiState.Error("Nessun task generato. Prova a essere più specifico.")
                } else {
                    _taskAiState.value = TaskAiState.Preview(drafts)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Task generation timed out", e)
                _taskAiState.value = TaskAiState.Error("Tempo scaduto. Riprova.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Task generation failed", e)
                _taskAiState.value = TaskAiState.Error(
                    e.localizedMessage ?: "Errore nella generazione dei task."
                )
            }
        }
    }

    fun saveGeneratedTasks(drafts: List<AiTaskDraft>, onDone: () -> Unit) {
        viewModelScope.launch {
            var savedCount = 0
            drafts.forEach { d ->
                val res = repository.addTask(
                    userId = currentUserId,
                    title = d.title,
                    description = d.description,
                    status = TaskStatus.TODO,
                    priority = d.priority,
                    category = d.category,
                    assignee = d.assignee,
                    dueDate = d.dueDate
                )
                if (res.isSuccess) savedCount++
            }
            _taskAiState.value = TaskAiState.Idle
            if (savedCount > 0) {
                notify("$savedCount task aggiunti da Colcore.")
                onDone()
            } else {
                notify("Impossibile salvare i task generati.")
            }
        }
    }

    fun resetTaskAiState() {
        _taskAiState.value = TaskAiState.Idle
    }

    // ---- GAMES ----

    fun generateGameWithAi(
        idea: String,
        preferredTemplate: GameTemplate?,
        onCreated: (String) -> Unit
    ) {
        val trimmed = idea.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _gameAiState.value = GameAiState.Generating
            try {
                val draft: AiGameDraft = aiService.generateGameSpec(trimmed, preferredTemplate)
                val res = repository.addGame(currentUserId, draft)
                if (res.isSuccess) {
                    _gameAiState.value = GameAiState.Idle
                    notify("Gioco \"${draft.title}\" creato!")
                    onCreated(res.getOrThrow())
                } else {
                    _gameAiState.value = GameAiState.Error(
                        res.exceptionOrNull()?.message ?: "Impossibile salvare il gioco."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Game generation timed out", e)
                _gameAiState.value = GameAiState.Error("Tempo scaduto nella creazione del gioco.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Game generation failed", e)
                _gameAiState.value = GameAiState.Error(
                    e.localizedMessage ?: "Errore nella creazione del gioco."
                )
            }
        }
    }

    fun resetGameAiState() {
        _gameAiState.value = GameAiState.Idle
    }

    fun recordHighScore(game: GeneratedGame, score: Int) {
        val scoreLong = score.toLong()
        if (scoreLong <= game.highScore) return
        viewModelScope.launch {
            val res = repository.recordGameHighScore(currentUserId, game.id, game.highScore, scoreLong)
            if (res.getOrNull() == true) {
                notify("Nuovo record su ${game.title}: $score!")
            }
        }
    }

    fun deleteGame(gameId: String) {
        viewModelScope.launch {
            val res = repository.deleteGame(currentUserId, gameId)
            if (res.isSuccess) notify("Gioco eliminato.")
            else notify(res.exceptionOrNull()?.message ?: "Errore eliminazione gioco.")
        }
    }

    // ---- CODEX ----

    fun runCodex(
        language: String,
        mode: CodexMode,
        prompt: String,
        inputCode: String
    ) {
        val trimmedPrompt = prompt.trim()
        if (trimmedPrompt.isEmpty() && inputCode.isBlank()) {
            notify("Inserisci una richiesta o del codice.")
            return
        }
        viewModelScope.launch {
            _codexGenState.value = CodexGenerationState.Loading
            try {
                val output = aiService.streamCodex(
                    language = language,
                    mode = mode,
                    prompt = trimmedPrompt.ifBlank { "Analizza questo codice." },
                    inputCode = inputCode
                ) { partial ->
                    _codexGenState.value = CodexGenerationState.Streaming(partial)
                }
                if (output.isBlank()) {
                    _codexGenState.value = CodexGenerationState.Error("Codex non ha prodotto output.")
                } else {
                    val (code, notes) = extractCodeAndNotes(output)
                    _codexGenState.value = CodexGenerationState.Success(output, code, notes)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Codex generation timed out", e)
                _codexGenState.value = CodexGenerationState.Error("Tempo scaduto. Riprova.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Codex generation failed", e)
                _codexGenState.value = CodexGenerationState.Error(
                    e.localizedMessage ?: "Errore Codex."
                )
            }
        }
    }

    fun saveCodexSnippet(
        title: String,
        language: String,
        mode: CodexMode,
        prompt: String,
        code: String,
        notes: String?
    ) {
        viewModelScope.launch {
            val res = repository.saveSnippet(
                currentUserId, title, language, mode, prompt, code, notes
            )
            if (res.isSuccess) notify("Snippet salvato in Libreria Codex.")
            else notify(res.exceptionOrNull()?.message ?: "Impossibile salvare lo snippet.")
        }
    }

    fun deleteCodexSnippet(snippetId: String) {
        viewModelScope.launch {
            val res = repository.deleteSnippet(currentUserId, snippetId)
            if (res.isSuccess) notify("Snippet eliminato.")
            else notify(res.exceptionOrNull()?.message ?: "Errore eliminazione snippet.")
        }
    }

    private fun extractCodeAndNotes(markdown: String): Pair<String, String> {
        val fenceRegex = Regex("```[a-zA-Z0-9#+\\-_]*\\s*\\n([\\s\\S]*?)```")
        val match = fenceRegex.find(markdown)
        return if (match != null) {
            val code = match.groupValues[1].trim()
            val notes = markdown.replace(match.value, "").trim()
            code to notes
        } else {
            markdown.trim() to ""
        }
    }
}
