package com.sudokustudio.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.sudokustudio.core.sudoku.ChallengeMode
import com.sudokustudio.core.sudoku.Difficulty
import com.sudokustudio.core.sudoku.GridSpec
import com.sudokustudio.core.sudoku.HintStep
import com.sudokustudio.core.sudoku.RankTier
import com.sudokustudio.core.sudoku.TechniqueType

enum class AppLanguage(val code: String, val label: String, val shortLabel: String) {
    ZH("zh", "中文", "中文"),
    EN("en", "English", "EN")
}

@Immutable
data class AppStrings(
    val language: AppLanguage,
    // Nav
    val navHome: String,
    val navChallenge: String,
    val navStats: String,
    val navSettings: String,
    // Home
    val appTitle: String,
    val appSubtitle: String,
    val dailyBannerTitle: (String) -> String,
    val dailyAllClear: String,
    val dailyProgress: (Int) -> String,
    val goChallenge: String,
    val resumeTitle: (String, String) -> String,
    val resumeSubtitle: (String, Int) -> String,
    val resumeAction: String,
    val specMini: String,
    val specWarmup: String,
    val specClassic: String,
    val cluesFormat: (Int) -> String,
    val bestTimeFormat: (String) -> String,
    val tapToPlay: String,
    val winsFormat: (Int) -> String,
    // Challenge Center
    val challengeTitle: String,
    val challengeSubtitle: String,
    val weekdayLabels: List<String>,
    val rankCardTag: String,
    val rankTitleFormat: (String, Int) -> String,
    val rankStartAction: String,
    val rankNextTierHint: (Int, String, String) -> String,
    val rankMaxHint: (Int) -> String,
    val blitzTitle: String,
    val blitzSubtitle: String,
    val blitzBadge: String,
    val oneLifeTitle: String,
    val oneLifeSubtitle: String,
    val oneLifeBadge: String,
    val clue17Title: String,
    val clue17Subtitle: String,
    val clue17Badge: String,
    val dailyPeakTitle: String,
    val dailyPeakSubtitle: String,
    val dailyDoneBadge: String,
    val dailyTodayBadge: String,
    val clearedTimesFormat: (Int) -> String,
    val todayTimeFormat: (String) -> String,
    val tapCheckIn: String,
    // Stats
    val statsTitle: String,
    val clearStatsAction: String,
    val kpiCurrentStreak: String,
    val kpiBestStreak: String,
    val kpiTotalWins: String,
    val kpiFlawless: String,
    val gamesFormat: (Int) -> String,
    val winDistTitle: String,
    val diffWinRateFormat: (String) -> String,
    val rowPlayedWon: String,
    val playedWonValue: (Int, Int) -> String,
    val rowFlawless: String,
    val rowBestTime: String,
    val rowAvgTime: String,
    val clearDialogTitle: String,
    val clearDialogBody: String,
    val clearDialogConfirm: String,
    val cancel: String,
    // Settings
    val settingsTitle: String,
    val settingsSubtitle: String,
    val tabAppearance: String,
    val tabTechniques: String,
    val tabAbout: String,
    val aboutVersionFormat: (String) -> String,
    val aboutTagline: String,
    val aboutPrivacyTitle: String,
    val aboutPrivacyBody: String,
    val aboutContactTitle: String,
    val aboutContactEmailLabel: String,
    val aboutContactEmail: String,
    val aboutContactSiteLabel: String,
    val aboutContactSite: String,
    val aboutContactNote: String,
    val aboutCopyBtn: String,
    val aboutEmailBtn: String,
    val aboutCopiedToast: String,
    val aboutNoMailToast: String,
    val themeSectionTitle: String,
    val themeActive: String,
    val themeDarkTag: String,
    val themeTapApply: String,
    val controlsSectionTitle: String,
    val timerOnChip: String,
    val timerOffChip: String,
    val toggleSoundTitle: String,
    val toggleSoundSub: String,
    val toggleHapticsTitle: String,
    val toggleHapticsSub: String,
    val toggleFastTitle: String,
    val toggleFastSub: String,
    val toggleAutoClearTitle: String,
    val toggleAutoClearSub: String,
    val togglePeersTitle: String,
    val togglePeersSub: String,
    val toggleSameDigitsTitle: String,
    val toggleSameDigitsSub: String,
    val toggleSameNotesTitle: String,
    val toggleSameNotesSub: String,
    val toggleHideDoneTitle: String,
    val toggleHideDoneSub: String,
    val techLevelPrefix: String,
    val collapse: String,
    val expand: String,
    // Game Screen
    val cdBack: String,
    val cdPause: String,
    val cdSettings: String,
    val practiceFreeLabel: String,
    val cdApplyHint: String,
    val cdCloseHint: String,
    val drawModeActiveBanner: String,
    val drawStrokesCount: (Int) -> String,
    val undoStroke: String,
    val clearStrokes: String,
    val toolUndo: String,
    val toolErase: String,
    val toolNotesOn: String,
    val toolNotes: String,
    val toolFastNotes: String,
    val toolHint: String,
    val chipFastLocked: String,
    val chipFastNormal: String,
    val chipDrawOn: String,
    val chipDrawOff: String,
    val pausedOverlay: String,
    val winTitle: String,
    val winDiffFormat: (String, String) -> String,
    val winTimeFormat: (String) -> String,
    val winMistakesHintsFormat: (Int, Int) -> String,
    val playAgain: String,
    val backHome: String,
    val timeOutTitle: String,
    val mistakeLimitTitle: String,
    val timeOutBody: String,
    val mistakeLimitBody: (Int) -> String,
    val addExtraMinute: String,
    val continueChallenge: String,
    val gameSettingsTitle: String,
    val languageRowLabel: String,
    val sheetSound: String,
    val sheetHaptics: String,
    val sheetPeers: String,
    val sheetSameDigits: String,
    val sheetSameNotes: String,
    val sheetAutoClear: String,
    val sheetHideCompleted: String,
    val sheetShowTimer: String
)

val ZhStrings = AppStrings(
    language = AppLanguage.ZH,
    navHome = "主页",
    navChallenge = "挑战",
    navStats = "战绩",
    navSettings = "设置",
    appTitle = "格韵数独",
    appSubtitle = "GRIDMUSE LOGIC",
    dailyBannerTitle = { d -> "每日三题挑战 · $d" },
    dailyAllClear = "今日已全通关",
    dailyProgress = { n -> "今日已完成 $n / 3" },
    goChallenge = "去挑战",
    resumeTitle = { spec, diff -> "继续未完对局 · $spec $diff" },
    resumeSubtitle = { dur, m -> "已用时 $dur · 失误 $m" },
    resumeAction = "继续",
    specMini = "4×4 启蒙",
    specWarmup = "6×6 热身",
    specClassic = "9×9 经典",
    cluesFormat = { c -> "$c 线索" },
    bestTimeFormat = { t -> "最快 $t" },
    tapToPlay = "点击开局",
    winsFormat = { w -> "胜 $w" },
    challengeTitle = "挑战中心",
    challengeSubtitle = "特殊规则 · 限时冲刺 · 极简17数",
    weekdayLabels = listOf("一", "二", "三", "四", "五", "六", "日"),
    rankCardTag = "段位试炼晋级",
    rankTitleFormat = { title, lv -> "$title · Lv.$lv" },
    rankStartAction = "开始试炼",
    rankNextTierHint = { need, next, diff -> "再胜 $need 场晋级「$next」（当前匹配 $diff 难度）" },
    rankMaxHint = { wins -> "已达最高宗师段位 · 累计试炼胜场 $wins" },
    blitzTitle = "限时极速",
    blitzSubtitle = "3分钟倒计时\n6×6 冲刺手速",
    blitzBadge = "03:00",
    oneLifeTitle = "一命零失误",
    oneLifeSubtitle = "错 1 格即出局\n极限严谨推演",
    oneLifeBadge = "1 ♥",
    clue17Title = "17 数魔鬼题",
    clue17Subtitle = "最小线索极限\n唯一解烧脑题",
    clue17Badge = "17线索",
    dailyPeakTitle = "每日巅峰",
    dailyPeakSubtitle = "全服同题打卡\n固定中等挑战",
    dailyDoneBadge = "今日 ✓",
    dailyTodayBadge = "今日一题",
    clearedTimesFormat = { n -> "已通关 $n 次" },
    todayTimeFormat = { t -> "今日 $t" },
    tapCheckIn = "点击立即打卡",
    statsTitle = "战绩总览",
    clearStatsAction = "清空",
    kpiCurrentStreak = "当前连胜",
    kpiBestStreak = "最佳连胜",
    kpiTotalWins = "总胜局",
    kpiFlawless = "零失误通关",
    gamesFormat = { n -> "$n 局" },
    winDistTitle = "各难度胜场分布",
    diffWinRateFormat = { d -> "$d · 胜率" },
    rowPlayedWon = "开始 / 获胜",
    playedWonValue = { s, w -> "$s 局 / $w 局" },
    rowFlawless = "零失误通关",
    rowBestTime = "最快用时",
    rowAvgTime = "平均用时",
    clearDialogTitle = "清空战绩？",
    clearDialogBody = "将重置所有难度的胜率、用时与连胜记录，不可恢复。",
    clearDialogConfirm = "确认清空",
    cancel = "取消",
    settingsTitle = "外观与设置",
    settingsSubtitle = "可视化皮肤 · 手感调校 · 技巧速查",
    tabAppearance = "外观与偏好",
    tabTechniques = "技巧速查",
    tabAbout = "关于",
    aboutVersionFormat = { v -> "版本 $v" },
    aboutTagline = "纯本地离线、精雕交互动效与逻辑推导的现代数独应用",
    aboutPrivacyTitle = "离线与隐私声明",
    aboutPrivacyBody = "格韵数独坚持纯粹离线运行：不申请网络权限、不含广告与第三方追踪 SDK。所有进度、战绩与设置均只保存在你的设备本地，可随时在「战绩」中一键清空。",
    aboutContactTitle = "联系与反馈",
    aboutContactEmailLabel = "开发者反馈邮箱",
    aboutContactEmail = "lucherzhou@gmail.com",
    aboutContactSiteLabel = "官网 & 隐私政策",
    aboutContactSite = "https://gridmuse.pages.dev",
    aboutContactNote = "欢迎任何玩法建议、bug 反馈或适配问题来信交流。",
    aboutCopyBtn = "复制邮箱",
    aboutEmailBtn = "发送反馈",
    aboutCopiedToast = "已复制反馈邮箱",
    aboutNoMailToast = "未检测到邮件客户端，已为你复制邮箱",
    themeSectionTitle = "主题皮肤 · 一键换肤",
    themeActive = "当前使用",
    themeDarkTag = "深色护眼",
    themeTapApply = "点击应用",
    controlsSectionTitle = "手感与智能辅助",
    timerOnChip = "计时开启",
    timerOffChip = "计时隐藏",
    toggleSoundTitle = "清脆音效",
    toggleSoundSub = "落子与通关声效",
    toggleHapticsTitle = "触感震动",
    toggleHapticsSub = "按键微震反馈",
    toggleFastTitle = "数字优先",
    toggleFastSub = "选数连点填格",
    toggleAutoClearTitle = "自动清笔记",
    toggleAutoClearSub = "填对清除同行宫",
    togglePeersTitle = "高亮行宫",
    togglePeersSub = "定位所属行列宫",
    toggleSameDigitsTitle = "高亮同数",
    toggleSameDigitsSub = "扫视全盘同数字",
    toggleSameNotesTitle = "高亮同笔记",
    toggleSameNotesSub = "定位成对候选数",
    toggleHideDoneTitle = "隐藏满数",
    toggleHideDoneSub = "填满自动灰显键",
    techLevelPrefix = "进阶星级",
    collapse = "收起",
    expand = "展开",
    cdBack = "返回",
    cdPause = "暂停",
    cdSettings = "设置",
    practiceFreeLabel = "∞ 自由练习",
    cdApplyHint = "填入",
    cdCloseHint = "关闭",
    drawModeActiveBanner = "画线模式开启：可在棋盘划线标链",
    drawStrokesCount = { n -> "棋盘标记线 ($n)" },
    undoStroke = "撤回笔画",
    clearStrokes = "清空线条",
    toolUndo = "撤回",
    toolErase = "擦除",
    toolNotesOn = "笔记·开",
    toolNotes = "笔记",
    toolFastNotes = "快速笔",
    toolHint = "智能提示",
    chipFastLocked = "快捷输入：已锁定数字",
    chipFastNormal = "快捷输入（数字优先）",
    chipDrawOn = "画线推导：开",
    chipDrawOff = "画线标链",
    pausedOverlay = "已暂停 · 点击继续",
    winTitle = "挑战成功！",
    winDiffFormat = { spec, diff -> "难度：$spec · $diff" },
    winTimeFormat = { t -> "用时：$t" },
    winMistakesHintsFormat = { m, h -> "失误：$m 次 · 提示：$h 次" },
    playAgain = "再来一局",
    backHome = "返回主页",
    timeOutTitle = "挑战超时",
    mistakeLimitTitle = "失误达到上限",
    timeOutBody = "3 分钟极速倒计时结束！可以加时 60 秒继续完成，或返回挑战中心。",
    mistakeLimitBody = { m -> "本局已失误 $m 次，可以选择恢复机会继续挑战，或重新开局。" },
    addExtraMinute = "加时 60 秒",
    continueChallenge = "继续挑战",
    gameSettingsTitle = "对局设置与主题",
    languageRowLabel = "界面语言 / Language",
    sheetSound = "声音反馈",
    sheetHaptics = "震动触感",
    sheetPeers = "突出显示同行/列/宫",
    sheetSameDigits = "突出显示相同数字",
    sheetSameNotes = "突出显示相同候选笔记",
    sheetAutoClear = "填对后自动消除同伴笔记",
    sheetHideCompleted = "隐藏已集齐的数字键",
    sheetShowTimer = "显示计时器"
)

val EnStrings = AppStrings(
    language = AppLanguage.EN,
    navHome = "Home",
    navChallenge = "Challenge",
    navStats = "Stats",
    navSettings = "Settings",
    appTitle = "GridMuse",
    appSubtitle = "PURE SUDOKU",
    dailyBannerTitle = { d -> "Daily Trio · $d" },
    dailyAllClear = "All 3 Cleared Today",
    dailyProgress = { n -> "Today $n / 3 Cleared" },
    goChallenge = "Play",
    resumeTitle = { spec, diff -> "Resume · $spec $diff" },
    resumeSubtitle = { dur, m -> "Time $dur · Mistakes $m" },
    resumeAction = "Resume",
    specMini = "4×4 Mini",
    specWarmup = "6×6 Fast",
    specClassic = "9×9 Classic",
    cluesFormat = { c -> "$c clues" },
    bestTimeFormat = { t -> "Best $t" },
    tapToPlay = "Tap to Play",
    winsFormat = { w -> "$w won" },
    challengeTitle = "Challenge Hub",
    challengeSubtitle = "Special Rules · Speed Blitz · 17-Clue",
    weekdayLabels = listOf("M", "T", "W", "T", "F", "S", "S"),
    rankCardTag = "Rank Trial",
    rankTitleFormat = { title, lv -> "$title · Lv.$lv" },
    rankStartAction = "Start Trial",
    rankNextTierHint = { need, next, diff -> "$need more wins for $next ($diff match)" },
    rankMaxHint = { wins -> "Grandmaster Reached · $wins Trial Wins" },
    blitzTitle = "Speed Blitz",
    blitzSubtitle = "3-min countdown\n6×6 speed sprint",
    blitzBadge = "03:00",
    oneLifeTitle = "One Life",
    oneLifeSubtitle = "1 mistake = out\nPure precision",
    oneLifeBadge = "1 ♥",
    clue17Title = "17-Clue Devil",
    clue17Subtitle = "Minimal clues\nUnique hard logic",
    clue17Badge = "17 Clues",
    dailyPeakTitle = "Daily Peak",
    dailyPeakSubtitle = "Today's seed\nFixed medium",
    dailyDoneBadge = "Done ✓",
    dailyTodayBadge = "Today",
    clearedTimesFormat = { n -> "$n cleared" },
    todayTimeFormat = { t -> "Today $t" },
    tapCheckIn = "Tap to Check In",
    statsTitle = "Statistics",
    clearStatsAction = "Clear",
    kpiCurrentStreak = "Current Streak",
    kpiBestStreak = "Best Streak",
    kpiTotalWins = "Total Wins",
    kpiFlawless = "Flawless Wins",
    gamesFormat = { n -> "$n" },
    winDistTitle = "Wins by Difficulty",
    diffWinRateFormat = { d -> "$d · Win Rate" },
    rowPlayedWon = "Played / Won",
    playedWonValue = { s, w -> "$s / $w" },
    rowFlawless = "Flawless Clears",
    rowBestTime = "Best Time",
    rowAvgTime = "Average Time",
    clearDialogTitle = "Reset All Stats?",
    clearDialogBody = "This will erase win rates, best times, and streaks for all difficulties.",
    clearDialogConfirm = "Reset",
    cancel = "Cancel",
    settingsTitle = "Settings",
    settingsSubtitle = "Skins · Controls · Techniques",
    tabAppearance = "Appearance",
    tabTechniques = "Techniques",
    tabAbout = "About",
    aboutVersionFormat = { v -> "Version $v" },
    aboutTagline = "An offline-first, tactile logic Sudoku crafted with fluid motion.",
    aboutPrivacyTitle = "Offline Privacy Promise",
    aboutPrivacyBody = "GridMuse runs 100% offline with zero network permission, zero ads, and zero tracking SDKs. All saves, stats, and settings remain strictly on your device.",
    aboutContactTitle = "Contact & Feedback",
    aboutContactEmailLabel = "Developer Support Email",
    aboutContactEmail = "lucherzhou@gmail.com",
    aboutContactSiteLabel = "Website & Privacy Policy",
    aboutContactSite = "https://gridmuse.pages.dev",
    aboutContactNote = "Feedback, bug reports, and device layout notes are always welcome.",
    aboutCopyBtn = "Copy Email",
    aboutEmailBtn = "Send Email",
    aboutCopiedToast = "Support email copied",
    aboutNoMailToast = "No mail app found; email copied instead",
    themeSectionTitle = "Theme Skins · One-Tap Apply",
    themeActive = "Active",
    themeDarkTag = "Dark Mode",
    themeTapApply = "Tap to Apply",
    controlsSectionTitle = "Controls & Smart Assists",
    timerOnChip = "Timer On",
    timerOffChip = "Timer Off",
    toggleSoundTitle = "Sound FX",
    toggleSoundSub = "Tap & win audio",
    toggleHapticsTitle = "Haptics",
    toggleHapticsSub = "Key vibration",
    toggleFastTitle = "Digit First",
    toggleFastSub = "Lock digit & tap",
    toggleAutoClearTitle = "Auto Notes",
    toggleAutoClearSub = "Clear peer notes",
    togglePeersTitle = "Peer Glow",
    togglePeersSub = "Row, col & box",
    toggleSameDigitsTitle = "Same Digit",
    toggleSameDigitsSub = "Match digits",
    toggleSameNotesTitle = "Same Notes",
    toggleSameNotesSub = "Match notes",
    toggleHideDoneTitle = "Hide Done",
    toggleHideDoneSub = "Dim filled keys",
    techLevelPrefix = "Level",
    collapse = "Hide",
    expand = "View",
    cdBack = "Back",
    cdPause = "Pause",
    cdSettings = "Settings",
    practiceFreeLabel = "∞ Free Play",
    cdApplyHint = "Fill",
    cdCloseHint = "Close",
    drawModeActiveBanner = "Chain Draw On: Sketch links on the board",
    drawStrokesCount = { n -> "Chain Strokes ($n)" },
    undoStroke = "Undo Line",
    clearStrokes = "Clear",
    toolUndo = "Undo",
    toolErase = "Erase",
    toolNotesOn = "Notes On",
    toolNotes = "Notes",
    toolFastNotes = "Auto-Note",
    toolHint = "Hint",
    chipFastLocked = "Fast Input: Digit Locked",
    chipFastNormal = "Fast Input (Digit First)",
    chipDrawOn = "Chain Draw: On",
    chipDrawOff = "Chain Draw",
    pausedOverlay = "Paused · Tap to Resume",
    winTitle = "Puzzle Solved!",
    winDiffFormat = { spec, diff -> "Level: $spec · $diff" },
    winTimeFormat = { t -> "Time: $t" },
    winMistakesHintsFormat = { m, h -> "Mistakes: $m · Hints: $h" },
    playAgain = "Play Again",
    backHome = "Home",
    timeOutTitle = "Time's Up",
    mistakeLimitTitle = "Out of Lives",
    timeOutBody = "The 3-minute blitz clock ran out! Add 60 seconds to finish, or return home.",
    mistakeLimitBody = { m -> "You made $m mistakes. Revive to keep going, or head back." },
    addExtraMinute = "+60 Seconds",
    continueChallenge = "Continue",
    gameSettingsTitle = "Game Settings & Theme",
    languageRowLabel = "Language / 语言",
    sheetSound = "Sound Effects",
    sheetHaptics = "Haptic Feedback",
    sheetPeers = "Highlight Row / Col / Box",
    sheetSameDigits = "Highlight Matching Digits",
    sheetSameNotes = "Highlight Matching Notes",
    sheetAutoClear = "Auto-Clear Peer Notes",
    sheetHideCompleted = "Hide Completed Number Keys",
    sheetShowTimer = "Show Timer"
)

val LocalStrings = staticCompositionLocalOf { ZhStrings }

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.ZH -> ZhStrings
    AppLanguage.EN -> EnStrings
}

fun Difficulty.localizedTitle(s: AppStrings): String = when (s.language) {
    AppLanguage.ZH -> title
    AppLanguage.EN -> when (this) {
        Difficulty.BEGINNER -> "Novice"
        Difficulty.EASY -> "Easy"
        Difficulty.MEDIUM -> "Medium"
        Difficulty.HARD -> "Hard"
        Difficulty.EXPERT -> "Expert"
        Difficulty.MASTER -> "Master"
    }
}

fun ChallengeMode.localizedTitle(s: AppStrings): String = when (s.language) {
    AppLanguage.ZH -> title
    AppLanguage.EN -> when (this) {
        ChallengeMode.STANDARD -> "Free Play"
        ChallengeMode.DAILY_PEAK -> "Daily Peak"
        ChallengeMode.SPEED_BLITZ -> "Speed Blitz"
        ChallengeMode.ONE_LIFE -> "One Life"
        ChallengeMode.CLUE_17 -> "17-Clue"
        ChallengeMode.RANK_TRIAL -> "Rank Trial"
    }
}

fun RankTier.localizedTitle(s: AppStrings): String = when (s.language) {
    AppLanguage.ZH -> title
    AppLanguage.EN -> when (this) {
        RankTier.ROOKIE -> "Rookie"
        RankTier.STAR -> "Rising Star"
        RankTier.PRODIGY -> "Prodigy"
        RankTier.MASTER -> "Master"
        RankTier.GRANDMASTER -> "Grandmaster"
    }
}

fun SudokuThemeId.localizedName(s: AppStrings): String = when (s.language) {
    AppLanguage.ZH -> displayName
    AppLanguage.EN -> when (this) {
        SudokuThemeId.MIST_BLUE -> "Mist Blue"
        SudokuThemeId.PARCHMENT -> "Parchment"
        SudokuThemeId.MATCHA_SAGE -> "Matcha"
        SudokuThemeId.OBSIDIAN_GOLD -> "Obsidian"
    }
}

fun TechniqueType.localizedName(s: AppStrings): String = when (s.language) {
    AppLanguage.ZH -> displayName
    AppLanguage.EN -> when (this) {
        TechniqueType.NAKED_SINGLE -> "Naked Single"
        TechniqueType.HIDDEN_SINGLE -> "Hidden Single"
        TechniqueType.POINTING -> "Pointing / Claiming"
        TechniqueType.NAKED_PAIR -> "Naked Pair"
        TechniqueType.CHAIN_DEDUCTION -> "Chain Deduction"
    }
}

fun TechniqueType.localizedSummary(s: AppStrings): String = when (s.language) {
    AppLanguage.ZH -> summary
    AppLanguage.EN -> when (this) {
        TechniqueType.NAKED_SINGLE -> "All other digits already appear in the cell's row, col, or box, leaving only 1 candidate."
        TechniqueType.HIDDEN_SINGLE -> "A digit has only one remaining valid cell within a specific box, row, or column."
        TechniqueType.POINTING -> "Candidates in a box align in one row/col, eliminating that digit from the rest of the line."
        TechniqueType.NAKED_PAIR -> "Two cells in one unit share the exact same two candidates, eliminating them from peers."
        TechniqueType.CHAIN_DEDUCTION -> "Multi-step alternating strong/weak link deduction or uniqueness patterns."
    }
}

fun TechniqueType.localizedTip(s: AppStrings): String = when (s.language) {
    AppLanguage.ZH -> when (this) {
        TechniqueType.NAKED_SINGLE -> "实战口诀：观察交叉格（同行+同列+同宫）已出现 8 个不同数字时，直接锁定剩余唯一数。"
        TechniqueType.HIDDEN_SINGLE -> "实战口诀：在棋盘中点击「智能提示」时，程序会优先用激光线演示摒除法排查路径。"
        TechniqueType.POINTING -> "实战口诀：某宫中候选数 4 全集中在同一行，即可把该行其他宫的候选数 4 全部删掉。"
        TechniqueType.NAKED_PAIR -> "实战口诀：开启「高亮同笔记」与「数字优先」，可一眼发现双格成对候选数。"
        TechniqueType.CHAIN_DEDUCTION -> "实战口诀：打开对局底部「画线标链」工具，直接在棋盘上勾画强弱链，辅助多步逻辑推导。"
    }
    AppLanguage.EN -> when (this) {
        TechniqueType.NAKED_SINGLE -> "Pro tip: Scan intersecting row, column, and box — if 8 digits are placed, the 9th is forced."
        TechniqueType.HIDDEN_SINGLE -> "Pro tip: Tap 'Hint' in a puzzle to see animated laser lines demonstrate Hidden Single elimination."
        TechniqueType.POINTING -> "Pro tip: When digit 4 in a box only fits along one row, remove 4 from that row in other boxes."
        TechniqueType.NAKED_PAIR -> "Pro tip: Enable 'Same Notes' + 'Digit First' to spot locked pairs at a glance."
        TechniqueType.CHAIN_DEDUCTION -> "Pro tip: Turn on 'Chain Draw' in-game to sketch strong and weak links right over the grid."
    }
}

fun HintStep.localizedTitle(s: AppStrings): String =
    if (s.language == AppLanguage.EN) titleEn else title

fun HintStep.localizedExplanation(s: AppStrings): String =
    if (s.language == AppLanguage.EN) explanationEn else explanation
