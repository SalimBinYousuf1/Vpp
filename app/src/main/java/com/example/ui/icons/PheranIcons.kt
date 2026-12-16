package com.example.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PheranThemeTokens

/**
 * Custom outline icon set for Pheran (D12): 1.6 dp stroke, round caps, 24 dp grid.
 * No Material or SF Symbols icon files used.
 */
object PheranIcons {

    private fun outlineIcon(
        name: String,
        block: androidx.compose.ui.graphics.vector.ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    val Play: ImageVector by lazy {
        outlineIcon("Play") {
            path(
                fill = SolidColor(Color.White),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.5f, 5.2f)
                lineTo(18.8f, 12f)
                lineTo(7.5f, 18.8f)
                close()
            }
        }
    }

    val PlayOutline: ImageVector by lazy {
        outlineIcon("PlayOutline") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.5f, 5.2f)
                lineTo(18.8f, 12f)
                lineTo(7.5f, 18.8f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        outlineIcon("Pause") {
            path(
                fill = SolidColor(Color.White),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 5.5f); lineTo(10f, 5.5f); lineTo(10f, 18.5f); lineTo(8f, 18.5f); close()
                moveTo(14f, 5.5f); lineTo(16f, 5.5f); lineTo(16f, 18.5f); lineTo(14f, 18.5f); close()
            }
        }
    }

    val Previous: ImageVector by lazy {
        outlineIcon("Previous") {
            path(
                fill = SolidColor(Color.White),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 6f); lineTo(6.5f, 18f)
                moveTo(17.5f, 6.2f); lineTo(9.2f, 12f); lineTo(17.5f, 17.8f); close()
            }
        }
    }

    val Next: ImageVector by lazy {
        outlineIcon("Next") {
            path(
                fill = SolidColor(Color.White),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17.5f, 6f); lineTo(17.5f, 18f)
                moveTo(6.5f, 6.2f); lineTo(14.8f, 12f); lineTo(6.5f, 17.8f); close()
            }
        }
    }

    val BackChevron: ImageVector by lazy {
        outlineIcon("BackChevron") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.5f, 5.5f)
                lineTo(8f, 12f)
                lineTo(14.5f, 18.5f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        outlineIcon("ChevronRight") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.5f, 5.5f)
                lineTo(16f, 12f)
                lineTo(9.5f, 18.5f)
            }
        }
    }

    val Search: ImageVector by lazy {
        outlineIcon("Search") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.5f, 4f)
                arcToRelative(6.5f, 6.5f, 0f, true, true, 0f, 13f)
                arcToRelative(6.5f, 6.5f, 0f, true, true, 0f, -13f)
                moveTo(15.5f, 15.5f)
                lineTo(20f, 20f)
            }
        }
    }

    val MoreVert: ImageVector by lazy {
        outlineIcon("MoreVert") {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 5.5f); arcToRelative(1.25f, 1.25f, 0f, true, true, 0f, 2.5f); arcToRelative(1.25f, 1.25f, 0f, true, true, 0f, -2.5f)
                moveTo(12f, 10.75f); arcToRelative(1.25f, 1.25f, 0f, true, true, 0f, 2.5f); arcToRelative(1.25f, 1.25f, 0f, true, true, 0f, -2.5f)
                moveTo(12f, 16f); arcToRelative(1.25f, 1.25f, 0f, true, true, 0f, 2.5f); arcToRelative(1.25f, 1.25f, 0f, true, true, 0f, -2.5f)
            }
        }
    }

    val MoreHoriz: ImageVector by lazy {
        outlineIcon("MoreHoriz") {
            path(fill = SolidColor(Color.White)) {
                moveTo(5.5f, 12f); arcToRelative(1.25f, 1.25f, 0f, true, true, 2.5f, 0f); arcToRelative(1.25f, 1.25f, 0f, true, true, -2.5f, 0f)
                moveTo(10.75f, 12f); arcToRelative(1.25f, 1.25f, 0f, true, true, 2.5f, 0f); arcToRelative(1.25f, 1.25f, 0f, true, true, -2.5f, 0f)
                moveTo(16f, 12f); arcToRelative(1.25f, 1.25f, 0f, true, true, 2.5f, 0f); arcToRelative(1.25f, 1.25f, 0f, true, true, -2.5f, 0f)
            }
        }
    }

    val Home: ImageVector by lazy {
        outlineIcon("Home") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 10.5f)
                lineTo(12f, 4f)
                lineTo(20f, 10.5f)
                verticalLineTo(19f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f)
                horizontalLineTo(5.5f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f)
                close()
                moveTo(9.5f, 20.5f)
                verticalLineTo(14.5f)
                horizontalLineTo(14.5f)
                verticalLineTo(20.5f)
            }
        }
    }

    val Folder: ImageVector by lazy {
        outlineIcon("Folder") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.5f, 7f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                horizontalLineTo(9.2f)
                lineTo(11.2f, 7.2f)
                horizontalLineTo(18.5f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                verticalLineTo(17.5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(5.5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                close()
            }
        }
    }

    val History: ImageVector by lazy {
        outlineIcon("History") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 4f)
                arcToRelative(8f, 8f, 0f, true, true, -7.2f, 4.5f)
                moveTo(4f, 5f); lineTo(4.6f, 8.8f); lineTo(8.3f, 8.2f)
                moveTo(12f, 8f); lineTo(12f, 12.2f); lineTo(15f, 14f)
            }
        }
    }

    val Bookmark: ImageVector by lazy {
        outlineIcon("Bookmark") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 4.5f)
                horizontalLineTo(17.5f)
                arcToRelative(1f, 1f, 0f, false, true, 1f, 1f)
                verticalLineTo(19.5f)
                lineTo(12f, 15.8f)
                lineTo(5.5f, 19.5f)
                verticalLineTo(5.5f)
                arcToRelative(1f, 1f, 0f, false, true, 1f, -1f)
                close()
            }
        }
    }

    val Playlist: ImageVector by lazy {
        outlineIcon("Playlist") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6.5f); lineTo(14f, 6.5f)
                moveTo(4f, 11f); lineTo(14f, 11f)
                moveTo(4f, 15.5f); lineTo(10.5f, 15.5f)
                moveTo(16.5f, 11f); lineTo(16.5f, 17.2f)
                moveTo(16.5f, 11f); lineTo(20f, 12.3f)
                moveTo(14.7f, 16.5f)
                arcToRelative(1.8f, 1.8f, 0f, true, true, 0f, 3.6f)
                arcToRelative(1.8f, 1.8f, 0f, true, true, 0f, -3.6f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        outlineIcon("Settings") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 8.8f)
                arcToRelative(3.2f, 3.2f, 0f, true, true, 0f, 6.4f)
                arcToRelative(3.2f, 3.2f, 0f, true, true, 0f, -6.4f)
                moveTo(19.4f, 13.3f)
                lineTo(21f, 12f)
                lineTo(19.4f, 10.7f)
                lineTo(19f, 8.8f)
                lineTo(20f, 7f)
                lineTo(18f, 5.5f)
                lineTo(16.2f, 6.3f)
                lineTo(14.5f, 5.5f)
                lineTo(13.8f, 3.5f)
                horizontalLineTo(10.2f)
                lineTo(9.5f, 5.5f)
                lineTo(7.8f, 6.3f)
                lineTo(6f, 5.5f)
                lineTo(4f, 7f)
                lineTo(5f, 8.8f)
                lineTo(4.6f, 10.7f)
                lineTo(3f, 12f)
                lineTo(4.6f, 13.3f)
                lineTo(5f, 15.2f)
                lineTo(4f, 17f)
                lineTo(6f, 18.5f)
                lineTo(7.8f, 17.7f)
                lineTo(9.5f, 18.5f)
                lineTo(10.2f, 20.5f)
                horizontalLineTo(13.8f)
                lineTo(14.5f, 18.5f)
                lineTo(16.2f, 17.7f)
                lineTo(18f, 18.5f)
                lineTo(20f, 17f)
                lineTo(19f, 15.2f)
                close()
            }
        }
    }

    val Palette: ImageVector by lazy {
        outlineIcon("Palette") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.5f)
                arcToRelative(8.5f, 8.5f, 0f, true, false, 0f, 17f)
                arcToRelative(2f, 2f, 0f, false, false, 1.8f, -2.8f)
                curveToRelative(-0.4f, -0.9f, 0.2f, -1.9f, 1.2f, -1.9f)
                horizontalLineTo(17.5f)
                arcToRelative(3f, 3f, 0f, false, false, 3f, -3f)
                arcToRelative(8.8f, 8.8f, 0f, false, false, -8.5f, -9.3f)
                close()
                moveTo(7.5f, 10.5f); lineTo(7.6f, 10.5f)
                moveTo(10.5f, 7.5f); lineTo(10.6f, 7.5f)
                moveTo(14.5f, 8f); lineTo(14.6f, 8f)
            }
        }
    }

    val Subtitles: ImageVector by lazy {
        outlineIcon("Subtitles") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6.5f)
                horizontalLineTo(20f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f)
                verticalLineTo(16f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f)
                horizontalLineTo(4f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f)
                verticalLineTo(8f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f)
                close()
                moveTo(10.2f, 10.2f)
                curveToRelative(-1.6f, -0.6f, -3.2f, 0.4f, -3.2f, 1.8f)
                curveToRelative(0f, 1.4f, 1.6f, 2.4f, 3.2f, 1.8f)
                moveTo(17f, 10.2f)
                curveToRelative(-1.6f, -0.6f, -3.2f, 0.4f, -3.2f, 1.8f)
                curveToRelative(0f, 1.4f, 1.6f, 2.4f, 3.2f, 1.8f)
            }
        }
    }

    val Speaker: ImageVector by lazy {
        outlineIcon("Speaker") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.5f, 9.5f); horizontalLineTo(8f); lineTo(12.5f, 5.5f); verticalLineTo(18.5f); lineTo(8f, 14.5f); horizontalLineTo(4.5f); close()
                moveTo(16f, 9f); curveToRelative(1.2f, 1.5f, 1.2f, 4.5f, 0f, 6f)
                moveTo(18.5f, 6.8f); curveToRelative(2f, 2.8f, 2f, 7.6f, 0f, 10.4f)
            }
        }
    }

    val BrightnessSun: ImageVector by lazy {
        outlineIcon("BrightnessSun") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 8.2f)
                arcToRelative(3.8f, 3.8f, 0f, true, true, 0f, 7.6f)
                arcToRelative(3.8f, 3.8f, 0f, true, true, 0f, -7.6f)
                moveTo(12f, 3f); lineTo(12f, 5f)
                moveTo(12f, 19f); lineTo(12f, 21f)
                moveTo(3f, 12f); lineTo(5f, 12f)
                moveTo(19f, 12f); lineTo(21f, 12f)
                moveTo(5.6f, 5.6f); lineTo(7f, 7f)
                moveTo(17f, 17f); lineTo(18.4f, 18.4f)
                moveTo(18.4f, 5.6f); lineTo(17f, 7f)
                moveTo(7f, 17f); lineTo(5.6f, 18.4f)
            }
        }
    }

    val Download: ImageVector by lazy {
        outlineIcon("Download") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 4f); lineTo(12f, 14.5f)
                moveTo(8f, 10.8f); lineTo(12f, 14.8f); lineTo(16f, 10.8f)
                moveTo(4.5f, 15.5f); verticalLineTo(18.5f); arcToRelative(1.5f, 1.5f, 0f, false, false, 1.5f, 1.5f); horizontalLineTo(18f); arcToRelative(1.5f, 1.5f, 0f, false, false, 1.5f, -1.5f); verticalLineTo(15.5f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        outlineIcon("Lock") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 10.5f)
                horizontalLineTo(17.5f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f)
                verticalLineTo(18.5f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f)
                horizontalLineTo(6.5f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f)
                verticalLineTo(12f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f)
                close()
                moveTo(8.5f, 10.5f); verticalLineTo(7.5f); arcToRelative(3.5f, 3.5f, 0f, false, true, 7f, 0f); verticalLineTo(10.5f)
                moveTo(12f, 14.2f); lineTo(12f, 16.5f)
            }
        }
    }

    val Info: ImageVector by lazy {
        outlineIcon("Info") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.5f)
                arcToRelative(8.5f, 8.5f, 0f, true, true, 0f, 17f)
                arcToRelative(8.5f, 8.5f, 0f, true, true, 0f, -17f)
                moveTo(12f, 11f); lineTo(12f, 16.5f)
                moveTo(12f, 7.8f); lineTo(12f, 8.1f)
            }
        }
    }

    val Star: ImageVector by lazy {
        outlineIcon("Star") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.5f)
                lineTo(14.6f, 8.8f)
                lineTo(20.5f, 9.6f)
                lineTo(16.2f, 13.7f)
                lineTo(17.3f, 19.5f)
                lineTo(12f, 16.7f)
                lineTo(6.7f, 19.5f)
                lineTo(7.8f, 13.7f)
                lineTo(3.5f, 9.6f)
                lineTo(9.4f, 8.8f)
                close()
            }
        }
    }

    val Share: ImageVector by lazy {
        outlineIcon("Share") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.5f, 5.5f); horizontalLineTo(6.5f); arcToRelative(2f, 2f, 0f, false, false, -2f, 2f); verticalLineTo(16.5f); arcToRelative(2f, 2f, 0f, false, false, 2f, 2f); horizontalLineTo(14.5f)
                moveTo(10.5f, 12f); lineTo(19.5f, 12f)
                moveTo(16f, 8.5f); lineTo(19.5f, 12f); lineTo(16f, 15.5f)
            }
        }
    }

    val Feedback: ImageVector by lazy {
        outlineIcon("Feedback") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.5f, 5.5f)
                horizontalLineTo(19.5f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f)
                verticalLineTo(15.5f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f)
                horizontalLineTo(9f)
                lineTo(4.5f, 20.5f)
                close()
                moveTo(8.5f, 9.8f); lineTo(15.5f, 9.8f)
                moveTo(8.5f, 13f); lineTo(13f, 13f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        outlineIcon("Shield") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.5f)
                lineTo(19f, 6.2f)
                verticalLineTo(12f)
                curveToRelative(0f, 4.5f, -3f, 7.6f, -7f, 9f)
                curveToRelative(-4f, -1.4f, -7f, -4.5f, -7f, -9f)
                verticalLineTo(6.2f)
                close()
                moveTo(12f, 8.5f); lineTo(12f, 14f)
                moveTo(9.5f, 11.8f); lineTo(12f, 14.3f); lineTo(14.5f, 11.8f)
            }
        }
    }

    val Terms: ImageVector by lazy {
        outlineIcon("Terms") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 3.5f)
                horizontalLineTo(17.5f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f)
                verticalLineTo(19f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f)
                horizontalLineTo(6.5f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f)
                verticalLineTo(5f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f)
                close()
                moveTo(8.5f, 8.5f); lineTo(15.5f, 8.5f)
                moveTo(8.5f, 12f); lineTo(15.5f, 12f)
                moveTo(8.5f, 15.5f); lineTo(13f, 15.5f)
            }
        }
    }

    val ScreenRotate: ImageVector by lazy {
        outlineIcon("ScreenRotate") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.5f, 5.5f)
                horizontalLineTo(16.5f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f)
                verticalLineTo(17f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f)
                horizontalLineTo(7.5f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f)
                verticalLineTo(7f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f)
                close()
                moveTo(3.5f, 10f); lineTo(3.5f, 14f)
                moveTo(20.5f, 10f); lineTo(20.5f, 14f)
            }
        }
    }

    val Snapshot: ImageVector by lazy {
        outlineIcon("Snapshot") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.5f, 8.5f); verticalLineTo(5.5f); arcToRelative(1f, 1f, 0f, false, true, 1f, -1f); horizontalLineTo(8.5f)
                moveTo(15.5f, 4.5f); horizontalLineTo(18.5f); arcToRelative(1f, 1f, 0f, false, true, 1f, 1f); verticalLineTo(8.5f)
                moveTo(19.5f, 15.5f); verticalLineTo(18.5f); arcToRelative(1f, 1f, 0f, false, true, -1f, 1f); horizontalLineTo(15.5f)
                moveTo(8.5f, 19.5f); horizontalLineTo(5.5f); arcToRelative(1f, 1f, 0f, false, true, -1f, -1f); verticalLineTo(15.5f)
                moveTo(12f, 9f); lineTo(12f, 15f)
                moveTo(9f, 12f); lineTo(15f, 12f)
            }
        }
    }

    val Close: ImageVector by lazy {
        outlineIcon("Close") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 6.5f); lineTo(17.5f, 17.5f)
                moveTo(17.5f, 6.5f); lineTo(6.5f, 17.5f)
            }
        }
    }

    val Expand: ImageVector by lazy {
        outlineIcon("Expand") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.5f, 4.5f); horizontalLineTo(19.5f); verticalLineTo(9.5f)
                moveTo(19.5f, 4.5f); lineTo(14f, 10f)
                moveTo(9.5f, 19.5f); horizontalLineTo(4.5f); verticalLineTo(14.5f)
                moveTo(4.5f, 19.5f); lineTo(10f, 14f)
            }
        }
    }

    val Check: ImageVector by lazy {
        outlineIcon("Check") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 12.5f); lineTo(9.8f, 17.2f); lineTo(19f, 7.5f)
            }
        }
    }

    val Exit: ImageVector by lazy {
        outlineIcon("Exit") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 5f); horizontalLineTo(6.5f); arcToRelative(1.5f, 1.5f, 0f, false, false, -1.5f, 1.5f); verticalLineTo(17.5f); arcToRelative(1.5f, 1.5f, 0f, false, false, 1.5f, 1.5f); horizontalLineTo(14f)
                moveTo(10f, 12f); lineTo(19.5f, 12f)
                moveTo(16f, 8.5f); lineTo(19.5f, 12f); lineTo(16f, 15.5f)
            }
        }
    }

    val Pip: ImageVector by lazy {
        outlineIcon("Pip") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 5.5f); horizontalLineTo(20f); arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, 1.5f); verticalLineTo(17f); arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, 1.5f); horizontalLineTo(4f); arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f); verticalLineTo(7f); arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f); close()
                moveTo(13f, 11.5f); horizontalLineTo(18.5f); verticalLineTo(15.8f); horizontalLineTo(13f); close()
            }
        }
    }

    val Trash: ImageVector by lazy {
        outlineIcon("Trash") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.5f, 6.5f); lineTo(19.5f, 6.5f)
                moveTo(9f, 6.5f); verticalLineTo(4.5f); horizontalLineTo(15f); verticalLineTo(6.5f)
                moveTo(6.5f, 6.5f); lineTo(7.5f, 19f); arcToRelative(1.5f, 1.5f, 0f, false, false, 1.5f, 1.3f); horizontalLineTo(15f); arcToRelative(1.5f, 1.5f, 0f, false, false, 1.5f, -1.3f); lineTo(17.5f, 6.5f)
            }
        }
    }

    val Pencil: ImageVector by lazy {
        outlineIcon("Pencil") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15.5f, 4.5f); lineTo(19.5f, 8.5f); lineTo(8.5f, 19.5f); lineTo(4.5f, 19.5f); lineTo(4.5f, 15.5f); close()
                moveTo(13f, 7f); lineTo(17f, 11f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        outlineIcon("Plus") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val ScanCheck: ImageVector by lazy {
        outlineIcon("ScanCheck") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.5f, 8.5f); verticalLineTo(5.5f); arcToRelative(1f, 1f, 0f, false, true, 1f, -1f); horizontalLineTo(8.5f)
                moveTo(15.5f, 4.5f); horizontalLineTo(18.5f); arcToRelative(1f, 1f, 0f, false, true, 1f, 1f); verticalLineTo(8.5f)
                moveTo(19.5f, 15.5f); verticalLineTo(18.5f); arcToRelative(1f, 1f, 0f, false, true, -1f, 1f); horizontalLineTo(15.5f)
                moveTo(8.5f, 19.5f); horizontalLineTo(5.5f); arcToRelative(1f, 1f, 0f, false, true, -1f, -1f); verticalLineTo(15.5f)
                moveTo(8.5f, 12f); arcToRelative(3.5f, 3.5f, 0f, true, true, 7f, 0f); arcToRelative(3.5f, 3.5f, 0f, true, true, -7f, 0f)
            }
        }
    }

    val Speed: ImageVector by lazy {
        outlineIcon("Speed") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 4f)
                arcToRelative(8f, 8f, 0f, true, true, -8f, 8f)
                moveTo(12f, 12f); lineTo(16.2f, 8.5f)
            }
        }
    }

    val DragHandle: ImageVector by lazy {
        outlineIcon("DragHandle") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(5f, 9f); lineTo(19f, 9f)
                moveTo(5f, 15f); lineTo(19f, 15f)
            }
        }
    }
}

/**
 * Frosted glass play-triangle mark (vector) for Splash screen (120 dp).
 */
@Composable
fun PheranGlassLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 120.dp
) {
    val tokens = PheranThemeTokens.tokens
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        drawCircle(
            color = tokens.surface2,
            radius = w * 0.48f,
            center = Offset(w * 0.50f, h * 0.50f)
        )

        val outerTriangle = Path().apply {
            moveTo(w * 0.24f, h * 0.18f)
            quadraticTo(w * 0.24f, h * 0.12f, w * 0.32f, h * 0.15f)
            lineTo(w * 0.84f, h * 0.45f)
            quadraticTo(w * 0.90f, h * 0.50f, w * 0.84f, h * 0.55f)
            lineTo(w * 0.32f, h * 0.85f)
            quadraticTo(w * 0.24f, h * 0.88f, w * 0.24f, h * 0.80f)
            close()
        }

        drawPath(
            path = outerTriangle,
            color = tokens.accent
        )

        val innerPlay = Path().apply {
            moveTo(w * 0.42f, h * 0.36f)
            lineTo(w * 0.67f, h * 0.50f)
            lineTo(w * 0.42f, h * 0.64f)
            close()
        }
        drawPath(
            path = innerPlay,
            color = tokens.onAccent
        )
    }
}

/**
 * Brand play-triangle mark used on Settings and About cards.
 */
@Composable
fun PheranOrangePlayMark(
    modifier: Modifier = Modifier,
    size: Dp = 72.dp
) {
    val tokens = PheranThemeTokens.tokens
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val triangle = Path().apply {
            moveTo(w * 0.22f, h * 0.16f)
            quadraticTo(w * 0.22f, h * 0.10f, w * 0.30f, h * 0.13f)
            lineTo(w * 0.86f, h * 0.45f)
            quadraticTo(w * 0.92f, h * 0.50f, w * 0.86f, h * 0.55f)
            lineTo(w * 0.30f, h * 0.87f)
            quadraticTo(w * 0.22f, h * 0.90f, w * 0.22f, h * 0.84f)
            close()
        }

        drawPath(
            path = triangle,
            color = tokens.accent
        )

        val inner = Path().apply {
            moveTo(w * 0.40f, h * 0.34f)
            lineTo(w * 0.67f, h * 0.50f)
            lineTo(w * 0.40f, h * 0.66f)
            close()
        }
        drawPath(
            path = inner,
            color = tokens.onAccent
        )
    }
}

/**
 * Solid tactile padlock vector for App Lock screen (96 dp), high-contrast in all three themes.
 */
@Composable
fun PheranGlassPadlock(
    modifier: Modifier = Modifier,
    size: Dp = 96.dp
) {
    val tokens = PheranThemeTokens.tokens
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Shackle
        val shackle = Path().apply {
            moveTo(w * 0.31f, h * 0.44f)
            lineTo(w * 0.31f, h * 0.28f)
            arcTo(
                rect = Rect(w * 0.31f, h * 0.10f, w * 0.69f, h * 0.46f),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )
            lineTo(w * 0.69f, h * 0.44f)
        }
        drawPath(
            path = shackle,
            color = tokens.muted,
            style = Stroke(width = w * 0.085f, cap = StrokeCap.Round)
        )

        // Body
        val bodyRect = RoundRect(
            left = w * 0.20f,
            top = h * 0.42f,
            right = w * 0.80f,
            bottom = h * 0.88f,
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
        )
        val bodyPath = Path().apply { addRoundRect(bodyRect) }
        drawPath(
            path = bodyPath,
            color = tokens.surface2
        )
        drawPath(
            path = bodyPath,
            color = tokens.accent,
            style = Stroke(width = w * 0.03f)
        )

        // Keyhole
        drawCircle(
            color = tokens.text,
            radius = w * 0.065f,
            center = Offset(w * 0.50f, h * 0.61f)
        )
        drawLine(
            color = tokens.text,
            start = Offset(w * 0.50f, h * 0.64f),
            end = Offset(w * 0.50f, h * 0.75f),
            strokeWidth = w * 0.055f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Hand swipe illustration for the first-run "Swipe to Seek" tip overlay.
 */
@Composable
fun SwipeGestureIllustration(
    modifier: Modifier = Modifier,
    size: Dp = 120.dp
) {
    val tint = PheranThemeTokens.tokens.playerHudText
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.028f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Touch ripple rings
        drawCircle(
            color = tint.copy(alpha = 0.28f),
            radius = w * 0.12f,
            center = Offset(w * 0.44f, h * 0.28f),
            style = Stroke(width = w * 0.02f)
        )
        drawCircle(
            color = tint.copy(alpha = 0.65f),
            radius = w * 0.07f,
            center = Offset(w * 0.44f, h * 0.28f),
            style = Stroke(width = w * 0.022f)
        )

        // Left arrow
        drawLine(tint.copy(alpha = 0.65f), Offset(w * 0.28f, h * 0.28f), Offset(w * 0.14f, h * 0.28f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
        drawLine(tint.copy(alpha = 0.65f), Offset(w * 0.19f, h * 0.22f), Offset(w * 0.13f, h * 0.28f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
        drawLine(tint.copy(alpha = 0.65f), Offset(w * 0.19f, h * 0.34f), Offset(w * 0.13f, h * 0.28f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)

        // Right arrow
        drawLine(tint.copy(alpha = 0.65f), Offset(w * 0.60f, h * 0.28f), Offset(w * 0.74f, h * 0.28f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
        drawLine(tint.copy(alpha = 0.65f), Offset(w * 0.69f, h * 0.22f), Offset(w * 0.75f, h * 0.28f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
        drawLine(tint.copy(alpha = 0.65f), Offset(w * 0.69f, h * 0.34f), Offset(w * 0.75f, h * 0.28f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)

        // Hand outline
        val hand = Path().apply {
            moveTo(w * 0.40f, h * 0.56f)
            lineTo(w * 0.40f, h * 0.29f)
            arcTo(Rect(w * 0.40f, h * 0.24f, w * 0.49f, h * 0.33f), 180f, 180f, false)
            lineTo(w * 0.49f, h * 0.48f)
            lineTo(w * 0.64f, h * 0.53f)
            quadraticTo(w * 0.70f, h * 0.56f, w * 0.69f, h * 0.65f)
            lineTo(w * 0.65f, h * 0.80f)
            quadraticTo(w * 0.62f, h * 0.87f, w * 0.53f, h * 0.87f)
            lineTo(w * 0.42f, h * 0.87f)
            quadraticTo(w * 0.35f, h * 0.87f, w * 0.31f, h * 0.79f)
            lineTo(w * 0.25f, h * 0.66f)
            quadraticTo(w * 0.23f, h * 0.60f, w * 0.29f, h * 0.58f)
            lineTo(w * 0.40f, h * 0.63f)
        }
        drawPath(hand, color = tint, style = stroke)
    }
}
