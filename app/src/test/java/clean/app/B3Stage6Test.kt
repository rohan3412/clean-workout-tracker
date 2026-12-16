package clean.app

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** B3 stage 6 (audit 2026-12-16): UX-54 Health Connect row, UX-56 backup buttons, UX-49 split percents, UX-51 "Your 2026" line. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class B3Stage6Test {
    @Before fun formats() { if (!Formats.ready) Formats.platform = clean.app.android.AndroidPlatform(ApplicationProvider.getApplicationContext()) }

    @Test fun `the Health Connect row says sync failed, not half an error`() {
        assertEquals("Health Connect: sync failed", healthSummary(true, "Health Connect failed: SecurityException permission not granted"))
        assertEquals("Health Connect on · last sync 3 days ago", healthSummary(true, "3 days ago"))
        assertEquals("Health Connect on", healthSummary(true, ""))
        assertEquals("Health Connect off", healthSummary(false, "3 days ago"))
    }

    @Test fun `the two backup buttons say what they do`() {
        assertEquals("Back up now", BACK_UP_NOW)
        assertEquals("Save a backup file", SAVE_BACKUP_FILE)
    }

    @Test fun `push pull legs months carry percent signs`() {
        val p = clean.core.percentText(51); val q = clean.core.percentText(39); val r = clean.core.percentText(10)
        assertEquals("$p · $q · $r", splitMonthLine(listOf(51, 39, 10)))
        assertEquals("–", splitMonthLine(null))
    }

    @Test fun `the Your year line has the year's workouts`() {
        assertEquals("Your 2026 · 139 workouts", yearLineText(2026, 139))
        assertEquals("Your 2026 · 1 workout", yearLineText(2026, 1))
    }
}
