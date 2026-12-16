package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.icons.PheranIcons
import com.example.ui.icons.SwipeGestureIllustration
import com.example.ui.theme.PheranThemeTokens
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class PatternVisualState {
    IDLE, DRAWING, ERROR, SUCCESS
}

/**
 * 3x3 pattern grid with glowing accent path, minimum 48dp per node, and shake animation on error.
 * Node indices are 0..8 left-to-right, top-to-bottom.
 */
@Composable
fun PatternGrid(
    enabled: Boolean,
    visualState: PatternVisualState,
    onPatternProgress: (Int) -> Unit,
    onPatternComplete: (List<Int>) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PheranThemeTokens.colors
    val config = PheranThemeTokens.config
    val density = LocalDensity.current

    var gridSize by remember { mutableStateOf(IntSize.Zero) }
    val selectedNodes = remember { mutableStateListOf<Int>() }
    var currentPointer by remember { mutableStateOf<Offset?>(null) }

    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(visualState) {
        if (visualState == PatternVisualState.ERROR && !config.reduceMotion) {
            val deltaPx = with(density) { 6.dp.toPx() }
            repeat(2) {
                shakeOffset.animateTo(deltaPx, tween(75))
                shakeOffset.animateTo(-deltaPx, tween(75))
            }
            shakeOffset.animateTo(0f, tween(75))
        }
        if (visualState == PatternVisualState.IDLE) {
            selectedNodes.clear()
            currentPointer = null
        }
    }

    val nodeRadiusPx = with(density) { 28.dp.toPx() } // 56 dp diameter
    val hitRadiusPx = with(density) { 34.dp.toPx() }

    fun nodeCenter(index: Int, size: IntSize): Offset {
        if (size.width == 0 || size.height == 0) return Offset.Zero
        val col = index % 3
        val row = index / 3
        val pad = nodeRadiusPx + with(density) { 12.dp.toPx() }
        val stepX = (size.width - 2f * pad) / 2f
        val stepY = (size.height - 2f * pad) / 2f
        return Offset(pad + col * stepX, pad + row * stepY)
    }

    fun tryHitNode(pos: Offset) {
        for (i in 0..8) {
            if (i !in selectedNodes) {
                val c = nodeCenter(i, gridSize)
                if (hypot(pos.x - c.x, pos.y - c.y) <= hitRadiusPx) {
                    selectedNodes.add(i)
                    onPatternProgress(selectedNodes.size)
                }
            }
        }
    }

    val activeColor = when (visualState) {
        PatternVisualState.ERROR -> colors.danger
        PatternVisualState.SUCCESS -> colors.success
        else -> colors.accent
    }

    Box(
        modifier = modifier
            .widthIn(max = 310.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            .testTag("pattern_grid")
            .onSizeChanged { gridSize = it }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = { start ->
                        selectedNodes.clear()
                        currentPointer = start
                        tryHitNode(start)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        currentPointer = change.position
                        tryHitNode(change.position)
                    },
                    onDragEnd = {
                        currentPointer = null
                        if (selectedNodes.isNotEmpty()) {
                            onPatternComplete(selectedNodes.toList())
                        }
                    },
                    onDragCancel = {
                        currentPointer = null
                        selectedNodes.clear()
                        onPatternProgress(0)
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Connected path + glow underlay
            if (selectedNodes.isNotEmpty()) {
                val path = Path().apply {
                    val first = nodeCenter(selectedNodes.first(), gridSize)
                    moveTo(first.x, first.y)
                    for (idx in 1 until selectedNodes.size) {
                        val pt = nodeCenter(selectedNodes[idx], gridSize)
                        lineTo(pt.x, pt.y)
                    }
                    val ptr = currentPointer
                    if (ptr != null) {
                        lineTo(ptr.x, ptr.y)
                    }
                }
                if (!config.reduceMotion) {
                    drawPath(
                        path = path,
                        color = activeColor.copy(alpha = 0.25f),
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                drawPath(
                    path = path,
                    color = activeColor.copy(alpha = 0.90f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // 3x3 Nodes
            for (i in 0..8) {
                val center = nodeCenter(i, gridSize)
                val isSelected = i in selectedNodes
                if (isSelected) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(activeColor.copy(alpha = 0.55f), Color.Transparent),
                            center = center,
                            radius = nodeRadiusPx * 1.45f
                        ),
                        radius = nodeRadiusPx * 1.45f,
                        center = center
                    )
                }
                // Pattern node
                val nodeFill = if (isSelected) activeColor else colors.surface2
                val nodeBorder = if (isSelected) activeColor else (colors.border.takeIf { it.alpha > 0f } ?: colors.muted.copy(alpha = 0.45f))
                drawCircle(
                    color = nodeFill,
                    radius = nodeRadiusPx,
                    center = center
                )
                drawCircle(
                    color = nodeBorder,
                    radius = nodeRadiusPx,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                // Inner dot
                drawCircle(
                    color = if (isSelected) colors.onAccent else colors.muted,
                    radius = if (isSelected) 7.dp.toPx() else 5.dp.toPx(),
                    center = center
                )
            }
        }
    }
}

/**
 * Full-screen first-run tip overlay ("Swipe to Seek") matching Reference 4, right.
 */
@Composable
fun TipOverlay(
    onGotIt: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PheranThemeTokens.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xD90E1013))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
        ) {
            // Mini player gesture preview card
            GlassSurface(
                level = GlassLevel.HIGH,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .align(Alignment.End)
                    .size(width = 200.dp, height = 114.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Abstract gradient preview (no sample scene)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF283442), Color(0xFF151921))
                                )
                            )
                    )
                    // Close button top right
                    GlassRoundButton(
                        icon = PheranIcons.Close,
                        contentDescription = stringResource(R.string.close),
                        onClick = onGotIt,
                        visualSize = 28.dp,
                        iconSize = 14.dp,
                        level = GlassLevel.CONTROL,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                    )
                    // Pause button center
                    GlassRoundButton(
                        icon = PheranIcons.Pause,
                        contentDescription = stringResource(R.string.pause),
                        onClick = {},
                        visualSize = 44.dp,
                        iconSize = 20.dp,
                        level = GlassLevel.CONTROL,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    // Accent progress track at bottom
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(colors.playerHudText.copy(alpha = 0.25f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.38f)
                                    .height(3.dp)
                                    .background(colors.accent)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(44.dp))

            SwipeGestureIllustration(size = 120.dp)

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.tip_swipe_title),
                style = PheranThemeTokens.typography.title2,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.tip_swipe_body),
                style = PheranThemeTokens.typography.body,
                color = Color.White.copy(alpha = 0.72f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(36.dp))

            GlassPrimaryButton(
                label = stringResource(R.string.got_it),
                onClick = onGotIt,
                filledAccent = false,
                modifier = Modifier.widthIn(min = 160.dp),
                testTag = "tip_got_it_button"
            )
        }
    }
}
