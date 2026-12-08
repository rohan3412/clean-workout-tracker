package clean.benchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A cold start to Home's first full screen: once compiled as a sideloaded APK is after its profile is installed (the start-up profile),
 * and once with nothing compiled ahead, the worst a phone sees straight after an install. The difference is what the profile is worth.
 */
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {
    @get:Rule val rule = MacrobenchmarkRule()

    @Test fun startupWithProfile() = start(CompilationMode.Partial(BaselineProfileMode.Require))

    @Test fun startupNothingCompiled() = start(CompilationMode.None())

    private fun start(mode: CompilationMode) = rule.measureRepeated(
        packageName = TARGET,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = mode,
        startupMode = StartupMode.COLD,
        iterations = ITERATIONS,
        setupBlock = { seed(); pressHome() },
    ) {
        startActivityAndWait()
        waitForHome()
    }
}

/** Enough for a steady middle on a phone; the emulator's figures stay rough whatever the count. `-e clean.iterations N` changes it for a quick try. */
val ITERATIONS: Int get() = InstrumentationRegistry.getArguments().getString("clean.iterations")?.toIntOrNull() ?: 8
