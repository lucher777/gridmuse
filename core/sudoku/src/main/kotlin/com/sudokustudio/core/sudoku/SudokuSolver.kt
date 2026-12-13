package com.sudokustudio.core.sudoku

import kotlin.random.Random

object SudokuSolver {

    sealed class SolveResult {
        data class Unique(val solution: IntArray) : SolveResult()
        data object MultipleSolutions : SolveResult()
        data object NoSolution : SolveResult()
    }

    fun solveUnique(puzzle: IntArray, spec: GridSpec): SolveResult {
        require(puzzle.size == spec.cellCount)
        val grid = puzzle.copyOf()
        val rowMask = IntArray(spec.size)
        val colMask = IntArray(spec.size)
        val boxMask = IntArray(spec.size)

        for (i in 0 until spec.cellCount) {
            val v = grid[i]
            if (v == 0) continue
            if (v !in 1..spec.size) return SolveResult.NoSolution
            val bit = 1 shl v
            val r = spec.rowOf(i)
            val c = spec.colOf(i)
            val b = spec.boxOf(i)
            if ((rowMask[r] and bit) != 0 || (colMask[c] and bit) != 0 || (boxMask[b] and bit) != 0) {
                return SolveResult.NoSolution
            }
            rowMask[r] = rowMask[r] or bit
            colMask[c] = colMask[c] or bit
            boxMask[b] = boxMask[b] or bit
        }

        var found: IntArray? = null
        var count = 0

        fun dfs() {
            if (count >= 2) return
            var bestIdx = -1
            var bestCand = 0
            var bestBits = Int.MAX_VALUE

            for (i in 0 until spec.cellCount) {
                if (grid[i] != 0) continue
                val r = spec.rowOf(i)
                val c = spec.colOf(i)
                val b = spec.boxOf(i)
                val used = rowMask[r] or colMask[c] or boxMask[b]
                val cand = spec.allDigitsMask and used.inv()
                val bits = Integer.bitCount(cand)
                if (bits == 0) return
                if (bits < bestBits) {
                    bestBits = bits
                    bestIdx = i
                    bestCand = cand
                    if (bits == 1) break
                }
            }

            if (bestIdx == -1) {
                count++
                if (count == 1) found = grid.copyOf()
                return
            }

            val r = spec.rowOf(bestIdx)
            val c = spec.colOf(bestIdx)
            val b = spec.boxOf(bestIdx)
            var m = bestCand
            while (m != 0) {
                val bit = Integer.lowestOneBit(m)
                val digit = Integer.numberOfTrailingZeros(bit)
                grid[bestIdx] = digit
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[b] = boxMask[b] or bit

                dfs()

                grid[bestIdx] = 0
                rowMask[r] = rowMask[r] and bit.inv()
                colMask[c] = colMask[c] and bit.inv()
                boxMask[b] = boxMask[b] and bit.inv()
                if (count >= 2) return
                m = m xor bit
            }
        }

        dfs()
        return when (count) {
            0 -> SolveResult.NoSolution
            1 -> SolveResult.Unique(found!!)
            else -> SolveResult.MultipleSolutions
        }
    }

    fun countSolutions(puzzle: IntArray, spec: GridSpec, limit: Int = 2): Int {
        val grid = puzzle.copyOf()
        val rowMask = IntArray(spec.size)
        val colMask = IntArray(spec.size)
        val boxMask = IntArray(spec.size)

        for (i in 0 until spec.cellCount) {
            val v = grid[i]
            if (v == 0) continue
            val bit = 1 shl v
            val r = spec.rowOf(i)
            val c = spec.colOf(i)
            val b = spec.boxOf(i)
            if ((rowMask[r] and bit) != 0 || (colMask[c] and bit) != 0 || (boxMask[b] and bit) != 0) {
                return 0
            }
            rowMask[r] = rowMask[r] or bit
            colMask[c] = colMask[c] or bit
            boxMask[b] = boxMask[b] or bit
        }

        var count = 0
        fun dfs() {
            if (count >= limit) return
            var bestIdx = -1
            var bestCand = 0
            var bestBits = Int.MAX_VALUE
            for (i in 0 until spec.cellCount) {
                if (grid[i] != 0) continue
                val used = rowMask[spec.rowOf(i)] or colMask[spec.colOf(i)] or boxMask[spec.boxOf(i)]
                val cand = spec.allDigitsMask and used.inv()
                val bits = Integer.bitCount(cand)
                if (bits == 0) return
                if (bits < bestBits) {
                    bestBits = bits
                    bestIdx = i
                    bestCand = cand
                    if (bits == 1) break
                }
            }
            if (bestIdx == -1) {
                count++
                return
            }
            val r = spec.rowOf(bestIdx)
            val c = spec.colOf(bestIdx)
            val b = spec.boxOf(bestIdx)
            var m = bestCand
            while (m != 0) {
                val bit = Integer.lowestOneBit(m)
                val d = Integer.numberOfTrailingZeros(bit)
                grid[bestIdx] = d
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[b] = boxMask[b] or bit
                dfs()
                grid[bestIdx] = 0
                rowMask[r] = rowMask[r] and bit.inv()
                colMask[c] = colMask[c] and bit.inv()
                boxMask[b] = boxMask[b] and bit.inv()
                if (count >= limit) return
                m = m xor bit
            }
        }
        dfs()
        return count
    }

    fun generateFullGrid(spec: GridSpec, random: Random): IntArray {
        val grid = IntArray(spec.cellCount)
        val rowMask = IntArray(spec.size)
        val colMask = IntArray(spec.size)
        val boxMask = IntArray(spec.size)
        val digits = IntArray(spec.size) { it + 1 }

        fun fill(idx: Int): Boolean {
            if (idx == spec.cellCount) return true
            val r = spec.rowOf(idx)
            val c = spec.colOf(idx)
            val b = spec.boxOf(idx)
            val used = rowMask[r] or colMask[c] or boxMask[b]
            val shuffled = digits.copyOf()
            for (i in shuffled.size - 1 downTo 1) {
                val j = random.nextInt(i + 1)
                val tmp = shuffled[i]
                shuffled[i] = shuffled[j]
                shuffled[j] = tmp
            }
            for (d in shuffled) {
                val bit = 1 shl d
                if ((used and bit) != 0) continue
                grid[idx] = d
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[b] = boxMask[b] or bit
                if (fill(idx + 1)) return true
                grid[idx] = 0
                rowMask[r] = rowMask[r] and bit.inv()
                colMask[c] = colMask[c] and bit.inv()
                boxMask[b] = boxMask[b] and bit.inv()
            }
            return false
        }

        fill(0)
        return grid
    }
}
