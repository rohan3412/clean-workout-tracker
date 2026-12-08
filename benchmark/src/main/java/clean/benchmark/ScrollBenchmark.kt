package clean.benchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Frame times while moving through the app, with the start-up profile in place: flinging Home, switching to the Library and flinging it,
 * and switching to Progress. FrameTimingMetric reports each frame's own CPU time and how far past its deadline it ran (frameOverrunMs;
 * negative is within the frame), the same two figures the in-app Speed check reads as "the app's own part" and "late".
 */
@RunWith(AndroidJUnit4::class)
class ScrollBenchmark {
    @get:Rule val rule = MacrobenchmarkRule()

    @Test fun homeFling() = measure { flingList() }

    @Test fun libraryFling() = measure { openTab("Library"); flingList() }

    @Test fun switchToProgress() = measure { openTab("Progress") }

    private fun measure(steps: androidx.benchmark.macro.MacrobenchmarkScope.() -> Unit) = rule.measureRepeated(
        packageName = TARGET,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(BaselineProfileMode.Require),
        startupMode = StartupMode.WARM,
        iterations = ITERATIONS,
        setupBlock = { seed(); pressHome(); startActivityAndWait(); waitForHome(); openTab("Home") },
    ) { steps() }
}
