package io.github.nosovmihail.sudoku

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.nosovmihail.sudoku.game.Difficulty
import io.github.nosovmihail.sudoku.game.GameState
import io.github.nosovmihail.sudoku.game.GameStateCodec
import io.github.nosovmihail.sudoku.game.Generator
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow<GameState?>(null)

    /** Null while a puzzle is being loaded or generated. */
    val state: StateFlow<GameState?> = _state.asStateFlow()

    private val saveFile = File(application.filesDir, "game.txt")
    private var job: Job? = null

    init {
        // Persist every change of the game (writes are conflated, so rapid taps cost nothing).
        viewModelScope.launch(Dispatchers.IO) {
            _state.filterNotNull().collect { saveFile.writeText(GameStateCodec.encode(it)) }
        }
        restoreOrStart()
    }

    private fun restoreOrStart() {
        job = viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching { saveFile.takeIf { it.exists() }?.readText() }.getOrNull()
                    ?.let(GameStateCodec::decode)
            }
            if (saved != null && !saved.isSolved) {
                _state.value = saved
            } else {
                generate(saved?.difficulty ?: Difficulty.EASY)
            }
        }
    }

    fun newGame(difficulty: Difficulty) {
        job?.cancel()
        _state.value = null
        job = viewModelScope.launch { generate(difficulty) }
    }

    private suspend fun generate(difficulty: Difficulty) {
        val puzzle = withContext(Dispatchers.Default) { Generator.generate(difficulty) }
        _state.value = GameState.new(difficulty, puzzle)
    }

    fun select(index: Int) = update { it.select(index) }
    fun input(digit: Int) = update { it.input(digit) }
    fun erase() = update { it.erase() }
    fun undo() = update { it.undo() }
    fun hint() = update { it.hint() }
    fun toggleNotes() = update { it.toggleNotesMode() }
    fun quickNotes() = update { it.quickNotes() }

    private fun update(block: (GameState) -> GameState) {
        _state.update { current -> current?.let(block) }
    }
}
