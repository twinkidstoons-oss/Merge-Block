package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Cohesive Restrained Palette: Obsidian Midnight + Recessed Indigo + Electric Cyan + Warm Amber
val BgObsidianTop = Color(0xFF12131F)
val BgObsidianBottom = Color(0xFF191B2C)
val SurfaceLaneWell = Color(0xFF202236)
val SurfaceLaneActive = Color(0xFF2B2F4A)
val SurfaceLaneBorder = Color(0xFF2D314D)
val SurfaceHudPill = Color(0xFF24273D)
val SurfaceModal = Color(0xFF1D2034)
val SurfaceModalBorder = Color(0xFF333859)

val AccentCyan = Color(0xFF22D3EE)
val AccentCyanDark = Color(0xFF0284C7)
val AccentIndigo = Color(0xFF6366F1)
val AccentIndigoDark = Color(0xFF3730A3)
val AccentGold = Color(0xFFFBBF24)
val AccentGoldDeep = Color(0xFFD97706)
val AccentTealOn = Color(0xFF10B981)
val AccentDanger = Color(0xFFF43F5E)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

@Immutable
data class BlockVisualStyle(
    val faceTop: Color,
    val faceBottom: Color,
    val lipColor: Color,
    val highlight: Color,
    val textColor: Color = Color.White
)

fun styleForBlockValue(value: Long): BlockVisualStyle = when (value) {
    2L -> BlockVisualStyle(
        faceTop = Color(0xFF38E2FF),
        faceBottom = Color(0xFF0EA5E9),
        lipColor = Color(0xFF0369A1),
        highlight = Color(0x99FFFFFF)
    )
    4L -> BlockVisualStyle(
        faceTop = Color(0xFF609CFF),
        faceBottom = Color(0xFF3B6EF5),
        lipColor = Color(0xFF1D4ED8),
        highlight = Color(0x88FFFFFF)
    )
    8L -> BlockVisualStyle(
        faceTop = Color(0xFF818CF8),
        faceBottom = Color(0xFF5B56E8),
        lipColor = Color(0xFF3730A3),
        highlight = Color(0x80FFFFFF)
    )
    16L -> BlockVisualStyle(
        faceTop = Color(0xFFA855F7),
        faceBottom = Color(0xFF7E22CE),
        lipColor = Color(0xFF581C87),
        highlight = Color(0x80FFFFFF)
    )
    32L -> BlockVisualStyle(
        faceTop = Color(0xFFE848D5),
        faceBottom = Color(0xFFB624B3),
        lipColor = Color(0xFF7D127B),
        highlight = Color(0x80FFFFFF)
    )
    64L -> BlockVisualStyle(
        faceTop = Color(0xFFFB5875),
        faceBottom = Color(0xFFE11D48),
        lipColor = Color(0xFF9F1239),
        highlight = Color(0x80FFFFFF)
    )
    128L -> BlockVisualStyle(
        faceTop = Color(0xFFFF784F),
        faceBottom = Color(0xFFEA431D),
        lipColor = Color(0xFF9A280D),
        highlight = Color(0x88FFFFFF)
    )
    256L -> BlockVisualStyle(
        faceTop = Color(0xFFFFA726),
        faceBottom = Color(0xFFEA6C00),
        lipColor = Color(0xFF9A3E00),
        highlight = Color(0x88FFFFFF)
    )
    512L -> BlockVisualStyle(
        faceTop = Color(0xFFFCD34D),
        faceBottom = Color(0xFFF59E0B),
        lipColor = Color(0xFFB45309),
        highlight = Color(0x99FFFFFF)
    )
    1024L -> BlockVisualStyle(
        faceTop = Color(0xFFA3E635),
        faceBottom = Color(0xFF65A30D),
        lipColor = Color(0xFF3F6212),
        highlight = Color(0x99FFFFFF)
    )
    2048L -> BlockVisualStyle(
        faceTop = Color(0xFF34D399),
        faceBottom = Color(0xFF059669),
        lipColor = Color(0xFF065F46),
        highlight = Color(0x99FFFFFF)
    )
    4096L -> BlockVisualStyle(
        faceTop = Color(0xFF2DD4BF),
        faceBottom = Color(0xFF0D9488),
        lipColor = Color(0xFF115E59),
        highlight = Color(0x99FFFFFF)
    )
    else -> BlockVisualStyle(
        faceTop = Color(0xFFF472B6),
        faceBottom = Color(0xFFDB2777),
        lipColor = Color(0xFF831843),
        highlight = Color(0x99FFFFFF)
    )
}
