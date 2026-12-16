package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Stored theme setting: Light, Dark, Soft Neumorphic, or Auto (resolves to Light or Dark).
 */
enum class ThemeMode(val storageKey: String) {
    LIGHT("light"),
    DARK("dark"),
    NEUMORPHIC("neumorphic"),
    AUTO("auto");

    companion object {
        fun fromStorageKey(raw: String?): ThemeMode {
            if (raw.isNullOrBlank()) return LIGHT
            return entries.firstOrNull {
                it.storageKey.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true)
            } ?: LIGHT
        }
    }
}

/**
 * Resolved visual theme (exactly three themes per specification).
 */
enum class ResolvedTheme {
    LIGHT,
    DARK,
    NEUMORPHIC
}

/**
 * Legacy preference enum preserved for backwards compatibility with existing DataStore entries.
 */
enum class AccentOption {
    ORANGE, BLUE, GREEN
}

enum class ShadowLevel {
    NONE,
    RAISED_SM,
    RAISED_MD,
    RAISED_LG,
    PRESSED
}

data class ShadowLayerSpec(
    val offsetX: Float,
    val offsetY: Float,
    val blurRadius: Float,
    val color: Color
)

data class ElevationShadows(
    val raisedSm: List<ShadowLayerSpec>,
    val raisedMd: List<ShadowLayerSpec>,
    val raisedLg: List<ShadowLayerSpec>,
    val pressedInset: List<ShadowLayerSpec>
)

/**
 * Complete theme token set mapped line-for-line to Section 3 of the Theme System specification.
 */
data class ThemeTokens(
    val resolvedTheme: ResolvedTheme,
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val accentText: Color,
    val onAccent: Color,
    val border: Color,
    val focus: Color,
    val track: Color,
    val fieldBg: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val shadows: ElevationShadows,
    val borderWidthDp: Float,
    // Video player HUD overlays (kept readable over bright video frames)
    val scrimTop: Color = Color(0x8F000000),
    val scrimBottom: Color = Color(0xB8000000),
    val playerHudFill: Color = Color(0xCC0D1220),
    val playerHudText: Color = Color(0xFFE8EBF3)
) {
    // Compatibility aliases so existing screen references stay concise and pure token-based
    val background: Color get() = bg
    val textPrimary: Color get() = text
    val textSecondary: Color get() = muted
    val textTertiary: Color get() = muted
    val accentPressed: Color get() = accent
    val accentSoft: Color get() = surface2
    val progressTrack: Color get() = track
    val divider: Color get() = if (border == Color.Transparent) surface2 else border

    val videoScrimBrush: Brush
        get() = Brush.verticalGradient(
            0.0f to scrimTop,
            0.35f to Color.Transparent,
            0.55f to Color.Transparent,
            1.0f to scrimBottom
        )

    companion object {
        val ALL_COLOR_TOKEN_NAMES = listOf(
            "bg",
            "surface",
            "surface-2",
            "text",
            "muted",
            "accent",
            "accent-text",
            "on-accent",
            "border",
            "focus",
            "track",
            "field-bg",
            "success",
            "warning",
            "danger"
        )
    }
}

typealias PheranColors = ThemeTokens

fun lightThemeTokens(): ThemeTokens = ThemeTokens(
    resolvedTheme = ResolvedTheme.LIGHT,
    isDark = false,
    bg = Color(0xFFF5F6F8),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFEEF0F4),
    text = Color(0xFF111318),
    muted = Color(0xFF5B6270),
    accent = Color(0xFF2A56D6),
    accentText = Color(0xFF2A56D6),
    onAccent = Color(0xFFFFFFFF),
    border = Color(0xFFE3E6EC),
    focus = Color(0xFF2A56D6),
    track = Color(0xFFE6E9EE),
    fieldBg = Color(0xFFFFFFFF),
    success = Color(0xFF1F7A4D),
    warning = Color(0xFF8A5A00),
    danger = Color(0xFFB42318),
    borderWidthDp = 1f,
    shadows = ElevationShadows(
        raisedSm = listOf(
            ShadowLayerSpec(0f, 1f, 2f, Color(0xFF111318).copy(alpha = 0.06f)),
            ShadowLayerSpec(0f, 1f, 1f, Color(0xFF111318).copy(alpha = 0.04f))
        ),
        raisedMd = listOf(
            ShadowLayerSpec(0f, 2f, 4f, Color(0xFF111318).copy(alpha = 0.06f)),
            ShadowLayerSpec(0f, 8f, 20f, Color(0xFF111318).copy(alpha = 0.08f))
        ),
        raisedLg = listOf(
            ShadowLayerSpec(0f, 4f, 8f, Color(0xFF111318).copy(alpha = 0.06f)),
            ShadowLayerSpec(0f, 16f, 36f, Color(0xFF111318).copy(alpha = 0.12f))
        ),
        pressedInset = listOf(
            ShadowLayerSpec(0f, 1f, 2f, Color(0xFF111318).copy(alpha = 0.10f))
        )
    )
)

fun darkThemeTokens(): ThemeTokens = ThemeTokens(
    resolvedTheme = ResolvedTheme.DARK,
    isDark = true,
    bg = Color(0xFF14171F),
    surface = Color(0xFF1E2230),
    surface2 = Color(0xFF262B3B),
    text = Color(0xFFE8EBF3),
    muted = Color(0xFF9AA3B8),
    accent = Color(0xFF7AA2FF),
    accentText = Color(0xFF7AA2FF),
    onAccent = Color(0xFF0D1220),
    border = Color(0xFF2C3245),
    focus = Color(0xFF9DBAFF),
    track = Color(0xFF262B3B),
    fieldBg = Color(0xFF171B26),
    success = Color(0xFF5FD39A),
    warning = Color(0xFFF5C063),
    danger = Color(0xFFFF8A80),
    borderWidthDp = 1f,
    shadows = ElevationShadows(
        raisedSm = listOf(
            ShadowLayerSpec(0f, 1f, 2f, Color(0xFF000000).copy(alpha = 0.40f))
        ),
        raisedMd = listOf(
            ShadowLayerSpec(0f, 2f, 4f, Color(0xFF000000).copy(alpha = 0.35f)),
            ShadowLayerSpec(0f, 8f, 20f, Color(0xFF000000).copy(alpha = 0.35f))
        ),
        raisedLg = listOf(
            ShadowLayerSpec(0f, 4f, 8f, Color(0xFF000000).copy(alpha = 0.35f)),
            ShadowLayerSpec(0f, 16f, 36f, Color(0xFF000000).copy(alpha = 0.45f))
        ),
        pressedInset = listOf(
            ShadowLayerSpec(0f, 1f, 3f, Color(0xFF000000).copy(alpha = 0.45f))
        )
    )
)

fun neumorphicThemeTokens(): ThemeTokens = ThemeTokens(
    resolvedTheme = ResolvedTheme.NEUMORPHIC,
    isDark = false,
    bg = Color(0xFFE0E5EC),
    surface = Color(0xFFE0E5EC),
    surface2 = Color(0xFFD6DCE5),
    text = Color(0xFF31344B),
    muted = Color(0xFF50586B),
    accent = Color(0xFF2A56D6),
    accentText = Color(0xFF2A56D6),
    onAccent = Color(0xFFFFFFFF),
    border = Color.Transparent,
    focus = Color(0xFF2A56D6),
    track = Color(0xFFE0E5EC),
    fieldBg = Color(0xFFE0E5EC),
    success = Color(0xFF1D7A52),
    warning = Color(0xFF8A5A00),
    danger = Color(0xFFB42318),
    borderWidthDp = 0f,
    shadows = ElevationShadows(
        raisedSm = listOf(
            ShadowLayerSpec(5f, 5f, 10f, Color(0xFFA3B1C6).copy(alpha = 0.60f)),
            ShadowLayerSpec(-5f, -5f, 10f, Color(0xFFFFFFFF).copy(alpha = 0.80f))
        ),
        raisedMd = listOf(
            ShadowLayerSpec(9f, 9f, 16f, Color(0xFFA3B1C6).copy(alpha = 0.60f)),
            ShadowLayerSpec(-9f, -9f, 16f, Color(0xFFFFFFFF).copy(alpha = 0.80f))
        ),
        raisedLg = listOf(
            ShadowLayerSpec(14f, 14f, 28f, Color(0xFFA3B1C6).copy(alpha = 0.60f)),
            ShadowLayerSpec(-14f, -14f, 28f, Color(0xFFFFFFFF).copy(alpha = 0.80f))
        ),
        pressedInset = listOf(
            ShadowLayerSpec(5f, 5f, 10f, Color(0xFFA3B1C6).copy(alpha = 0.60f)),
            ShadowLayerSpec(-5f, -5f, 10f, Color(0xFFFFFFFF).copy(alpha = 0.80f))
        )
    )
)

fun tokensFor(theme: ResolvedTheme): ThemeTokens = when (theme) {
    ResolvedTheme.LIGHT -> lightThemeTokens()
    ResolvedTheme.DARK -> darkThemeTokens()
    ResolvedTheme.NEUMORPHIC -> neumorphicThemeTokens()
}

fun resolveThemeMode(mode: ThemeMode, isSystemDark: Boolean): ResolvedTheme = when (mode) {
    ThemeMode.LIGHT -> ResolvedTheme.LIGHT
    ThemeMode.DARK -> ResolvedTheme.DARK
    ThemeMode.NEUMORPHIC -> ResolvedTheme.NEUMORPHIC
    ThemeMode.AUTO -> if (isSystemDark) ResolvedTheme.DARK else ResolvedTheme.LIGHT
}

// Legacy helper aliases preserved cleanly
fun darkPheranColors(@Suppress("UNUSED_PARAMETER") accentOption: AccentOption = AccentOption.BLUE): PheranColors = darkThemeTokens()
fun lightPheranColors(@Suppress("UNUSED_PARAMETER") accentOption: AccentOption = AccentOption.BLUE): PheranColors = lightThemeTokens()

object ThemeDimensions {
    val RadiusSm = 10.dp
    val RadiusMd = 14.dp
    val RadiusLg = 20.dp
    val RadiusXl = 28.dp
    val RadiusPill = 999.dp

    val Space1 = 4.dp
    val Space2 = 8.dp
    val Space3 = 12.dp
    val Space4 = 16.dp
    val Space5 = 20.dp
    val Space6 = 24.dp
    val Space8 = 32.dp

    val TargetMin = 44.dp
    val FullWidthButtonMin = 48.dp
    val FocusStroke = 2.dp
    val FocusOffset = 3.dp

    const val DUR_FAST_MS = 150
    const val DUR_MS = 240
    const val DUR_SLOW_MS = 320
    const val DUR_REDUCED_MS = 1
}
