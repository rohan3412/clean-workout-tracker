package clean.app

import clean.app.platform.FrameTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Round 55: the Speed check's last line sums the run up (steps whose own part fits in one frame of the phone's own screen, late frames in all),
 * and "last time" names the late frames of the run before, taking a line's count over all its tries where it has one. Plain JUnit: no screen.
 */
class Round55Test {
    private fun t(total: Double, app: Double, frame: Double = 1000.0 / 60) = FrameTime(total, app, total > frame, frame)

    @Test fun theLastLineCountsStepsWithinOneFrameAndLateFramesInAll() {
        // Step one: the middle try (by slowest frame) has its own part at 12 ms, within one frame, though another try reached 40.
        val one = listOf(listOf(t(8.0, 3.0), t(20.0, 12.0)), listOf(t(30.0, 40.0)), listOf(t(10.0, 5.0)))
        // Step two: every try has its own part above one frame.
        val two = listOf(listOf(t(50.0, 30.0)), listOf(t(60.0, 35.0)), listOf(t(40.0, 25.0)))
        // Step three drew nothing (a step the phone reported no frames for) and is left out of both counts.
        val three = listOf(emptyList<FrameTime>(), emptyList())
        assertEquals(
            "In all: the app's own part within one frame in 1 of 2 steps (a frame is 16.7 ms on this screen, 60 Hz); 5 of 7 frames late",
            summaryLine(listOf(one, two, three)),
        )
    }

    @Test fun oneFrameIsTheScreensOwnFrame() {
        // At 60 Hz a frame lasts 16.7 ms: 16.6 fits, 16.8 does not.
        assertEquals(
            "In all: the app's own part within one frame in 1 of 1 steps (a frame is 16.7 ms on this screen, 60 Hz); 0 of 1 frames late",
            summaryLine(listOf(listOf(listOf(t(16.6, 16.6))))),
        )
        assertEquals(
            "In all: the app's own part within one frame in 0 of 1 steps (a frame is 16.7 ms on this screen, 60 Hz); 1 of 1 frames late",
            summaryLine(listOf(listOf(listOf(t(16.8, 16.8))))),
        )
        // At 120 Hz a frame lasts 8.3 ms, so the same 10 ms that fits a 60 Hz frame does not fit; 90 Hz gives 11.1 ms.
        val at120 = 1000.0 / 120
        assertEquals(
            "In all: the app's own part within one frame in 0 of 1 steps (a frame is 8.3 ms on this screen, 120 Hz); 1 of 1 frames late",
            summaryLine(listOf(listOf(listOf(t(10.0, 10.0, at120))))),
        )
        assertEquals(
            "In all: the app's own part within one frame in 1 of 1 steps (a frame is 11.1 ms on this screen, 90 Hz); 0 of 1 frames late",
            summaryLine(listOf(listOf(listOf(t(10.0, 10.0, 1000.0 / 90))))),
        )
        // A frame made without a rate (an older phone, a test) counts as 60 Hz.
        assertEquals(1000.0 / 60, FrameTime(1.0, 1.0, false).frameMs, 1e-9)
    }

    @Test fun aRunWithNoFramesHasNoLastLine() {
        assertNull(summaryLine(emptyList()))
        assertNull(summaryLine(listOf(listOf(emptyList()))))
    }

    @Test fun lastTimeTakesTheLateFramesOfAllTries() {
        val older = "@2026-12-01T20:00\nhead\nOpening Quads: slowest frame 90 ms (the app's own part at most 30 ms), 2 of 10 frames late (middle of 3 tries, slowest frames 60 to 120 ms; 7 of 30 frames late in all)"
        val newer = "@2026-12-02T20:00\nhead\nOpening Quads: slowest frame 70 ms (the app's own part at most 20 ms), 1 of 10 frames late (middle of 3 tries, slowest frames 50 to 80 ms; 3 of 30 frames late in all)\nIn all: the app's own part within one frame in 0 of 1 steps (a frame is 16.7 ms on this screen, 60 Hz); 3 of 30 frames late"
        val shown = againstLast(listOf(newer, older), 0).lines()
        assertEquals(
            "Opening Quads: slowest frame 70 ms (the app's own part at most 20 ms), 1 of 10 frames late (middle of 3 tries, slowest frames 50 to 80 ms; 3 of 30 frames late in all) (last time 90 ms, 7 late)",
            shown[2],
        )
        // The summary line has no milliseconds of its own to set beside the run before, so it is shown as it is.
        assertEquals("In all: the app's own part within one frame in 0 of 1 steps (a frame is 16.7 ms on this screen, 60 Hz); 3 of 30 frames late", shown[3])
    }
}
