package io.github.nosovmihail.sudoku.game

/** Undo snapshot: values and pencil-mark bitmasks (bit n set = note n). */
data class Snapshot(val values: List<Int>, val notes: List<Int>)

/** Immutable game state; every action returns a new instance. */
data class GameState(
    val difficulty: Difficulty,
    val givens: List<Boolean>,
    val solution: List<Int>,
    val values: List<Int>,
    val notes: List<Int>,
    val selected: Int? = null,
    val notesMode: Boolean = false,
    val mistakes: Int = 0,
    val hintsUsed: Int = 0,
    val history: List<Snapshot> = emptyList(),
) {
    val isSolved: Boolean get() = values == solution

    /** How many times [digit] is correctly placed on the board. */
    fun countCorrect(digit: Int): Int = values.indices.count { values[it] == digit && solution[it] == digit }

    fun select(index: Int): GameState = copy(selected = index)

    fun toggleNotesMode(): GameState = copy(notesMode = !notesMode)

    /**
     * Bitmask (bit n = digit n) of digits that do not already stand correctly in the row, column
     * or box of [index]. Wrong digits typed by the player are ignored, so a mistake never hides
     * a real candidate.
     */
    fun candidates(index: Int): Int {
        var used = 0
        for (j in values.indices) {
            if (j != index && values[j] != 0 && values[j] == solution[j] && sameUnit(index, j)) {
                used = used or (1 shl values[j])
            }
        }
        return ALL_DIGITS and used.inv()
    }

    /** Whether pressing [digit] in notes mode would change the notes of cell [index]. */
    fun canNote(index: Int, digit: Int): Boolean {
        val alreadyNoted = (notes[index] and (1 shl digit)) != 0
        return alreadyNoted || (candidates(index) and (1 shl digit)) != 0
    }

    /** Fills every empty cell with all of its possible candidates (replaces existing notes). */
    fun quickNotes(): GameState {
        val newNotes = List(81) { i -> if (values[i] == 0) candidates(i) else 0 }
        if (newNotes == notes) return this
        return copy(notes = newNotes, history = history + Snapshot(values, notes))
    }

    /** Whether the cell can still be edited (not a given and not already correct). */
    private fun editable(i: Int): Boolean = !givens[i] && values[i] != solution[i]

    fun input(digit: Int): GameState {
        val i = selected ?: return this
        if (!editable(i)) return this

        if (notesMode) {
            if (values[i] != 0) return this
            // Removing an existing note is always allowed; adding one must not contradict the board.
            if (!canNote(i, digit)) return this
            return copy(
                notes = notes.with(i, notes[i] xor (1 shl digit)),
                history = history + Snapshot(values, notes),
            )
        }

        if (values[i] == digit) return this
        val wrong = digit != solution[i]
        val newNotes = if (wrong) notes.with(i, 0) else clearPeerNotes(notes.with(i, 0), i, digit)
        return copy(
            values = values.with(i, digit),
            notes = newNotes,
            mistakes = if (wrong) mistakes + 1 else mistakes,
            history = history + Snapshot(values, notes),
        )
    }

    fun erase(): GameState {
        val i = selected ?: return this
        if (!editable(i) || (values[i] == 0 && notes[i] == 0)) return this
        return copy(
            values = values.with(i, 0),
            notes = notes.with(i, 0),
            history = history + Snapshot(values, notes),
        )
    }

    fun undo(): GameState {
        val last = history.lastOrNull() ?: return this
        return copy(values = last.values, notes = last.notes, history = history.dropLast(1))
    }

    /** Fills the selected cell (or the first unsolved one) with the correct digit. */
    fun hint(): GameState {
        val target = selected?.takeIf { editable(it) }
            ?: values.indices.firstOrNull { editable(it) }
            ?: return this
        val digit = solution[target]
        return copy(
            values = values.with(target, digit),
            notes = clearPeerNotes(notes.with(target, 0), target, digit),
            selected = target,
            hintsUsed = hintsUsed + 1,
            history = history + Snapshot(values, notes),
        )
    }

    private fun clearPeerNotes(notes: List<Int>, index: Int, digit: Int): List<Int> {
        val mask = (1 shl digit).inv()
        return notes.mapIndexed { j, n -> if (j != index && sameUnit(index, j)) n and mask else n }
    }

    companion object {
        private const val ALL_DIGITS = 0x3FE // bits 1..9

        fun new(difficulty: Difficulty, puzzle: Puzzle) = GameState(
            difficulty = difficulty,
            givens = puzzle.givens.map { it != 0 },
            solution = puzzle.solution.toList(),
            values = puzzle.givens.toList(),
            notes = List(81) { 0 },
        )

        /** True if two cells share a row, column or 3x3 box. */
        fun sameUnit(a: Int, b: Int): Boolean =
            a / 9 == b / 9 || a % 9 == b % 9 || Solver.boxOf(a) == Solver.boxOf(b)
    }
}

private fun List<Int>.with(index: Int, value: Int): List<Int> =
    toMutableList().also { it[index] = value }
