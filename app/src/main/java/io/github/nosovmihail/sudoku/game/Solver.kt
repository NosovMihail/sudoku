package io.github.nosovmihail.sudoku.game

import kotlin.random.Random

/**
 * Backtracking Sudoku solver working on a flat 81-cell grid (0 = empty).
 * Uses bitmasks for rows/columns/boxes and always expands the cell with the fewest candidates.
 */
class Solver(grid: IntArray) {
    private val cells = grid.copyOf()
    private val rows = IntArray(9)
    private val cols = IntArray(9)
    private val boxes = IntArray(9)

    var solutions = 0
        private set
    var firstSolution: IntArray? = null
        private set

    init {
        require(grid.size == 81) { "Grid must have 81 cells" }
        for (i in 0 until 81) {
            val v = cells[i]
            if (v != 0) {
                val bit = 1 shl v
                rows[i / 9] = rows[i / 9] or bit
                cols[i % 9] = cols[i % 9] or bit
                boxes[boxOf(i)] = boxes[boxOf(i)] or bit
            }
        }
    }

    /** Searches until [limit] solutions are found. If [random] is given, digits are tried in random order. */
    fun run(limit: Int, random: Random? = null) {
        solutions = 0
        firstSolution = null
        search(limit, random)
    }

    /** Returns true when the search should stop (limit reached). */
    private fun search(limit: Int, random: Random?): Boolean {
        var best = -1
        var bestMask = 0
        var bestCount = 10
        for (i in 0 until 81) {
            if (cells[i] != 0) continue
            val mask = candidates(i)
            val count = Integer.bitCount(mask)
            if (count < bestCount) {
                best = i
                bestMask = mask
                bestCount = count
                if (count <= 1) break
            }
        }

        if (best == -1) {
            solutions++
            if (firstSolution == null) firstSolution = cells.copyOf()
            return solutions >= limit
        }
        if (bestCount == 0) return false

        var digits = (1..9).filter { (bestMask and (1 shl it)) != 0 }
        if (random != null) digits = digits.shuffled(random)

        val r = best / 9
        val c = best % 9
        val b = boxOf(best)
        for (d in digits) {
            val bit = 1 shl d
            cells[best] = d
            rows[r] = rows[r] or bit
            cols[c] = cols[c] or bit
            boxes[b] = boxes[b] or bit

            val stop = search(limit, random)

            cells[best] = 0
            rows[r] = rows[r] xor bit
            cols[c] = cols[c] xor bit
            boxes[b] = boxes[b] xor bit
            if (stop) return true
        }
        return false
    }

    private fun candidates(i: Int): Int {
        val used = rows[i / 9] or cols[i % 9] or boxes[boxOf(i)]
        return ALL_DIGITS and used.inv()
    }

    companion object {
        private const val ALL_DIGITS = 0x3FE // bits 1..9

        fun boxOf(index: Int): Int = (index / 27) * 3 + (index % 9) / 3

        /** Number of solutions of [grid], counting at most [limit]. */
        fun countSolutions(grid: IntArray, limit: Int = 2): Int =
            Solver(grid).also { it.run(limit) }.solutions
    }
}
