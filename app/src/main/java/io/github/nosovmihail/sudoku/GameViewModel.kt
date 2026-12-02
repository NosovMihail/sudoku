package io.github.nosovmihail.sudoku

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.nosovmihail.sudoku.game.Difficulty
import io.github.nosovmihail.sudoku.game.GameState
import io.github.nosovmihail.sudoku.game.Generator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class GameViewModel : ViewModel() {
    private val _state = MutableStateFlow<GameState?>(null)

    /** Null while a new puzzle is being generated. */
    val state: StateFlow<GameState?> = _state.asStateFlow()

    private var job: Job? = null

    init {
        newGame(Difficulty.EASY)
    }

    fun newGame(difficulty: Difficulty) {
        job?.cancel()
        _state.value = null
        job = viewModelScope.launch {
            val puzzle = withContext(Dispatchers.Default) { Generator.generate(difficulty) }
            _state.value = GameState.new(difficulty, puzzle)
        }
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
