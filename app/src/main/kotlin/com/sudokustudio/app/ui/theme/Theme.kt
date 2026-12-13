package com.sudokustudio.app.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class SudokuThemeId(val displayName: String, val previewColor: Color, val isDark: Boolean) {
    MIST_BLUE("莫兰迪雾蓝", Color(0xFF2563EB), false),
    PARCHMENT("羊皮纸墨", Color(0xFFB45309), false),
    MATCHA_SAGE("抹茶护眼", Color(0xFF15803D), false),
    OBSIDIAN_GOLD("暗夜黑金", Color(0xFFF59E0B), true)
}

@Immutable
data class SudokuPalette(
    val id: SudokuThemeId,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val boardCard: Color,
    val boardBorder: Color,
    val boxBorder: Color,
    val cellBorder: Color,
    val cellSelected: Color,
    val cellPeer: Color,
    val cellSameDigit: Color,
    val cellSameNote: Color,
    val cellErrorBg: Color,
    val cellWaveGlow: Color,
    val givenText: Color,
    val inputText: Color,
    val noteText: Color,
    val noteHighlightText: Color,
    val errorText: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val secondaryText: Color,
    val success: Color,
    val drawStroke: Color
)

fun paletteFor(id: SudokuThemeId): SudokuPalette = when (id) {
    SudokuThemeId.MIST_BLUE -> SudokuPalette(
        id = id,
        isDark = false,
        background = Color(0xFFF4F7FB),
        surface = Color(0xFFFFFFFF),
        surfaceElevated = Color(0xFFEDF2FA),
        boardCard = Color(0xFFFFFFFF),
        boardBorder = Color(0xFFCBD5E1),
        boxBorder = Color(0xFF475569),
        cellBorder = Color(0xFFE2E8F0),
        cellSelected = Color(0xFFBFDBFE),
        cellPeer = Color(0xFFEFF6FF),
        cellSameDigit = Color(0xFFD6E6FF),
        cellSameNote = Color(0xFFE0F2FE),
        cellErrorBg = Color(0xFFFEE2E2),
        cellWaveGlow = Color(0xFF60A5FA),
        givenText = Color(0xFF0F172A),
        inputText = Color(0xFF2563EB),
        noteText = Color(0xFF64748B),
        noteHighlightText = Color(0xFF1D4ED8),
        errorText = Color(0xFFDC2626),
        accent = Color(0xFF2563EB),
        accentSoft = Color(0xFFDBEAFE),
        onAccent = Color(0xFFFFFFFF),
        secondaryText = Color(0xFF64748B),
        success = Color(0xFF10B981),
        drawStroke = Color(0xFFF97316)
    )

    SudokuThemeId.PARCHMENT -> SudokuPalette(
        id = id,
        isDark = false,
        background = Color(0xFFF7F1E5),
        surface = Color(0xFFFFFCF5),
        surfaceElevated = Color(0xFFEFE5D2),
        boardCard = Color(0xFFFFFDF9),
        boardBorder = Color(0xFFD6C7B2),
        boxBorder = Color(0xFF574736),
        cellBorder = Color(0xFFE7DCCB),
        cellSelected = Color(0xFFFDE68A),
        cellPeer = Color(0xFFF7EFE0),
        cellSameDigit = Color(0xFFF5DFB8),
        cellSameNote = Color(0xFFFEF3C7),
        cellErrorBg = Color(0xFFFCE4E4),
        cellWaveGlow = Color(0xFFD97706),
        givenText = Color(0xFF292524),
        inputText = Color(0xFF0F766E),
        noteText = Color(0xFF78716C),
        noteHighlightText = Color(0xFFB45309),
        errorText = Color(0xFFB91C1C),
        accent = Color(0xFFB45309),
        accentSoft = Color(0xFFFEF3C7),
        onAccent = Color(0xFFFFFFFF),
        secondaryText = Color(0xFF78716C),
        success = Color(0xFF059669),
        drawStroke = Color(0xFF0284C7)
    )

    SudokuThemeId.MATCHA_SAGE -> SudokuPalette(
        id = id,
        isDark = false,
        background = Color(0xFFF0F6F1),
        surface = Color(0xFFFAFDFA),
        surfaceElevated = Color(0xFFE2EFE4),
        boardCard = Color(0xFFFFFFFF),
        boardBorder = Color(0xFFBDD4C1),
        boxBorder = Color(0xFF2D4F38),
        cellBorder = Color(0xFFDAE8DC),
        cellSelected = Color(0xFFBBF7D0),
        cellPeer = Color(0xFFECFDF3),
        cellSameDigit = Color(0xFFD1FAE5),
        cellSameNote = Color(0xFFDCFCE7),
        cellErrorBg = Color(0xFFFEE2E2),
        cellWaveGlow = Color(0xFF22C55E),
        givenText = Color(0xFF14281D),
        inputText = Color(0xFF15803D),
        noteText = Color(0xFF5A7463),
        noteHighlightText = Color(0xFF166534),
        errorText = Color(0xFFDC2626),
        accent = Color(0xFF15803D),
        accentSoft = Color(0xFFDCFCE7),
        onAccent = Color(0xFFFFFFFF),
        secondaryText = Color(0xFF5A7463),
        success = Color(0xFF16A34A),
        drawStroke = Color(0xFFE11D48)
    )

    SudokuThemeId.OBSIDIAN_GOLD -> SudokuPalette(
        id = id,
        isDark = true,
        background = Color(0xFF090D16),
        surface = Color(0xFF111827),
        surfaceElevated = Color(0xFF1E293B),
        boardCard = Color(0xFF131B2E),
        boardBorder = Color(0xFF334155),
        boxBorder = Color(0xFF94A3B8),
        cellBorder = Color(0xFF1F2A44),
        cellSelected = Color(0xFF3B2F13),
        cellPeer = Color(0xFF1A243B),
        cellSameDigit = Color(0xFF233252),
        cellSameNote = Color(0xFF2A2416),
        cellErrorBg = Color(0xFF451A1A),
        cellWaveGlow = Color(0xFFFBBF24),
        givenText = Color(0xFFF1F5F9),
        inputText = Color(0xFF38BDF8),
        noteText = Color(0xFF64748B),
        noteHighlightText = Color(0xFFFBBF24),
        errorText = Color(0xFFF87171),
        accent = Color(0xFFF59E0B),
        accentSoft = Color(0xFF2D2310),
        onAccent = Color(0xFF090D16),
        secondaryText = Color(0xFF94A3B8),
        success = Color(0xFF34D399),
        drawStroke = Color(0xFFF472B6)
    )
}

val LocalSudokuPalette = staticCompositionLocalOf { paletteFor(SudokuThemeId.MIST_BLUE) }

@Composable
fun SudokuStudioTheme(
    themeId: SudokuThemeId,
    language: AppLanguage = AppLanguage.ZH,
    content: @Composable () -> Unit
) {
    val target = paletteFor(themeId)
    val animSpec = tween<Color>(durationMillis = 360)

    val bg by animateColorAsState(target.background, animSpec, label = "bg")
    val surface by animateColorAsState(target.surface, animSpec, label = "surface")
    val elevated by animateColorAsState(target.surfaceElevated, animSpec, label = "elevated")
    val boardCard by animateColorAsState(target.boardCard, animSpec, label = "boardCard")
    val accent by animateColorAsState(target.accent, animSpec, label = "accent")
    val accentSoft by animateColorAsState(target.accentSoft, animSpec, label = "accentSoft")

    val animatedPalette = target.copy(
        background = bg,
        surface = surface,
        surfaceElevated = elevated,
        boardCard = boardCard,
        accent = accent,
        accentSoft = accentSoft
    )

    val colorScheme = if (target.isDark) {
        darkColorScheme(
            primary = animatedPalette.accent,
            onPrimary = animatedPalette.onAccent,
            background = animatedPalette.background,
            surface = animatedPalette.surface,
            onBackground = animatedPalette.givenText,
            onSurface = animatedPalette.givenText
        )
    } else {
        lightColorScheme(
            primary = animatedPalette.accent,
            onPrimary = animatedPalette.onAccent,
            background = animatedPalette.background,
            surface = animatedPalette.surface,
            onBackground = animatedPalette.givenText,
            onSurface = animatedPalette.givenText
        )
    }

    val strings = stringsFor(language)
    CompositionLocalProvider(
        LocalSudokuPalette provides animatedPalette,
        LocalStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
