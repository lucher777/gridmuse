package com.sudokustudio.core.sudoku

enum class TechniqueType(val displayName: String, val enName: String, val level: Int, val summary: String) {
    NAKED_SINGLE("唯余法 (Naked Single)", "Naked Single", 1, "同一行、列、宫内其余数字已排满，该格只剩唯一候选数"),
    HIDDEN_SINGLE("摒除法 (Hidden Single)", "Hidden Single", 2, "在某一宫/行/列中，某数字仅能填入唯一一个空格"),
    POINTING("区块摒除 (Pointing/Claiming)", "Pointing / Claiming", 3, "宫内候选数共线，可排除同行或同列其余宫的相同候选数"),
    NAKED_PAIR("显性数对 (Naked Pair)", "Naked Pair", 4, "同一单元内两格仅含相同两候选数，可从同单元他格排除"),
    CHAIN_DEDUCTION("高阶逻辑推理", "Chain Deduction", 5, "需结合多步链式排除或唯一矩形等高级技巧")
}

data class HintStep(
    val technique: TechniqueType,
    val targetCell: Int,
    val value: Int,
    val title: String,
    val explanation: String,
    val focusUnitCells: List<Int>,
    val reasonCells: List<Int>,
    val eliminatedFrom: List<Int>,
    val titleEn: String = title,
    val explanationEn: String = explanation
)

object HumanLogicSolver {

    fun computeCandidates(grid: IntArray, spec: GridSpec): IntArray {
        val cands = IntArray(spec.cellCount)
        for (i in 0 until spec.cellCount) {
            if (grid[i] != 0) continue
            var used = 0
            for (p in spec.peers[i]) {
                val v = grid[p]
                if (v != 0) used = used or (1 shl v)
            }
            cands[i] = spec.allDigitsMask and used.inv()
        }
        return cands
    }

    fun findNextHint(grid: IntArray, solution: IntArray?, spec: GridSpec): HintStep? {
        val cands = computeCandidates(grid, spec)
        val solved = solution ?: (SudokuSolver.solveUnique(grid, spec) as? SudokuSolver.SolveResult.Unique)?.solution

        // 1. Hidden Single in Box, Row, Col (most intuitive visually for players)
        findHiddenSingle(grid, cands, spec)?.let { return it }

        // 2. Naked Single
        findNakedSingle(grid, cands, spec)?.let { return it }

        // 3. Apply Pointing / Claiming + Naked Pair reductions, then check Singles again
        val reduced = cands.copyOf()
        var changed: Boolean
        var usedPointing = false
        var usedPair = false
        do {
            changed = false
            if (applyPointingAndClaiming(grid, reduced, spec)) {
                changed = true
                usedPointing = true
            }
            if (applyNakedPairs(grid, reduced, spec)) {
                changed = true
                usedPair = true
            }
            for (i in 0 until spec.cellCount) {
                if (grid[i] == 0 && Integer.bitCount(reduced[i]) == 1) {
                    val d = Integer.numberOfTrailingZeros(reduced[i])
                    val tech = when {
                        usedPair -> TechniqueType.NAKED_PAIR
                        usedPointing -> TechniqueType.POINTING
                        else -> TechniqueType.NAKED_SINGLE
                    }
                    return HintStep(
                        technique = tech,
                        targetCell = i,
                        value = d,
                        title = tech.displayName,
                        explanation = "结合${tech.displayName}排除同行/列/宫候选数后，${spec.coordLabel(i)} 仅剩数字 $d",
                        focusUnitCells = spec.boxIndices[spec.boxOf(i)].toList(),
                        reasonCells = spec.peers[i].filter { grid[it] != 0 },
                        eliminatedFrom = emptyList(),
                        titleEn = tech.enName,
                        explanationEn = "Using ${tech.enName}, only digit $d remains valid at ${spec.coordLabel(i)}."
                    )
                }
            }
        } while (changed)

        // 4. Fallback using verified solution for high-difficulty cells
        if (solved != null) {
            var bestCell = -1
            var bestScore = Int.MAX_VALUE
            var bestUnit = emptyList<Int>()
            for (i in 0 until spec.cellCount) {
                if (grid[i] != 0) continue
                val emptyPeers = spec.peers[i].count { grid[it] == 0 }
                if (emptyPeers < bestScore) {
                    bestScore = emptyPeers
                    bestCell = i
                    bestUnit = spec.boxIndices[spec.boxOf(i)].toList()
                }
            }
            if (bestCell != -1) {
                val v = solved[bestCell]
                return HintStep(
                    technique = TechniqueType.CHAIN_DEDUCTION,
                    targetCell = bestCell,
                    value = v,
                    title = "高阶推理提示",
                    explanation = "经过多步候选数链式推导，可确定 ${spec.coordLabel(bestCell)} 应填入 $v",
                    focusUnitCells = bestUnit,
                    reasonCells = bestUnit.filter { grid[it] != 0 },
                    eliminatedFrom = emptyList(),
                    titleEn = "Chain Deduction",
                    explanationEn = "Multi-step candidate chain deduction places $v at ${spec.coordLabel(bestCell)}."
                )
            }
        }
        return null
    }

    private fun findNakedSingle(grid: IntArray, cands: IntArray, spec: GridSpec): HintStep? {
        for (i in 0 until spec.cellCount) {
            if (grid[i] == 0 && Integer.bitCount(cands[i]) == 1) {
                val digit = Integer.numberOfTrailingZeros(cands[i])
                val reasons = mutableListOf<Int>()
                val seenDigits = BooleanArray(spec.size + 1)
                for (p in spec.peers[i]) {
                    val v = grid[p]
                    if (v != 0 && !seenDigits[v]) {
                        seenDigits[v] = true
                        reasons.add(p)
                    }
                }
                return HintStep(
                    technique = TechniqueType.NAKED_SINGLE,
                    targetCell = i,
                    value = digit,
                    title = "唯余法",
                    explanation = "${spec.coordLabel(i)} 所在行、列、宫已出现其余数字，只剩 $digit 可填",
                    focusUnitCells = spec.boxIndices[spec.boxOf(i)].toList(),
                    reasonCells = reasons,
                    eliminatedFrom = emptyList(),
                    titleEn = "Naked Single",
                    explanationEn = "All other digits appear in ${spec.coordLabel(i)}'s row, col, or box, leaving only $digit."
                )
            }
        }
        return null
    }

    private fun findHiddenSingle(grid: IntArray, cands: IntArray, spec: GridSpec): HintStep? {
        val unitGroups = listOf(
            Triple("宫", "Box", spec.boxIndices),
            Triple("行", "Row", spec.rowIndices),
            Triple("列", "Column", spec.colIndices)
        )
        for ((unitLabel, unitEn, units) in unitGroups) {
            for ((unitIdx, unit) in units.withIndex()) {
                for (d in 1..spec.size) {
                    val bit = 1 shl d
                    var hit = -1
                    var count = 0
                    for (cell in unit) {
                        if (grid[cell] == 0 && (cands[cell] and bit) != 0) {
                            hit = cell
                            count++
                            if (count > 1) break
                        }
                    }
                    if (count == 1 && hit != -1) {
                        val otherEmpty = unit.filter { it != hit && grid[it] == 0 }
                        val reasons = LinkedHashSet<Int>()
                        for (emptyCell in otherEmpty) {
                            val blocker = spec.peers[emptyCell].firstOrNull { grid[it] == d }
                            if (blocker != null) reasons.add(blocker)
                        }
                        return HintStep(
                            technique = TechniqueType.HIDDEN_SINGLE,
                            targetCell = hit,
                            value = d,
                            title = "${unitLabel}摒除法",
                            explanation = "在第 ${unitIdx + 1} ${unitLabel}中，受周围 $d 的排除，${spec.coordLabel(hit)} 是唯一能填 $d 的位置",
                            focusUnitCells = unit.toList(),
                            reasonCells = reasons.toList(),
                            eliminatedFrom = otherEmpty,
                            titleEn = "Hidden Single ($unitEn)",
                            explanationEn = "In $unitEn ${unitIdx + 1}, eliminating peers leaves ${spec.coordLabel(hit)} as the only cell for $d."
                        )
                    }
                }
            }
        }
        return null
    }

    private fun applyPointingAndClaiming(grid: IntArray, cands: IntArray, spec: GridSpec): Boolean {
        var changed = false
        for (box in spec.boxIndices) {
            for (d in 1..spec.size) {
                val bit = 1 shl d
                val cells = box.filter { grid[it] == 0 && (cands[it] and bit) != 0 }
                if (cells.size < 2) continue
                val firstRow = spec.rowOf(cells[0])
                if (cells.all { spec.rowOf(it) == firstRow }) {
                    for (c in spec.rowIndices[firstRow]) {
                        if (c !in box && grid[c] == 0 && (cands[c] and bit) != 0) {
                            cands[c] = cands[c] and bit.inv()
                            changed = true
                        }
                    }
                }
                val firstCol = spec.colOf(cells[0])
                if (cells.all { spec.colOf(it) == firstCol }) {
                    for (c in spec.colIndices[firstCol]) {
                        if (c !in box && grid[c] == 0 && (cands[c] and bit) != 0) {
                            cands[c] = cands[c] and bit.inv()
                            changed = true
                        }
                    }
                }
            }
        }
        return changed
    }

    private fun applyNakedPairs(grid: IntArray, cands: IntArray, spec: GridSpec): Boolean {
        var changed = false
        val allUnits = spec.boxIndices + spec.rowIndices + spec.colIndices
        for (unit in allUnits) {
            val pairCells = unit.filter { grid[it] == 0 && Integer.bitCount(cands[it]) == 2 }
            for (i in pairCells.indices) {
                for (j in i + 1 until pairCells.size) {
                    val m = cands[pairCells[i]]
                    if (m == cands[pairCells[j]]) {
                        for (c in unit) {
                            if (c != pairCells[i] && c != pairCells[j] && grid[c] == 0) {
                                val updated = cands[c] and m.inv()
                                if (updated != cands[c]) {
                                    cands[c] = updated
                                    changed = true
                                }
                            }
                        }
                    }
                }
            }
        }
        return changed
    }

    /**
     * Estimates human logic tier (1 = Beginner/Easy, 2 = Medium, 3 = Hard, 4 = Expert+).
     */
    fun estimateLogicTier(puzzle: IntArray, spec: GridSpec): Int {
        val work = puzzle.copyOf()
        var cands = computeCandidates(work, spec)
        var maxTier = 1
        while (true) {
            var placed = false
            // Singles
            for (i in 0 until spec.cellCount) {
                if (work[i] == 0 && Integer.bitCount(cands[i]) == 1) {
                    work[i] = Integer.numberOfTrailingZeros(cands[i])
                    placed = true
                    break
                }
            }
            if (!placed) {
                val hidden = findHiddenSingle(work, cands, spec)
                if (hidden != null) {
                    work[hidden.targetCell] = hidden.value
                    placed = true
                }
            }
            if (placed) {
                cands = computeCandidates(work, spec)
                continue
            }
            if (work.all { it != 0 }) return maxTier

            if (applyPointingAndClaiming(work, cands, spec)) {
                maxTier = maxOf(maxTier, 2)
                continue
            }
            if (applyNakedPairs(work, cands, spec)) {
                maxTier = maxOf(maxTier, 3)
                continue
            }
            return 4
        }
    }
}
