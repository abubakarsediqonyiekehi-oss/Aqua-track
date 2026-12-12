package com.example.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.AquaWaveBright
import com.example.ui.theme.AquaWaveDeep
import com.example.ui.theme.CoralError
import com.example.ui.theme.SeafoamSuccess
import kotlin.math.abs
import kotlin.random.Random

enum class CatchDifficulty(
    val label: String,
    val baseSpeed: Float,
    val spawnIntervalSec: Float
) {
    CHILL("Chill", 0.34f, 0.95f),
    CLASSIC("Classic", 0.50f, 0.72f),
    TURBO("Turbo", 0.70f, 0.52f)
}

private enum class FallingItemType {
    WATER, GOLDEN, STORM
}

private data class FallingItem(
    val id: Int,
    var xNorm: Float,
    var yNorm: Float,
    val speedNormPerSec: Float,
    val type: FallingItemType
)

@Composable
fun DropletCatchGame(
    initialBestScore: Int,
    onScoreSaved: (Int) -> Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var difficulty by remember { mutableStateOf(CatchDifficulty.CLASSIC) }
    var score by remember { mutableIntStateOf(0) }
    var bestScore by remember { mutableIntStateOf(initialBestScore) }
    var lives by remember { mutableIntStateOf(3) }
    var combo by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var isGameOver by remember { mutableStateOf(false) }
    var catcherX by remember { mutableFloatStateOf(0.5f) }
    var nextId by remember { mutableIntStateOf(0) }
    val items = remember { mutableStateListOf<FallingItem>() }

    fun resetGame() {
        items.clear()
        score = 0
        lives = 3
        combo = 0
        catcherX = 0.5f
        isPaused = false
        isGameOver = false
    }

    LaunchedEffect(isPaused, isGameOver, difficulty) {
        if (isPaused || isGameOver) return@LaunchedEffect
        var lastNanos = 0L
        var spawnTimer = 0f
        while (!isPaused && !isGameOver) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos

                spawnTimer += dt
                val dynamicInterval = (difficulty.spawnIntervalSec - (score / 1500f)).coerceAtLeast(0.32f)
                if (spawnTimer >= dynamicInterval) {
                    spawnTimer = 0f
                    val roll = Random.nextFloat()
                    val type = when {
                        roll < 0.22f -> FallingItemType.STORM
                        roll < 0.34f -> FallingItemType.GOLDEN
                        else -> FallingItemType.WATER
                    }
                    val speedBoost = 1f + (score / 600f).coerceAtMost(0.9f)
                    items.add(
                        FallingItem(
                            id = nextId++,
                            xNorm = Random.nextFloat() * 0.84f + 0.08f,
                            yNorm = -0.04f,
                            speedNormPerSec = difficulty.baseSpeed * speedBoost * (0.9f + Random.nextFloat() * 0.25f),
                            type = type
                        )
                    )
                }

                val catcherY = 0.88f
                val catcherHalfWidth = 0.115f
                val toRemove = mutableListOf<FallingItem>()

                for (i in items.indices) {
                    val item = items[i]
                    val nextY = item.yNorm + item.speedNormPerSec * dt
                    items[i] = item.copy(yNorm = nextY)

                    val caught = nextY in (catcherY - 0.045f)..(catcherY + 0.045f) &&
                        abs(item.xNorm - catcherX) <= catcherHalfWidth

                    if (caught) {
                        toRemove.add(items[i])
                        when (item.type) {
                            FallingItemType.WATER -> {
                                combo++
                                val mult = (1 + combo / 5).coerceAtMost(4)
                                score += 10 * mult
                            }
                            FallingItemType.GOLDEN -> {
                                combo += 2
                                val mult = (1 + combo / 5).coerceAtMost(4)
                                score += 25 * mult
                            }
                            FallingItemType.STORM -> {
                                combo = 0
                                lives--
                                if (lives <= 0) {
                                    isGameOver = true
                                    bestScore = onScoreSaved(score)
                                }
                            }
                        }
                        if (score > bestScore) {
                            bestScore = onScoreSaved(score)
                        }
                    } else if (nextY > 1.05f) {
                        toRemove.add(items[i])
                        if (item.type != FallingItemType.STORM) {
                            combo = 0
                        }
                    }
                }
                if (toRemove.isNotEmpty()) {
                    items.removeAll(toRemove)
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("game_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Games Hub"
                    )
                }
                Text(
                    text = "Droplet Catch",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { if (!isGameOver) isPaused = !isPaused },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = if (isPaused) "Resume game" else "Pause game"
                    )
                }
                IconButton(
                    onClick = { resetGame() },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Restart game"
                    )
                }
            }
        }

        // Difficulty Option Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CatchDifficulty.entries.forEach { option ->
                FilterChip(
                    selected = difficulty == option,
                    onClick = {
                        difficulty = option
                        resetGame()
                    },
                    label = { Text(option.label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Score & Lives HUD
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Score", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$score", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Best", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$bestScore", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(3) { idx ->
                        Icon(
                            imageVector = if (idx < lives) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Life ${idx + 1}",
                            tint = if (idx < lives) CoralError else MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Playable Canvas Arena
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        catcherX = (change.position.x / size.width).coerceIn(0.11f, 0.89f)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        catcherX = (offset.x / size.width).coerceIn(0.11f, 0.89f)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Draw falling droplets / storms
                items.forEach { item ->
                    val cx = item.xNorm * size.width
                    val cy = item.yNorm * size.height
                    val radius = size.minDimension * 0.042f

                    when (item.type) {
                        FallingItemType.WATER -> {
                            val dropPath = Path().apply {
                                moveTo(cx, cy - radius * 1.3f)
                                cubicTo(
                                    cx + radius * 1.15f, cy,
                                    cx + radius * 0.9f, cy + radius,
                                    cx, cy + radius
                                )
                                cubicTo(
                                    cx - radius * 0.9f, cy + radius,
                                    cx - radius * 1.15f, cy,
                                    cx, cy - radius * 1.3f
                                )
                                close()
                            }
                            drawPath(dropPath, brush = Brush.verticalGradient(listOf(AquaWaveBright, AquaWaveDeep)))
                        }
                        FallingItemType.GOLDEN -> {
                            drawCircle(
                                color = AmberNotice.copy(alpha = 0.25f),
                                radius = radius * 1.35f,
                                center = Offset(cx, cy)
                            )
                            drawCircle(
                                color = AmberNotice,
                                radius = radius * 0.95f,
                                center = Offset(cx, cy)
                            )
                        }
                        FallingItemType.STORM -> {
                            drawCircle(
                                color = CoralError.copy(alpha = 0.2f),
                                radius = radius * 1.25f,
                                center = Offset(cx, cy)
                            )
                            drawCircle(
                                color = CoralError,
                                radius = radius * 0.85f,
                                center = Offset(cx, cy)
                            )
                            // Cross inside hazard
                            val d = radius * 0.42f
                            drawLine(Color.White, Offset(cx - d, cy - d), Offset(cx + d, cy + d), strokeWidth = 3.dp.toPx())
                            drawLine(Color.White, Offset(cx + d, cy - d), Offset(cx - d, cy + d), strokeWidth = 3.dp.toPx())
                        }
                    }
                }

                // Draw player catcher cup
                val cupWidth = size.width * 0.22f
                val cupHeight = 26.dp.toPx()
                val cupLeft = (catcherX * size.width) - cupWidth / 2f
                val cupTop = size.height * 0.88f - cupHeight / 2f

                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(AquaWaveDeep, AquaWaveBright)),
                    topLeft = Offset(cupLeft, cupTop),
                    size = Size(cupWidth, cupHeight),
                    cornerRadius = CornerRadius(cupHeight / 2f, cupHeight / 2f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.35f),
                    topLeft = Offset(cupLeft + 10.dp.toPx(), cupTop + 4.dp.toPx()),
                    size = Size(cupWidth - 20.dp.toPx(), 5.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }

            if (combo >= 3 && !isGameOver) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SeafoamSuccess.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "${combo}x Streak",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (isPaused && !isGameOver) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text("Game Paused", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { isPaused = false }) {
                            Text("Resume")
                        }
                    }
                }
            }

            if (isGameOver) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    shape = RoundedCornerShape(24.dp),
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text("Game Over!", style = MaterialTheme.typography.headlineMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Final Score: $score",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Best Score: $bestScore",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { resetGame() },
                                modifier = Modifier.testTag("droplet_play_again_button")
                            ) {
                                Text("Play Again")
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Drag or tap anywhere to catch water drops and avoid red hazards",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
