package com.sudokustudio.core.sudoku

data class BoardSnapshot(
    val values: IntArray,
    val notes: IntArray,
    val mistakes: Int
)

enum class UnitKind { ROW, COL, BOX }

data class CompletedUnit(val kind: UnitKind, val unitIndex: Int, val cells: IntArray)

object SudokuBoardOps {

    fun hasConflict(values: IntArray, spec: GridSpec, idx: Int): Boolean {
        val v = values[idx]
        if (v == 0) return false
        for (p in spec.peers[idx]) {
            if (values[p] == v) return true
        }
        return false
    }

    fun isCellWrong(values: IntArray, solution: IntArray, idx: Int): Boolean {
        val v = values[idx]
        return v != 0 && v != solution[idx]
    }

    fun completedDigits(values: IntArray, solution: IntArray, spec: GridSpec): Set<Int> {
        val counts = IntArray(spec.size + 1)
        val wrongDigit = BooleanArray(spec.size + 1)
        for (i in 0 until spec.cellCount) {
            val v = values[i]
            if (v in 1..spec.size) {
                counts[v]++
                if (v != solution[i]) wrongDigit[v] = true
            }
        }
        val result = HashSet<Int>()
        for (d in 1..spec.size) {
            if (counts[d] == spec.size && !wrongDigit[d]) result.add(d)
        }
        return result
    }

    fun digitRemainingCounts(values: IntArray, spec: GridSpec): IntArray {
        val counts = IntArray(spec.size + 1) { spec.size }
        for (v in values) {
            if (v in 1..spec.size) counts[v] = (counts[v] - 1).coerceAtLeast(0)
        }
        return counts
    }

    fun completedUnitsAt(values: IntArray, solution: IntArray, spec: GridSpec, idx: Int): List<CompletedUnit> {
        val list = mutableListOf<CompletedUnit>()
        fun checkUnit(kind: UnitKind, unitIdx: Int, cells: IntArray) {
            for (c in cells) {
                if (values[c] == 0 || values[c] != solution[c]) return
            }
            list.add(CompletedUnit(kind, unitIdx, cells))
        }
        val r = spec.rowOf(idx)
        val c = spec.colOf(idx)
        val b = spec.boxOf(idx)
        checkUnit(UnitKind.ROW, r, spec.rowIndices[r])
        checkUnit(UnitKind.COL, c, spec.colIndices[c])
        checkUnit(UnitKind.BOX, b, spec.boxIndices[b])
        return list
    }

    fun isSolved(values: IntArray, solution: IntArray): Boolean = values.contentEquals(solution)

    /**
     * Clears candidate bit [digit] from all peers of [idx] (used when placing a digit).
     */
    fun clearPeerNotes(notes: IntArray, spec: GridSpec, idx: Int, digit: Int): IntArray {
        val next = notes.copyOf()
        val clearMask = (1 shl digit).inv()
        next[idx] = 0
        for (p in spec.peers[idx]) {
            next[p] = next[p] and clearMask
        }
        return next
    }
}
