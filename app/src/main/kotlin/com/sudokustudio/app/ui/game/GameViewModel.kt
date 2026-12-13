package com.sudokustudio.app.ui.game

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sudokustudio.app.data.DifficultyStats
import com.sudokustudio.app.data.GameRepository
import com.sudokustudio.app.data.SavedGame
import com.sudokustudio.app.data.UserSettings
import com.sudokustudio.app.online.LeaderboardCategory
import com.sudokustudio.app.online.LeaderboardSnapshot
import com.sudokustudio.app.online.PlatformOnline
import com.sudokustudio.app.online.ProfileSaveResult
import com.sudokustudio.app.ui.effects.SoundAndHaptics
import com.sudokustudio.app.ui.effects.SoundStyle
import com.sudokustudio.app.ui.theme.AppLanguage
import com.sudokustudio.app.ui.theme.SudokuThemeId
import com.sudokustudio.core.sudoku.BoardSnapshot
import com.sudokustudio.core.sudoku.ChallengeMode
import com.sudokustudio.core.sudoku.Difficulty
import com.sudokustudio.core.sudoku.GridSpec
import com.sudokustudio.core.sudoku.HintStep
import com.sudokustudio.core.sudoku.HumanLogicSolver
import com.sudokustudio.core.sudoku.RankTier
import com.sudokustudio.core.sudoku.SudokuBoardOps
import com.sudokustudio.core.sudoku.SudokuGenerator
import com.sudokustudio.core.sudoku.SudokuSolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class DrawStroke(
    val points: List<Offset> // normalized 0..1 on board
)

data class GameUiState(
    val isLoading: Boolean = false,
    val spec: GridSpec = GridSpec.GRID_9,
    val difficulty: Difficulty = Difficulty.EASY,
    val challengeMode: ChallengeMode = ChallengeMode.STANDARD,
    val timeLimitSeconds: Int? = null,
    val isTimedOut: Boolean = false,
    val dailyDate: String? = null,
    val givens: IntArray = IntArray(81),
    val solution: IntArray = IntArray(81),
    val values: IntArray = IntArray(81),
    val notes: IntArray = IntArray(81),
    val selectedCell: Int? = null,
    val lockedDigit: Int? = null,
    val notesMode: Boolean = false,
    val drawMode: Boolean = false,
    val drawStrokes: List<DrawStroke> = emptyList(),
    val mistakes: Int = 0,
    val elapsedSeconds: Int = 0,
    val hintsUsed: Int = 0,
    val isPaused: Boolean = false,
    val isGameOver: Boolean = false,
    val isVictory: Boolean = false,
    val activeHint: HintStep? = null,
    val waveTrigger: Int = 0,
    val waveCellOrder: Map<Int, Int> = emptyMap(),
    val errorShakeCell: Int? = null,
    val errorShakeTrigger: Int = 0,
    val placedPopCell: Int? = null,
    val placedPopTrigger: Int = 0,
    val victoryTrigger: Int = 0,
    val canUndo: Boolean = false,
    val settings: UserSettings = UserSettings(),
    val savedGamePreview: SavedGame? = null,
    val statsByDifficulty: Map<Difficulty, DifficultyStats> = emptyMap(),
    val streaks: Pair<Int, Int> = 0 to 0,
    val completedDailies: Map<String, Int> = emptyMap(),
    val rankWins: Int = 0,
    val challengeWins: Map<ChallengeMode, Int> = emptyMap(),
    val leaderboardCategory: LeaderboardCategory = LeaderboardCategory.WINS,
    val leaderboardSnapshot: LeaderboardSnapshot? = null,
    val leaderboardLoading: Boolean = false,
    val leaderboardSaving: Boolean = false,
    val leaderboardError: String? = null,
    val leaderboardProfileError: String? = null
) {
    val effectiveMistakeLimit: Int?
        get() = challengeMode.overrideMistakeLimit ?: difficulty.mistakeLimit
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = GameRepository(application)
    val fx = SoundAndHaptics(application)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<BoardSnapshot>()
    private var timerJob: Job? = null

    init {
        val settings = repo.loadSettings()
        fx.soundEnabled = settings.soundEnabled
        fx.soundStyle = settings.soundStyle
        fx.hapticsEnabled = settings.hapticsEnabled
        refreshMetaState(settings)
        if (PlatformOnline.isSupported && settings.analyticsEnabled) {
            emitTelemetry(event = "session", overrideSettings = settings)
        }
    }

    fun refreshMetaState(settings: UserSettings = _uiState.value.settings) {
        val saved = repo.loadSavedGame()
        val statsMap = Difficulty.entries.associateWith { repo.loadStatsFor(it) }
        val streaks = repo.getStreaks()
        val dailies = repo.getCompletedDailies()
        val rankWins = repo.getRankWins()
        val chWins = repo.getChallengeWins()
        _uiState.update {
            it.copy(
                settings = settings,
                savedGamePreview = saved,
                statsByDifficulty = statsMap,
                streaks = streaks,
                completedDailies = dailies,
                rankWins = rankWins,
                challengeWins = chWins
            )
        }
    }

    fun startChallenge(mode: ChallengeMode) {
        val today = todayDateKey()
        val rankDiff = RankTier.forWins(_uiState.value.rankWins).difficulty
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val generated = withContext(Dispatchers.Default) {
                when (mode) {
                    ChallengeMode.DAILY_PEAK -> SudokuGenerator.generateDaily(today, Difficulty.MEDIUM)
                    ChallengeMode.SPEED_BLITZ -> SudokuGenerator.generate(GridSpec.GRID_6, Difficulty.HARD)
                    ChallengeMode.ONE_LIFE -> SudokuGenerator.generate(GridSpec.GRID_9, Difficulty.MEDIUM)
                    ChallengeMode.CLUE_17 -> SudokuGenerator.generate17Clue()
                    ChallengeMode.RANK_TRIAL -> SudokuGenerator.generate(GridSpec.GRID_9, rankDiff)
                    ChallengeMode.STANDARD -> SudokuGenerator.generate(GridSpec.GRID_9, Difficulty.EASY)
                }
            }
            undoStack.clear()
            repo.recordGameStarted(generated.difficulty)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    spec = generated.spec,
                    difficulty = generated.difficulty,
                    challengeMode = mode,
                    timeLimitSeconds = mode.timeLimitSeconds,
                    isTimedOut = false,
                    dailyDate = if (mode == ChallengeMode.DAILY_PEAK) today else null,
                    givens = generated.givens,
                    solution = generated.solution,
                    values = generated.givens.copyOf(),
                    notes = IntArray(generated.spec.cellCount),
                    selectedCell = null,
                    lockedDigit = if (it.settings.fastInputMode) 1 else null,
                    notesMode = false,
                    drawMode = false,
                    drawStrokes = emptyList(),
                    mistakes = 0,
                    elapsedSeconds = 0,
                    hintsUsed = 0,
                    isPaused = false,
                    isGameOver = false,
                    isVictory = false,
                    activeHint = null,
                    waveCellOrder = emptyMap(),
                    canUndo = false
                )
            }
            persistCurrentGame()
            refreshMetaState()
            startTimer()
            emitTelemetry(
                event = "game_start",
                spec = generated.spec.size,
                difficulty = generated.difficulty.name,
                mode = mode.name
            )
        }
    }

    fun startNewGame(spec: GridSpec, difficulty: Difficulty, dailyDate: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val generated = withContext(Dispatchers.Default) {
                if (dailyDate != null) {
                    SudokuGenerator.generateDaily(dailyDate, difficulty)
                } else {
                    SudokuGenerator.generate(spec, difficulty)
                }
            }
            undoStack.clear()
            repo.recordGameStarted(difficulty)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    spec = generated.spec,
                    difficulty = generated.difficulty,
                    challengeMode = if (dailyDate != null) ChallengeMode.DAILY_PEAK else ChallengeMode.STANDARD,
                    timeLimitSeconds = null,
                    isTimedOut = false,
                    dailyDate = dailyDate,
                    givens = generated.givens,
                    solution = generated.solution,
                    values = generated.givens.copyOf(),
                    notes = IntArray(generated.spec.cellCount),
                    selectedCell = null,
                    lockedDigit = if (it.settings.fastInputMode) 1 else null,
                    notesMode = false,
                    drawMode = false,
                    drawStrokes = emptyList(),
                    mistakes = 0,
                    elapsedSeconds = 0,
                    hintsUsed = 0,
                    isPaused = false,
                    isGameOver = false,
                    isVictory = false,
                    activeHint = null,
                    waveCellOrder = emptyMap(),
                    canUndo = false
                )
            }
            persistCurrentGame()
            refreshMetaState()
            startTimer()
            emitTelemetry(
                event = "game_start",
                spec = generated.spec.size,
                difficulty = generated.difficulty.name,
                mode = if (dailyDate != null) ChallengeMode.DAILY_PEAK.name else ChallengeMode.STANDARD.name
            )
        }
    }

    fun resumeSavedGame(): Boolean {
        val saved = repo.loadSavedGame() ?: return false
        undoStack.clear()
        _uiState.update {
            it.copy(
                isLoading = false,
                spec = saved.spec,
                difficulty = saved.difficulty,
                challengeMode = saved.challengeMode,
                timeLimitSeconds = saved.challengeMode.timeLimitSeconds,
                isTimedOut = false,
                dailyDate = saved.dailyDate,
                givens = saved.givens,
                solution = saved.solution,
                values = saved.values,
                notes = saved.notes,
                selectedCell = null,
                lockedDigit = if (it.settings.fastInputMode) 1 else null,
                notesMode = false,
                drawMode = false,
                drawStrokes = emptyList(),
                mistakes = saved.mistakes,
                elapsedSeconds = saved.elapsedSeconds,
                hintsUsed = saved.hintsUsed,
                isPaused = false,
                isGameOver = false,
                isVictory = false,
                activeHint = null,
                waveCellOrder = emptyMap(),
                canUndo = false
            )
        }
        startTimer()
        return true
    }

    fun selectCell(idx: Int) {
        val s = _uiState.value
        if (s.isPaused || s.isVictory || s.isGameOver) return
        fx.onCellTap()

        // In fast-input mode, tapping an empty cell immediately places or toggles note for lockedDigit
        if (s.settings.fastInputMode && s.lockedDigit != null && s.givens[idx] == 0) {
            _uiState.update { it.copy(selectedCell = idx, activeHint = null) }
            applyDigitToCell(idx, s.lockedDigit)
            return
        }
        _uiState.update { it.copy(selectedCell = idx, activeHint = null) }
    }

    fun tapNumber(digit: Int) {
        val s = _uiState.value
        if (s.isPaused || s.isVictory || s.isGameOver) return

        if (s.settings.fastInputMode) {
            fx.onCellTap()
            _uiState.update { it.copy(lockedDigit = digit, activeHint = null) }
            return
        }

        val cell = s.selectedCell ?: run {
            fx.onCellTap()
            _uiState.update { it.copy(lockedDigit = digit) }
            return
        }
        if (s.givens[cell] != 0) return
        applyDigitToCell(cell, digit)
    }

    private fun applyDigitToCell(cell: Int, digit: Int) {
        val s = _uiState.value
        if (s.givens[cell] != 0) return

        if (s.notesMode) {
            pushUndo(s)
            val nextNotes = s.notes.copyOf()
            val bit = 1 shl digit
            nextNotes[cell] = nextNotes[cell] xor bit
            val nextValues = s.values.copyOf()
            nextValues[cell] = 0
            fx.onNoteToggle()
            _uiState.update {
                it.copy(
                    values = nextValues,
                    notes = nextNotes,
                    canUndo = undoStack.isNotEmpty(),
                    activeHint = null
                )
            }
            persistCurrentGame()
            return
        }

        // Toggle off if tapping the exact same already-placed wrong/user digit
        if (s.values[cell] == digit) {
            eraseCell(cell)
            return
        }

        pushUndo(s)
        val nextValues = s.values.copyOf()
        nextValues[cell] = digit

        val isCorrect = s.solution[cell] == digit
        if (!isCorrect) {
            val newMistakes = s.mistakes + 1
            val limit = s.effectiveMistakeLimit
            val gameOver = limit != null && newMistakes >= limit
            fx.onError()
            _uiState.update {
                it.copy(
                    values = nextValues,
                    mistakes = newMistakes,
                    isGameOver = gameOver,
                    errorShakeCell = cell,
                    errorShakeTrigger = it.errorShakeTrigger + 1,
                    canUndo = undoStack.isNotEmpty(),
                    activeHint = null
                )
            }
            if (gameOver) {
                timerJob?.cancel()
                repo.resetStreak()
                repo.saveGame(null)
                refreshMetaState()
                emitTelemetry(
                    event = "game_end",
                    spec = s.spec.size,
                    difficulty = s.difficulty.name,
                    mode = s.challengeMode.name,
                    won = false,
                    elapsedSeconds = s.elapsedSeconds,
                    mistakes = newMistakes,
                    hintsUsed = s.hintsUsed
                )
            } else {
                persistCurrentGame()
            }
            return
        }

        // Correct placement!
        val nextNotes = if (s.settings.autoClearNotes) {
            SudokuBoardOps.clearPeerNotes(s.notes, s.spec, cell, digit)
        } else {
            s.notes.copyOf().also { it[cell] = 0 }
        }

        val completedUnits = SudokuBoardOps.completedUnitsAt(nextValues, s.solution, s.spec, cell)
        val waveMap = mutableMapOf<Int, Int>()
        for (unit in completedUnits) {
            unit.cells.forEachIndexed { order, cIdx ->
                val prev = waveMap[cIdx]
                if (prev == null || order < prev) waveMap[cIdx] = order
            }
        }

        val solved = SudokuBoardOps.isSolved(nextValues, s.solution)
        if (solved) {
            fx.onVictory()
            timerJob?.cancel()
            repo.recordGameWon(s.difficulty, s.elapsedSeconds, s.mistakes)
            if (s.challengeMode != ChallengeMode.STANDARD) {
                repo.recordChallengeWin(s.challengeMode)
            }
            if (s.dailyDate != null) {
                repo.markDailyCompleted(s.dailyDate, s.difficulty, s.elapsedSeconds)
            }
            repo.saveGame(null)
        } else if (completedUnits.isNotEmpty()) {
            fx.onUnitComplete()
        } else {
            fx.onPlaceDigit()
        }

        // If fastInputMode and this digit is now completed, auto-advance lockedDigit to next incomplete digit
        var nextLocked = s.lockedDigit
        if (s.settings.fastInputMode && nextLocked != null) {
            val doneDigits = SudokuBoardOps.completedDigits(nextValues, s.solution, s.spec)
            if (nextLocked in doneDigits) {
                nextLocked = (1..s.spec.size).firstOrNull { it !in doneDigits }
            }
        }

        _uiState.update {
            it.copy(
                values = nextValues,
                notes = nextNotes,
                lockedDigit = nextLocked,
                placedPopCell = cell,
                placedPopTrigger = it.placedPopTrigger + 1,
                waveTrigger = if (waveMap.isNotEmpty()) it.waveTrigger + 1 else it.waveTrigger,
                waveCellOrder = if (waveMap.isNotEmpty()) waveMap else emptyMap(),
                isVictory = solved,
                victoryTrigger = if (solved) it.victoryTrigger + 1 else it.victoryTrigger,
                canUndo = undoStack.isNotEmpty(),
                activeHint = null
            )
        }
        if (solved) {
            refreshMetaState()
            emitTelemetry(
                event = "game_end",
                spec = s.spec.size,
                difficulty = s.difficulty.name,
                mode = s.challengeMode.name,
                won = true,
                elapsedSeconds = s.elapsedSeconds,
                mistakes = s.mistakes,
                hintsUsed = s.hintsUsed
            )
            submitLeaderboardIfJoined()
        } else {
            persistCurrentGame()
        }
    }

    fun eraseSelected() {
        val s = _uiState.value
        val cell = s.selectedCell ?: return
        eraseCell(cell)
    }

    private fun eraseCell(cell: Int) {
        val s = _uiState.value
        if (s.isPaused || s.isVictory || s.isGameOver || s.givens[cell] != 0) return
        if (s.values[cell] == 0 && s.notes[cell] == 0) return
        pushUndo(s)
        val nextValues = s.values.copyOf().also { it[cell] = 0 }
        val nextNotes = s.notes.copyOf().also { it[cell] = 0 }
        fx.onCellTap()
        _uiState.update {
            it.copy(
                values = nextValues,
                notes = nextNotes,
                canUndo = undoStack.isNotEmpty(),
                activeHint = null
            )
        }
        persistCurrentGame()
    }

    fun undo() {
        val s = _uiState.value
        if (s.isPaused || s.isVictory || s.isGameOver || undoStack.isEmpty()) return
        val snap = undoStack.removeLast()
        fx.onCellTap()
        _uiState.update {
            it.copy(
                values = snap.values,
                notes = snap.notes,
                mistakes = snap.mistakes,
                canUndo = undoStack.isNotEmpty(),
                activeHint = null
            )
        }
        persistCurrentGame()
    }

    fun toggleNotesMode() {
        fx.onCellTap()
        _uiState.update { it.copy(notesMode = !it.notesMode, drawMode = false) }
    }

    fun toggleDrawMode() {
        fx.onCellTap()
        _uiState.update { it.copy(drawMode = !it.drawMode) }
    }

    fun addDrawStroke(stroke: DrawStroke) {
        if (stroke.points.size < 2) return
        _uiState.update { it.copy(drawStrokes = it.drawStrokes + stroke) }
    }

    fun undoDrawStroke() {
        _uiState.update {
            if (it.drawStrokes.isEmpty()) it else it.copy(drawStrokes = it.drawStrokes.dropLast(1))
        }
    }

    fun clearDrawStrokes() {
        _uiState.update { it.copy(drawStrokes = emptyList()) }
    }

    fun autoFillNotes() {
        val s = _uiState.value
        if (s.isPaused || s.isVictory || s.isGameOver) return
        pushUndo(s)
        val computed = HumanLogicSolver.computeCandidates(s.values, s.spec)
        fx.onNoteToggle()
        _uiState.update {
            it.copy(
                notes = computed,
                canUndo = undoStack.isNotEmpty(),
                activeHint = null
            )
        }
        persistCurrentGame()
    }

    fun requestHint() {
        val s = _uiState.value
        if (s.isPaused || s.isVictory || s.isGameOver) return
        val hint = HumanLogicSolver.findNextHint(s.values, s.solution, s.spec) ?: return
        fx.onNoteToggle()
        _uiState.update {
            it.copy(
                activeHint = hint,
                selectedCell = hint.targetCell,
                hintsUsed = it.hintsUsed + 1
            )
        }
    }

    fun applyActiveHint() {
        val s = _uiState.value
        val hint = s.activeHint ?: return
        _uiState.update { it.copy(notesMode = false, activeHint = null) }
        applyDigitToCell(hint.targetCell, hint.value)
    }

    fun dismissHint() {
        _uiState.update { it.copy(activeHint = null) }
    }

    fun reviveAfterMistakeLimit() {
        val s = _uiState.value
        if (!s.isGameOver) return
        _uiState.update {
            it.copy(
                isGameOver = false,
                isTimedOut = false,
                timeLimitSeconds = if (it.isTimedOut) (it.elapsedSeconds + 60) else it.timeLimitSeconds,
                mistakes = (it.mistakes - 2).coerceAtLeast(0)
            )
        }
        startTimer()
        persistCurrentGame()
    }

    fun togglePause() {
        val nextPaused = !_uiState.value.isPaused
        _uiState.update { it.copy(isPaused = nextPaused) }
        if (nextPaused) {
            timerJob?.cancel()
            persistCurrentGame()
        } else {
            startTimer()
        }
    }

    fun stopTimerOnExit() {
        timerJob?.cancel()
        persistCurrentGame()
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val updated = transform(_uiState.value.settings)
        repo.saveSettings(updated)
        fx.soundEnabled = updated.soundEnabled
        fx.soundStyle = updated.soundStyle
        fx.hapticsEnabled = updated.hapticsEnabled
        _uiState.update {
            it.copy(
                settings = updated,
                lockedDigit = if (updated.fastInputMode) (it.lockedDigit ?: 1) else null
            )
        }
    }

    fun setTheme(themeId: SudokuThemeId) {
        updateSettings { it.copy(themeId = themeId) }
    }

    fun setLanguage(language: AppLanguage) {
        updateSettings { it.copy(language = language) }
    }

    fun setSoundStyle(style: SoundStyle) {
        updateSettings { it.copy(soundStyle = style, soundEnabled = true) }
        fx.playPreview(style)
    }

    fun clearAllStats() {
        repo.clearAllStats()
        refreshMetaState()
    }

    fun loadLeaderboard(category: LeaderboardCategory = _uiState.value.leaderboardCategory) {
        if (!PlatformOnline.isSupported) return
        _uiState.update {
            it.copy(
                leaderboardCategory = category,
                leaderboardLoading = true,
                leaderboardError = null
            )
        }
        viewModelScope.launch {
            val installId = repo.getOrCreateInstallId()
            val res = PlatformOnline.fetchLeaderboard(category, installId)
            val isZh = _uiState.value.settings.language == AppLanguage.ZH
            _uiState.update { cur ->
                res.fold(
                    onSuccess = { snap ->
                        cur.copy(
                            leaderboardSnapshot = snap,
                            leaderboardLoading = false,
                            leaderboardError = null
                        )
                    },
                    onFailure = { err ->
                        cur.copy(
                            leaderboardLoading = false,
                            leaderboardError = if (isZh) "加载排行榜失败：${err.message ?: "请检查网络"}" else "Failed to load: ${err.message ?: "check connection"}"
                        )
                    }
                )
            }
        }
    }

    fun clearLeaderboardProfileError() {
        _uiState.update { it.copy(leaderboardProfileError = null) }
    }

    fun saveLeaderboardProfile(nickname: String, join: Boolean, onSaved: () -> Unit = {}) {
        if (!PlatformOnline.isSupported) return
        val isZh = _uiState.value.settings.language == AppLanguage.ZH
        val trimmed = nickname.trim()
        if (join && (trimmed.length < 2 || trimmed.length > 16)) {
            _uiState.update {
                it.copy(
                    leaderboardProfileError = if (isZh) "名称需 2-16 个字符" else "Name must be 2-16 characters"
                )
            }
            return
        }
        _uiState.update { it.copy(leaderboardSaving = true, leaderboardProfileError = null) }
        viewModelScope.launch {
            val installId = repo.getOrCreateInstallId()
            val secret = repo.getOrCreatePlayerSecret()
            val agg = repo.buildLeaderboardAggregate()
            when (val res = PlatformOnline.saveProfile(installId, secret, trimmed, join, agg, isZh)) {
                is ProfileSaveResult.Success -> {
                    updateSettings {
                        it.copy(
                            leaderboardOptIn = res.optedIn,
                            leaderboardNickname = if (res.optedIn) res.nickname else it.leaderboardNickname
                        )
                    }
                    _uiState.update { it.copy(leaderboardSaving = false, leaderboardProfileError = null) }
                    onSaved()
                    loadLeaderboard(_uiState.value.leaderboardCategory)
                }
                is ProfileSaveResult.Error -> {
                    _uiState.update {
                        it.copy(
                            leaderboardSaving = false,
                            leaderboardProfileError = res.message
                        )
                    }
                }
            }
        }
    }

    private fun submitLeaderboardIfJoined() {
        val s = _uiState.value.settings
        if (!PlatformOnline.isSupported || !s.leaderboardOptIn || s.leaderboardNickname.isBlank()) return
        viewModelScope.launch {
            PlatformOnline.submitStats(
                installId = repo.getOrCreateInstallId(),
                playerSecret = repo.getOrCreatePlayerSecret(),
                stats = repo.buildLeaderboardAggregate()
            )
        }
    }

    private fun emitTelemetry(
        event: String,
        spec: Int? = null,
        difficulty: String? = null,
        mode: String? = null,
        won: Boolean? = null,
        elapsedSeconds: Int? = null,
        mistakes: Int? = null,
        hintsUsed: Int? = null,
        overrideSettings: UserSettings? = null
    ) {
        val s = overrideSettings ?: _uiState.value.settings
        if (!PlatformOnline.isSupported || !s.analyticsEnabled) return
        viewModelScope.launch {
            PlatformOnline.trackEvent(
                installId = repo.getOrCreateInstallId(),
                event = event,
                theme = s.themeId.name,
                sound = s.soundStyle.name,
                lang = s.language.name,
                spec = spec,
                difficulty = difficulty,
                mode = mode,
                won = won,
                elapsedSeconds = elapsedSeconds,
                mistakes = mistakes,
                hintsUsed = hintsUsed
            )
        }
    }

    fun solveCustomGrid(values: IntArray, spec: GridSpec): SudokuSolver.SolveResult {
        return SudokuSolver.solveUnique(values, spec)
    }

    private fun pushUndo(s: GameUiState) {
        if (undoStack.size >= 80) undoStack.removeFirst()
        undoStack.addLast(BoardSnapshot(s.values.copyOf(), s.notes.copyOf(), s.mistakes))
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val s = _uiState.value
                if (!s.isPaused && !s.isVictory && !s.isGameOver && !s.isLoading) {
                    val nextElapsed = s.elapsedSeconds + 1
                    val limit = s.timeLimitSeconds
                    val timedOut = limit != null && nextElapsed >= limit
                    if (timedOut) {
                        fx.onError()
                        repo.resetStreak()
                        repo.saveGame(null)
                    }
                    _uiState.update {
                        it.copy(
                            elapsedSeconds = nextElapsed,
                            isTimedOut = timedOut,
                            isGameOver = it.isGameOver || timedOut
                        )
                    }
                    if (timedOut) {
                        refreshMetaState()
                        emitTelemetry(
                            event = "game_end",
                            spec = s.spec.size,
                            difficulty = s.difficulty.name,
                            mode = s.challengeMode.name,
                            won = false,
                            elapsedSeconds = nextElapsed,
                            mistakes = s.mistakes,
                            hintsUsed = s.hintsUsed
                        )
                        break
                    }
                    if (nextElapsed % 5 == 0) persistCurrentGame()
                }
            }
        }
    }

    private fun persistCurrentGame() {
        val s = _uiState.value
        if (s.isVictory || s.isGameOver || s.givens.isEmpty()) return
        repo.saveGame(
            SavedGame(
                spec = s.spec,
                difficulty = s.difficulty,
                challengeMode = s.challengeMode,
                dailyDate = s.dailyDate,
                givens = s.givens,
                solution = s.solution,
                values = s.values,
                notes = s.notes,
                mistakes = s.mistakes,
                elapsedSeconds = s.elapsedSeconds,
                hintsUsed = s.hintsUsed
            )
        )
    }

    companion object {
        fun todayDateKey(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
    }
}
