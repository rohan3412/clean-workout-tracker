package clean.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.Until

/** The app these tests measure: the benchmark build, never clean.app itself. */
const val TARGET = "clean.app.benchmark"

private const val WAIT_MS = 10_000L

/**
 * Fills the benchmark build with invented workouts the first time (BenchmarkSeed in the app's src/benchmark; a no-op once seeded).
 * `am broadcast` returns only once the receiver has finished writing.
 */
fun MacrobenchmarkScope.seed() {
    device.executeShellCommand("am broadcast -a clean.app.SEED -n $TARGET/clean.app.android.BenchmarkSeed")
}

/** Waits until Home has drawn: the dock's tabs are there and the first page has its content. */
fun MacrobenchmarkScope.waitForHome() {
    device.wait(Until.hasObject(By.desc("Library")), WAIT_MS)
    device.waitForIdle()
}

/** Taps a tab in the dock by its name and waits for the page to settle. */
fun MacrobenchmarkScope.openTab(name: String) {
    // Found by its spoken name or its words, waited for, and a failure when missing: a tap that silently found nothing left the measured
    // block without a frame ("Observed no expect/actual slices" on a Nothing Phone (3a) Pro, 2026-12-05).
    val tab = device.wait(Until.findObject(By.desc(name)), WAIT_MS) ?: device.wait(Until.findObject(By.text(name)), WAIT_MS)
        ?: error("No tab named $name on screen")
    tab.click()
    device.waitForIdle()
}

/** Flings the page's main list down and back up, as a quick look through it. */
fun MacrobenchmarkScope.flingList() {
    repeat(2) { fling(Direction.DOWN) }
    repeat(2) { fling(Direction.UP) }
}

/**
 * One fling of the largest scrollable thing on screen (the page's list, not a row of chips), found afresh each time: a page that has just
 * opened may still swap its list for the full one, which leaves an older handle stale.
 */
private fun MacrobenchmarkScope.fling(direction: Direction) {
    repeat(3) {
        device.wait(Until.hasObject(By.scrollable(true)), WAIT_MS)
        val list = device.findObjects(By.scrollable(true)).maxByOrNull { o ->
            runCatching { o.visibleBounds.let { it.width() * it.height() } }.getOrDefault(0)
        } ?: return
        try {
            // Keep the dock and the top bar out of the gesture.
            list.setGestureMargin(device.displayWidth / 5)
            list.fling(direction)
            device.waitForIdle()
            return
        } catch (_: StaleObjectException) {
            device.waitForIdle()
        }
    }
}
