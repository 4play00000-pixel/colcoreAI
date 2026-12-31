package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.GameTemplate
import com.example.data.GeneratedGame
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldSpark
import com.example.ui.theme.IndigoBeam
import com.example.ui.theme.RoseCritical
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.random.Random

@Composable
fun PlayableGameDialog(
    game: GeneratedGame,
    onDismiss: () -> Unit,
    onScoreFinished: (Int) -> Unit
) {
    val primary = parseHexColor(game.primaryHex, CyanPulse)
    val accent = parseHexColor(game.accentHex, IndigoBeam)
    val template = GameTemplate.fromRaw(game.template)
    var sessionKey by remember { mutableIntStateOf(0) }
    var lastScore by remember { mutableIntStateOf(0) }
    var isGameOver by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070B12))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = "${template.label} • Obiettivo ${game.targetScore} pt",
                        style = MaterialTheme.typography.bodySmall,
                        color = primary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = AmberAlert, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${maxOf(game.highScore.toInt(), lastScore)}", color = AmberAlert, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_game_button")
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = Color.White
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF0B111C))
                    .border(1.5.dp, primary.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
            ) {
                when (template) {
                    GameTemplate.TAP_BLITZ -> TapBlitzCanvas(
                        sessionKey = sessionKey,
                        speedLevel = game.speedLevel.toInt().coerceIn(1, 5),
                        primary = primary,
                        accent = accent,
                        onFinish = { score ->
                            lastScore = score
                            isGameOver = true
                            onScoreFinished(score)
                        }
                    )

                    GameTemplate.DODGE_RUNNER -> DodgeRunnerCanvas(
                        sessionKey = sessionKey,
                        speedLevel = game.speedLevel.toInt().coerceIn(1, 5),
                        primary = primary,
                        accent = accent,
                        onFinish = { score ->
                            lastScore = score
                            isGameOver = true
                            onScoreFinished(score)
                        }
                    )

                    GameTemplate.MEMORY_MATRIX -> MemoryMatrixGame(
                        sessionKey = sessionKey,
                        speedLevel = game.speedLevel.toInt().coerceIn(1, 5),
                        primary = primary,
                        accent = accent,
                        onFinish = { score ->
                            lastScore = score
                            isGameOver = true
                            onScoreFinished(score)
                        }
                    )
                }

                if (isGameOver) {
                    val reachedGoal = lastScore >= game.targetScore
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xCC070B12)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = Color(0xFF131B2B),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .padding(24.dp)
                                .border(1.5.dp, primary.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (reachedGoal) "Obiettivo Raggiunto!" else "Partita Terminata",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = if (reachedGoal) EmeraldSpark else Color.White
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "$lastScore pt",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = primary
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Record: ${maxOf(game.highScore.toInt(), lastScore)} pt",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AmberAlert
                                )
                                Spacer(Modifier.height(20.dp))
                                Button(
                                    onClick = {
                                        isGameOver = false
                                        sessionKey++
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = primary,
                                        contentColor = Color(0xFF04141B)
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Gioca ancora", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class BlitzTarget(
    val id: Int,
    val nx: Float,
    val ny: Float,
    val isBonus: Boolean,
    val ttl: Float
)

@Composable
private fun TapBlitzCanvas(
    sessionKey: Int,
    speedLevel: Int,
    primary: Color,
    accent: Color,
    onFinish: (Int) -> Unit
) {
    var score by remember(sessionKey) { mutableIntStateOf(0) }
    var combo by remember(sessionKey) { mutableIntStateOf(0) }
    var timeLeft by remember(sessionKey) { mutableFloatStateOf(30f) }
    var targets by remember(sessionKey) { mutableStateOf(listOf<BlitzTarget>()) }
    var nextId by remember(sessionKey) { mutableIntStateOf(0) }
    var finished by remember(sessionKey) { mutableStateOf(false) }

    LaunchedEffect(sessionKey) {
        var lastFrame = withFrameNanos { it }
        var spawnTimer = 0f
        val spawnInterval = (1.15f - speedLevel * 0.14f).coerceAtLeast(0.42f)
        while (timeLeft > 0f) {
            val now = withFrameNanos { it }
            val dt = ((now - lastFrame) / 1_000_000_000f).coerceAtMost(0.05f)
            lastFrame = now
            timeLeft = (timeLeft - dt).coerceAtLeast(0f)
            spawnTimer += dt
            val updated = targets.mapNotNull { t ->
                val remaining = t.ttl - dt
                if (remaining > 0f) t.copy(ttl = remaining) else null
            }.toMutableList()
            if (spawnTimer >= spawnInterval && updated.size < 5) {
                spawnTimer = 0f
                val isBonus = Random.nextFloat() < 0.22f
                updated.add(
                    BlitzTarget(
                        id = nextId++,
                        nx = Random.nextFloat() * 0.76f + 0.12f,
                        ny = Random.nextFloat() * 0.66f + 0.2f,
                        isBonus = isBonus,
                        ttl = if (isBonus) 1.5f else (2.4f - speedLevel * 0.22f).coerceAtLeast(1.1f)
                    )
                )
            }
            targets = updated
        }
        if (!finished) {
            finished = true
            onFinish(score)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Punti: $score", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (combo >= 2) Text("Combo x$combo", color = AmberAlert, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${timeLeft.toInt()}s", color = primary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(sessionKey, targets) {
                    detectTapGestures { tapOffset ->
                        val hit = targets.lastOrNull { t ->
                            val cx = t.nx * size.width
                            val cy = t.ny * size.height
                            hypot(tapOffset.x - cx, tapOffset.y - cy) <= 72f
                        }
                        if (hit != null) {
                            combo++
                            val basePts = if (hit.isBonus) 25 else 10
                            score += basePts + (combo.coerceAtMost(6) - 1) * 2
                            targets = targets.filterNot { it.id == hit.id }
                        } else {
                            combo = 0
                        }
                    }
                }
        ) {
            // subtle grid
            val step = 72f
            var x = step
            while (x < size.width) {
                drawLine(Color(0x14FFFFFF), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            targets.forEach { t ->
                val center = Offset(t.nx * size.width, t.ny * size.height)
                val color = if (t.isBonus) AmberAlert else primary
                val radius = (if (t.isBonus) 38f else 46f) * (0.65f + (t.ttl / 2.2f).coerceIn(0f, 0.5f))
                drawCircle(color.copy(alpha = 0.22f), radius = radius + 16f, center = center)
                drawCircle(
                    brush = Brush.radialGradient(listOf(color, accent.copy(alpha = 0.7f)), center = center, radius = radius),
                    radius = radius,
                    center = center
                )
                drawCircle(Color.White.copy(alpha = 0.6f), radius = radius * 0.35f, center = center)
            }
        }
    }
}

private data class RunnerItem(
    val id: Int,
    val nx: Float,
    val ny: Float,
    val isOrb: Boolean
)

@Composable
private fun DodgeRunnerCanvas(
    sessionKey: Int,
    speedLevel: Int,
    primary: Color,
    accent: Color,
    onFinish: (Int) -> Unit
) {
    var score by remember(sessionKey) { mutableIntStateOf(0) }
    var lives by remember(sessionKey) { mutableIntStateOf(3) }
    var playerX by remember(sessionKey) { mutableFloatStateOf(0.5f) }
    var items by remember(sessionKey) { mutableStateOf(listOf<RunnerItem>()) }
    var nextId by remember(sessionKey) { mutableIntStateOf(0) }
    var finished by remember(sessionKey) { mutableStateOf(false) }

    LaunchedEffect(sessionKey) {
        var lastFrame = withFrameNanos { it }
        var spawnTimer = 0f
        var scoreTimer = 0f
        val fallSpeed = 0.35f + speedLevel * 0.08f
        val spawnInterval = (0.95f - speedLevel * 0.11f).coerceAtLeast(0.38f)

        while (lives > 0) {
            val now = withFrameNanos { it }
            val dt = ((now - lastFrame) / 1_000_000_000f).coerceAtMost(0.05f)
            lastFrame = now
            spawnTimer += dt
            scoreTimer += dt
            if (scoreTimer >= 0.4f) {
                scoreTimer = 0f
                score += 2
            }

            val updated = mutableListOf<RunnerItem>()
            for (item in items) {
                val moved = item.copy(ny = item.ny + fallSpeed * dt)
                val hitPlayer = moved.ny in 0.80f..0.92f && kotlin.math.abs(moved.nx - playerX) < 0.095f
                if (hitPlayer) {
                    if (moved.isOrb) {
                        score += 15
                    } else {
                        lives--
                    }
                } else if (moved.ny < 1.06f) {
                    updated.add(moved)
                }
            }
            if (spawnTimer >= spawnInterval) {
                spawnTimer = 0f
                updated.add(
                    RunnerItem(
                        id = nextId++,
                        nx = Random.nextFloat() * 0.84f + 0.08f,
                        ny = -0.05f,
                        isOrb = Random.nextFloat() < 0.32f
                    )
                )
            }
            items = updated
        }
        if (!finished) {
            finished = true
            onFinish(score)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Punti: $score", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(lives.coerceAtLeast(0)) {
                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = RoseCritical, modifier = Modifier.size(18.dp))
                }
            }
        }
        Text(
            text = "Trascina per schivare gli ostacoli",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0x99FFFFFF),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp)
        )
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(sessionKey) {
                    detectHorizontalDragGestures { _, dragAmount ->
                        if (size.width > 0) {
                            playerX = (playerX + dragAmount / size.width).coerceIn(0.08f, 0.92f)
                        }
                    }
                }
        ) {
            items.forEach { item ->
                val cx = item.nx * size.width
                val cy = item.ny * size.height
                if (item.isOrb) {
                    drawCircle(EmeraldSpark.copy(alpha = 0.25f), radius = 34f, center = Offset(cx, cy))
                    drawCircle(EmeraldSpark, radius = 20f, center = Offset(cx, cy))
                } else {
                    drawRoundRect(
                        color = RoseCritical,
                        topLeft = Offset(cx - 32f, cy - 18f),
                        size = Size(64f, 36f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
            }
            val px = playerX * size.width
            val py = 0.86f * size.height
            drawCircle(primary.copy(alpha = 0.28f), radius = 48f, center = Offset(px, py))
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White, primary, accent), center = Offset(px, py), radius = 30f),
                radius = 30f,
                center = Offset(px, py)
            )
            drawCircle(Color.White.copy(alpha = 0.6f), radius = 30f, center = Offset(px, py), style = Stroke(width = 3f))
        }
    }
}

@Composable
private fun MemoryMatrixGame(
    sessionKey: Int,
    speedLevel: Int,
    primary: Color,
    accent: Color,
    onFinish: (Int) -> Unit
) {
    var sequence by remember(sessionKey) { mutableStateOf(listOf(Random.nextInt(9))) }
    var userInput by remember(sessionKey) { mutableStateOf(listOf<Int>()) }
    var activeTile by remember(sessionKey) { mutableStateOf<Int?>(null) }
    var isShowingSequence by remember(sessionKey) { mutableStateOf(true) }
    var round by remember(sessionKey) { mutableIntStateOf(1) }
    var score by remember(sessionKey) { mutableIntStateOf(0) }
    var showTrigger by remember(sessionKey) { mutableIntStateOf(0) }

    LaunchedEffect(sessionKey, showTrigger) {
        isShowingSequence = true
        val flashMs = (560L - speedLevel * 65L).coerceAtLeast(240L)
        delay(450L)
        for (tile in sequence) {
            activeTile = tile
            delay(flashMs)
            activeTile = null
            delay(180L)
        }
        isShowingSequence = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Livello $round • Punti: $score", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (isShowingSequence) "Osserva la sequenza..." else "Ripeti la sequenza!",
            color = if (isShowingSequence) accent else primary,
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(28.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (row in 0..2) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (col in 0..2) {
                        val idx = row * 3 + col
                        val isLit = activeTile == idx
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (isLit) primary else Color(0xFF1A253A)
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = if (isLit) Color.White else primary.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable(enabled = !isShowingSequence) {
                                    val expected = sequence.getOrNull(userInput.size)
                                    if (idx == expected) {
                                        val nextInput = userInput + idx
                                        score += 10
                                        if (nextInput.size == sequence.size) {
                                            userInput = emptyList()
                                            round++
                                            score += round * 10
                                            sequence = sequence + Random.nextInt(9)
                                            showTrigger++
                                        } else {
                                            userInput = nextInput
                                        }
                                    } else {
                                        onFinish(score)
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}
