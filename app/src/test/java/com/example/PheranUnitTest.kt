package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.lock.AppLockManager
import com.example.data.lock.PatternValidationResult
import com.example.library.AspectRatioMode
import com.example.library.MetadataHelper
import com.example.library.SearchHelper
import com.example.library.SubtitleEncoding
import com.example.library.VideoItem
import com.example.playback.GestureMath
import com.example.playback.SubtitleParser
import com.example.ui.theme.ResolvedTheme
import com.example.ui.theme.ThemeDimensions
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemeTokens
import com.example.ui.theme.darkThemeTokens
import com.example.ui.theme.lightThemeTokens
import com.example.ui.theme.neumorphicThemeTokens
import com.example.ui.theme.resolveThemeMode
import com.example.ui.theme.tokensFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.Charset
import java.util.Locale
import kotlin.math.pow

class PheranUnitTest {

    @Test
    fun gestureMath_seekDeltaScalesWithWidthAndCapsAtDuration() {
        val longVideoDelta = GestureMath.calculateSeekDeltaMs(
            dragDeltaPx = 500f,
            containerWidthPx = 1000f,
            durationMs = 600_000L
        )
        assertEquals(60_000L, longVideoDelta)

        val shortVideoDelta = GestureMath.calculateSeekDeltaMs(
            dragDeltaPx = 500f,
            containerWidthPx = 1000f,
            durationMs = 40_000L
        )
        assertEquals(20_000L, shortVideoDelta)

        assertEquals(0L, GestureMath.clampTargetPositionMs(5_000L, -10_000L, 40_000L))
        assertEquals(40_000L, GestureMath.clampTargetPositionMs(35_000L, 20_000L, 40_000L))
    }

    @Test
    fun gestureMath_verticalDragUpIncreasesDownDecreasesAndPinchTransitions() {
        val up = GestureMath.calculateVerticalAdjustment(0.5f, -325f, 1000f)
        assertTrue(up > 0.95f)
        val down = GestureMath.calculateVerticalAdjustment(0.5f, 325f, 1000f)
        assertTrue(down < 0.05f)

        assertEquals(AspectRatioMode.FILL, GestureMath.nextAspectModeOnPinch(AspectRatioMode.FIT, 1.15f))
        assertEquals(AspectRatioMode.CROP_2X, GestureMath.nextAspectModeOnPinch(AspectRatioMode.FILL, 1.15f))
        assertEquals(AspectRatioMode.FILL, GestureMath.nextAspectModeOnPinch(AspectRatioMode.CROP_2X, 0.85f))
        assertEquals(AspectRatioMode.FIT, GestureMath.nextAspectModeOnPinch(AspectRatioMode.FILL, 0.85f))
    }

    @Test
    fun subtitleParser_parsesSrtVttStripsTagsAndAppliesDelay() {
        val srt = """
            1
            00:00:02,000 --> 00:00:05,500
            <i>Hello</i> <b>Pheran</b>

            2
            00:00:10,000 --> 00:00:12,000
            Second line
        """.trimIndent()

        val cues = SubtitleParser.parse(srt, isVtt = false)
        assertEquals(2, cues.size)
        assertEquals("Hello Pheran", cues[0].text)
        assertEquals(2_000L, cues[0].startMs)
        assertEquals(5_500L, cues[0].endMs)

        assertEquals("Hello Pheran", SubtitleParser.activeCuesText(cues, 3_000L, delayMs = 0L))
        // +1000ms delay means subtitle appears 1s later (at 3000..6500ms)
        assertEquals("", SubtitleParser.activeCuesText(cues, 2_500L, delayMs = 1_000L))
        assertEquals("Hello Pheran", SubtitleParser.activeCuesText(cues, 3_500L, delayMs = 1_000L))

        val vtt = """
            WEBVTT

            00:01.200 --> 00:03.400
            Mountain view
        """.trimIndent()
        val vttCues = SubtitleParser.parse(vtt, isVtt = true)
        assertEquals(1, vttCues.size)
        assertEquals(1_200L, vttCues[0].startMs)
        assertEquals(3_400L, vttCues[0].endMs)
        assertEquals("Mountain view", vttCues[0].text)
    }

    @Test
    fun subtitleParser_detectsBomAndWindows1252() {
        val utf8Bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + "Café".toByteArray(Charsets.UTF_8)
        assertEquals("Café", SubtitleParser.decodeBytes(utf8Bom, SubtitleEncoding.AUTO))

        val utf16Le = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + "Hi".toByteArray(Charsets.UTF_16LE)
        assertEquals("Hi", SubtitleParser.decodeBytes(utf16Le, SubtitleEncoding.AUTO))

        // Invalid UTF-8 byte 0xE9 ('é' in Windows-1252) triggers fallback
        val win1252 = byteArrayOf(0x43, 0x61, 0x66, 0xE9.toByte())
        assertEquals(Charset.forName("windows-1252"), SubtitleParser.detectCharset(win1252, SubtitleEncoding.AUTO))
        assertEquals("Café", SubtitleParser.decodeBytes(win1252, SubtitleEncoding.AUTO))
    }

    @Test
    fun metadataAndSearchHelpers_formatAndMatchCorrectly() {
        assertEquals("4K", MetadataHelper.resolutionLabel(3840, 2160))
        assertEquals("1440p", MetadataHelper.resolutionLabel(2560, 1440))
        assertEquals("1080p", MetadataHelper.resolutionLabel(1920, 1080))
        assertEquals("720p", MetadataHelper.resolutionLabel(1280, 720))
        assertEquals("05:09", MetadataHelper.formatDurationClock(309_000L))
        assertEquals("1:01:05", MetadataHelper.formatDurationClock(3_665_000L))
        assertEquals("24min", MetadataHelper.formatDurationMinutes(1_440_000L))
        assertEquals("312 MB", MetadataHelper.formatFileSize(312L * 1024L * 1024L, Locale.US))

        assertTrue(SearchHelper.matchesInOrder("Café_Morning_4K.mp4", "cafe 4k"))
        assertFalse(SearchHelper.matchesInOrder("Café_Morning_4K.mp4", "4k cafe"))
    }

    @Test
    fun videoItem_watchedThresholdAt95Percent() {
        val item80 = VideoItem(
            id = 1L, uri = "content://1", displayName = "a.mp4", title = "a",
            durationMs = 100_000L, sizeBytes = 1000L, dateAddedSec = 1L, dateModifiedSec = 1L,
            folderPath = "/Movies", folderName = "Movies", mimeType = "video/mp4",
            width = 1920, height = 1080, fps = 60f, codec = "H.264", bitrate = 5_000_000L,
            lastPositionMs = 80_000L
        )
        assertFalse(item80.isWatched)
        assertEquals(0.8f, item80.progressFraction, 0.001f)

        val item95 = item80.copy(lastPositionMs = 95_000L)
        assertTrue(item95.isWatched)
    }

    @Test
    fun appLockValidation_rejectsShortAndReusedNodes() {
        assertEquals(PatternValidationResult.TOO_SHORT, AppLockManager.validatePattern(listOf(0, 1, 2)))
        assertEquals(PatternValidationResult.REUSED_NODE, AppLockManager.validatePattern(listOf(0, 1, 4, 1)))
        assertEquals(PatternValidationResult.VALID, AppLockManager.validatePattern(listOf(0, 3, 6, 7, 8)))
    }

    @Test
    fun themeTokens_meetWcagAaContrastInAllThreeThemes() {
        val allThemes = listOf(
            "Light" to lightThemeTokens(),
            "Dark" to darkThemeTokens(),
            "Soft Neumorphic" to neumorphicThemeTokens()
        )
        allThemes.forEach { (name, tokens) ->
            assertTrue(
                "$name: text on bg must be >= 4.5:1",
                contrastRatio(tokens.text, tokens.bg) >= 4.5
            )
            assertTrue(
                "$name: text on surface must be >= 4.5:1",
                contrastRatio(tokens.text, tokens.surface) >= 4.5
            )
            assertTrue(
                "$name: muted on bg must be >= 4.5:1",
                contrastRatio(tokens.muted, tokens.bg) >= 4.5
            )
            assertTrue(
                "$name: muted on surface must be >= 4.5:1",
                contrastRatio(tokens.muted, tokens.surface) >= 4.5
            )
            assertTrue(
                "$name: accentText on bg must be >= 4.5:1",
                contrastRatio(tokens.accentText, tokens.bg) >= 4.5
            )
            assertTrue(
                "$name: accentText on surface must be >= 4.5:1",
                contrastRatio(tokens.accentText, tokens.surface) >= 4.5
            )
            assertTrue(
                "$name: onAccent on accent must be >= 4.5:1",
                contrastRatio(tokens.onAccent, tokens.accent) >= 4.5
            )
            assertTrue(
                "$name: focus on bg must be >= 3.0:1",
                contrastRatio(tokens.focus, tokens.bg) >= 3.0
            )
            assertTrue(
                "$name: focus on surface must be >= 3.0:1",
                contrastRatio(tokens.focus, tokens.surface) >= 3.0
            )
            assertTrue(
                "$name: success on surface must be >= 3.0:1",
                contrastRatio(tokens.success, tokens.surface) >= 3.0
            )
            assertTrue(
                "$name: warning on surface must be >= 4.5:1",
                contrastRatio(tokens.warning, tokens.surface) >= 4.5
            )
            assertTrue(
                "$name: danger on surface must be >= 4.5:1",
                contrastRatio(tokens.danger, tokens.surface) >= 4.5
            )
        }
    }

    @Test
    fun themeTokens_completenessShadowsTimingAndResolutionRules() {
        assertEquals(3, ResolvedTheme.entries.size)
        ResolvedTheme.entries.forEach { resolved ->
            val t = tokensFor(resolved)
            val mapped = mapOf(
                "bg" to t.bg,
                "surface" to t.surface,
                "surface-2" to t.surface2,
                "text" to t.text,
                "muted" to t.muted,
                "accent" to t.accent,
                "accent-text" to t.accentText,
                "on-accent" to t.onAccent,
                "border" to t.border,
                "focus" to t.focus,
                "track" to t.track,
                "field-bg" to t.fieldBg,
                "success" to t.success,
                "warning" to t.warning,
                "danger" to t.danger
            )
            assertEquals(ThemeTokens.ALL_COLOR_TOKEN_NAMES.toSet(), mapped.keys)
            mapped.forEach { (tokenName, color) ->
                assertTrue(
                    "Token $tokenName missing in $resolved",
                    color != Color.Unspecified
                )
                if (tokenName != "border") {
                    assertEquals(
                        "Token $tokenName in $resolved must be opaque",
                        1f,
                        color.alpha,
                        0.001f
                    )
                }
            }
            assertTrue(t.shadows.raisedSm.isNotEmpty())
            assertTrue(t.shadows.raisedMd.isNotEmpty())
            assertTrue(t.shadows.raisedLg.isNotEmpty())
            assertTrue(t.shadows.pressedInset.isNotEmpty())
        }

        // Border specifics
        assertEquals(Color.Transparent, neumorphicThemeTokens().border)
        assertEquals(0f, neumorphicThemeTokens().borderWidthDp, 0.001f)
        assertEquals(1f, lightThemeTokens().borderWidthDp, 0.001f)
        assertEquals(1f, darkThemeTokens().borderWidthDp, 0.001f)

        // Storage key round-trip and Auto system resolution
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorageKey(null))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorageKey("invalid"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorageKey("light"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorageKey("dark"))
        assertEquals(ThemeMode.NEUMORPHIC, ThemeMode.fromStorageKey("neumorphic"))
        assertEquals(ThemeMode.AUTO, ThemeMode.fromStorageKey("auto"))

        assertEquals(ResolvedTheme.LIGHT, resolveThemeMode(ThemeMode.AUTO, isSystemDark = false))
        assertEquals(ResolvedTheme.DARK, resolveThemeMode(ThemeMode.AUTO, isSystemDark = true))
        assertEquals(ResolvedTheme.NEUMORPHIC, resolveThemeMode(ThemeMode.NEUMORPHIC, isSystemDark = false))
        assertEquals(ResolvedTheme.NEUMORPHIC, resolveThemeMode(ThemeMode.NEUMORPHIC, isSystemDark = true))

        // Motion timings (Section 3.4 & 7)
        assertEquals(150, ThemeDimensions.DUR_FAST_MS)
        assertEquals(240, ThemeDimensions.DUR_MS)
        assertEquals(320, ThemeDimensions.DUR_SLOW_MS)
        assertEquals(1, ThemeDimensions.DUR_REDUCED_MS)
    }

    private fun relativeLuminance(c: Color): Double {
        fun linear(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linear(c.red) + 0.7152 * linear(c.green) + 0.0722 * linear(c.blue)
    }

    private fun contrastRatio(a: Color, b: Color): Double {
        val l1 = relativeLuminance(a)
        val l2 = relativeLuminance(b)
        val hi = maxOf(l1, l2)
        val lo = minOf(l1, l2)
        return (hi + 0.05) / (lo + 0.05)
    }
}
