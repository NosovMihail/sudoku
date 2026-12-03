package io.github.nosovmihail.sudoku.game

/**
 * Plain-text (de)serialization of [GameState], used to keep the current game between launches.
 *
 * Layout, fields separated by `;`:
 * `v1;difficulty;selected;notesMode;mistakes;hints;givens;solution;values;notes;history`
 * where givens/solution/values are 81 characters, notes are 81 comma-separated bitmasks and
 * history is `|`-separated snapshots of the form `values,notes` (same encodings, `:` between).
 */
object GameStateCodec {
    private const val VERSION = "v1"
    private const val CELLS = 81

    fun encode(state: GameState): String = listOf(
        VERSION,
        state.difficulty.name,
        (state.selected ?: -1).toString(),
        if (state.notesMode) "1" else "0",
        state.mistakes.toString(),
        state.hintsUsed.toString(),
        state.givens.joinToString("") { if (it) "1" else "0" },
        state.solution.joinToString(""),
        state.values.joinToString(""),
        state.notes.joinToString(","),
        state.history.joinToString("|") { it.values.joinToString("") + ":" + it.notes.joinToString(",") },
    ).joinToString(";")

    /** Returns null for anything that is not a well-formed saved game. */
    fun decode(text: String): GameState? = try {
        parse(text)
    } catch (_: RuntimeException) {
        null
    }

    private fun parse(text: String): GameState? {
        val f = text.trim().split(";")
        if (f.size != 11 || f[0] != VERSION) return null

        val difficulty = Difficulty.valueOf(f[1])
        val selected = f[2].toInt().takeIf { it in 0 until CELLS }
        val givens = f[6].also { if (it.length != CELLS) return null }.map { it == '1' }
        val solution = digits(f[7]) ?: return null
        val values = digits(f[8]) ?: return null
        val notes = masks(f[9]) ?: return null
        val history = if (f[10].isEmpty()) {
            emptyList()
        } else {
            f[10].split("|").map { part ->
                val (v, n) = part.split(":").also { if (it.size != 2) return null }
                Snapshot(digits(v) ?: return null, masks(n) ?: return null)
            }
        }
        if (solution.any { it == 0 }) return null

        return GameState(
            difficulty = difficulty,
            givens = givens,
            solution = solution,
            values = values,
            notes = notes,
            selected = selected,
            notesMode = f[3] == "1",
            mistakes = f[4].toInt(),
            hintsUsed = f[5].toInt(),
            history = history,
        )
    }

    private fun digits(s: String): List<Int>? {
        if (s.length != CELLS) return null
        return s.map { c -> (c - '0').also { if (it !in 0..9) return null } }
    }

    private fun masks(s: String): List<Int>? {
        val list = s.split(",").map { it.toInt() }
        return list.takeIf { it.size == CELLS && it.all { m -> m in 0..0x3FE } }
    }
}
