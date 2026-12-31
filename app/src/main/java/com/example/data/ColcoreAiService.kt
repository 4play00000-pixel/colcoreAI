package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "ColcoreAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val AGENT_SYSTEM_PROMPT =
    "Sei Colcore, un agente AI aziendale d'élite, game designer creativo e ingegnere software senior. " +
        "Rispondi sempre in italiano chiaro, moderno, pratico e orientato all'azione. " +
        "Aiuti l'utente a gestire task aziendali, pianificare sprint, ideare giochi interattivi e scrivere o ottimizzare codice. " +
        "Usa elenchi puntati essenziali e passaggi concreti quando utili. " +
        "Mantieni le risposte ben strutturate e facili da leggere su smartphone."

private const val CODEX_SYSTEM_PROMPT =
    "Sei Colcore Codex, un assistente di programmazione esperto. " +
        "Rispondi in italiano per eventuali spiegazioni, fornendo codice pulito, moderno, sicuro e pronto all'uso. " +
        "Quando generi, ottimizzi o correggi codice, racchiudi il codice sorgente principale dentro un singolo blocco markdown con il linguaggio appropriato, seguito opzionalmente da brevi note tecniche."

class ColcoreAiService {

    private val tasksSchema = Schema.obj(
        properties = mapOf(
            "tasks" to Schema.array(
                description = "Elenco di task aziendali concreti e prioritari (tra 3 e 5 elementi).",
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Titolo sintetico del task (max 80 caratteri)."),
                        "description" to Schema.string(description = "Descrizione operativa dettagliata e deliverable."),
                        "priority" to Schema.enumeration(
                            values = listOf("LOW", "MEDIUM", "HIGH", "CRITICAL"),
                            description = "Livello di priorità."
                        ),
                        "category" to Schema.string(description = "Area aziendale: Strategia, Prodotto, Sviluppo, Marketing, Vendite, Operazioni, HR o Finanza."),
                        "assignee" to Schema.string(description = "Ruolo o team consigliato (es. Team Prodotto).", nullable = true),
                        "dueDate" to Schema.string(description = "Scadenza relativa (es. +3 giorni, Fine Sprint).", nullable = true)
                    ),
                    optionalProperties = listOf("assignee", "dueDate")
                )
            )
        )
    )

    private val gameSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Titolo originale del gioco (max 60 caratteri)."),
            "genre" to Schema.string(description = "Genere sintetico (es. Arcade, Riflessi, Puzzle, Sci-Fi)."),
            "template" to Schema.enumeration(
                values = listOf("TAP_BLITZ", "DODGE_RUNNER", "MEMORY_MATRIX"),
                description = "Motore giocabile: TAP_BLITZ per riflessi/tap su bersagli, DODGE_RUNNER per schivare ostacoli con swipe, MEMORY_MATRIX per memoria di sequenze luminose."
            ),
            "pitch" to Schema.string(description = "Presentazione accattivante del gioco in italiano (max 300 caratteri)."),
            "rules" to Schema.string(description = "Regole chiare e consigli strategici in italiano."),
            "difficulty" to Schema.enumeration(
                values = listOf("EASY", "MEDIUM", "HARD"),
                description = "Livello di difficoltà iniziale."
            ),
            "speedLevel" to Schema.integer(description = "Velocità da 1 (lento) a 5 (veloce)."),
            "targetScore" to Schema.integer(description = "Punteggio obiettivo tra 50 e 1000."),
            "primaryHex" to Schema.string(description = "Colore primario esadecimale vivace #RRGGBB (es. #22D3EE)."),
            "accentHex" to Schema.string(description = "Colore secondario esadecimale vivace #RRGGBB (es. #A78BFA).")
        )
    )

    private fun buildTextModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstructionText: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemInstructionText) }
    )

    private fun buildJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val primaryAgentModel by lazy {
        buildTextModel(PRIMARY_MODEL, ThinkingLevel.LOW, AGENT_SYSTEM_PROMPT)
    }

    private val fallbackAgentModel by lazy {
        buildTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, AGENT_SYSTEM_PROMPT)
    }

    private val primaryCodexModel by lazy {
        buildTextModel(PRIMARY_MODEL, ThinkingLevel.LOW, CODEX_SYSTEM_PROMPT)
    }

    private val fallbackCodexModel by lazy {
        buildTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, CODEX_SYSTEM_PROMPT)
    }

    private val primaryTasksModel by lazy {
        buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, tasksSchema, 4096)
    }

    private val fallbackTasksModel by lazy {
        buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, tasksSchema, 4096)
    }

    private val primaryGameModel by lazy {
        buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, gameSchema, 4096)
    }

    private val fallbackGameModel by lazy {
        buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, gameSchema, 4096)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamAgentReply(
        historyMessages: List<AgentMessage>,
        userPrompt: String,
        onChunk: (String) -> Unit
    ): String {
        val history: List<Content> = historyMessages.takeLast(14).map { msg ->
            content(role = if (msg.role == "model") "model" else "user") {
                text(msg.text)
            }
        }
        return runWithFallback(primaryAgentModel, fallbackAgentModel) { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun streamCodex(
        language: String,
        mode: CodexMode,
        prompt: String,
        inputCode: String,
        onChunk: (String) -> Unit
    ): String {
        val actionVerb = when (mode) {
            CodexMode.GENERATE -> "Genera codice $language pulito e production-ready"
            CodexMode.EXPLAIN -> "Spiega chiaramente passo dopo passo il seguente codice $language"
            CodexMode.OPTIMIZE -> "Ottimizza prestazioni, leggibilità e sicurezza del seguente codice $language"
            CodexMode.DEBUG -> "Individua e correggi bug, edge case o rischi nel seguente codice $language"
        }
        val composedPrompt = buildString {
            appendLine(actionVerb)
            appendLine("Richiesta: $prompt")
            if (inputCode.isNotBlank()) {
                appendLine()
                appendLine("Codice sorgente di partenza:")
                appendLine(inputCode)
            }
        }
        return runWithFallback(primaryCodexModel, fallbackCodexModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(composedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateTasksFromGoal(goal: String): List<AiTaskDraft> {
        val prompt = """
            Analizza questo obiettivo aziendale e scomponilo in 4 task operativi concreti, misurabili e prioritari in lingua italiana:
            "$goal"
        """.trimIndent()
        val jsonString = runWithFallback(primaryTasksModel, fallbackTasksModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonString.isBlank()) {
            throw IllegalStateException("Il modello ha restituito una risposta vuota.")
        }
        val root = JSONObject(jsonString)
        val array = root.getJSONArray("tasks")
        val results = mutableListOf<AiTaskDraft>()
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            val title = item.optString("title", "").trim()
            if (title.isNotEmpty()) {
                results.add(
                    AiTaskDraft(
                        title = title.take(120),
                        description = item.optString("description", "").trim().take(1000),
                        priority = TaskPriority.fromRaw(item.optString("priority", "MEDIUM")),
                        category = item.optString("category", "Strategia").trim().ifBlank { "Strategia" }.take(50),
                        assignee = item.optString("assignee", "").takeIf { it.isNotBlank() && it != "null" }?.take(80),
                        dueDate = item.optString("dueDate", "").takeIf { it.isNotBlank() && it != "null" }?.take(40)
                    )
                )
            }
        }
        return results
    }

    suspend fun generateGameSpec(idea: String, preferredTemplate: GameTemplate?): AiGameDraft {
        val templateHint = preferredTemplate?.let {
            "Usa obbligatoriamente il template motore: ${it.name}."
        } ?: "Scegli il template motore più adatto tra TAP_BLITZ, DODGE_RUNNER e MEMORY_MATRIX."

        val prompt = """
            Crea la specifica completa in italiano per un mini-gioco interattivo arcade moderno basato su questa idea:
            "$idea"
            $templateHint
            Scegli colori hex luminosi adatti a un tema dark (es. #22D3EE, #A78BFA, #34D399, #F59E0B, #FB7185).
        """.trimIndent()

        val jsonString = runWithFallback(primaryGameModel, fallbackGameModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonString.isBlank()) {
            throw IllegalStateException("Il modello ha restituito una specifica di gioco vuota.")
        }
        val obj = JSONObject(jsonString)
        val rawTemplate = preferredTemplate?.name ?: obj.optString("template", GameTemplate.TAP_BLITZ.name)
        val hexRegex = Regex("^#[0-9A-Fa-f]{6}$")
        val rawPrimary = obj.optString("primaryHex", "#22D3EE").trim()
        val rawAccent = obj.optString("accentHex", "#818CF8").trim()
        return AiGameDraft(
            title = obj.optString("title", "Colcore Arcade").trim().ifBlank { "Colcore Arcade" }.take(80),
            genre = obj.optString("genre", "Arcade").trim().ifBlank { "Arcade" }.take(40),
            template = GameTemplate.fromRaw(rawTemplate),
            pitch = obj.optString("pitch", "Un mini-gioco generato da Colcore.").trim().take(600),
            rules = obj.optString("rules", "Accumula punti prima che finisca il tempo.").trim().take(1500),
            difficulty = GameDifficulty.fromRaw(obj.optString("difficulty", "MEDIUM")),
            speedLevel = obj.optInt("speedLevel", 3).coerceIn(1, 5),
            targetScore = obj.optInt("targetScore", 120).coerceIn(10, 5000),
            primaryHex = if (hexRegex.matches(rawPrimary)) rawPrimary.uppercase() else "#22D3EE",
            accentHex = if (hexRegex.matches(rawAccent)) rawAccent.uppercase() else "#818CF8"
        )
    }
}
