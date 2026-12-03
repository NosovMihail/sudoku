package io.github.nosovmihail.sudoku.game

/**
 * Rates a puzzle by the hardest human technique needed to solve it without guessing.
 *
 * Tiers:
 * 1. naked and hidden singles;
 * 2. locked candidates (pointing / claiming), naked pairs and triples, hidden pairs;
 * 3. hidden triples, X-Wing, Swordfish, XY-Wing;
 * 4. none of the above is enough (the solver gets stuck, so chains or guessing are needed).
 */
class Grader(givens: IntArray) {
    private val values = IntArray(81)
    private val cand = IntArray(81)
    private var tier = 1

    init {
        require(givens.size == 81)
        for (i in 0 until 81) cand[i] = if (givens[i] == 0) ALL else 0
        for (i in 0 until 81) if (givens[i] != 0) place(i, givens[i])
    }

    /** Returns the tier (1..4) of the hardest technique needed. */
    fun rate(): Int {
        while (values.any { it == 0 }) {
            if (values.indices.any { values[it] == 0 && cand[it] == 0 }) return STUCK // contradiction
            if (singles()) continue
            if (tier2()) { tier = maxOf(tier, 2); continue }
            if (tier3()) { tier = maxOf(tier, 3); continue }
            return STUCK
        }
        return tier
    }

    private fun place(i: Int, d: Int) {
        values[i] = d
        cand[i] = 0
        val bit = (1 shl d).inv()
        for (p in PEERS[i]) cand[p] = cand[p] and bit
    }

    /** Removes the digits in [mask] from cell [i]; true if anything changed. */
    private fun eliminate(i: Int, mask: Int): Boolean {
        if (values[i] != 0 || (cand[i] and mask) == 0) return false
        cand[i] = cand[i] and mask.inv()
        return true
    }

    // ---- tier 1 ----------------------------------------------------------------------------

    private fun singles(): Boolean {
        for (i in 0 until 81) {
            if (values[i] == 0 && Integer.bitCount(cand[i]) == 1) {
                place(i, Integer.numberOfTrailingZeros(cand[i]))
                return true
            }
        }
        for (unit in UNITS) {
            for (d in 1..9) {
                var only = -1
                var count = 0
                for (i in unit) {
                    if ((cand[i] and (1 shl d)) != 0) { only = i; count++ }
                }
                if (count == 1) {
                    place(only, d)
                    return true
                }
            }
        }
        return false
    }

    // ---- tier 2 ----------------------------------------------------------------------------

    private fun tier2(): Boolean = lockedCandidates() || nakedSubset(2) || hiddenSubset(2) || nakedSubset(3)

    /** Pointing pairs/triples (box -> line) and claiming (line -> box). */
    private fun lockedCandidates(): Boolean {
        for (d in 1..9) {
            val bit = 1 shl d
            for (b in 0 until 9) {
                val cells = BOXES[b].filter { (cand[it] and bit) != 0 }
                if (cells.size < 2) continue
                if (cells.all { it / 9 == cells[0] / 9 }) {
                    if (ROWS[cells[0] / 9].filter { Solver.boxOf(it) != b }.fold(false) { acc, i -> eliminate(i, bit) or acc }) return true
                }
                if (cells.all { it % 9 == cells[0] % 9 }) {
                    if (COLS[cells[0] % 9].filter { Solver.boxOf(it) != b }.fold(false) { acc, i -> eliminate(i, bit) or acc }) return true
                }
            }
            for (line in ROWS + COLS) {
                val cells = line.filter { (cand[it] and bit) != 0 }
                if (cells.size < 2) continue
                val box = Solver.boxOf(cells[0])
                if (cells.all { Solver.boxOf(it) == box }) {
                    if (BOXES[box].filter { it !in line }.fold(false) { acc, i -> eliminate(i, bit) or acc }) return true
                }
            }
        }
        return false
    }

    /** k cells of a unit whose candidates together are only k digits: those digits go nowhere else. */
    private fun nakedSubset(k: Int): Boolean {
        for (unit in UNITS) {
            val open = unit.filter { values[it] == 0 && Integer.bitCount(cand[it]) in 2..k }
            if (open.size < k) continue
            val picked = IntArray(k)
            if (combos(open.size, k, picked, 0, 0) { idx ->
                    var union = 0
                    for (x in idx) union = union or cand[open[x]]
                    if (Integer.bitCount(union) != k) return@combos false
                    val chosen = idx.map { open[it] }
                    unit.filter { it !in chosen }.fold(false) { acc, i -> eliminate(i, union) or acc }
                }
            ) return true
        }
        return false
    }

    /** k digits of a unit that fit only in k cells: those cells hold nothing else. */
    private fun hiddenSubset(k: Int): Boolean {
        for (unit in UNITS) {
            val digits = (1..9).filter { d ->
                val n = unit.count { (cand[it] and (1 shl d)) != 0 }
                n in 2..k
            }
            if (digits.size < k) continue
            val picked = IntArray(k)
            if (combos(digits.size, k, picked, 0, 0) { idx ->
                    var keep = 0
                    for (x in idx) keep = keep or (1 shl digits[x])
                    val cells = unit.filter { (cand[it] and keep) != 0 }
                    if (cells.size != k) return@combos false
                    cells.fold(false) { acc, i -> eliminate(i, keep.inv() and ALL) or acc }
                }
            ) return true
        }
        return false
    }

    // ---- tier 3 ----------------------------------------------------------------------------

    private fun tier3(): Boolean = fish(2) || xyWing() || hiddenSubset(3) || fish(3)

    /** X-Wing (size 2) and Swordfish (size 3), both by rows and by columns. */
    private fun fish(size: Int): Boolean {
        for (d in 1..9) {
            val bit = 1 shl d
            for (byRows in booleanArrayOf(true, false)) {
                // For each base line: bitmask of cross positions (0..8) where d is a candidate.
                val base = IntArray(9) { l ->
                    var m = 0
                    for (p in 0 until 9) {
                        val cell = if (byRows) l * 9 + p else p * 9 + l
                        if ((cand[cell] and bit) != 0) m = m or (1 shl p)
                    }
                    m
                }
                val usable = (0 until 9).filter { Integer.bitCount(base[it]) in 2..size }
                if (usable.size < size) continue
                val picked = IntArray(size)
                if (combos(usable.size, size, picked, 0, 0) { idx ->
                        var union = 0
                        for (x in idx) union = union or base[usable[x]]
                        if (Integer.bitCount(union) != size) return@combos false
                        val chosen = idx.map { usable[it] }
                        var changed = false
                        for (p in 0 until 9) {
                            if ((union and (1 shl p)) == 0) continue
                            for (l in 0 until 9) {
                                if (l in chosen) continue
                                val cell = if (byRows) l * 9 + p else p * 9 + l
                                changed = eliminate(cell, bit) or changed
                            }
                        }
                        changed
                    }
                ) return true
            }
        }
        return false
    }

    /** Pivot {a,b} with wings {a,c} and {b,c}: c cannot be in any cell that sees both wings. */
    private fun xyWing(): Boolean {
        for (pivot in 0 until 81) {
            if (values[pivot] != 0 || Integer.bitCount(cand[pivot]) != 2) continue
            val wings = PEERS[pivot].filter { values[it] == 0 && Integer.bitCount(cand[it]) == 2 }
            for (w1 in wings) for (w2 in wings) {
                if (w1 >= w2) continue
                val p = cand[pivot]
                val x = cand[w1] and p
                val y = cand[w2] and p
                val common = cand[w1] and cand[w2]
                if (Integer.bitCount(x) != 1 || Integer.bitCount(y) != 1 || x == y) continue
                if (Integer.bitCount(common) != 1 || (common and p) != 0) continue
                if (cand[w1] != (x or common) || cand[w2] != (y or common)) continue
                var changed = false
                for (i in PEERS[w1]) {
                    if (i != pivot && i != w2 && i in PEER_SETS[w2]) changed = eliminate(i, common) or changed
                }
                if (changed) return true
            }
        }
        return false
    }

    /**
     * Calls [action] for every k-combination of indices 0 until n (stored in [picked]);
     * stops and returns true as soon as [action] does.
     */
    private fun combos(n: Int, k: Int, picked: IntArray, depth: Int, start: Int, action: (IntArray) -> Boolean): Boolean {
        if (depth == k) return action(picked)
        for (x in start until n) {
            picked[depth] = x
            if (combos(n, k, picked, depth + 1, x + 1, action)) return true
        }
        return false
    }

    companion object {
        const val STUCK = 4
        private const val ALL = 0x3FE

        private val ROWS = List(9) { r -> IntArray(9) { r * 9 + it } }
        private val COLS = List(9) { c -> IntArray(9) { it * 9 + c } }
        private val BOXES = List(9) { b -> (0 until 81).filter { Solver.boxOf(it) == b }.toIntArray() }
        private val UNITS = ROWS + COLS + BOXES
        private val PEERS = Array(81) { i -> (0 until 81).filter { it != i && GameState.sameUnit(i, it) }.toIntArray() }
        private val PEER_SETS = Array(81) { PEERS[it].toSet() }

        fun rate(givens: IntArray): Int = Grader(givens).rate()
    }
}
