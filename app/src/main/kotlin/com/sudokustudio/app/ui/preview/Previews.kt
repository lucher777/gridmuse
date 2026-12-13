package com.sudokustudio.app.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.sudokustudio.app.data.DifficultyStats
import com.sudokustudio.app.data.SavedGame
import com.sudokustudio.app.data.UserSettings
import com.sudokustudio.app.ui.game.GameUiState
import com.sudokustudio.app.ui.game.SudokuBoardView
import com.sudokustudio.app.ui.theme.SudokuStudioTheme
import com.sudokustudio.app.ui.theme.SudokuThemeId
import com.sudokustudio.core.sudoku.Difficulty
import com.sudokustudio.core.sudoku.GridSpec
import com.sudokustudio.core.sudoku.HintStep
import com.sudokustudio.core.sudoku.TechniqueType

private val sampleGivens = IntArray(81).apply {
    val seed = intArrayOf(
        5, 3, 0, 0, 7, 0, 0, 0, 0,
        6, 0, 0, 1, 9, 5, 0, 0, 0,
        0, 9, 8, 0, 0, 0, 0, 6, 0,
        8, 0, 0, 0, 6, 0, 0, 0, 3,
        4, 0, 0, 8, 0, 3, 0, 0, 1,
        7, 0, 0, 0, 2, 0, 0, 0, 6,
        0, 6, 0, 0, 0, 0, 2, 8, 0,
        0, 0, 0, 4, 1, 9, 0, 0, 5,
        0, 0, 0, 0, 8, 0, 0, 7, 9
    )
    seed.copyInto(this)
}

private val sampleValues = sampleGivens.copyOf().apply {
    this[2] = 4
    this[10] = 7
}

private val sampleNotes = IntArray(81).apply {
    this[3] = (1 shl 2) or (1 shl 6)
    this[5] = (1 shl 2) or (1 shl 4) or (1 shl 8)
    this[11] = (1 shl 2) or (1 shl 4)
}

private val sampleHint = HintStep(
    technique = TechniqueType.HIDDEN_SINGLE,
    targetCell = 20,
    value = 4,
    title = "宫摒除法",
    explanation = "在第 1 宫中，受周围 4 的排除，R3C3 是唯一能填 4 的位置",
    focusUnitCells = listOf(0, 1, 2, 9, 10, 11, 18, 19, 20),
    reasonCells = listOf(2, 11),
    eliminatedFrom = listOf(18)
)

@Preview(name = "棋盘 - 莫兰迪雾蓝", showBackground = true, widthDp = 390)
@Composable
private fun PreviewBoardMistBlue() {
    SudokuStudioTheme(SudokuThemeId.MIST_BLUE) {
        SudokuBoardView(
            state = GameUiState(
                spec = GridSpec.GRID_9,
                difficulty = Difficulty.MEDIUM,
                givens = sampleGivens,
                solution = IntArray(81) { 1 },
                values = sampleValues,
                notes = sampleNotes,
                selectedCell = 3,
                activeHint = sampleHint
            ),
            onCellClick = {},
            onDrawStrokeEnd = {},
            onResumeClick = {}
        )
    }
}

@Preview(name = "棋盘 - 暗夜黑金", showBackground = true, widthDp = 390)
@Composable
private fun PreviewBoardObsidianGold() {
    SudokuStudioTheme(SudokuThemeId.OBSIDIAN_GOLD) {
        SudokuBoardView(
            state = GameUiState(
                spec = GridSpec.GRID_9,
                difficulty = Difficulty.EXPERT,
                givens = sampleGivens,
                solution = IntArray(81) { 1 },
                values = sampleValues,
                notes = sampleNotes,
                selectedCell = 2,
                settings = UserSettings(themeId = SudokuThemeId.OBSIDIAN_GOLD)
            ),
            onCellClick = {},
            onDrawStrokeEnd = {},
            onResumeClick = {}
        )
    }
}

@Preview(name = "棋盘 - 羊皮纸暂停遮罩", showBackground = true, widthDp = 390)
@Composable
private fun PreviewBoardPaused() {
    SudokuStudioTheme(SudokuThemeId.PARCHMENT) {
        SudokuBoardView(
            state = GameUiState(
                spec = GridSpec.GRID_9,
                givens = sampleGivens,
                solution = IntArray(81) { 1 },
                values = sampleValues,
                isPaused = true
            ),
            onCellClick = {},
            onDrawStrokeEnd = {},
            onResumeClick = {}
        )
    }
}

@Suppress("unused")
private fun sampleHomeState() = GameUiState(
    savedGamePreview = SavedGame(
        spec = GridSpec.GRID_9,
        difficulty = Difficulty.HARD,
        dailyDate = null,
        givens = sampleGivens,
        solution = IntArray(81),
        values = sampleValues,
        notes = sampleNotes,
        mistakes = 1,
        elapsedSeconds = 185,
        hintsUsed = 0
    ),
    statsByDifficulty = mapOf(
        Difficulty.EASY to DifficultyStats(started = 12, won = 11, bestSeconds = 142)
    ),
    streaks = 5 to 9
)
