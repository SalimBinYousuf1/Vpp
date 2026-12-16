package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.icons.PheranIcons
import com.example.ui.theme.PheranEase
import com.example.ui.theme.PheranThemeTokens
import com.example.ui.theme.ShadowLevel
import com.example.ui.theme.ThemeDimensions
import com.example.ui.theme.pheranFocusRing
import com.example.ui.theme.themeSurfaceShadow

enum class GlassLevel {
    LOW, MID, HIGH, CONTROL
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    level: GlassLevel = GlassLevel.MID,
    shape: Shape = RoundedCornerShape(ThemeDimensions.RadiusLg),
    accentTint: Boolean = false,
    shadowOverride: ShadowLevel? = null,
    flat: Boolean = false,
    disabled: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = PheranThemeTokens.tokens

    val shadowLevel = when {
        disabled || flat -> ShadowLevel.NONE
        shadowOverride != null -> shadowOverride
        level == GlassLevel.LOW -> ShadowLevel.RAISED_SM
        level == GlassLevel.MID -> ShadowLevel.RAISED_MD
        level == GlassLevel.HIGH -> ShadowLevel.RAISED_LG
        level == GlassLevel.CONTROL -> ShadowLevel.RAISED_MD
        else -> ShadowLevel.RAISED_MD
    }

    val fillColor = when {
        level == GlassLevel.CONTROL -> tokens.playerHudFill
        accentTint -> tokens.surface2
        else -> tokens.surface
    }

    val borderColor = when {
        level == GlassLevel.CONTROL -> tokens.playerHudText.copy(alpha = 0.18f)
        accentTint -> tokens.accent
        else -> tokens.border
    }

    Box(
        modifier = modifier
            .then(if (disabled) Modifier.graphicsLayer { alpha = 0.5f } else Modifier)
            .themeSurfaceShadow(
                shape = shape,
                shadowLevel = shadowLevel,
                backgroundColor = fillColor,
                borderColor = borderColor,
                borderWidth = if (accentTint) 1.5.dp else tokens.borderWidthDp.dp,
                disabled = disabled
            )
            .clip(shape)
    ) {
        content()
    }
}

@Composable
fun GlassRoundButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    visualSize: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    level: GlassLevel = GlassLevel.MID,
    enabled: Boolean = true,
    selected: Boolean = false,
    tint: Color? = null,
    testTag: String? = null
) {
    val tokens = PheranThemeTokens.tokens
    val config = PheranThemeTokens.config
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !config.reduceMotion && enabled) 0.98f else 1f,
        animationSpec = tween(
            durationMillis = if (config.reduceMotion) ThemeDimensions.DUR_REDUCED_MS
            else if (isPressed) ThemeDimensions.DUR_FAST_MS
            else ThemeDimensions.DUR_MS,
            easing = PheranEase
        ),
        label = "roundBtnScale"
    )

    val shadowLevel = when {
        !enabled -> ShadowLevel.NONE
        isPressed || selected -> ShadowLevel.PRESSED
        isHovered -> ShadowLevel.RAISED_LG
        else -> ShadowLevel.RAISED_MD
    }

    val resolvedTint = (tint ?: if (level == GlassLevel.CONTROL) tokens.playerHudText else if (selected) tokens.accentText else tokens.text)
        .copy(alpha = if (enabled) 1f else 0.5f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .pheranFocusRing(CircleShape, isFocused)
            .clip(CircleShape)
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, radius = 24.dp),
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Button
            }
            .padding(2.dp)
    ) {
        GlassSurface(
            level = level,
            shape = CircleShape,
            shadowOverride = shadowLevel,
            disabled = !enabled,
            modifier = Modifier.size(visualSize)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = resolvedTint,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

@Composable
fun GlassPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    iconTint: Color? = null,
    enabled: Boolean = true,
    softAccentStyle: Boolean = false,
    testTag: String? = null
) {
    val tokens = PheranThemeTokens.tokens
    val config = PheranThemeTokens.config
    val shape = RoundedCornerShape(ThemeDimensions.RadiusPill)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !config.reduceMotion && enabled) 0.98f else 1f,
        animationSpec = tween(
            durationMillis = if (config.reduceMotion) ThemeDimensions.DUR_REDUCED_MS
            else if (isPressed) ThemeDimensions.DUR_FAST_MS
            else ThemeDimensions.DUR_MS,
            easing = PheranEase
        ),
        label = "pillScale"
    )

    val bgColor = when {
        selected && !softAccentStyle -> tokens.accent
        selected && softAccentStyle -> tokens.surface2
        else -> tokens.surface
    }
    val borderColor = if (selected) tokens.accent else tokens.border
    val labelColor = when {
        selected && !softAccentStyle -> tokens.onAccent
        selected && softAccentStyle -> tokens.accentText
        else -> tokens.text
    }
    val shadowLevel = when {
        !enabled -> ShadowLevel.NONE
        isPressed -> ShadowLevel.PRESSED
        isHovered -> ShadowLevel.RAISED_MD
        else -> ShadowLevel.RAISED_SM
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                alpha = if (enabled) 1f else 0.5f
            }
            .pheranFocusRing(shape, isFocused)
            .themeSurfaceShadow(
                shape = shape,
                shadowLevel = shadowLevel,
                backgroundColor = bgColor,
                borderColor = borderColor,
                borderWidth = if (selected && softAccentStyle) 1.5.dp else tokens.borderWidthDp.dp,
                disabled = !enabled
            )
            .clip(shape)
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Tab,
                onClick = onClick
            )
            .semantics {
                this.selected = selected
                this.role = Role.Tab
            }
            .heightIn(min = 38.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = iconTint ?: labelColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = PheranThemeTokens.typography.subhead.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GlassPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    filledAccent: Boolean = true,
    enabled: Boolean = true,
    isDanger: Boolean = false,
    testTag: String? = null
) {
    val tokens = PheranThemeTokens.tokens
    val config = PheranThemeTokens.config
    val shape = RoundedCornerShape(ThemeDimensions.RadiusXl)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !config.reduceMotion && enabled) 0.98f else 1f,
        animationSpec = tween(
            durationMillis = if (config.reduceMotion) ThemeDimensions.DUR_REDUCED_MS
            else if (isPressed) ThemeDimensions.DUR_FAST_MS
            else ThemeDimensions.DUR_MS,
            easing = PheranEase
        ),
        label = "btnScale"
    )

    val bgColor = when {
        isDanger -> tokens.danger
        filledAccent -> tokens.accent
        else -> tokens.surface
    }
    val textColor = when {
        isDanger || filledAccent -> tokens.onAccent
        else -> tokens.text
    }
    val shadowLevel = when {
        !enabled -> ShadowLevel.NONE
        isPressed -> ShadowLevel.PRESSED
        isHovered -> ShadowLevel.RAISED_LG
        else -> ShadowLevel.RAISED_MD
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .heightIn(min = ThemeDimensions.FullWidthButtonMin)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                alpha = if (enabled) 1f else 0.5f
            }
            .pheranFocusRing(shape, isFocused)
            .themeSurfaceShadow(
                shape = shape,
                shadowLevel = shadowLevel,
                backgroundColor = bgColor,
                borderColor = if (filledAccent || isDanger) Color.Transparent else tokens.border,
                borderWidth = tokens.borderWidthDp.dp,
                disabled = !enabled
            )
            .clip(shape)
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 24.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = label,
                style = PheranThemeTokens.typography.headline,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Accessible themed text field: depressed/sunken in Neumorphic, bordered in Light/Dark,
 * visible label above field, 2dp focus ring, and optional danger error message below.
 */
@Composable
fun PheranTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    errorText: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    testTag: String? = null
) {
    val tokens = PheranThemeTokens.tokens
    val shape = RoundedCornerShape(ThemeDimensions.RadiusMd)
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val hasError = !errorText.isNullOrBlank()
    val borderColor = when {
        hasError -> tokens.danger
        isFocused -> tokens.focus
        else -> tokens.border
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = PheranThemeTokens.typography.subhead.copy(fontWeight = FontWeight.SemiBold),
            color = if (hasError) tokens.danger else tokens.text
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
                .pheranFocusRing(shape, isFocused)
                .themeSurfaceShadow(
                    shape = shape,
                    shadowLevel = ShadowLevel.PRESSED,
                    backgroundColor = tokens.fieldBg,
                    borderColor = borderColor,
                    borderWidth = if (hasError) 1.5.dp else tokens.borderWidthDp.dp.coerceAtLeast(if (hasError) 1.5.dp else 0.dp),
                    disabled = !enabled
                )
                .clip(shape)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(
                    text = placeholder,
                    style = PheranThemeTokens.typography.body,
                    color = tokens.muted,
                    maxLines = if (singleLine) 1 else 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = singleLine,
                textStyle = PheranThemeTokens.typography.body.copy(color = tokens.text),
                cursorBrush = SolidColor(tokens.accent),
                interactionSource = interactionSource,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            )
        }
        if (hasError) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorText!!,
                style = PheranThemeTokens.typography.caption,
                color = tokens.danger
            )
        }
    }
}

data class TabBarItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun TabBarFloating(
    items: List<TabBarItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = PheranThemeTokens.tokens
    GlassSurface(
        level = GlassLevel.HIGH,
        shape = RoundedCornerShape(ThemeDimensions.RadiusLg),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .padding(horizontal = 16.dp)
            .navigationBarsPadding()
            .padding(bottom = 12.dp)
            .height(68.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val isSelected = item.id == selectedId
                val interactionSource = remember { MutableInteractionSource() }
                val isFocused by interactionSource.collectIsFocusedAsState()
                val itemColor = if (isSelected) tokens.accentText else tokens.muted
                val tabShape = RoundedCornerShape(ThemeDimensions.RadiusMd)

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag(item.testTag)
                        .pheranFocusRing(tabShape, isFocused)
                        .then(
                            if (isSelected) {
                                Modifier.themeSurfaceShadow(
                                    shape = tabShape,
                                    shadowLevel = ShadowLevel.PRESSED,
                                    backgroundColor = tokens.surface2,
                                    borderColor = Color.Transparent,
                                    borderWidth = 0.dp
                                )
                            } else Modifier
                        )
                        .clip(tabShape)
                        .focusable(interactionSource = interactionSource)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true),
                            role = Role.Tab
                        ) { onSelect(item.id) }
                        .semantics {
                            selected = isSelected
                            role = Role.Tab
                            contentDescription = item.label
                        }
                        .padding(vertical = 6.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = itemColor,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = item.label,
                            style = PheranThemeTokens.typography.caption.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = itemColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isSelected) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(tokens.accent)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProgressRing(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    strokeWidth: Dp = 3.dp,
    progress: Float? = null,
    isError: Boolean = false
) {
    val tokens = PheranThemeTokens.tokens
    val config = PheranThemeTokens.config

    val animatedProgress by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = tween(
            durationMillis = if (config.reduceMotion) ThemeDimensions.DUR_REDUCED_MS else ThemeDimensions.DUR_SLOW_MS,
            easing = PheranEase
        ),
        label = "ringProgress"
    )

    val angle = if (progress == null && !config.reduceMotion) {
        val transition = rememberInfiniteTransition(label = "ring")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(1000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "angle"
        )
        animated
    } else {
        -90f
    }

    Canvas(modifier = modifier.size(size)) {
        val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
        drawArc(
            color = tokens.track,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = stroke
        )
        val sweep = if (progress != null) (animatedProgress * 360f) else 100f
        drawArc(
            color = if (isError) tokens.danger else tokens.accent,
            startAngle = angle,
            sweepAngle = sweep,
            useCenter = false,
            style = stroke
        )
    }
}

/**
 * Tactile theme-token Slider (Section 6: pressed track, raised thumb, hover/pressed states, 2dp focus ring).
 */
@Composable
fun PheranSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    contentDescriptionText: String = "",
    modifier: Modifier = Modifier
) {
    val tokens = PheranThemeTokens.tokens
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val trackShape = RoundedCornerShape(ThemeDimensions.RadiusPill)
    val thumbShadow = when {
        !enabled -> ShadowLevel.NONE
        isPressed -> ShadowLevel.PRESSED
        isHovered -> ShadowLevel.RAISED_LG
        else -> ShadowLevel.RAISED_MD
    }

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-4f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
    ) {
        androidx.compose.material3.Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            interactionSource = interactionSource,
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = Color.Transparent,
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent,
                disabledThumbColor = Color.Transparent,
                disabledActiveTrackColor = Color.Transparent,
                disabledInactiveTrackColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    if (contentDescriptionText.isNotEmpty()) {
                        this.contentDescription = contentDescriptionText
                    }
                }
        )

        // Custom token-drawn pressed track + active fill + raised thumb
        androidx.compose.foundation.layout.BoxWithConstraints(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .height(28.dp)
        ) {
            val trackWidth = maxWidth
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .pheranFocusRing(trackShape, isFocused)
                    .themeSurfaceShadow(
                        shape = trackShape,
                        shadowLevel = ShadowLevel.PRESSED,
                        backgroundColor = tokens.track,
                        borderColor = tokens.border,
                        borderWidth = tokens.borderWidthDp.dp,
                        disabled = !enabled
                    )
                    .clip(trackShape)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(8.dp)
                        .background(tokens.accent)
                )
            }

            val thumbSize = 22.dp
            val thumbOffset = ((trackWidth - thumbSize).coerceAtLeast(0.dp)) * fraction
            Box(
                modifier = Modifier
                    .padding(start = thumbOffset)
                    .size(thumbSize)
                    .themeSurfaceShadow(
                        shape = CircleShape,
                        shadowLevel = thumbShadow,
                        backgroundColor = tokens.surface,
                        borderColor = tokens.accent,
                        borderWidth = 2.dp,
                        disabled = !enabled
                    )
            )
        }
    }
}

@Composable
fun PheranToast(
    message: String?,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    isError: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = PheranThemeTokens.tokens
    val config = PheranThemeTokens.config
    val dur = if (config.reduceMotion) ThemeDimensions.DUR_REDUCED_MS else ThemeDimensions.DUR_MS
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(dur)),
        exit = fadeOut(tween(dur)),
        modifier = modifier
    ) {
        if (message != null) {
            GlassSurface(
                level = GlassLevel.HIGH,
                shape = RoundedCornerShape(ThemeDimensions.RadiusPill),
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    if (isError) {
                        Icon(
                            imageVector = PheranIcons.Info,
                            contentDescription = null,
                            tint = tokens.danger,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = message,
                        style = PheranThemeTokens.typography.subhead,
                        color = if (isError) tokens.danger else tokens.text,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (actionLabel != null && onAction != null) {
                        Text(
                            text = actionLabel,
                            style = PheranThemeTokens.typography.headline,
                            color = tokens.accentText,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(role = Role.Button, onClick = onAction)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    val tokens = PheranThemeTokens.tokens
    GlassSurface(
        level = GlassLevel.MID,
        shape = RoundedCornerShape(ThemeDimensions.RadiusLg),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            GlassSurface(
                level = GlassLevel.LOW,
                shadowOverride = ShadowLevel.PRESSED,
                shape = CircleShape,
                modifier = Modifier.size(72.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = PheranThemeTokens.typography.title2,
                color = tokens.text,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = body,
                style = PheranThemeTokens.typography.subhead,
                color = tokens.muted,
                textAlign = TextAlign.Center
            )
            if (primaryActionLabel != null && onPrimaryAction != null) {
                Spacer(modifier = Modifier.height(20.dp))
                GlassPrimaryButton(
                    label = primaryActionLabel,
                    onClick = onPrimaryAction,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "empty_primary_button"
                )
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                Spacer(modifier = Modifier.height(10.dp))
                GlassPrimaryButton(
                    label = secondaryActionLabel,
                    onClick = onSecondaryAction,
                    filledAccent = false,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "empty_secondary_button"
                )
            }
        }
    }
}

@Composable
fun ConfirmSheetDialog(
    title: String,
    body: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String,
    onDismiss: () -> Unit,
    isDanger: Boolean = false
) {
    val tokens = PheranThemeTokens.tokens
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .navigationBarsPadding()
            .padding(16.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        GlassSurface(
            level = GlassLevel.HIGH,
            shape = RoundedCornerShape(ThemeDimensions.RadiusXl),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = title,
                    style = PheranThemeTokens.typography.title2,
                    color = tokens.text
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = body,
                    style = PheranThemeTokens.typography.body,
                    color = tokens.muted
                )
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassPrimaryButton(
                        label = secondaryLabel,
                        onClick = onDismiss,
                        filledAccent = false,
                        modifier = Modifier.weight(1f),
                        testTag = "confirm_secondary_button"
                    )
                    GlassPrimaryButton(
                        label = primaryLabel,
                        onClick = onPrimary,
                        filledAccent = !isDanger,
                        isDanger = isDanger,
                        modifier = Modifier.weight(1f),
                        testTag = "confirm_primary_button"
                    )
                }
            }
        }
    }
}
