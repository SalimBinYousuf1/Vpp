package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Solid page background matching the active theme's `bg` token (Rule 2 D9: no transparency, predictable contrast).
 */
@Composable
fun PheranBackgroundArt(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") warmBottomGlow: Boolean = false
) {
    val tokens = PheranThemeTokens.tokens
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.bg)
    )
}
