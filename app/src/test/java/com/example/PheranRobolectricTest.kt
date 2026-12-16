package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.PheranDatabase
import com.example.data.db.VideoEntity
import com.example.data.lock.AppLockManager
import com.example.data.lock.PatternCheckResult
import com.example.data.lock.PatternValidationResult
import com.example.ui.about.AboutScreen
import com.example.ui.components.TipOverlay
import com.example.ui.splash.PermissionOnboardingScreen
import com.example.ui.theme.PheranTheme
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PheranRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: PheranDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, PheranDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun appLockManager_pbkdf2AndMonotonicLockoutSchedule() = runBlocking {
        var elapsedMs = 1_000_000L
        val lock = AppLockManager(
            context = context,
            clock = { elapsedMs },
            useKeystore = false
        )
        lock.removeAppLock()

        val setResult = lock.setPattern(listOf(0, 3, 6, 7, 8))
        assertEquals(PatternValidationResult.VALID, setResult)
        assertTrue(lock.isLockConfigured())

        // Correct pattern works
        assertEquals(PatternCheckResult.Success, lock.verifyPattern(listOf(0, 3, 6, 7, 8)))

        // 4 failures -> Wrong(1..4), 5th failure -> 30s lockout
        for (attempt in 1..4) {
            val res = lock.verifyPattern(listOf(0, 1, 2, 5))
            assertEquals(PatternCheckResult.Wrong(attempt), res)
        }
        val lock5 = lock.verifyPattern(listOf(0, 1, 2, 5))
        assertEquals(PatternCheckResult.LockedOut(30L), lock5)

        // Advance 31 seconds monotonically
        elapsedMs += 31_000L
        assertEquals(0L, lock.remainingLockoutSeconds())

        // Failures 6..9 -> Wrong, 10th -> 60s lockout
        for (attempt in 6..9) {
            val res = lock.verifyPattern(listOf(0, 1, 2, 5))
            assertEquals(PatternCheckResult.Wrong(attempt), res)
        }
        val lock10 = lock.verifyPattern(listOf(0, 1, 2, 5))
        assertEquals(PatternCheckResult.LockedOut(60L), lock10)

        elapsedMs += 61_000L
        for (attempt in 11..14) {
            val res = lock.verifyPattern(listOf(0, 1, 2, 5))
            assertEquals(PatternCheckResult.Wrong(attempt), res)
        }
        val lock15 = lock.verifyPattern(listOf(0, 1, 2, 5))
        assertEquals(PatternCheckResult.LockedOut(300L), lock15)

        lock.removeAppLock()
        assertFalse(lock.isLockConfigured())
    }

    @Test
    fun roomDatabase_resume90DayExpiryAndHistoryDedup() = runBlocking {
        val nowMs = 1_750_000_000_000L
        val ninetyOneDaysAgo = nowMs - 91L * 24L * 3600L * 1000L
        val twoDaysAgo = nowMs - 2L * 24L * 3600L * 1000L

        val oldVideo = VideoEntity(
            id = 1L, uri = "content://1", displayName = "old.mp4", title = "old",
            durationMs = 120_000L, sizeBytes = 5000L, dateAddedSec = 100L, dateModifiedSec = 100L,
            folderPath = "/Movies", folderName = "Movies", mimeType = "video/mp4",
            width = 1920, height = 1080, fps = 30f, codec = "H.264", bitrate = 1_000_000L,
            lastPositionMs = 45_000L, lastPlayedAtMs = ninetyOneDaysAgo
        )
        val recentVideo = oldVideo.copy(
            id = 2L, uri = "content://2", displayName = "recent.mp4", title = "recent",
            lastPositionMs = 55_000L, lastPlayedAtMs = twoDaysAgo
        )
        db.videoDao().upsertAll(listOf(oldVideo, recentVideo))

        val cutoff = nowMs - 90L * 24L * 3600L * 1000L
        db.videoDao().expireOldResumePositions(cutoff)

        val afterOld = db.videoDao().getById(1L)!!
        val afterRecent = db.videoDao().getById(2L)!!
        assertEquals(0L, afterOld.lastPositionMs)
        assertEquals(55_000L, afterRecent.lastPositionMs)

        // History deduplication keeps only latest play for the same videoId
        db.historyDao().recordPlay(videoId = 2L, playedAtMs = 1000L, positionMs = 10_000L, durationMs = 120_000L)
        db.historyDao().recordPlay(videoId = 2L, playedAtMs = 2000L, positionMs = 25_000L, durationMs = 120_000L)
        val history = db.historyDao().observeHistory().first()
        assertEquals(1, history.size)
        assertEquals(25_000L, history[0].positionMs)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h915dp")
    fun aboutScreen_rendersAndHandlesClicksOnPhone() {
        var backClicked = false
        var licencesClicked = false
        composeRule.setContent {
            PheranTheme(themeMode = ThemeMode.DARK) {
                AboutScreen(
                    bottomInsetPadding = 0.dp,
                    onBack = { backClicked = true },
                    onCheckLibrary = {},
                    onOpenLicences = { licencesClicked = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_back_button").assertIsDisplayed().performClick()
        assertTrue(backClicked)
    }

    @Test
    @Config(sdk = [36], qualifiers = "ar-rEG-w320dp-h640dp")
    fun tipOverlay_rendersCleanlyInArabicRtlCompactScreenWith200PercentFontScale() {
        var dismissed = false
        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)
            ) {
                PheranTheme(themeMode = ThemeMode.LIGHT) {
                    TipOverlay(onGotIt = { dismissed = true })
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tip_got_it_button").assertIsDisplayed().performClick()
        assertTrue(dismissed)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w900dp-h1200dp")
    fun permissionOnboarding_rendersOnTablet() {
        composeRule.setContent {
            PheranTheme(themeMode = ThemeMode.DARK) {
                PermissionOnboardingScreen(
                    onPermissionResult = {},
                    onFolderSelected = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("permission_allow_button").assertIsDisplayed()
        composeRule.onNodeWithTag("permission_folder_button").assertIsDisplayed()
    }
}
