package clean.app

import clean.app.platform.NoticeRest
import clean.core.SetType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Audit round 7: the rest timer as a plain class, run on a test clock (no Compose, no database, no phone). */
@OptIn(ExperimentalCoroutinesApi::class)
class RestClockTest {
    private class Host : RestHost {
        override var options = mutableMapOf<String, String>()
        override var activeId: Long? = 1L
        override var draft: Draft? = null
        val exerciseRests = mutableMapOf<String, Int>()
        val log = mutableListOf<String>()
        val stored = mutableMapOf<String, String>()
        var returns = 0
        override fun exerciseRest(exercise: String) = exerciseRests[exercise]
        override fun accent() = 0
        override fun buzz(kind: Haptic) { log += "buzz:$kind" }
        override fun pulse(millis: Long) { log += "pulse:$millis" }
        override fun bell(tone: RestTone) { log += "bell" }
        override fun scheduleRestAlert(end: Long, key: String?, total: Int, next: String?, inWorkoutNotice: Boolean, accent: Int, buzz: Boolean, tone: RestTone?) { log += "schedule:$end" }
        override fun cancelRestAlert() { log += "cancelAlert" }
        override fun postWorkoutNotice(name: String, since: Long, text: String?, rest: NoticeRest?, afterRest: Boolean) { log += "post" }
        override fun cancelWorkoutNotice() { log += "cancelNotice" }
        override suspend fun read(key: String) = stored[key]
        override fun write(key: String, value: String?) { if (value == null) stored.remove(key) else stored[key] = value }
        override fun returnToWorkout() { returns++ }
    }

    private val base = 1_000_000L
    private fun TestScope.clock(host: Host) = RestClock(this, host, now = { base + testScheduler.currentTime })

    @Test
    fun `rest lengths follow the exercise, the set type and a hard set`() {
        val host = Host()
        val c = TestScope().let { RestClock(it, host) }
        assertEquals(120, c.restFor("Bench Press"))
        host.options["rest.seconds"] = "90"
        host.options["rest.hard"] = "30"
        host.options["rest.drop"] = "45"
        assertEquals(90, c.restFor("Bench Press"))
        assertEquals(0, c.restFor("Bench Press", SetType.WARMUP))
        assertEquals(45, c.restFor("Bench Press", SetType.DROP))
        assertEquals(120, c.restFor("Bench Press", rpe = "9"))
        assertEquals(120, c.restFor("Bench Press", SetType.FAILURE))
        host.exerciseRests["Squat"] = 180
        host.exerciseRests["Curl"] = 0
        assertEquals(180, c.restFor("Squat"))
        assertEquals(0, c.restFor("Curl", rpe = "10"))
        assertEquals(60, c.restBetweenSides("Squat"))
        assertEquals(0, c.restBetweenSides("Curl"))
        host.options["rest.sides"] = "20"
        assertEquals(20, c.restBetweenSides("Squat"))
    }

    @Test
    fun `a rest counts down, pulses the last seconds, rings and ends by itself`() {
        val host = Host().apply { options["feedback.restEnd"] = "vibrate" }
        val scope = TestScope()
        val c = scope.clock(host)
        c.startRest(10)
        assertEquals(base + 10_000, c.restEnd)
        assertEquals(10, c.restTotal)
        assertEquals("${base + 10_000}|10", host.stored["draft:rest:1"])
        scope.advanceTimeBy(4_999); scope.runCurrent()
        assertTrue(host.log.none { it.startsWith("pulse") })
        scope.advanceTimeBy(1); scope.runCurrent()
        assertEquals(1, host.log.count { it == "pulse:150" })
        scope.advanceTimeBy(4_000); scope.runCurrent()
        assertEquals(listOf("pulse:150", "pulse:150", "pulse:150", "pulse:150", "pulse:600"), host.log.filter { it.startsWith("pulse") })
        assertEquals(base + 10_000, c.restEnd)
        scope.advanceTimeBy(1_000); scope.runCurrent()
        assertNull(c.restEnd)
        assertEquals(1, c.restRanOut)
        assertEquals(1, host.returns)
        assertNull(host.stored["draft:rest:1"])
        assertEquals((base + 10_000).toString(), host.stored["draft:restover:1"])
    }

    @Test
    fun `skipping stops the countdown without a ring and remembers when it ended`() {
        val host = Host()
        val scope = TestScope()
        val c = scope.clock(host)
        c.startRest(30)
        scope.advanceTimeBy(5_000); scope.runCurrent()
        c.startRest(0)
        assertNull(c.restEnd)
        assertEquals((base + 5_000).toString(), host.stored["draft:restover:1"])
        scope.advanceTimeBy(60_000); scope.runCurrent()
        assertEquals(0, c.restRanOut)
        assertTrue(host.log.none { it == "bell" })
    }

    @Test
    fun `adding time lengthens the rest and the bar, taking time off keeps the bar`() {
        val host = Host()
        val scope = TestScope()
        val c = scope.clock(host)
        c.startRest(60)
        c.changeRest(15)
        assertEquals(base + 75_000, c.restEnd)
        assertEquals(75, c.restTotal)
        c.changeRest(-45)
        assertEquals(base + 30_000, c.restEnd)
        assertEquals(75, c.restTotal)
        c.changeRest(-45)
        assertNull(c.restEnd)
    }

    @Test
    fun `behind the app the alarm is scheduled only when asked for, and in front it is cancelled`() {
        val host = Host().apply { options["rest.background"] = "on" }
        val scope = TestScope()
        val c = scope.clock(host)
        c.startRest(60)
        assertTrue(host.log.contains("cancelAlert"))
        host.log.clear()
        c.started = false
        c.syncAlerts()
        assertEquals(listOf("schedule:${base + 60_000}", "cancelNotice"), host.log)
    }

    @Test
    fun `a stored rest is picked up again and a stopwatch counts whole seconds with a bell at its target`() {
        val host = Host()
        val scope = TestScope()
        val c = scope.clock(host)
        c.restore(base + 20_000, 60)
        assertEquals(60, c.restTotal)
        scope.advanceTimeBy(20_000); scope.runCurrent()
        assertNull(c.restEnd)
        host.log.clear()
        c.startStopwatch(target = 30)
        scope.advanceTimeBy(29_999); scope.runCurrent()
        assertTrue(host.log.none { it == "bell" })
        scope.advanceTimeBy(1); scope.runCurrent()
        assertEquals(1, host.log.count { it == "bell" })
        scope.advanceTimeBy(2_500)
        assertEquals(32, c.stopStopwatch())
        assertNull(c.stopwatchStart)
        assertEquals(0, c.stopStopwatch())
    }
}
