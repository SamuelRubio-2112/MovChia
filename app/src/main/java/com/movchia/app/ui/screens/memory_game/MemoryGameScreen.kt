package com.movchia.app.ui.screens.memory_game

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movchia.app.data.model.AgeGroup
import com.movchia.app.ui.components.LargeAccessibleButton
import com.movchia.app.ui.components.MovChiaTopBar
import com.movchia.app.ui.theme.ChiaGreen
import com.movchia.app.ui.theme.ChiaNavy
import com.movchia.app.ui.theme.ChiaPink
import com.movchia.app.ui.theme.ChiaSky
import com.movchia.app.ui.theme.ChiaYellow
import com.movchia.app.ui.theme.MovChiaTheme
import com.movchia.app.ui.theme.White
import kotlin.random.Random

/** Juego "Parejas Viales" (Niños): encontrar las parejas de fichas. */
@Composable
fun MemoryGameScreen(
    viewModel: MemoryGameViewModel,
    onBack: () -> Unit,
) {
    val game by viewModel.game.collectAsStateWithLifecycle()
    val totalPoints by viewModel.totalPoints.collectAsStateWithLifecycle()

    MemoryGameContent(
        game = game,
        totalPoints = totalPoints,
        onFlip = viewModel::flip,
        onRestart = viewModel::restart,
        onBack = onBack,
    )
}

@Composable
private fun MemoryGameContent(
    game: MemoryGame,
    totalPoints: Int,
    onFlip: (Int) -> Unit,
    onRestart: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { MovChiaTopBar(title = "Parejas Viales", onBack = onBack) },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
                Column(Modifier.navigationBarsPadding().padding(16.dp)) {
                    if (game.finished) {
                        LargeAccessibleButton(
                            text = "JUGAR OTRA VEZ",
                            onClick = onRestart,
                            containerColor = ChiaGreen,
                            contentColor = ChiaNavy,
                        )
                        Spacer(Modifier.height(8.dp))
                        LargeAccessibleButton(
                            text = "VOLVER",
                            onClick = onBack,
                            containerColor = ChiaYellow,
                            contentColor = ChiaNavy,
                        )
                    } else {
                        LargeAccessibleButton(
                            text = "EMPEZAR DE NUEVO",
                            onClick = onRestart,
                            containerColor = ChiaYellow,
                            contentColor = ChiaNavy,
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            ScoreBar(game, totalPoints)
            if (game.finished) {
                ResultsBlock(game, Modifier.weight(1f))
            } else {
                Board(game, onFlip, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ScoreBar(game: MemoryGame, totalPoints: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Pill(text = "Parejas ${game.pairsFound}/${game.pairs}", color = ChiaSky)
        Pill(text = "Intentos ${game.moves}", color = ChiaPink)
        Pill(text = "$totalPoints ⭐", color = ChiaYellow, textColor = ChiaNavy)
    }
}

@Composable
private fun Pill(text: String, color: androidx.compose.ui.graphics.Color, textColor: androidx.compose.ui.graphics.Color = White) {
    Surface(color = color, shape = MaterialTheme.shapes.large) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun Board(game: MemoryGame, onFlip: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            "Toca dos fichas y encuentra las parejas iguales.",
            style = MaterialTheme.typography.bodyMedium,
            color = ChiaNavy,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        )
        // El tablero se ajusta al alto disponible para que todas las filas queden a la vista.
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val rows = (game.cards.size + COLUMNS - 1) / COLUMNS
            val tileWidth = (maxWidth - GRID_PADDING * 2 - GRID_GAP * (COLUMNS - 1)) / COLUMNS
            val tileHeight = ((maxHeight - GRID_PADDING * 2 - GRID_GAP * (rows - 1)) / rows)
                .coerceAtMost(tileWidth / 0.85f)
            LazyVerticalGrid(
                columns = GridCells.Fixed(COLUMNS),
                contentPadding = PaddingValues(GRID_PADDING),
                horizontalArrangement = Arrangement.spacedBy(GRID_GAP),
                verticalArrangement = Arrangement.spacedBy(GRID_GAP),
                userScrollEnabled = false,
            ) {
                itemsIndexed(game.cards, key = { _, card -> card.id }) { index, card ->
                    MemoryTile(
                        card = card,
                        faceUp = game.isFaceUp(index),
                        matched = card.id in game.matched,
                        height = tileHeight,
                        onClick = { onFlip(index) },
                    )
                }
            }
        }
    }
}

private const val COLUMNS = 3
private val GRID_PADDING = 16.dp
private val GRID_GAP = 12.dp

@Composable
private fun MemoryTile(card: MemoryCard, faceUp: Boolean, matched: Boolean, height: Dp, onClick: () -> Unit) {
    // Giro sencillo: la ficha se "aplasta" horizontalmente y cambia de cara a mitad de camino.
    val rotation by animateFloatAsState(targetValue = if (faceUp) 180f else 0f, label = "flip")
    val showFront = rotation > 90f
    val container by animateColorAsState(
        targetValue = when {
            matched -> ChiaGreen
            showFront -> White
            else -> ChiaSky
        },
        label = "tile",
    )
    Card(
        onClick = onClick,
        enabled = !faceUp,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = container, disabledContainerColor = container),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .height(height)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            },
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (showFront) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    // La cara frontal se dibuja espejada por el giro: se vuelve a girar para leerla bien.
                    modifier = Modifier.graphicsLayer { rotationY = 180f }.padding(6.dp),
                ) {
                    Text(card.item.emoji, fontSize = if (height < 120.dp) 30.sp else 40.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        card.item.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = ChiaNavy,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
            } else {
                Text("?", fontSize = 44.sp, color = White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ResultsBlock(game: MemoryGame, modifier: Modifier = Modifier) {
    val headline = when (game.stars) {
        3 -> "¡Memoria de campeón!"
        2 -> "¡Muy bien!"
        else -> "¡Lo lograste!"
    }
    val message = when (game.stars) {
        3 -> "Encontraste todas las parejas casi sin fallar."
        2 -> "Encontraste todas las parejas. ¡Sigue practicando!"
        else -> "Encontraste todas las parejas. La próxima vez será más fácil."
    }
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(120.dp).background(ChiaYellow, MaterialTheme.shapes.extraLarge),
            contentAlignment = Alignment.Center,
        ) { Text("🏆", fontSize = 64.sp) }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { i ->
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = if (i < game.stars) ChiaYellow else MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.size(44.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(headline, style = MaterialTheme.typography.headlineSmall, color = ChiaNavy, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(message, style = MaterialTheme.typography.bodyLarge, color = ChiaNavy, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Pill(text = "+${game.pointsEarned} puntos en ${game.moves} intentos", color = ChiaGreen, textColor = ChiaNavy)
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun MemoryGamePreview() {
    MovChiaTheme(ageGroup = AgeGroup.KIDS) {
        MemoryGameContent(
            game = MemoryGame.start(random = Random(3)).flip(0),
            totalPoints = 40,
            onFlip = {},
            onRestart = {},
            onBack = {},
        )
    }
}
