package clean.app

import androidx.test.core.app.ApplicationProvider
import clean.app.data.ImportStep
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** B5 follow-up: the import steps are seen (Reading file, Checking, Saving N workouts) for at least 700 ms, and never hold up a slow save. Virtual time, no real sleeps. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@OptIn(ExperimentalCoroutinesApi::class)
class ImportPacedStepsTest {
    @Before fun formats() { if (!Formats.ready) Formats.platform = clean.app.android.AndroidPlatform(ApplicationProvider.getApplicationContext()) }

    private fun run() = ImportSheet.Progress("Adding 1,240 workouts", ImportStep.READING, null).also { it.workouts = 1240 }

    @Test fun aFastImportShowsThreeNamedStepsInOrderForAtLeastSevenHundredMs() = runTest {
        val run = run()
        val seen = ArrayList<Pair<Long, String>>()
        val watcher = launch { var last = ""; while (true) { if (run.stepLabel != last) { last = run.stepLabel; seen += currentTime to last }; delay(10) } }
        var done = -1L
        run.paced(700) { progress -> progress(ImportStep.SAVING, 1f); progress(ImportStep.NUMBERING, 1f); done = currentTime }
        val total = currentTime
        watcher.cancel()
        assertEquals(listOf("Reading file", "Checking", "Saving 1,240 workouts"), seen.map { it.second }.take(3))
        assertEquals(0L, done)
        assertEquals(true, total >= 700)
        assertEquals(true, seen[1].first > 0 && seen[2].first > seen[1].first)
    }

    @Test fun aSlowImportAddsNoDelay() = runTest {
        val run = run()
        run.paced(700) { progress -> delay(5_000); progress(ImportStep.SAVING, 1f) }
        assertEquals(5_000L, currentTime)
    }
}
