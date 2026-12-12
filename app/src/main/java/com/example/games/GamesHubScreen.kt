package com.example.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.AquaWaveBright
import com.example.ui.theme.SeafoamSuccess

enum class MiniGameOption {
    DROPLET_CATCH,
    MEMORY_FLIP,
    TIC_TAC_TOE,
    MERGE_2048
}

private data class GameCatalogCard(
    val option: MiniGameOption,
    val title: String,
    val genre: String,
    val description: String,
    val modesSummary: String,
    val statText: String,
    val icon: ImageVector,
    val accentColor: Color,
    val testTag: String
)

@Composable
fun GamesHubScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scoresStore = remember(context) { GameScoresStore(context) }
    var selectedGame by rememberSaveable { mutableStateOf<MiniGameOption?>(null) }

    BackHandler(enabled = selectedGame != null) {
        selectedGame = null
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        when (selectedGame) {
            MiniGameOption.DROPLET_CATCH -> DropletCatchGame(
                initialBestScore = scoresStore.getDropletBest(),
                onScoreSaved = { scoresStore.saveDropletScore(it) },
                onBack = { selectedGame = null }
            )
            MiniGameOption.MEMORY_FLIP -> MemoryFlipGame(
                getBestMoves = { scoresStore.getMemoryBestMoves(it) },
                onWinSaved = { gridKey, moves -> scoresStore.saveMemoryMoves(gridKey, moves) },
                onBack = { selectedGame = null }
            )
            MiniGameOption.TIC_TAC_TOE -> TicTacToeGame(
                initialTotalWins = scoresStore.getTicTacToeWins(),
                onWinRecorded = { scoresStore.incrementTicTacToeWins() },
                onBack = { selectedGame = null }
            )
            MiniGameOption.MERGE_2048 -> Merge2048Game(
                initialBestScore = scoresStore.get2048Best(),
                onScoreSaved = { scoresStore.save2048Score(it) },
                onBack = { selectedGame = null }
            )
            null -> {
                val bestCatch = scoresStore.getDropletBest()
                val bestMemory = scoresStore.getMemoryBestMoves("4x4")
                val tttWins = scoresStore.getTicTacToeWins()
                val best2048 = scoresStore.get2048Best()

                val games = listOf(
                    GameCatalogCard(
                        option = MiniGameOption.DROPLET_CATCH,
                        title = "Droplet Catch",
                        genre = "Arcade Reflex",
                        description = "Slide your cup to catch pure & golden droplets while dodging storm hazards.",
                        modesSummary = "Options: Chill • Classic • Turbo",
                        statText = "Best: $bestCatch pts",
                        icon = Icons.Default.WaterDrop,
                        accentColor = AquaWaveBright,
                        testTag = "game_option_droplet_catch"
                    ),
                    GameCatalogCard(
                        option = MiniGameOption.MEMORY_FLIP,
                        title = "Memory Flip",
                        genre = "Brain Puzzle",
                        description = "Flip tiles and match hidden symbol pairs in as few moves as possible.",
                        modesSummary = "Options: 4×3 • 4×4 • 4×5",
                        statText = if (bestMemory > 0) "4×4 Best: $bestMemory moves" else "Ready to play",
                        icon = Icons.Default.Psychology,
                        accentColor = SeafoamSuccess,
                        testTag = "game_option_memory_flip"
                    ),
                    GameCatalogCard(
                        option = MiniGameOption.TIC_TAC_TOE,
                        title = "Tic-Tac-Toe",
                        genre = "Strategy",
                        description = "Challenge an unbeatable smart AI, casual bot, or play pass-and-play with a friend.",
                        modesSummary = "Options: Smart Bot • Casual Bot • 2P",
                        statText = "Wins: $tttWins",
                        icon = Icons.Default.Tag,
                        accentColor = MaterialTheme.colorScheme.primary,
                        testTag = "game_option_tic_tac_toe"
                    ),
                    GameCatalogCard(
                        option = MiniGameOption.MERGE_2048,
                        title = "2048 Merge",
                        genre = "Number Puzzle",
                        description = "Swipe or tap arrows to combine matching number tiles all the way to 2048.",
                        modesSummary = "Includes Undo & Best Score",
                        statText = "Best: $best2048",
                        icon = Icons.Default.GridView,
                        accentColor = AmberNotice,
                        testTag = "game_option_2048"
                    )
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SportsEsports,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Game Arcade",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Choose from 4 playable games — all offline & free",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    items(games, key = { it.option.name }) { game ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { selectedGame = game.option }
                                .minimumInteractiveComponentSize()
                                .testTag(game.testTag)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(18.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(game.accentColor.copy(alpha = 0.16f))
                                ) {
                                    Icon(
                                        imageVector = game.icon,
                                        contentDescription = null,
                                        tint = game.accentColor,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = game.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = game.accentColor.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = game.genre,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = game.accentColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = game.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = game.modesSummary,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = game.statText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Play ${game.title}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
