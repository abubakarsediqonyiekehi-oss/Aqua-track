package com.example.games

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AquaWaveBright
import com.example.ui.theme.AquaWaveDeep
import com.example.ui.theme.SeafoamSuccess
import kotlin.math.abs
import kotlin.random.Random

private enum class SwipeDir { UP, DOWN, LEFT, RIGHT }

private fun spawnTile(grid: List<Int>): List<Int> {
    val empty = grid.indices.filter { grid[it] == 0 }
    if (empty.isEmpty()) return grid
    val next = grid.toMutableList()
    next[empty.random()] = if (Random.nextFloat() < 0.9f) 2 else 4
    return next
}

private fun initialGrid(): List<Int> = spawnTile(spawnTile(List(16) { 0 }))

private fun compressAndMergeLine(line: List<Int>): Pair<List<Int>, Int> {
    val nonZero = line.filter { it != 0 }.toMutableList()
    val result = mutableListOf<Int>()
    var gained = 0
    var i = 0
    while (i < nonZero.size) {
        if (i + 1 < nonZero.size && nonZero[i] == nonZero[i + 1]) {
            val merged = nonZero[i] * 2
            result.add(merged)
            gained += merged
            i += 2
        } else {
            result.add(nonZero[i])
            i += 1
        }
    }
    while (result.size < 4) result.add(0)
    return result to gained
}

private fun moveGrid(grid: List<Int>, dir: SwipeDir): Pair<List<Int>, Int> {
    val next = MutableList(16) { 0 }
    var gainedTotal = 0

    for (i in 0 until 4) {
        val line = when (dir) {
            SwipeDir.LEFT -> listOf(grid[i * 4], grid[i * 4 + 1], grid[i * 4 + 2], grid[i * 4 + 3])
            SwipeDir.RIGHT -> listOf(grid[i * 4 + 3], grid[i * 4 + 2], grid[i * 4 + 1], grid[i * 4])
            SwipeDir.UP -> listOf(grid[i], grid[4 + i], grid[8 + i], grid[12 + i])
            SwipeDir.DOWN -> listOf(grid[12 + i], grid[8 + i], grid[4 + i], grid[i])
        }
        val (merged, gained) = compressAndMergeLine(line)
        gainedTotal += gained
        when (dir) {
            SwipeDir.LEFT -> for (c in 0 until 4) next[i * 4 + c] = merged[c]
            SwipeDir.RIGHT -> for (c in 0 until 4) next[i * 4 + (3 - c)] = merged[c]
            SwipeDir.UP -> for (r in 0 until 4) next[r * 4 + i] = merged[r]
            SwipeDir.DOWN -> for (r in 0 until 4) next[(3 - r) * 4 + i] = merged[r]
        }
    }
    return next to gainedTotal
}

private fun canAnyMove(grid: List<Int>): Boolean {
    if (grid.any { it == 0 }) return true
    for (r in 0 until 4) {
        for (c in 0 until 4) {
            val v = grid[r * 4 + c]
            if (c + 1 < 4 && grid[r * 4 + c + 1] == v) return true
            if (r + 1 < 4 && grid[(r + 1) * 4 + c] == v) return true
        }
    }
    return false
}

@Composable
fun Merge2048Game(
    initialBestScore: Int,
    onScoreSaved: (Int) -> Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var grid by remember { mutableStateOf(initialGrid()) }
    var score by remember { mutableIntStateOf(0) }
    var bestScore by remember { mutableIntStateOf(initialBestScore) }
    var previousGrid by remember { mutableStateOf<List<Int>?>(null) }
    var previousScore by remember { mutableIntStateOf(0) }

    val hasWon2048 = grid.any { it >= 2048 }
    val isGameOver = !canAnyMove(grid)

    fun performMove(dir: SwipeDir) {
        if (isGameOver) return
        val (moved, gained) = moveGrid(grid, dir)
        if (moved != grid) {
            previousGrid = grid
            previousScore = score
            grid = spawnTile(moved)
            score += gained
            if (score > bestScore) {
                bestScore = onScoreSaved(score)
            }
        }
    }

    fun restart() {
        grid = initialGrid()
        score = 0
        previousGrid = null
        previousScore = 0
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Games Hub")
                }
                Text("2048 Merge", style = MaterialTheme.typography.titleLarge)
            }
            Row {
                IconButton(
                    onClick = {
                        previousGrid?.let { prev ->
                            grid = prev
                            score = previousScore
                            previousGrid = null
                        }
                    },
                    enabled = previousGrid != null,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo last move")
                }
                IconButton(
                    onClick = { restart() },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Restart 2048")
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Score", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$score", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Best", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$bestScore", style = MaterialTheme.typography.titleLarge, color = SeafoamSuccess)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Swipeable 4x4 Board
        var totalDragX = 0f
        var totalDragY = 0f
        var swipeTriggered = false

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .widthIn(max = 330.dp)
                .aspectRatio(1f)
                .pointerInput(grid) {
                    detectDragGestures(
                        onDragStart = {
                            totalDragX = 0f
                            totalDragY = 0f
                            swipeTriggered = false
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (swipeTriggered) return@detectDragGestures
                            totalDragX += dragAmount.x
                            totalDragY += dragAmount.y
                            val threshold = 42f
                            if (abs(totalDragX) > threshold || abs(totalDragY) > threshold) {
                                swipeTriggered = true
                                if (abs(totalDragX) > abs(totalDragY)) {
                                    performMove(if (totalDragX > 0f) SwipeDir.RIGHT else SwipeDir.LEFT)
                                } else {
                                    performMove(if (totalDragY > 0f) SwipeDir.DOWN else SwipeDir.UP)
                                }
                            }
                        }
                    )
                }
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
            ) {
                for (r in 0 until 4) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        for (c in 0 until 4) {
                            val value = grid[r * 4 + c]
                            Tile2048Cell(
                                value = value,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Accessible directional controls + status
        if (isGameOver) {
            Text(
                text = "No moves left! Final score: $score",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { restart() },
                modifier = Modifier.testTag("2048_play_again_button")
            ) {
                Text("New Game")
            }
        } else {
            if (hasWon2048) {
                Text(
                    text = "You reached 2048! Keep merging!",
                    style = MaterialTheme.typography.labelLarge,
                    color = SeafoamSuccess
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FilledTonalIconButton(
                    onClick = { performMove(SwipeDir.UP) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Slide Up")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    FilledTonalIconButton(
                        onClick = { performMove(SwipeDir.LEFT) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Slide Left")
                    }
                    FilledTonalIconButton(
                        onClick = { performMove(SwipeDir.DOWN) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Slide Down")
                    }
                    FilledTonalIconButton(
                        onClick = { performMove(SwipeDir.RIGHT) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Slide Right")
                    }
                }
            }
        }
    }
}

@Composable
private fun Tile2048Cell(
    value: Int,
    modifier: Modifier = Modifier
) {
    val bgColor = when (value) {
        0 -> MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
        2 -> Color(0xFFE0F7FA)
        4 -> Color(0xFFB2EBF2)
        8 -> Color(0xFF4DD0E1)
        16 -> AquaWaveBright
        32 -> Color(0xFF0096C7)
        64 -> AquaWaveDeep
        128 -> Color(0xFF0E8A72)
        256 -> SeafoamSuccess
        512 -> Color(0xFFF59E0B)
        1024 -> Color(0xFFD97706)
        else -> Color(0xFF7C3AED)
    }
    val textColor = when {
        value == 0 -> Color.Transparent
        value <= 4 -> Color(0xFF003545)
        else -> Color.White
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        modifier = modifier.fillMaxSize()
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            if (value > 0) {
                Text(
                    text = "$value",
                    fontSize = if (value >= 1024) 18.sp else 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
            }
        }
    }
}
