package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GameDifficulty
import com.example.data.GameTemplate
import com.example.data.GeneratedGame
import com.example.data.UiState
import com.example.ui.ScreenTopBar
import com.example.ui.components.AccentChip
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.IndigoBeam
import com.example.viewmodel.ColcoreViewModel
import com.example.viewmodel.GameAiState
import com.google.firebase.auth.FirebaseUser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamesScreen(
    viewModel: ColcoreViewModel,
    user: FirebaseUser,
    onOpenProfile: () -> Unit
) {
    val gamesState by viewModel.gamesState.collectAsStateWithLifecycle()
    val gameAiState by viewModel.gameAiState.collectAsStateWithLifecycle()

    var showCreateSheet by remember { mutableStateOf(false) }
    var activeGameToPlay by remember { mutableStateOf<GeneratedGame?>(null) }
    var gameDetails by remember { mutableStateOf<GeneratedGame?>(null) }
    var gameToDelete by remember { mutableStateOf<GeneratedGame?>(null) }

    val games = (gamesState as? UiState.Success)?.data.orEmpty()
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_games_banner)
    } else null

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(
                title = "Game Studio",
                subtitle = "Crea e gioca mini-giochi generati da Colcore",
                user = user,
                onOpenProfile = onOpenProfile
            )

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Hero banner
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_games_banner,
                            contentDescription = stringResource(R.string.cd_games_banner),
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            MaterialTheme.colorScheme.background.copy(alpha = 0.85f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "Colcore Arcade Engine",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "Descrivi un'idea: l'AI genera regole, colori, difficoltà e un gioco giocabile subito.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD5E1F5)
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    viewModel.resetGameAiState()
                                    showCreateSheet = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyanPulse,
                                    contentColor = Color(0xFF042029)
                                ),
                                modifier = Modifier.testTag("create_game_cta")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Crea nuovo gioco", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                when (gamesState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    is UiState.Error -> {
                        item {
                            ErrorBanner(message = (gamesState as UiState.Error).message, onDismiss = {})
                        }
                    }

                    is UiState.Success -> {
                        if (games.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.SportsEsports,
                                    title = "Nessun gioco creato",
                                    subtitle = "Premi \"Crea nuovo gioco\" e racconta la tua idea a Colcore: avrai subito un mini-gioco interattivo da giocare.",
                                    actionLabel = "Genera primo gioco",
                                    onAction = {
                                        viewModel.resetGameAiState()
                                        showCreateSheet = true
                                    }
                                )
                            }
                        } else {
                            items(items = games, key = { it.id }) { game ->
                                GameCard(
                                    game = game,
                                    onPlay = { activeGameToPlay = game },
                                    onInfo = { gameDetails = game },
                                    onDelete = { gameToDelete = game }
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                viewModel.resetGameAiState()
                showCreateSheet = true
            },
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("create_game_fab")
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = "Crea gioco AI")
        }
    }

    if (showCreateSheet) {
        CreateGameSheet(
            state = gameAiState,
            onDismiss = {
                viewModel.resetGameAiState()
                showCreateSheet = false
            },
            onCreate = { idea, template ->
                viewModel.generateGameWithAi(idea, template) { _ ->
                    showCreateSheet = false
                }
            }
        )
    }

    activeGameToPlay?.let { game ->
        PlayableGameDialog(
            game = game,
            onDismiss = { activeGameToPlay = null },
            onScoreFinished = { finalScore ->
                viewModel.recordHighScore(game, finalScore)
                activeGameToPlay = activeGameToPlay?.let {
                    if (finalScore.toLong() > it.highScore) it.copy(highScore = finalScore.toLong()) else it
                }
            }
        )
    }

    gameDetails?.let { game ->
        AlertDialog(
            onDismissRequest = { gameDetails = null },
            title = { Text(game.title) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val template = GameTemplate.fromRaw(game.template)
                    val diff = GameDifficulty.fromRaw(game.difficulty)
                    Text(game.pitch, style = MaterialTheme.typography.bodyMedium)
                    Text("Motore: ${template.label}", style = MaterialTheme.typography.labelLarge, color = CyanPulse)
                    Text("Difficoltà: ${diff.label} • Velocità: ${game.speedLevel}/5 • Obiettivo: ${game.targetScore} pt", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text("Regole & Meccaniche", style = MaterialTheme.typography.titleSmall)
                    Text(game.rules, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val toLaunch = game
                    gameDetails = null
                    activeGameToPlay = toLaunch
                }) {
                    Text(stringResource(R.string.action_play))
                }
            },
            dismissButton = {
                TextButton(onClick = { gameDetails = null }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    gameToDelete?.let { game ->
        AlertDialog(
            onDismissRequest = { gameToDelete = null },
            title = { Text("Eliminare il gioco?") },
            text = { Text("Vuoi eliminare \"${game.title}\" e il suo record?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteGame(game.id)
                    gameToDelete = null
                }) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { gameToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun GameCard(
    game: GeneratedGame,
    onPlay: () -> Unit,
    onInfo: () -> Unit,
    onDelete: () -> Unit
) {
    val primary = parseHexColor(game.primaryHex, CyanPulse)
    val accent = parseHexColor(game.accentHex, IndigoBeam)
    val template = GameTemplate.fromRaw(game.template)
    val diff = GameDifficulty.fromRaw(game.difficulty)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                Brush.linearGradient(listOf(primary.copy(alpha = 0.55f), accent.copy(alpha = 0.35f))),
                MaterialTheme.shapes.large
            )
            .testTag("game_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(primary.copy(alpha = 0.3f), accent.copy(alpha = 0.3f)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${game.genre} • ${template.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = primary
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_item),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = game.pitch,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AccentChip(label = diff.label, color = accent)
                AccentChip(label = "Target ${game.targetScore}", color = primary)
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = AmberAlert,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${game.highScore}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AmberAlert
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onPlay,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primary,
                        contentColor = Color(0xFF07131A)
                    ),
                    modifier = Modifier.weight(1f).testTag("play_game_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.action_play), fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onInfo,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Regole")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateGameSheet(
    state: GameAiState,
    onDismiss: () -> Unit,
    onCreate: (String, GameTemplate?) -> Unit
) {
    var idea by remember { mutableStateOf("") }
    var selectedTemplate by remember { mutableStateOf<GameTemplate?>(null) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Nuovo Gioco con Colcore AI",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Racconta l'ambientazione o il tema: Colcore costruirà un mini-gioco giocabile con regole, colori e obiettivi personalizzati.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = idea,
                onValueChange = { idea = it },
                label = { Text("Es. Pilota spaziale che schiva asteroidi neon") },
                minLines = 3,
                enabled = state !is GameAiState.Generating,
                modifier = Modifier.fillMaxWidth().testTag("game_idea_input")
            )

            Text("Motore di gioco (opzionale)", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedTemplate == null,
                    onClick = { selectedTemplate = null },
                    label = { Text("Automatico AI") }
                )
                GameTemplate.entries.forEach { t ->
                    FilterChip(
                        selected = selectedTemplate == t,
                        onClick = { selectedTemplate = t },
                        label = { Text(t.label) }
                    )
                }
            }

            if (state is GameAiState.Error) {
                ErrorBanner(message = state.message, onDismiss = {})
            }

            Button(
                onClick = { onCreate(idea, selectedTemplate) },
                enabled = idea.isNotBlank() && state !is GameAiState.Generating,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_create_game_button")
            ) {
                if (state is GameAiState.Generating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Creazione in corso...")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Genera Gioco", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
