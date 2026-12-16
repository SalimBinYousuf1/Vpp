package com.example.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

@Immutable
data class PheranUiConfig(
    val reduceTransparency: Boolean = false,
    val reduceMotion: Boolean = false
)

val LocalThemeTokens = staticCompositionLocalOf { lightThemeTokens() }
val LocalPheranColors = LocalThemeTokens
val LocalPheranTypography = staticCompositionLocalOf { PheranTypography() }
val LocalPheranUiConfig = staticCompositionLocalOf { PheranUiConfig() }

object PheranThemeTokens {
    val colors: ThemeTokens
        @Composable get() = LocalThemeTokens.current
    val tokens: ThemeTokens
        @Composable get() = LocalThemeTokens.current
    val typography: PheranTypography
        @Composable get() = LocalPheranTypography.current
    val config: PheranUiConfig
        @Composable get() = LocalPheranUiConfig.current
}

fun isSystemReduceMotion(context: Context): Boolean {
    return try {
        val animatorScale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        val transitionScale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.TRANSITION_ANIMATION_SCALE,
            1f
        )
        animatorScale == 0f || transitionScale == 0f
    } catch (_: Exception) {
        false
    }
}

@Composable
fun PheranTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    @Suppress("UNUSED_PARAMETER") accentOption: AccentOption = AccentOption.BLUE,
    reduceTransparency: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val isSystemDark = isSystemInDarkTheme()
    val resolvedTheme = resolveThemeMode(themeMode, isSystemDark)
    val target = tokensFor(resolvedTheme)
    val reduceMotion = isSystemReduceMotion(context)
    val animDuration = if (reduceMotion) ThemeDimensions.DUR_REDUCED_MS else ThemeDimensions.DUR_MS
    val colorSpec = tween<androidx.compose.ui.graphics.Color>(durationMillis = animDuration, easing = PheranEase)

    // Smooth 240 ms theme switch on colors (Section 5.2 & 7). Initial frame uses target immediately (no flash).
    val bg by animateColorAsState(target.bg, colorSpec, label = "bg")
    val surface by animateColorAsState(target.surface, colorSpec, label = "surface")
    val surface2 by animateColorAsState(target.surface2, colorSpec, label = "surface2")
    val text by animateColorAsState(target.text, colorSpec, label = "text")
    val muted by animateColorAsState(target.muted, colorSpec, label = "muted")
    val accent by animateColorAsState(target.accent, colorSpec, label = "accent")
    val accentText by animateColorAsState(target.accentText, colorSpec, label = "accentText")
    val onAccent by animateColorAsState(target.onAccent, colorSpec, label = "onAccent")
    val border by animateColorAsState(target.border, colorSpec, label = "border")
    val focus by animateColorAsState(target.focus, colorSpec, label = "focus")
    val track by animateColorAsState(target.track, colorSpec, label = "track")
    val fieldBg by animateColorAsState(target.fieldBg, colorSpec, label = "fieldBg")
    val success by animateColorAsState(target.success, colorSpec, label = "success")
    val warning by animateColorAsState(target.warning, colorSpec, label = "warning")
    val danger by animateColorAsState(target.danger, colorSpec, label = "danger")

    val animatedTokens = target.copy(
        bg = bg,
        surface = surface,
        surface2 = surface2,
        text = text,
        muted = muted,
        accent = accent,
        accentText = accentText,
        onAccent = onAccent,
        border = border,
        focus = focus,
        track = track,
        fieldBg = fieldBg,
        success = success,
        warning = warning,
        danger = danger
    )

    val typography = PheranTypography()
    val uiConfig = PheranUiConfig(
        reduceTransparency = reduceTransparency,
        reduceMotion = reduceMotion
    )

    val m3Scheme = if (target.isDark) {
        darkColorScheme(
            primary = animatedTokens.accent,
            onPrimary = animatedTokens.onAccent,
            background = animatedTokens.bg,
            onBackground = animatedTokens.text,
            surface = animatedTokens.surface,
            onSurface = animatedTokens.text,
            surfaceVariant = animatedTokens.surface2,
            onSurfaceVariant = animatedTokens.muted,
            outline = animatedTokens.border,
            error = animatedTokens.danger
        )
    } else {
        lightColorScheme(
            primary = animatedTokens.accent,
            onPrimary = animatedTokens.onAccent,
            background = animatedTokens.bg,
            onBackground = animatedTokens.text,
            surface = animatedTokens.surface,
            onSurface = animatedTokens.text,
            surfaceVariant = animatedTokens.surface2,
            onSurfaceVariant = animatedTokens.muted,
            outline = animatedTokens.border,
            error = animatedTokens.danger
        )
    }

    CompositionLocalProvider(
        LocalThemeTokens provides animatedTokens,
        LocalPheranTypography provides typography,
        LocalPheranUiConfig provides uiConfig
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = PheranMaterialTypography,
            content = content
        )
    }
}
