package io.github.nosovmihail.sudoku.game

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SudokuLogicTest {
    private fun isValidSolution(grid: IntArray): Boolean {
        val full = (1..9).toSet()
        val rows = (0 until 9).all { r -> (0 until 9).map { grid[r * 9 + it] }.toSet() == full }
        val cols = (0 until 9).all { c -> (0 until 9).map { grid[it * 9 + c] }.toSet() == full }
        val boxes = (0 until 9).all { b ->
            (0 until 81).filter { Solver.boxOf(it) == b }.map { grid[it] }.toSet() == full
        }
        return rows && cols && boxes
    }

    @Test
    fun generatedPuzzlesAreValidAndUnique() {
        for (difficulty in Difficulty.entries) {
            val puzzle = Generator.generate(difficulty, Random(42))
            assertTrue("solution must be valid", isValidSolution(puzzle.solution))
            for (i in 0 until 81) {
                if (puzzle.givens[i] != 0) assertEquals(puzzle.solution[i], puzzle.givens[i])
            }
            assertEquals(1, Solver.countSolutions(puzzle.givens))
            val clues = puzzle.givens.count { it != 0 }
            assertTrue("clues=$clues for $difficulty", clues >= 17)
        }
    }

    @Test
    fun solverFindsKnownSolution() {
        val puzzle = Generator.generate(Difficulty.MEDIUM, Random(7))
        val solver = Solver(puzzle.givens).also { it.run(1) }
        assertEquals(puzzle.solution.toList(), solver.firstSolution!!.toList())
    }

    @Test
    fun correctInputKeepsMistakesAndWrongInputCountsOne() {
        val puzzle = Generator.generate(Difficulty.EASY, Random(1))
        var state = GameState.new(Difficulty.EASY, puzzle)
        val empty = state.values.indexOfFirst { it == 0 }
        val right = state.solution[empty]
        val wrong = if (right == 1) 2 else 1

        state = state.select(empty).input(wrong)
        assertEquals(1, state.mistakes)
        assertFalse(state.isSolved)

        state = state.input(right)
        assertEquals(right, state.values[empty])
        assertEquals(1, state.mistakes)
    }

    @Test
    fun undoRestoresPreviousValues() {
        val puzzle = Generator.generate(Difficulty.EASY, Random(3))
        val start = GameState.new(Difficulty.EASY, puzzle)
        val empty = start.values.indexOfFirst { it == 0 }
        val after = start.select(empty).input(start.solution[empty])
        assertEquals(start.values, after.undo().values)
    }

    @Test
    fun hintsEventuallySolveThePuzzle() {
        val puzzle = Generator.generate(Difficulty.EASY, Random(5))
        var state = GameState.new(Difficulty.EASY, puzzle)
        repeat(81) { state = state.hint() }
        assertTrue(state.isSolved)
    }
}
