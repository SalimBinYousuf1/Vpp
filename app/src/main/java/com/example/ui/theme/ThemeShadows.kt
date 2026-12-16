package com.example.ui.theme

import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Build
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val PheranEase = CubicBezierEasing(0.2f, 0.7f, 0.2f, 1f)

/**
 * Cached native shadow geometry & paints recomputed only when size, corner radius, or shadow palette changes (Section 5.2).
 */
private class CachedShadowBundle(
    var width: Float = -1f,
    var height: Float = -1f,
    var cornerRadiusPx: Float = -1f,
    val surfaceRect: RectF = RectF(),
    val outerRect: RectF = RectF(),
    val clipPath: Path = Path(),
    val invertedPath: Path = Path(),
    val outwardPaint: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    },
    val insetPaint: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    },
    val fillPaint: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    },
    val borderPaint: Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
) {
    fun ensureGeometry(w: Float, h: Float, radius: Float) {
        if (w == width && h == height && radius == cornerRadiusPx) return
        width = w
        height = h
        cornerRadiusPx = radius

        surfaceRect.set(0f, 0f, w, h)
        val margin = maxOf(w, h, 240f) + 120f
        outerRect.set(-margin, -margin, w + margin, h + margin)

        clipPath.reset()
        clipPath.addRoundRect(surfaceRect, radius, radius, Path.Direction.CW)

        invertedPath.reset()
        invertedPath.fillType = Path.FillType.EVEN_ODD
        invertedPath.addRect(outerRect, Path.Direction.CW)
        invertedPath.addRoundRect(surfaceRect, radius, radius, Path.Direction.CCW)
    }
}

private fun resolveCornerRadiusPx(shape: Shape, size: Size, density: androidx.compose.ui.unit.Density): Float {
    val maxR = minOf(size.width, size.height) / 2f
    return when (shape) {
        CircleShape -> maxR
        is RoundedCornerShape -> {
            val topStart = shape.topStart.toPx(size, density)
            topStart.coerceIn(0f, maxR)
        }
        else -> with(density) { ThemeDimensions.RadiusLg.toPx() }.coerceIn(0f, maxR)
    }
}

/**
 * Draws solid surface + optional 1px border + outward raised OR inset pressed shadows for Light, Dark, and Soft Neumorphic.
 * Never checks the theme name — driven purely by tokens and ShadowLevel.
 */
fun Modifier.themeSurfaceShadow(
    shape: Shape,
    shadowLevel: ShadowLevel,
    backgroundColor: Color,
    borderColor: Color,
    borderWidth: Dp = 1.dp,
    disabled: Boolean = false
): Modifier = composed {
    val tokens = PheranThemeTokens.colors
    val config = PheranThemeTokens.config

    val targetLayers = when {
        disabled || shadowLevel == ShadowLevel.NONE -> emptyList()
        shadowLevel == ShadowLevel.RAISED_SM -> tokens.shadows.raisedSm
        shadowLevel == ShadowLevel.RAISED_MD -> tokens.shadows.raisedMd
        shadowLevel == ShadowLevel.RAISED_LG -> tokens.shadows.raisedLg
        shadowLevel == ShadowLevel.PRESSED -> tokens.shadows.pressedInset
        else -> emptyList()
    }
    val isPressed = shadowLevel == ShadowLevel.PRESSED && !disabled

    val primarySpec = targetLayers.getOrNull(0)
    val secondarySpec = targetLayers.getOrNull(1)

    val animMs = if (config.reduceMotion) {
        ThemeDimensions.DUR_REDUCED_MS
    } else if (isPressed) {
        ThemeDimensions.DUR_FAST_MS
    } else {
        ThemeDimensions.DUR_MS
    }

    val ox1 by animateFloatAsState(primarySpec?.offsetX ?: 0f, tween(animMs, easing = PheranEase), label = "ox1")
    val oy1 by animateFloatAsState(primarySpec?.offsetY ?: 0f, tween(animMs, easing = PheranEase), label = "oy1")
    val blur1 by animateFloatAsState(primarySpec?.blurRadius ?: 0f, tween(animMs, easing = PheranEase), label = "blur1")

    val ox2 by animateFloatAsState(secondarySpec?.offsetX ?: 0f, tween(animMs, easing = PheranEase), label = "ox2")
    val oy2 by animateFloatAsState(secondarySpec?.offsetY ?: 0f, tween(animMs, easing = PheranEase), label = "oy2")
    val blur2 by animateFloatAsState(secondarySpec?.blurRadius ?: 0f, tween(animMs, easing = PheranEase), label = "blur2")

    val bundle = remember { CachedShadowBundle() }
    val c1 = primarySpec?.color ?: Color.Transparent
    val c2 = secondarySpec?.color ?: Color.Transparent

    this.drawBehind {
        if (size.width <= 0f || size.height <= 0f) return@drawBehind
        val radius = resolveCornerRadiusPx(shape, size, this)
        bundle.ensureGeometry(size.width, size.height, radius)

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas

            // 1. Outward shadows when raised
            if (!isPressed && !disabled) {
                val layers = listOf(
                    Triple(ox1, oy1, blur1 to c1),
                    Triple(ox2, oy2, blur2 to c2)
                )
                for ((dxDp, dyDp, blurColor) in layers) {
                    val (blurDp, shadowColor) = blurColor
                    if (shadowColor.alpha <= 0.001f || blurDp <= 0.01f) continue
                    val dxPx = dxDp.dp.toPx()
                    val dyPx = dyDp.dp.toPx()
                    val blurPx = blurDp.dp.toPx()

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        bundle.outwardPaint.color = backgroundColor.toArgb()
                        bundle.outwardPaint.setShadowLayer(blurPx, dxPx, dyPx, shadowColor.toArgb())
                        native.drawRoundRect(bundle.surfaceRect, radius, radius, bundle.outwardPaint)
                    } else {
                        // Safe stepped soft shadow fallback on API 26-27
                        for (step in 3 downTo 1) {
                            val t = step / 3f
                            val spread = blurPx * 0.45f * t
                            bundle.outwardPaint.clearShadowLayer()
                            bundle.outwardPaint.color = shadowColor.copy(alpha = shadowColor.alpha * (1f - t * 0.65f) * 0.55f).toArgb()
                            native.drawRoundRect(
                                -spread + dxPx * t,
                                -spread + dyPx * t,
                                size.width + spread + dxPx * t,
                                size.height + spread + dyPx * t,
                                radius + spread,
                                radius + spread,
                                bundle.outwardPaint
                            )
                        }
                    }
                }
            }

            // 2. Crisp solid surface fill
            bundle.fillPaint.clearShadowLayer()
            bundle.fillPaint.color = backgroundColor.toArgb()
            native.drawRoundRect(bundle.surfaceRect, radius, radius, bundle.fillPaint)

            // 3. Clipped inset shadows when depressed/sunken
            if (isPressed) {
                native.save()
                native.clipPath(bundle.clipPath)
                val insetLayers = listOf(
                    Triple(ox1, oy1, blur1 to c1),
                    Triple(ox2, oy2, blur2 to c2)
                )
                for ((dxDp, dyDp, blurColor) in insetLayers) {
                    val (blurDp, shadowColor) = blurColor
                    if (shadowColor.alpha <= 0.001f || blurDp <= 0.01f) continue
                    val dxPx = dxDp.dp.toPx()
                    val dyPx = dyDp.dp.toPx()
                    val blurPx = blurDp.dp.toPx()

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        bundle.insetPaint.color = backgroundColor.toArgb()
                        bundle.insetPaint.setShadowLayer(blurPx, dxPx, dyPx, shadowColor.toArgb())
                        native.drawPath(bundle.invertedPath, bundle.insetPaint)
                    } else {
                        // Clean API 26-27 inner border shading fallback
                        bundle.borderPaint.color = shadowColor.copy(alpha = shadowColor.alpha * 0.6f).toArgb()
                        bundle.borderPaint.strokeWidth = blurPx.coerceIn(2f, 8f)
                        native.drawRoundRect(
                            dxPx * 0.35f,
                            dyPx * 0.35f,
                            size.width + dxPx * 0.35f,
                            size.height + dyPx * 0.35f,
                            radius,
                            radius,
                            bundle.borderPaint
                        )
                    }
                }
                native.restore()
            }

            // 4. Optional 1px border (transparent in neumorphic, 1px crisp border in light/dark)
            if (borderColor.alpha > 0.001f && borderWidth > 0.dp) {
                val bw = borderWidth.toPx()
                bundle.borderPaint.clearShadowLayer()
                bundle.borderPaint.color = borderColor.toArgb()
                bundle.borderPaint.strokeWidth = bw
                val half = bw / 2f
                native.drawRoundRect(
                    half,
                    half,
                    size.width - half,
                    size.height - half,
                    (radius - half).coerceAtLeast(0f),
                    (radius - half).coerceAtLeast(0f),
                    bundle.borderPaint
                )
            }
        }
    }
}

/**
 * Draws the accessible 2dp focus ring with 3dp outset offset using the theme's `focus` token (Sections 1.5 & 8).
 */
fun Modifier.pheranFocusRing(
    shape: Shape,
    isFocused: Boolean
): Modifier = composed {
    if (!isFocused) return@composed this
    val focusColor = PheranThemeTokens.colors.focus
    this.drawWithContent {
        drawContent()
        val strokePx = ThemeDimensions.FocusStroke.toPx()
        val offsetPx = ThemeDimensions.FocusOffset.toPx() + strokePx / 2f
        val radiusPx = resolveCornerRadiusPx(shape, size, this) + offsetPx
        drawRoundRect(
            color = focusColor,
            topLeft = Offset(-offsetPx, -offsetPx),
            size = Size(size.width + offsetPx * 2f, size.height + offsetPx * 2f),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(width = strokePx)
        )
    }
}
