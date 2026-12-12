package com.example.games

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.AquaWaveBright
import com.example.ui.theme.SeafoamSuccess
import kotlinx.coroutines.delay

enum class TicTacToeMode(val label: String) {
    SMART_BOT("vs Smart Bot"),
    CASUAL_BOT("vs Casual Bot"),
    TWO_PLAYER("2 Players")
}

private val WIN_LINES = listOf(
    listOf(0, 1, 2),
    listOf(3, 4, 5),
    listOf(6, 7, 8),
    listOf(0, 3, 6),
    listOf(1, 4, 7),
    listOf(2, 5, 8),
    listOf(0, 4, 8),
    listOf(2, 4, 6)
)

private fun findWinningLine(board: List<String>): Pair<String, List<Int>>? {
    for (line in WIN_LINES) {
        val a = board[line[0]]
        if (a.isNotEmpty() && a == board[line[1]] && a == board[line[2]]) {
            return a to line
        }
    }
    return null
}

private fun minimaxScore(board: MutableList<String>, isBotTurn: Boolean, depth: Int): Int {
    val win = findWinningLine(board)?.first
    if (win == "O") return 10 - depth
    if (win == "X") return depth - 10
    if (board.none { it.isEmpty() }) return 0

    var best = if (isBotTurn) Int.MIN_VALUE else Int.MAX_VALUE
    for (i in board.indices) {
        if (board[i].isEmpty()) {
            board[i] = if (isBotTurn) "O" else "X"
            val score = minimaxScore(board, !isBotTurn, depth + 1)
            board[i] = ""
            best = if (isBotTurn) maxOf(best, score) else minOf(best, score)
        }
    }
    return best
}

private fun pickBestMove(board: List<String>): Int {
    val mutable = board.toMutableList()
    var bestScore = Int.MIN_VALUE
    var bestMove = board.indexOfFirst { it.isEmpty() }
    for (i in mutable.indices) {
        if (mutable[i].isEmpty()) {
            mutable[i] = "O"
            val score = minimaxScore(mutable, isBotTurn = false, depth = 0)
            mutable[i] = ""
            if (score > bestScore) {
                bestScore = score
                bestMove = i
            }
        }
    }
    return bestMove
}

@Composable
fun TicTacToeGame(
    initialTotalWins: Int,
    onWinRecorded: () -> Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableStateOf(TicTacToeMode.SMART_BOT) }
    var board by remember { mutableStateOf(List(9) { "" }) }
    var currentTurn by remember { mutableStateOf("X") }
    var xWins by remember { mutableIntStateOf(0) }
    var oWins by remember { mutableIntStateOf(0) }
    var draws by remember { mutableIntStateOf(0) }
    var totalCareerWins by remember { mutableIntStateOf(initialTotalWins) }

    val winResult = findWinningLine(board)
    val winner = winResult?.first
    val winningCells = winResult?.second?.toSet() ?: emptySet()
    val isDraw = winner == null && board.none { it.isEmpty() }
    val roundEnded = winner != null || isDraw

    fun resetBoard() {
        board = List(9) { "" }
        currentTurn = "X"
    }

    fun applyMove(index: Int, symbol: String) {
        val next = board.toMutableList()
        next[index] = symbol
        board = next

        val result = findWinningLine(next)
        if (result != null) {
            if (result.first == "X") {
                xWins++
                totalCareerWins = onWinRecorded()
            } else {
                oWins++
            }
        } else if (next.none { it.isEmpty() }) {
            draws++
        } else {
            currentTurn = if (symbol == "X") "O" else "X"
        }
    }

    LaunchedEffect(currentTurn, roundEnded, mode) {
        if (!roundEnded && currentTurn == "O" && mode != TicTacToeMode.TWO_PLAYER) {
            delay(320L)
            val emptyIndices = board.indices.filter { board[it].isEmpty() }
            if (emptyIndices.isNotEmpty()) {
                val chosen = if (mode == TicTacToeMode.SMART_BOT) {
                    pickBestMove(board)
                } else {
                    emptyIndices.random()
                }
                applyMove(chosen, "O")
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
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Games Hub"
                    )
                }
                Text("Tic-Tac-Toe", style = MaterialTheme.typography.titleLarge)
            }
            IconButton(
                onClick = { resetBoard() },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Reset board")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TicTacToeMode.entries.forEach { option ->
                FilterChip(
                    selected = mode == option,
                    onClick = {
                        mode = option
                        resetBoard()
                    },
                    label = { Text(option.label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Scoreboard
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Player X", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$xWins", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Draws", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$draws", style = MaterialTheme.typography.titleLarge)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (mode == TicTacToeMode.TWO_PLAYER) "Player O" else "Bot (O)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("$oWins", style = MaterialTheme.typography.titleLarge, color = AmberNotice)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Total Wins", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$totalCareerWins", style = MaterialTheme.typography.titleLarge, color = SeafoamSuccess)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val statusText = when {
            winner == "X" -> "Player X Wins!"
            winner == "O" -> if (mode == TicTacToeMode.TWO_PLAYER) "Player O Wins!" else "Bot Wins!"
            isDraw -> "It's a Draw!"
            currentTurn == "O" && mode != TicTacToeMode.TWO_PLAYER -> "Bot is thinking..."
            else -> "Turn: Player $currentTurn"
        }

        Text(
            text = statusText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (winner != null) SeafoamSuccess else MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 3x3 Grid
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            for (row in 0 until 3) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    for (col in 0 until 3) {
                        val idx = row * 3 + col
                        val value = board[idx]
                        val isWinningCell = idx in winningCells
                        val canTap = !roundEnded && value.isEmpty() &&
                            (mode == TicTacToeMode.TWO_PLAYER || currentTurn == "X")

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = when {
                                isWinningCell -> SeafoamSuccess.copy(alpha = 0.22f)
                                else -> MaterialTheme.colorScheme.surface
                            },
                            tonalElevation = 2.dp,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(enabled = canTap) {
                                    applyMove(idx, currentTurn)
                                }
                                .testTag("ttt_cell_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = value,
                                    fontSize = 40.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when (value) {
                                        "X" -> MaterialTheme.colorScheme.primary
                                        "O" -> AquaWaveBright
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (roundEnded) {
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = { resetBoard() },
                modifier = Modifier.testTag("ttt_play_again_button")
            ) {
                Text("Play Next Round")
            }
        }
    }
}
