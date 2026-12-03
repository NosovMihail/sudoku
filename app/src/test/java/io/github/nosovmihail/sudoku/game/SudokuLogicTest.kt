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

    private fun newGame(seed: Int) =
        GameState.new(Difficulty.MEDIUM, Generator.generate(Difficulty.MEDIUM, Random(seed)))

    @Test
    fun noteContradictingTheBoardIsRejected() {
        val start = newGame(11)
        val cell = start.values.indices.first { start.values[it] == 0 }
        // A digit that already stands in the cell's row/column/box.
        val clash = start.values.indices
            .first { it != cell && start.values[it] != 0 && GameState.sameUnit(cell, it) }
            .let { start.values[it] }

        val after = start.select(cell).toggleNotesMode().input(clash)
        assertEquals(0, after.notes[cell])
        assertTrue("rejected note must not create an undo step", after.history.isEmpty())
    }

    @Test
    fun possibleNoteCanBeAddedAndRemoved() {
        val start = newGame(12)
        val cell = start.values.indices.first { start.values[it] == 0 }
        val digit = (1..9).first { (start.candidates(cell) and (1 shl it)) != 0 }

        val added = start.select(cell).toggleNotesMode().input(digit)
        assertEquals(1 shl digit, added.notes[cell])
        assertEquals(0, added.input(digit).notes[cell])
    }

    @Test
    fun quickNotesFillEveryEmptyCellWithItsCandidates() {
        val start = newGame(13)
        val filled = start.quickNotes()

        for (i in 0 until 81) {
            if (start.values[i] != 0) {
                assertEquals("filled cell $i has no notes", 0, filled.notes[i])
            } else {
                assertEquals(start.candidates(i), filled.notes[i])
                // The true digit is always among the candidates.
                assertTrue((filled.notes[i] and (1 shl start.solution[i])) != 0)
                // No digit that already stands in a peer cell.
                for (j in 0 until 81) {
                    if (j != i && start.values[j] != 0 && GameState.sameUnit(i, j)) {
                        assertEquals(0, filled.notes[i] and (1 shl start.values[j]))
                    }
                }
            }
        }
        assertEquals(start.notes, filled.undo().notes)
    }

    @Test
    fun quickNotesTwiceDoesNotAddUndoSteps() {
        val once = newGame(14).quickNotes()
        assertEquals(once.history.size, once.quickNotes().history.size)
    }

    @Test
    fun savedGameRoundTripsExactly() {
        val start = newGame(21)
        val cell = start.values.indices.first { start.values[it] == 0 }
        val played = start.quickNotes().select(cell).input(start.solution[cell])
            .toggleNotesMode().select(cell).input(1)
        val restored = GameStateCodec.decode(GameStateCodec.encode(played))
        assertEquals(played, restored)
        assertTrue(played.history.isNotEmpty())
    }

    @Test
    fun corruptSaveIsRejected() {
        assertEquals(null, GameStateCodec.decode(""))
        assertEquals(null, GameStateCodec.decode("v1;EASY;1"))
        val good = GameStateCodec.encode(newGame(22))
        assertEquals(null, GameStateCodec.decode(good.replace("v1", "v9")))
        assertEquals(null, GameStateCodec.decode(good.take(good.length / 2)))
    }

    @Test
    fun everyLevelNeedsExactlyItsTechniqueTier() {
        for (difficulty in Difficulty.entries) {
            for (seed in 1..5) {
                val puzzle = Generator.generate(difficulty, Random(seed))
                val tier = Grader.rate(puzzle.givens)
                assertTrue("$difficulty seed=$seed tier=$tier", tier in difficulty.minTier..difficulty.maxTier)
                assertEquals(1, Solver.countSolutions(puzzle.givens))
            }
        }
    }

    @Test
    fun levelsGetHarderInOrder() {
        val tiers = Difficulty.entries.map { Grader.rate(Generator.generate(it, Random(77)).givens) }
        assertEquals(tiers.sorted(), tiers)
        assertEquals(listOf(1, 1, 2, 3, 4), tiers)
    }

    @Test
    fun hintsEventuallySolveThePuzzle() {
        val puzzle = Generator.generate(Difficulty.EASY, Random(5))
        var state = GameState.new(Difficulty.EASY, puzzle)
        repeat(81) { state = state.hint() }
        assertTrue(state.isSolved)
    }
}
