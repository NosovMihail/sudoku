package io.github.nosovmihail.sudoku.game

import kotlin.random.Random

/** Difficulty is controlled by the number of given digits (fewer clues = harder). */
enum class Difficulty(val clues: Int) {
    EASY(40),
    MEDIUM(34),
    HARD(29),
    EXPERT(25),
}

class Puzzle(val givens: IntArray, val solution: IntArray)

object Generator {
    /** Generates a puzzle that is guaranteed to have exactly one solution. */
    fun generate(difficulty: Difficulty, random: Random = Random.Default): Puzzle {
        val solver = Solver(IntArray(81))
        solver.run(limit = 1, random = random)
        val solution = checkNotNull(solver.firstSolution)

        val puzzle = solution.copyOf()
        var clues = 81
        for (i in (0 until 81).shuffled(random)) {
            if (clues <= difficulty.clues) break
            val backup = puzzle[i]
            puzzle[i] = 0
            if (Solver.countSolutions(puzzle) == 1) clues-- else puzzle[i] = backup
        }
        return Puzzle(givens = puzzle, solution = solution)
    }
}
