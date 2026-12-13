package com.sudokustudio.core.sudoku

import kotlin.random.Random

data class GeneratedPuzzle(
    val spec: GridSpec,
    val difficulty: Difficulty,
    val givens: IntArray,
    val solution: IntArray,
    val seed: Long
)

object SudokuGenerator {

    // Verified minimal 17-clue 9x9 base puzzles (zero = empty)
    private val SEVENTEEN_CLUE_BASES = listOf(
        "000000010400000000020000000000050407008000300001090000300400200050100000000806000",
        "000000010000002003000400000000000500401600000007100000050000200000080040030910000",
        "000000012000035000000600070700000300000400800100000000000120000080000040050000600"
    )

    fun generate(
        spec: GridSpec,
        difficulty: Difficulty,
        seed: Long = System.nanoTime()
    ): GeneratedPuzzle {
        val random = Random(seed)
        val solution = SudokuSolver.generateFullGrid(spec, random)
        val puzzle = solution.copyOf()
        val targetClues = difficulty.clueTarget(spec)

        // Symmetric removal pairs for visually balanced boards
        val indices = (0 until (spec.cellCount + 1) / 2).toMutableList()
        indices.shuffle(random)

        var clues = spec.cellCount
        for (idx in indices) {
            if (clues <= targetClues) break
            val sym = spec.cellCount - 1 - idx
            val v1 = puzzle[idx]
            val v2 = puzzle[sym]
            if (v1 == 0 && v2 == 0) continue

            val removed = if (idx == sym) 1 else 2
            if (clues - removed < targetClues) continue
            puzzle[idx] = 0
            puzzle[sym] = 0

            if (SudokuSolver.countSolutions(puzzle, spec, limit = 2) == 1) {
                clues -= removed
            } else {
                puzzle[idx] = v1
                puzzle[sym] = v2
            }
        }

        // Single-cell trim if still above targetClues (avoids undershooting on pair removal)
        if (clues > targetClues) {
            val singles = (0 until spec.cellCount).filter { puzzle[it] != 0 }.shuffled(random)
            for (idx in singles) {
                if (clues <= targetClues) break
                val old = puzzle[idx]
                puzzle[idx] = 0
                if (SudokuSolver.countSolutions(puzzle, spec, limit = 2) == 1) {
                    clues--
                } else {
                    puzzle[idx] = old
                }
            }
        }

        return GeneratedPuzzle(
            spec = spec,
            difficulty = difficulty,
            givens = puzzle,
            solution = solution,
            seed = seed
        )
    }

    /**
     * Generates a genuine 17-clue 9x9 unique-solution Sudoku via mathematical isomorphism
     * (digit relabeling, band/stack permutations, and optional transpose) in <1ms.
     */
    fun generate17Clue(seed: Long = System.nanoTime()): GeneratedPuzzle {
        val random = Random(seed)
        val baseStr = SEVENTEEN_CLUE_BASES[random.nextInt(SEVENTEEN_CLUE_BASES.size)]
        val base = IntArray(81) { i -> baseStr[i] - '0' }

        val digitMap = (1..9).shuffled(random)
        val rowBands = (0..2).shuffled(random)
        val colBands = (0..2).shuffled(random)
        val rowMap = IntArray(9)
        val colMap = IntArray(9)
        for (b in 0..2) {
            val rInBand = (0..2).shuffled(random)
            val cInBand = (0..2).shuffled(random)
            for (i in 0..2) {
                rowMap[b * 3 + i] = rowBands[b] * 3 + rInBand[i]
                colMap[b * 3 + i] = colBands[b] * 3 + cInBand[i]
            }
        }
        val transpose = random.nextBoolean()

        val transformed = IntArray(81)
        for (r in 0 until 9) {
            for (c in 0 until 9) {
                val nr = rowMap[r]
                val nc = colMap[c]
                val dstIdx = if (transpose) nc * 9 + nr else nr * 9 + nc
                val v = base[r * 9 + c]
                transformed[dstIdx] = if (v == 0) 0 else digitMap[v - 1]
            }
        }

        val res = SudokuSolver.solveUnique(transformed, GridSpec.GRID_9)
        if (res is SudokuSolver.SolveResult.Unique) {
            return GeneratedPuzzle(
                spec = GridSpec.GRID_9,
                difficulty = Difficulty.MASTER,
                givens = transformed,
                solution = res.solution,
                seed = seed
            )
        }
        return generate(GridSpec.GRID_9, Difficulty.MASTER, seed)
    }

    fun generateDaily(dateKey: String, difficulty: Difficulty): GeneratedPuzzle {
        val hash = ("DAILY:$dateKey:${difficulty.name}").fold(1125899906842597L) { acc, ch ->
            acc * 1315423911L + ch.code
        }
        return generate(GridSpec.GRID_9, difficulty, seed = hash)
    }
}
