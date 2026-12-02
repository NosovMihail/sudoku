package io.github.nosovmihail.sudoku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.nosovmihail.sudoku.GameViewModel
import io.github.nosovmihail.sudoku.R
import io.github.nosovmihail.sudoku.game.Difficulty
import io.github.nosovmihail.sudoku.game.GameState
import androidx.compose.ui.res.stringResource

@Composable
fun SudokuScreen(viewModel: GameViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showNewGame by remember { mutableStateOf(false) }
    var winDismissed by remember(state?.solution) { mutableStateOf(false) }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
                TextButton(onClick = { showNewGame = true }) { Text(stringResource(R.string.new_game)) }
            }

            val s = state
            if (s == null) {
                CircularProgressIndicator(Modifier.padding(48.dp))
            } else {
                GameContent(
                    state = s,
                    onSelect = viewModel::select,
                    onDigit = viewModel::input,
                    onErase = viewModel::erase,
                    onUndo = viewModel::undo,
                    onHint = viewModel::hint,
                    onToggleNotes = viewModel::toggleNotes,
                )
            }
        }
    }

    if (showNewGame) {
        AlertDialog(
            onDismissRequest = { showNewGame = false },
            title = { Text(stringResource(R.string.choose_difficulty)) },
            text = {
                Column {
                    Difficulty.entries.forEach { d ->
                        TextButton(
                            onClick = {
                                showNewGame = false
                                viewModel.newGame(d)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(difficultyName(d)) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showNewGame = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    val s = state
    if (s != null && s.isSolved && !winDismissed) {
        AlertDialog(
            onDismissRequest = { winDismissed = true },
            title = { Text(stringResource(R.string.solved_title)) },
            text = { Text(stringResource(R.string.solved_message, s.mistakes, s.hintsUsed)) },
            confirmButton = {
                TextButton(onClick = {
                    winDismissed = true
                    showNewGame = true
                }) { Text(stringResource(R.string.new_game)) }
            },
            dismissButton = { TextButton(onClick = { winDismissed = true }) { Text(stringResource(R.string.ok)) } },
        )
    }
}

@Composable
private fun difficultyName(d: Difficulty): String = stringResource(
    when (d) {
        Difficulty.EASY -> R.string.difficulty_easy
        Difficulty.MEDIUM -> R.string.difficulty_medium
        Difficulty.HARD -> R.string.difficulty_hard
        Difficulty.EXPERT -> R.string.difficulty_expert
    },
)

@Composable
private fun GameContent(
    state: GameState,
    onSelect: (Int) -> Unit,
    onDigit: (Int) -> Unit,
    onErase: () -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onToggleNotes: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(difficultyName(state.difficulty), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.mistakes, state.mistakes), style = MaterialTheme.typography.titleMedium)
    }

    Board(state, onSelect)

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ToolButton(stringResource(R.string.undo), enabled = state.history.isNotEmpty(), onClick = onUndo, modifier = Modifier.weight(1f))
        ToolButton(stringResource(R.string.erase), enabled = true, onClick = onErase, modifier = Modifier.weight(1f))
        ToolButton(stringResource(R.string.notes), enabled = true, active = state.notesMode, onClick = onToggleNotes, modifier = Modifier.weight(1f))
        ToolButton(stringResource(R.string.hint), enabled = true, onClick = onHint, modifier = Modifier.weight(1f))
    }

    NumberPad(state, onDigit)
}

@Composable
private fun ToolButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
) {
    val content: @Composable () -> Unit = { Text(text, maxLines = 1, style = MaterialTheme.typography.labelMedium) }
    val padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)
    if (active) {
        FilledTonalButton(onClick, modifier, enabled, contentPadding = padding) { content() }
    } else {
        OutlinedButton(onClick, modifier, enabled, contentPadding = padding) { content() }
    }
}

@Composable
private fun NumberPad(state: GameState, onDigit: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (digit in 1..9) {
            val done = state.countCorrect(digit) >= 9
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .alpha(if (done) 0.3f else 1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(enabled = !done) { onDigit(digit) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = digit.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun Board(state: GameState, onSelect: (Int) -> Unit) {
    val lineColor = MaterialTheme.colorScheme.outline
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .border(2.dp, lineColor)
            .drawWithContent {
                drawContent()
                for (k in 1..8) {
                    val width = if (k % 3 == 0) 2.dp.toPx() else 0.5.dp.toPx()
                    val x = size.width * k / 9
                    val y = size.height * k / 9
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), width)
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), width)
                }
            },
    ) {
        Column(Modifier.fillMaxSize()) {
            for (r in 0 until 9) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until 9) {
                        val index = r * 9 + c
                        Cell(
                            state = state,
                            index = index,
                            onClick = { onSelect(index) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Cell(state: GameState, index: Int, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val value = state.values[index]
    val selected = state.selected
    val background = when {
        index == selected -> colors.primaryContainer
        selected != null && value != 0 && state.values[selected] == value -> colors.tertiaryContainer
        selected != null && GameState.sameUnit(index, selected) -> colors.surfaceVariant
        else -> colors.surface
    }

    Box(
        modifier = modifier
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (value != 0) {
            val given = state.givens[index]
            Text(
                text = value.toString(),
                fontSize = 24.sp,
                fontWeight = if (given) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    given -> colors.onSurface
                    value != state.solution[index] -> colors.error
                    else -> colors.primary
                },
            )
        } else if (state.notes[index] != 0) {
            NoteGrid(state.notes[index])
        }
    }
}

@Composable
private fun NoteGrid(mask: Int) {
    Column(Modifier.fillMaxSize().padding(1.dp)) {
        for (r in 0 until 3) {
            Row(Modifier.weight(1f).fillMaxWidth()) {
                for (c in 0 until 3) {
                    val digit = r * 3 + c + 1
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        if ((mask and (1 shl digit)) != 0) {
                            Text(
                                text = digit.toString(),
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
