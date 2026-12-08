package clean.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records the start-up profile: what start-up, Home, the Library and Progress run, written by Android itself.
 * Run on the "profiling" build only (unshrunk, so the names are the source's); tools/speed/benchmark.sh profile merges the result
 * into app/src/main/baseline-prof.txt under the hand-written wildcards. Android 13 or later, or a rooted phone or emulator.
 */
@RunWith(AndroidJUnit4::class)
class StartupProfileGenerator {
    @get:Rule val rule = BaselineProfileRule()

    @Test fun generate() = rule.collect(packageName = TARGET, maxIterations = 6, includeInStartupProfile = true) {
        seed()
        pressHome()
        startActivityAndWait()
        waitForHome()
        flingList()
        openTab("Library")
        flingList()
        openTab("Progress")
        flingList()
        openTab("Profile")
        openTab("Home")
    }
}
