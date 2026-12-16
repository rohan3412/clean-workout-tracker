package clean.app

import androidx.test.core.app.ApplicationProvider
import clean.core.SetType
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** B3 stage 5 (audit 2026-12-16): UX-21 set-letter legend, UX-35 sets counted in words, UX-45 Explore heading, UX-38/39 program page wording. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class B3Stage5Test {
    @Before fun formats() { if (!Formats.ready) Formats.platform = clean.app.android.AndroidPlatform(ApplicationProvider.getApplicationContext()) }

    @Test fun `the set letters have a legend`() {
        assertEquals("W warm-up · F failure · D drop · a dot is a normal set", SET_LETTER_LEGEND)
    }

    @Test fun `the template editor counts warm-ups apart and stats count working sets`() {
        val w = SetType.WARMUP
        val n = SetType.NORMAL
        assertEquals("5 sets (3 warm-up)", templateSetsText(listOf(w, w, w, n, n)))
        assertEquals("2 sets (1 warm-up)", templateSetsText(listOf(w, n)))
        assertEquals("4 sets", templateSetsText(listOf(n, n, n, n)))
        assertEquals("1 set", templateSetsText(listOf(n)))
        assertEquals("10 working sets", workingSetsText(10))
        assertEquals("1 working set", workingSetsText(1))
    }

    @Test fun `Explore headlines its list of workouts with a count`() {
        assertEquals("12 workouts", exploreHeading(12))
        assertEquals("1 workout", exploreHeading(1))
    }

    @Test fun `the program rings say what a dash needs`() {
        assertEquals("A dash needs 4 weeks of workouts from this program.", scoreHint(false))
        assertEquals("Tap a ring for the reasons.", scoreHint(true))
    }

    @Test fun `an empty Program PRs page says what to do`() {
        assertEquals("No workout has been done from a template of your split or Program yet. Start one and its PRs appear here.", programPrsEmptyLine(true))
        assertEquals("Program PRs are off. Turn them on in Settings, Workout, Training.", programPrsEmptyLine(false))
    }
}
