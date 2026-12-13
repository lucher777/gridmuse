package com.sudokustudio.core.sudoku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SudokuEngineTest {

    @Test
    fun generateUniquePuzzlesAcrossAllSpecs() {
        for (spec in GridSpec.entries) {
            for (diff in Difficulty.entries) {
                val puzzle = SudokuGenerator.generate(spec, diff, seed = 42L + spec.size + diff.ordinal)
                assertEquals(spec.cellCount, puzzle.givens.size)
                val clues = puzzle.givens.count { it != 0 }
                assertTrue(
                    "Expected at least ${diff.clueTarget(spec)} clues for $spec / $diff, got $clues",
                    clues >= diff.clueTarget(spec)
                )
                val solved = SudokuSolver.solveUnique(puzzle.givens, spec)
                assertTrue("Expected unique solution for $spec / $diff", solved is SudokuSolver.SolveResult.Unique)
                val s = (solved as SudokuSolver.SolveResult.Unique).solution
                assertTrue(s.contentEquals(puzzle.solution))
            }
        }
    }

    @Test
    fun dailyChallengeIsDeterministic() {
        val a = SudokuGenerator.generateDaily("2026-12-13", Difficulty.MEDIUM)
        val b = SudokuGenerator.generateDaily("2026-12-13", Difficulty.MEDIUM)
        assertTrue(a.givens.contentEquals(b.givens))
        assertTrue(a.solution.contentEquals(b.solution))
    }

    @Test
    fun humanHintFindsValidStep() {
        val p = SudokuGenerator.generate(GridSpec.GRID_9, Difficulty.EASY, seed = 99L)
        val hint = HumanLogicSolver.findNextHint(p.givens, p.solution, GridSpec.GRID_9)
        assertNotNull(hint)
        assertEquals(p.solution[hint!!.targetCell], hint.value)
    }

    @Test
    fun autoCandidatesAndCompletedUnitDetection() {
        val p = SudokuGenerator.generate(GridSpec.GRID_4, Difficulty.BEGINNER, seed = 7L)
        val cands = HumanLogicSolver.computeCandidates(p.givens, GridSpec.GRID_4)
        for (i in 0 until GridSpec.GRID_4.cellCount) {
            if (p.givens[i] == 0) {
                val solBit = 1 shl p.solution[i]
                assertTrue((cands[i] and solBit) != 0)
            }
        }
        val completed = SudokuBoardOps.completedUnitsAt(p.solution, p.solution, GridSpec.GRID_4, 0)
        assertEquals(3, completed.size)
    }

    @Test
    fun seventeenClueIsomorphismGeneratesValidUniquePuzzles() {
        repeat(16) { i ->
            val p = SudokuGenerator.generate17Clue(seed = 1000L + i)
            val clues = p.givens.count { it != 0 }
            assertEquals("Failed on seed ${1000L + i} (clues=$clues)", 17, clues)
            val solved = SudokuSolver.solveUnique(p.givens, GridSpec.GRID_9)
            assertTrue("17-clue puzzle $i must have unique solution", solved is SudokuSolver.SolveResult.Unique)
            assertTrue((solved as SudokuSolver.SolveResult.Unique).solution.contentEquals(p.solution))
        }
    }
}
