package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AgentMessage
import com.example.data.UiState
import com.example.ui.ColcoreDestination
import com.example.ui.ScreenTopBar
import com.example.ui.components.ColcoreAvatar
import com.example.ui.components.ErrorBanner
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldSpark
import com.example.ui.theme.IndigoBeam
import com.example.viewmodel.AgentGenerationState
import com.example.viewmodel.ColcoreViewModel
import com.google.firebase.auth.FirebaseUser

private data class QuickPrompt(val label: String, val prompt: String, val actionType: String)

private val QUICK_PROMPTS = listOf(
    QuickPrompt(
        label = "Piano Sprint",
        prompt = "Crea un piano operativo di sprint di 2 settimane per lanciare una nuova funzionalità aziendale.",
        actionType = "TASK"
    ),
    QuickPrompt(
        label = "Priorità Q1",
        prompt = "Aiutami a definire priorità e KPI chiave per il team prodotto del trimestre.",
        actionType = "TASK"
    ),
    QuickPrompt(
        label = "Idea Gioco",
        prompt = "Proponimi 3 concept originali di mini-giochi arcade sci-fi da realizzare nel Game Studio.",
        actionType = "GAME"
    ),
    QuickPrompt(
        label = "Snippet API",
        prompt = "Scrivi una funzione Kotlin pulita per gestire retry con backoff esponenziale su chiamate di rete.",
        actionType = "CODEX"
    )
)

@Composable
fun AgentScreen(
    viewModel: ColcoreViewModel,
    user: FirebaseUser,
    onOpenProfile: () -> Unit,
    onNavigate: (ColcoreDestination) -> Unit
) {
    val context = LocalContext.current
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val genState by viewModel.agentGenState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val gamesState by viewModel.gamesState.collectAsStateWithLifecycle()
    val snippetsState by viewModel.snippetsState.collectAsStateWithLifecycle()

    var inputText by rememberSaveable { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val listState = rememberLazyListState()
    val isBusy = genState is AgentGenerationState.Thinking || genState is AgentGenerationState.Streaming

    LaunchedEffect(messages.size, genState) {
        val targetIndex = messages.size + if (isBusy) 1 else 0
        if (targetIndex > 0) {
            listState.animateScrollToItem(targetIndex)
        }
    }

    val openTasksCount = (tasksState as? UiState.Success)?.data?.count { it.status != "DONE" } ?: 0
    val gamesCount = (gamesState as? UiState.Success)?.data?.size ?: 0
    val snippetsCount = (snippetsState as? UiState.Success)?.data?.size ?: 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "Colcore",
            subtitle = "Agente AI aziendale, Game Studio e Codex",
            user = user,
            onOpenProfile = onOpenProfile,
            leadingContent = { ColcoreAvatar(size = 40.dp) },
            trailingAction = {
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.testTag("clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = stringResource(R.string.cd_clear_chat),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        )

        if (genState is AgentGenerationState.Error) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                ErrorBanner(
                    message = (genState as AgentGenerationState.Error).message,
                    onDismiss = { viewModel.dismissAgentError() }
                )
            }
        }

        if (messagesState is UiState.Error) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                ErrorBanner(
                    message = (messagesState as UiState.Error).message,
                    onDismiss = {}
                )
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty() && !isBusy) {
                item {
                    AgentWelcomeHub(
                        userName = user.displayName?.substringBefore(" ").orEmpty(),
                        openTasksCount = openTasksCount,
                        gamesCount = gamesCount,
                        snippetsCount = snippetsCount,
                        onNavigate = onNavigate,
                        onQuickPrompt = { qp ->
                            viewModel.sendAgentMessage(qp.prompt, qp.actionType)
                        }
                    )
                }
            } else {
                items(items = messages, key = { it.id.ifBlank { it.hashCode().toString() } }) { msg ->
                    ChatBubble(
                        message = msg,
                        onCopy = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Colcore", msg.text))
                            Toast.makeText(context, "Risposta copiata", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            if (genState is AgentGenerationState.Thinking) {
                item(key = "thinking_bubble") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Colcore sta elaborando...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (genState is AgentGenerationState.Streaming) {
                val partial = (genState as AgentGenerationState.Streaming).partialText
                item(key = "streaming_bubble") {
                    ChatBubble(
                        message = AgentMessage(role = "model", text = partial),
                        onCopy = null,
                        isStreaming = true
                    )
                }
            }
        }

        // Quick chips strip
        if (messages.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QUICK_PROMPTS.forEach { qp ->
                    Surface(
                        onClick = {
                            if (!isBusy) viewModel.sendAgentMessage(qp.prompt, qp.actionType)
                        },
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(50)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = qp.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Message composer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            "Chiedi a Colcore di task, giochi o codice...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("agent_message_input")
                )
                Spacer(Modifier.width(10.dp))
                Surface(
                    onClick = {
                        if (!isBusy && inputText.isNotBlank()) {
                            val toSend = inputText
                            inputText = ""
                            viewModel.sendAgentMessage(toSend)
                        }
                    },
                    enabled = !isBusy && inputText.isNotBlank(),
                    color = if (!isBusy && inputText.isNotBlank()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("send_message_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.cd_send_message),
                            tint = if (!isBusy && inputText.isNotBlank()) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Svuotare la conversazione?") },
            text = { Text("I messaggi salvati con Colcore verranno rimossi definitivamente.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        viewModel.clearChatHistory()
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun AgentWelcomeHub(
    userName: String,
    openTasksCount: Int,
    gamesCount: Int,
    snippetsCount: Int,
    onNavigate: (ColcoreDestination) -> Unit,
    onQuickPrompt: (QuickPrompt) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero command card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            CyanPulse.copy(alpha = 0.18f),
                            IndigoBeam.copy(alpha = 0.16f),
                            MaterialTheme.colorScheme.surfaceContainer
                        )
                    )
                )
                .border(
                    1.dp,
                    Brush.linearGradient(listOf(CyanPulse.copy(alpha = 0.5f), IndigoBeam.copy(alpha = 0.35f))),
                    MaterialTheme.shapes.large
                )
                .padding(20.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ColcoreAvatar(size = 48.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (userName.isNotBlank()) "Ciao, $userName" else "Benvenuto in Colcore",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Centro di comando AI attivo",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyanPulse
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Gestisco i tuoi task aziendali, genero mini-giochi giocabili e ti affianco nel codice con Codex.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Workspace module overview cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HubStatCard(
                icon = Icons.Rounded.TaskAlt,
                value = openTasksCount.toString(),
                label = "Task aperti",
                accent = CyanPulse,
                onClick = { onNavigate(ColcoreDestination.TASKS) },
                modifier = Modifier.weight(1f)
            )
            HubStatCard(
                icon = Icons.Rounded.SportsEsports,
                value = gamesCount.toString(),
                label = "Giochi",
                accent = IndigoBeam,
                onClick = { onNavigate(ColcoreDestination.GAMES) },
                modifier = Modifier.weight(1f)
            )
            HubStatCard(
                icon = Icons.Rounded.Code,
                value = snippetsCount.toString(),
                label = "Codex",
                accent = EmeraldSpark,
                onClick = { onNavigate(ColcoreDestination.CODEX) },
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = "Azioni rapide con Colcore",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 4.dp)
        )

        QUICK_PROMPTS.forEach { qp ->
            Surface(
                onClick = { onQuickPrompt(qp) },
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (qp.actionType) {
                                "TASK" -> Icons.Rounded.TaskAlt
                                "GAME" -> Icons.Rounded.SportsEsports
                                "CODEX" -> Icons.Rounded.Code
                                else -> Icons.Rounded.AutoAwesome
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = qp.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = qp.prompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HubStatCard(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ChatBubble(
    message: AgentMessage,
    onCopy: (() -> Unit)?,
    isStreaming: Boolean = false
) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isUser) {
            ColcoreAvatar(size = 30.dp, modifier = Modifier.padding(top = 2.dp))
            Spacer(Modifier.width(8.dp))
        }
        Column(
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Surface(
                color = if (isUser) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                shape = RoundedCornerShape(
                    topStart = if (isUser) 18.dp else 6.dp,
                    topEnd = if (isUser) 6.dp else 18.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 18.dp
                ),
                modifier = Modifier.border(
                    width = 1.dp,
                    color = if (isUser) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    shape = RoundedCornerShape(
                        topStart = if (isUser) 18.dp else 6.dp,
                        topEnd = if (isUser) 6.dp else 18.dp,
                        bottomStart = 18.dp,
                        bottomEnd = 18.dp
                    )
                )
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isUser) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    if (isStreaming) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "In generazione...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            if (!isUser && onCopy != null && !isStreaming) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onCopy)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.action_copy),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_copy),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
