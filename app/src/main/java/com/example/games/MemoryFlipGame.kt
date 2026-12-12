package com.example.games

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SeafoamSuccess
import kotlinx.coroutines.delay

enum class MemoryGridOption(
    val label: String,
    val cols: Int,
    val pairCount: Int,
    val key: String
) {
    QUICK("4×3 Quick", 4, 6, "4x3"),
    CLASSIC("4×4 Classic", 4, 8, "4x4"),
    CHALLENGE("4×5 Master", 4, 10, "4x5")
}

private data class MemoryCard(
    val id: Int,
    val pairId: Int,
    val icon: ImageVector,
    val isFaceUp: Boolean = false,
    val isMatched: Boolean = false
)

private val MEMORY_ICONS = listOf(
    Icons.Default.WaterDrop,
    Icons.Default.WbSunny,
    Icons.Default.AcUnit,
    Icons.Default.AutoAwesome,
    Icons.Default.LocalFlorist,
    Icons.Default.Bolt,
    Icons.Default.Star,
    Icons.Default.Favorite,
    Icons.Default.NightsStay,
    Icons.Default.Pets,
    Icons.Default.EmojiEvents
)

private fun buildDeck(pairCount: Int): List<MemoryCard> {
    val icons = MEMORY_ICONS.take(pairCount)
    val pairs = icons.flatMapIndexed { idx, icon ->
        listOf(
            MemoryCard(id = idx * 2, pairId = idx, icon = icon),
            MemoryCard(id = idx * 2 + 1, pairId = idx, icon = icon)
        )
    }
    return pairs.shuffled()
}

@Composable
fun MemoryFlipGame(
    getBestMoves: (String) -> Int,
    onWinSaved: (String, Int) -> Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var gridOption by remember { mutableStateOf(MemoryGridOption.CLASSIC) }
    var cards by remember { mutableStateOf(buildDeck(gridOption.pairCount)) }
    var firstSelectedIdx by remember { mutableStateOf<Int?>(null) }
    var secondSelectedIdx by remember { mutableStateOf<Int?>(null) }
    var moves by remember { mutableIntStateOf(0) }
    var bestMoves by remember { mutableIntStateOf(getBestMoves(gridOption.key)) }
    var isLocked by remember { mutableStateOf(false) }

    val matchedPairs = cards.count { it.isMatched } / 2
    val isWon = matchedPairs == gridOption.pairCount

    fun restart(option: MemoryGridOption = gridOption) {
        gridOption = option
        cards = buildDeck(option.pairCount)
        firstSelectedIdx = null
        secondSelectedIdx = null
        moves = 0
        bestMoves = getBestMoves(option.key)
        isLocked = false
    }

    LaunchedEffect(firstSelectedIdx, secondSelectedIdx) {
        val first = firstSelectedIdx ?: return@LaunchedEffect
        val second = secondSelectedIdx ?: return@LaunchedEffect
        isLocked = true
        delay(550L)
        val firstCard = cards[first]
        val secondCard = cards[second]
        cards = cards.mapIndexed { idx, card ->
            when {
                idx == first || idx == second -> {
                    if (firstCard.pairId == secondCard.pairId) {
                        card.copy(isFaceUp = true, isMatched = true)
                    } else {
                        card.copy(isFaceUp = false)
                    }
                }
                else -> card
            }
        }
        firstSelectedIdx = null
        secondSelectedIdx = null
        isLocked = false

        val nowWon = cards.all { it.isMatched }
        if (nowWon) {
            bestMoves = onWinSaved(gridOption.key, moves)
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
                Text("Memory Flip", style = MaterialTheme.typography.titleLarge)
            }
            IconButton(
                onClick = { restart() },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Restart Memory Flip")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MemoryGridOption.entries.forEach { option ->
                FilterChip(
                    selected = gridOption == option,
                    onClick = { restart(option) },
                    label = { Text(option.label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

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
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Pairs: $matchedPairs / ${gridOption.pairCount}", style = MaterialTheme.typography.titleMedium)
                Text("Moves: $moves", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text(
                    text = if (bestMoves > 0) "Best: $bestMoves" else "Best: --",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val rows = cards.chunked(gridOption.cols)
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            rows.forEachIndexed { rowIdx, rowCards ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowCards.forEachIndexed { colIdx, card ->
                        val flatIndex = rowIdx * gridOption.cols + colIdx
                        MemoryCardTile(
                            card = card,
                            onClick = {
                                if (!isLocked && !card.isFaceUp && !card.isMatched) {
                                    cards = cards.mapIndexed { idx, item ->
                                        if (idx == flatIndex) item.copy(isFaceUp = true) else item
                                    }
                                    if (firstSelectedIdx == null) {
                                        firstSelectedIdx = flatIndex
                                    } else {
                                        secondSelectedIdx = flatIndex
                                        moves++
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (isWon) {
            Spacer(modifier = Modifier.height(18.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SeafoamSuccess.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Board Cleared!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SeafoamSuccess
                        )
                        Text(
                            text = "Finished in $moves moves",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Button(
                        onClick = { restart() },
                        modifier = Modifier.testTag("memory_play_again_button")
                    ) {
                        Text("Play Again")
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryCardTile(
    card: MemoryCard,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRevealed = card.isFaceUp || card.isMatched
    val rotation by animateFloatAsState(
        targetValue = if (isRevealed) 180f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "card_flip"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = when {
            card.isMatched -> SeafoamSuccess.copy(alpha = 0.2f)
            rotation > 90f -> MaterialTheme.colorScheme.surface
            else -> MaterialTheme.colorScheme.primaryContainer
        },
        tonalElevation = if (isRevealed) 3.dp else 1.dp,
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !isRevealed, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            if (rotation > 90f) {
                Icon(
                    imageVector = card.icon,
                    contentDescription = "Card symbol",
                    tint = if (card.isMatched) SeafoamSuccess else MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(30.dp)
                        .graphicsLayer { rotationY = 180f }
                )
            } else {
                Icon(
                    imageVector = Icons.Default.QuestionMark,
                    contentDescription = "Hidden card",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
