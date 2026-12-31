package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class TaskStatus(val label: String) {
    TODO("Da fare"),
    IN_PROGRESS("In corso"),
    DONE("Completato");

    companion object {
        fun fromRaw(raw: String): TaskStatus =
            entries.firstOrNull { it.name == raw } ?: TODO
    }
}

enum class TaskPriority(val label: String) {
    LOW("Bassa"),
    MEDIUM("Media"),
    HIGH("Alta"),
    CRITICAL("Critica");

    companion object {
        fun fromRaw(raw: String): TaskPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class GameTemplate(val label: String, val subtitle: String) {
    TAP_BLITZ("Riflessi Neon", "Colpisci i nodi energetici a ritmo"),
    DODGE_RUNNER("Corsa Orbitale", "Schiva gli ostacoli e raccogli nuclei"),
    MEMORY_MATRIX("Memoria Quanti", "Replica le sequenze luminose");

    companion object {
        fun fromRaw(raw: String): GameTemplate =
            entries.firstOrNull { it.name == raw } ?: TAP_BLITZ
    }
}

enum class GameDifficulty(val label: String) {
    EASY("Facile"),
    MEDIUM("Media"),
    HARD("Difficile");

    companion object {
        fun fromRaw(raw: String): GameDifficulty =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class CodexMode(val label: String) {
    GENERATE("Genera"),
    EXPLAIN("Spiega"),
    OPTIMIZE("Ottimizza"),
    DEBUG("Debug");

    companion object {
        fun fromRaw(raw: String): CodexMode =
            entries.firstOrNull { it.name == raw } ?: GENERATE
    }
}

@Keep
@IgnoreExtraProperties
data class BusinessTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val status: String = TaskStatus.TODO.name,
    val priority: String = TaskPriority.MEDIUM.name,
    val category: String = "Strategia",
    val assignee: String? = null,
    val dueDate: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GeneratedGame(
    @DocumentId val id: String = "",
    val title: String = "",
    val genre: String = "Arcade",
    val template: String = GameTemplate.TAP_BLITZ.name,
    val pitch: String = "",
    val rules: String = "",
    val difficulty: String = GameDifficulty.MEDIUM.name,
    val speedLevel: Long = 3L,
    val targetScore: Long = 100L,
    val highScore: Long = 0L,
    val primaryHex: String = "#22D3EE",
    val accentHex: String = "#818CF8",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CodexSnippet(
    @DocumentId val id: String = "",
    val title: String = "",
    val language: String = "Kotlin",
    val mode: String = CodexMode.GENERATE.name,
    val prompt: String = "",
    val code: String = "",
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AgentMessage(
    @DocumentId val id: String = "",
    val role: String = "user",
    val text: String = "",
    val actionType: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AiTaskDraft(
    val title: String,
    val description: String,
    val priority: TaskPriority,
    val category: String,
    val assignee: String?,
    val dueDate: String?
)

data class AiGameDraft(
    val title: String,
    val genre: String,
    val template: GameTemplate,
    val pitch: String,
    val rules: String,
    val difficulty: GameDifficulty,
    val speedLevel: Int,
    val targetScore: Int,
    val primaryHex: String,
    val accentHex: String
)

val DEFAULT_TASK_CATEGORIES = listOf(
    "Strategia",
    "Prodotto",
    "Sviluppo",
    "Marketing",
    "Vendite",
    "Operazioni",
    "HR",
    "Finanza"
)

val CODEX_LANGUAGES = listOf(
    "Kotlin",
    "Python",
    "TypeScript",
    "SQL",
    "Compose",
    "HTML/JS",
    "C#",
    "Bash"
)
