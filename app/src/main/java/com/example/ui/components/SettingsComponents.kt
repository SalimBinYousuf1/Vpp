package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.icons.PheranIcons
import com.example.ui.theme.PheranEase
import com.example.ui.theme.PheranThemeTokens
import com.example.ui.theme.ShadowLevel
import com.example.ui.theme.ThemeDimensions
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.darkThemeTokens
import com.example.ui.theme.lightThemeTokens
import com.example.ui.theme.neumorphicThemeTokens
import com.example.ui.theme.pheranFocusRing
import com.example.ui.theme.themeSurfaceShadow

@Composable
fun SettingsGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassSurface(
        level = GlassLevel.MID,
        shape = RoundedCornerShape(ThemeDimensions.RadiusLg),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
fun SettingsDivider() {
    HorizontalDivider(
        color = PheranThemeTokens.tokens.divider,
        thickness = 1.dp,
        modifier = Modifier.padding(horizontal = 18.dp)
    )
}

@Composable
fun SettingsRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null,
    testTag: String? = null
) {
    val tokens = PheranThemeTokens.tokens
    val config = PheranThemeTokens.config
    val shape = RoundedCornerShape(ThemeDimensions.RadiusLg)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val shadow = when {
        isPressed -> ShadowLevel.PRESSED
        isHovered -> ShadowLevel.RAISED_LG
        else -> ShadowLevel.RAISED_MD
    }

    GlassSurface(
        level = GlassLevel.MID,
        shadowOverride = shadow,
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .pheranFocusRing(shape, isFocused)
            .clip(shape)
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tokens.text,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = PheranThemeTokens.typography.headline,
                    color = tokens.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = PheranThemeTokens.typography.subhead,
                        color = tokens.muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!value.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = value,
                    style = PheranThemeTokens.typography.subhead,
                    color = tokens.muted,
                    maxLines = 1
                )
            }
            if (trailingContent != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailingContent()
            } else {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = PheranIcons.ChevronRight,
                    contentDescription = null,
                    tint = tokens.muted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun SettingsGroupRow(
    title: String,
    subtitle: String? = null,
    value: String? = null,
    leadingIcon: ImageVector? = null,
    iconBadge: Boolean = false,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = onClick != null && trailing == null,
    testTag: String? = null
) {
    val tokens = PheranThemeTokens.tokens
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val rowShape = RoundedCornerShape(ThemeDimensions.RadiusMd)
    val rowShadow = when {
        !enabled || onClick == null -> ShadowLevel.NONE
        isPressed -> ShadowLevel.PRESSED
        isHovered -> ShadowLevel.RAISED_SM
        else -> ShadowLevel.NONE
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
            .then(if (onClick != null) Modifier.pheranFocusRing(rowShape, isFocused) else Modifier)
            .then(
                if (rowShadow != ShadowLevel.NONE) {
                    Modifier.themeSurfaceShadow(
                        shape = rowShape,
                        shadowLevel = rowShadow,
                        backgroundColor = tokens.surface,
                        borderColor = tokens.border,
                        borderWidth = tokens.borderWidthDp.dp
                    )
                } else Modifier
            )
            .clip(rowShape)
            .then(
                if (onClick != null) {
                    Modifier
                        .focusable(enabled = enabled, interactionSource = interactionSource)
                        .clickable(
                            enabled = enabled,
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true),
                            role = Role.Button,
                            onClick = onClick
                        )
                } else Modifier
            )
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (leadingIcon != null) {
            if (iconBadge) {
                GlassSurface(
                    level = GlassLevel.LOW,
                    shape = CircleShape,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.matchParentSize()) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = if (selected) tokens.accentText else tokens.text,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) tokens.accentText else tokens.text,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = PheranThemeTokens.typography.headline.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = if (selected) tokens.accentText else tokens.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = PheranThemeTokens.typography.subhead,
                    color = tokens.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!value.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = value,
                style = PheranThemeTokens.typography.subhead,
                color = tokens.muted,
                maxLines = 1
            )
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        } else if (selected) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = PheranIcons.Check,
                contentDescription = null,
                tint = tokens.accentText,
                modifier = Modifier.size(18.dp)
            )
        } else if (showChevron) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = PheranIcons.ChevronRight,
                contentDescription = null,
                tint = tokens.muted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Tactile theme-token Switch (Section 6: pressed track, raised knob, focus ring, Role.Switch).
 */
@Composable
fun PheranSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    contentDescriptionText: String = "",
    modifier: Modifier = Modifier
) {
    val tokens = PheranThemeTokens.tokens
    val config = PheranThemeTokens.config
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val animMs = if (config.reduceMotion) ThemeDimensions.DUR_REDUCED_MS else ThemeDimensions.DUR_MS
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = tween(durationMillis = animMs, easing = PheranEase),
        label = "switchKnobOffset"
    )

    val trackShape = RoundedCornerShape(ThemeDimensions.RadiusPill)
    val trackBg = if (checked) tokens.accent else tokens.track
    val knobShadow = when {
        !enabled -> ShadowLevel.NONE
        isPressed || isHovered -> ShadowLevel.RAISED_LG
        else -> ShadowLevel.RAISED_SM
    }

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
            .pheranFocusRing(trackShape, isFocused)
            .size(width = 50.dp, height = 30.dp)
            .themeSurfaceShadow(
                shape = trackShape,
                shadowLevel = ShadowLevel.PRESSED,
                backgroundColor = trackBg,
                borderColor = if (checked) Color.Transparent else tokens.border,
                borderWidth = tokens.borderWidthDp.dp,
                disabled = !enabled
            )
            .clip(trackShape)
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            )
            .semantics {
                this.role = Role.Switch
                if (contentDescriptionText.isNotEmpty()) {
                    this.contentDescription = contentDescriptionText
                }
                this.stateDescription = if (checked) "On" else "Off"
            }
            .padding(2.dp)
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .themeSurfaceShadow(
                    shape = CircleShape,
                    shadowLevel = knobShadow,
                    backgroundColor = if (checked) tokens.onAccent else tokens.surface,
                    borderColor = tokens.border,
                    borderWidth = tokens.borderWidthDp.dp,
                    disabled = !enabled
                )
        )
    }
}

@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    testTag: String? = null
) {
    SettingsGroupRow(
        title = title,
        subtitle = subtitle,
        enabled = enabled,
        onClick = { onCheckedChange(!checked) },
        testTag = testTag,
        trailing = {
            PheranSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                contentDescriptionText = title
            )
        }
    )
}

/**
 * Compact 3-theme preview swatch bar (Light, Dark, Soft Neumorphic) matching Section 4.2.
 */
@Composable
fun ThemeSwitch(
    currentMode: ThemeMode,
    onSelectMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = PheranThemeTokens.tokens
    val light = remember { lightThemeTokens() }
    val dark = remember { darkThemeTokens() }
    val neu = remember { neumorphicThemeTokens() }

    val pillShape = RoundedCornerShape(ThemeDimensions.RadiusPill)
    Box(
        modifier = modifier
            .themeSurfaceShadow(
                shape = pillShape,
                shadowLevel = ShadowLevel.PRESSED,
                backgroundColor = tokens.surface2,
                borderColor = tokens.border,
                borderWidth = tokens.borderWidthDp.dp
            )
            .clip(pillShape)
            .padding(4.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThemeSwatchButton(
                mode = ThemeMode.LIGHT,
                bgColor = light.surface,
                dotColor = light.accent,
                label = stringResource(R.string.theme_light),
                selected = currentMode == ThemeMode.LIGHT,
                onClick = { onSelectMode(ThemeMode.LIGHT) },
                testTag = "theme_switch_light"
            )
            ThemeSwatchButton(
                mode = ThemeMode.DARK,
                bgColor = dark.surface,
                dotColor = dark.accent,
                label = stringResource(R.string.theme_dark),
                selected = currentMode == ThemeMode.DARK,
                onClick = { onSelectMode(ThemeMode.DARK) },
                testTag = "theme_switch_dark"
            )
            ThemeSwatchButton(
                mode = ThemeMode.NEUMORPHIC,
                bgColor = neu.bg,
                dotColor = neu.accent,
                label = stringResource(R.string.theme_neumorphic),
                selected = currentMode == ThemeMode.NEUMORPHIC,
                onClick = { onSelectMode(ThemeMode.NEUMORPHIC) },
                testTag = "theme_switch_neumorphic"
            )
        }
    }
}

@Composable
private fun ThemeSwatchButton(
    mode: ThemeMode,
    bgColor: Color,
    dotColor: Color,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val tokens = PheranThemeTokens.tokens
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(28.dp)
            .testTag(testTag)
            .pheranFocusRing(CircleShape, isFocused)
            .clip(CircleShape)
            .background(bgColor)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) tokens.accent else tokens.border.takeIf { it.alpha > 0f } ?: tokens.muted.copy(alpha = 0.4f),
                shape = CircleShape
            )
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.RadioButton,
                onClick = onClick
            )
            .semantics {
                this.selected = selected
                this.role = Role.RadioButton
                this.contentDescription = label
            }
    ) {
        Box(
            modifier = Modifier
                .size(if (selected) 10.dp else 7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
    }
}
