package io.github.nosovmihail.sudoku.game

import kotlin.random.Random

/**
 * Difficulty is set by the hardest solving technique a puzzle needs (see [Grader]) and, for the
 * easier levels, by the number of given digits.
 *
 * @param clues stop removing digits once this many are left (0 = remove as many as possible)
 * @param minTier the puzzle must need at least this tier of technique
 * @param maxTier the puzzle must not need more than this tier
 */
enum class Difficulty(val clues: Int, val minTier: Int, val maxTier: Int) {
    EASY(40, 1, 1),
    MEDIUM(34, 1, 1),
    HARD(28, 2, 2),
    EXPERT(0, 3, 3),
    MASTER(0, Grader.STUCK, Grader.STUCK),
}

class Puzzle(val givens: IntArray, val solution: IntArray)

object Generator {
    private const val MAX_ATTEMPTS = 400

    /** Generates a puzzle that is guaranteed to have exactly one solution and the requested grade. */
    fun generate(difficulty: Difficulty, random: Random = Random.Default): Puzzle {
        var best: Puzzle? = null
        var bestTier = 0
        repeat(MAX_ATTEMPTS) {
            val (puzzle, tier) = attempt(difficulty, random)
            if (tier >= difficulty.minTier) return puzzle
            if (tier > bestTier) {
                best = puzzle
                bestTier = tier
            }
        }
        // Could not hit the level exactly: return the hardest puzzle found that is still allowed.
        return checkNotNull(best)
    }

    /** One try: removes digits while the solution stays unique and the grade stays within the level. */
    private fun attempt(difficulty: Difficulty, random: Random): Pair<Puzzle, Int> {
        val solver = Solver(IntArray(81))
        solver.run(limit = 1, random = random)
        val solution = checkNotNull(solver.firstSolution)

        val puzzle = solution.copyOf()
        var clues = 81
        var tier = 1
        for (i in (0 until 81).shuffled(random)) {
            if (clues <= difficulty.clues) break
            val backup = puzzle[i]
            puzzle[i] = 0
            if (Solver.countSolutions(puzzle) != 1) {
                puzzle[i] = backup
                continue
            }
            // Removing digits never makes a puzzle easier, so the tier only goes up.
            val newTier = Grader.rate(puzzle)
            if (newTier > difficulty.maxTier) {
                puzzle[i] = backup
            } else {
                clues--
                tier = newTier
            }
        }
        return Puzzle(givens = puzzle, solution = solution) to tier
    }
}
