package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CODEX_LANGUAGES
import com.example.data.CodexMode
import com.example.data.CodexSnippet
import com.example.data.UiState
import com.example.ui.ScreenTopBar
import com.example.ui.components.AccentChip
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.theme.CodeBorder
import com.example.ui.theme.CodeSurface
import com.example.ui.theme.CodeText
import com.example.ui.theme.ColcoreCodeStyle
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldSpark
import com.example.ui.theme.IndigoBeam
import com.example.viewmodel.CodexGenerationState
import com.example.viewmodel.ColcoreViewModel
import com.google.firebase.auth.FirebaseUser

@Composable
fun CodexScreen(
    viewModel: ColcoreViewModel,
    user: FirebaseUser,
    onOpenProfile: () -> Unit
) {
    val context = LocalContext.current
    val codexGenState by viewModel.codexGenState.collectAsStateWithLifecycle()
    val snippetsState by viewModel.snippetsState.collectAsStateWithLifecycle()

    var activeSection by rememberSaveable { mutableIntStateOf(0) } // 0 = Studio, 1 = Libreria
    var selectedLanguage by rememberSaveable { mutableStateOf(CODEX_LANGUAGES.first()) }
    var selectedMode by rememberSaveable { mutableStateOf(CodexMode.GENERATE) }
    var promptText by rememberSaveable { mutableStateOf("") }
    var inputCode by rememberSaveable { mutableStateOf("") }
    var showSaveDialog by remember { mutableStateOf(false) }
    var snippetToDelete by remember { mutableStateOf<CodexSnippet?>(null) }
    var snippetToView by remember { mutableStateOf<CodexSnippet?>(null) }

    val snippets = (snippetsState as? UiState.Success)?.data.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "Codex",
            subtitle = "Studio di programmazione AI e libreria snippet",
            user = user,
            onOpenProfile = onOpenProfile
        )

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            SegmentedButton(
                selected = activeSection == 0,
                onClick = { activeSection = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
                modifier = Modifier.testTag("codex_tab_studio")
            ) {
                Text("Studio")
            }
            SegmentedButton(
                selected = activeSection == 1,
                onClick = { activeSection = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
                modifier = Modifier.testTag("codex_tab_library")
            ) {
                Text("Libreria (${snippets.size})")
            }
        }

        if (activeSection == 0) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Linguaggio", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CODEX_LANGUAGES.forEach { lang ->
                        FilterChip(
                            selected = selectedLanguage == lang,
                            onClick = { selectedLanguage = lang },
                            label = { Text(lang) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                Text("Modalità", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CodexMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.secondary
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = promptText,
                    onValueChange = { if (it.length <= 1500) promptText = it },
                    label = { Text("Cosa vuoi creare o analizzare?") },
                    placeholder = { Text("Es. Parser JSON sicuro con gestione errori...") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("codex_prompt_input")
                )

                if (selectedMode != CodexMode.GENERATE || inputCode.isNotBlank()) {
                    OutlinedTextField(
                        value = inputCode,
                        onValueChange = { inputCode = it },
                        label = { Text("Codice sorgente ($selectedLanguage)") },
                        textStyle = ColcoreCodeStyle,
                        minLines = 4,
                        maxLines = 10,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                val isRunning = codexGenState is CodexGenerationState.Loading ||
                    codexGenState is CodexGenerationState.Streaming

                Button(
                    onClick = {
                        viewModel.runCodex(selectedLanguage, selectedMode, promptText, inputCode)
                    },
                    enabled = !isRunning && (promptText.isNotBlank() || inputCode.isNotBlank()),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldSpark,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    ),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("run_codex_button")
                ) {
                    if (isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onTertiary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Codex in esecuzione...")
                    } else {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Esegui ${selectedMode.label}", fontWeight = FontWeight.Bold)
                    }
                }

                when (val state = codexGenState) {
                    is CodexGenerationState.Idle -> {}
                    is CodexGenerationState.Loading -> {
                        Surface(
                            color = CodeSurface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, CodeBorder, RoundedCornerShape(16.dp))
                                .padding(20.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = CyanPulse, strokeWidth = 2.dp)
                                Spacer(Modifier.width(12.dp))
                                Text("Preparazione risposta $selectedLanguage...", style = ColcoreCodeStyle, color = CodeText)
                            }
                        }
                    }

                    is CodexGenerationState.Streaming -> {
                        CodexOutputBlock(
                            language = selectedLanguage,
                            code = state.output,
                            notes = "",
                            isStreaming = true,
                            onCopy = {},
                            onShare = {},
                            onSave = null
                        )
                    }

                    is CodexGenerationState.Success -> {
                        CodexOutputBlock(
                            language = selectedLanguage,
                            code = state.codeBlock,
                            notes = state.notes,
                            isStreaming = false,
                            onCopy = {
                                copyToClipboard(context, state.codeBlock)
                            },
                            onShare = {
                                shareText(context, "Snippet $selectedLanguage (Colcore Codex)", state.codeBlock)
                            },
                            onSave = { showSaveDialog = true }
                        )
                    }

                    is CodexGenerationState.Error -> {
                        ErrorBanner(message = state.message, onDismiss = {})
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                when (snippetsState) {
                    is UiState.Loading -> item {
                        Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    is UiState.Error -> item {
                        ErrorBanner(message = (snippetsState as UiState.Error).message, onDismiss = {})
                    }

                    is UiState.Success -> {
                        if (snippets.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.Code,
                                    title = "Libreria Codex vuota",
                                    subtitle = "Genera o ottimizza codice nello Studio e salvalo qui per ritrovarlo ovunque.",
                                    actionLabel = "Apri Studio",
                                    onAction = { activeSection = 0 }
                                )
                            }
                        } else {
                            items(items = snippets, key = { it.id }) { snippet ->
                                Surface(
                                    onClick = { snippetToView = snippet },
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(snippet.title, style = MaterialTheme.typography.titleMedium)
                                                Spacer(Modifier.height(4.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    AccentChip(snippet.language, CyanPulse)
                                                    AccentChip(CodexMode.fromRaw(snippet.mode).label, IndigoBeam)
                                                }
                                            }
                                            IconButton(onClick = { copyToClipboard(context, snippet.code) }) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.action_copy), modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { snippetToDelete = snippet }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete_item), modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(CodeSurface)
                                                .padding(10.dp)
                                        ) {
                                            Text(
                                                text = snippet.code.lines().take(4).joinToString("\n"),
                                                style = ColcoreCodeStyle,
                                                color = CodeText,
                                                maxLines = 4
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog && codexGenState is CodexGenerationState.Success) {
        val success = codexGenState as CodexGenerationState.Success
        var title by remember { mutableStateOf(promptText.take(48).ifBlank { "Snippet $selectedLanguage" }) }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Salva in Libreria Codex") },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 100) title = it },
                    label = { Text("Titolo dello snippet") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveCodexSnippet(
                            title = title,
                            language = selectedLanguage,
                            mode = selectedMode,
                            prompt = promptText.ifBlank { "Generazione Codex" },
                            code = success.codeBlock,
                            notes = success.notes.ifBlank { null }
                        )
                        showSaveDialog = false
                    },
                    enabled = title.isNotBlank()
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    snippetToView?.let { snip ->
        AlertDialog(
            onDismissRequest = { snippetToView = null },
            title = { Text(snip.title) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CodeSurface)
                            .border(1.dp, CodeBorder, RoundedCornerShape(12.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        Text(snip.code, style = ColcoreCodeStyle, color = CodeText)
                    }
                    if (!snip.notes.isNullOrBlank()) {
                        Text(snip.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { copyToClipboard(context, snip.code) }) {
                    Text(stringResource(R.string.action_copy))
                }
            },
            dismissButton = {
                TextButton(onClick = { snippetToView = null }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    snippetToDelete?.let { snip ->
        AlertDialog(
            onDismissRequest = { snippetToDelete = null },
            title = { Text("Eliminare lo snippet?") },
            text = { Text("Vuoi eliminare \"${snip.title}\" dalla Libreria Codex?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCodexSnippet(snip.id)
                    snippetToDelete = null
                }) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { snippetToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun CodexOutputBlock(
    language: String,
    code: String,
    notes: String,
    isStreaming: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSave: (() -> Unit)?
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = CodeSurface,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CodeBorder, RoundedCornerShape(16.dp))
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isStreaming) "$language • streaming..." else language,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPulse
                    )
                    if (!isStreaming) {
                        Row {
                            IconButton(onClick = onCopy) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.action_copy), tint = CodeText, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = onShare) {
                                Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.action_share), tint = CodeText, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(14.dp)
                ) {
                    Text(
                        text = code,
                        style = ColcoreCodeStyle,
                        color = CodeText
                    )
                }
            }
        }
        if (onSave != null && !isStreaming) {
            OutlinedButton(
                onClick = onSave,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("save_snippet_button")
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Salva in Libreria Codex")
            }
        }
        if (notes.isNotBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Text(notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Colcore Codex", text))
    Toast.makeText(context, "Codice copiato negli appunti", Toast.LENGTH_SHORT).show()
}

private fun shareText(context: Context, subject: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Condividi snippet"))
}
