package clean.app

import org.junit.Assert.assertEquals
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.junit.Test
import org.junit.experimental.categories.Category

/** B3 stage 3 (audit 2026-12-16, mockup 07d): UX-11, UX-13, UX-18, UX-50, UX-52, UX-53 on Home, Progress and Profile. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class B3Stage3Test {
    @Before fun formats() { if (!Formats.ready) Formats.platform = clean.app.android.AndroidPlatform(ApplicationProvider.getApplicationContext()) }

    @Test fun `the Activity hint says it is the scroll, not the window`() {
        assertEquals("Scroll back to Nov 2025", activityScrollHint("Nov 2025"))
    }

    @Test fun `the Home week tile names the weekly target`() {
        assertEquals("weekly target · 3-week streak", weekTargetLine(3))
        assertEquals("weekly target · no streak yet", weekTargetLine(0))
    }

    @Test fun `a big lifetime total reads in tonnes, written out`() {
        assertEquals("566${clean.core.NBSP}tonnes", lifetimeLifted(566_000.0, "kg"))
        assertEquals("1,250k${clean.core.NBSP}lb", lifetimeLifted(1_250_000.0, "lb"))
        assertNull(lifetimeLifted(8_000.0, "kg"))
    }

    @Test fun `the Height row labels the BMI`() {
        assertEquals("170 cm · BMI 20.4", heightBmiText(170.0, 20.4))
    }

    @Test fun `the weekly goal says how many of the target, not a percent`() {
        assertEquals("0 of 2", GoalRow("Workouts per week", 0.0, "", "0 of 2") { }.percent)
        assertEquals(clean.core.percentText(50), GoalRow("Bench press", 0.5, "") { }.percent)
    }

    @Test fun `the History card counts workouts, with a noun`() {
        assertEquals("160 workouts", historyCount(160))
        assertEquals("1 workout", historyCount(1))
    }
}
