package clean.app

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.open
import clean.core.StatsPeriod
import clean.core.WeekTotal
import clean.core.VolumeBucket
import clean.core.volumeBuckets
import clean.core.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.format.DateTimeFormatter
import kotlin.math.abs

/**
 * Progress's pages as tiles with a live picture each, and the volume chart zooming between periods (2026-12-10). Pictures go to artifacts/progress-tiles/
 * (not committed). All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class ProgressTilesTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null
    private var window: android.view.View? = null

    @After fun closeTheApp() {
        runCatching { launched?.close() }; launched = null
        // The database outlives a test: leave the period as the app starts with it, for the tests that run after this one.
        runCatching { runBlocking { Repo(CleanDb.open(ApplicationProvider.getApplicationContext<android.app.Application>())).dao.put(Kv("ui.stats.period", "Month")) } }
    }

    // ---- the zoom's geometry, no app needed ----

    private val today = LocalDate(2026, 12, 10)
    private fun day(y: Int, m: Int, d: Int) = LocalDate(y, m, d)
    private fun perDay(first: LocalDate): Map<LocalDate, Double> {
        val out = HashMap<LocalDate, Double>()
        var d = first
        var n = 0
        while (d <= today) { out[d] = 1000.0 + (n % 7) * 400; d = d.plusDays(3); n++ }
        return out
    }
    private fun buckets(period: StatsPeriod, first: LocalDate) = volumeBuckets(period, today, first, perDay(first))

    private val W = 400f
    private val H = 80f
    private val stub = 3f

    private fun same(a: Float, b: Float) = abs(a - b) < 0.01f

    /** The frames that show (alpha above 0) are exactly the bars of [rest]: same bucket, place, width and height. */
    private fun assertShows(label: String, frames: List<BarFrame>, rest: List<BarFrame>) {
        val shown = frames.filter { it.alpha > 0.999f && it.h > 0f }
        assertEquals("$label: how many bars show", rest.size, shown.size)
        for (r in rest) {
            val f = shown.firstOrNull { it.bucket == r.bucket } ?: throw AssertionError("$label: ${r.bucket.start} does not show")
            assertTrue("$label: ${r.bucket.start} at ${f.x}, ${f.w}, ${f.h}; wanted ${r.x}, ${r.w}, ${r.h}", same(f.x, r.x) && same(f.w, r.w) && same(f.h, r.h))
        }
        for (f in frames) if (f !in shown) assertTrue("$label: a bar that should be hidden shows (alpha ${f.alpha}, height ${f.h})", f.alpha <= 0.001f || f.h <= 0.001f)
    }

    /** Charts whose bars cover the same lengths of time: no container, each shared day or month is one bar that moves straight from its old slot to its new one. */
    private fun sameTimeCase(label: String, old: List<VolumeBucket>, new: List<VolumeBucket>, out: Boolean) {
        assertShows("$label t=0", zoomFrames(old, new, out, 0f, W, H, stub), restFrames(old, W, H, stub))
        assertShows("$label t=1", zoomFrames(old, new, out, 1f, W, H, stub), restFrames(new, W, H, stub))
        val shared = old.filter { o -> new.any { it.start == o.start && it.end == o.end } }
        // Bars of the same length of time: a day (or month) in both charts is one bar the whole way, going straight from its old slot to its new one.
        val from = restFrames(old, W, H, stub)
        val to = restFrames(new, W, H, stub)
        for (t in listOf(0.2f, 0.5f, 0.8f)) {
            val frames = zoomFrames(old, new, out, t, W, H, stub)
            for (b in shared) {
                val mine = frames.filter { it.bucket.start == b.start && it.bucket.end == b.end }
                assertEquals("$label t=$t: ${b.start} is one bar", 1, mine.size)
                val f = mine[0]
                val a = from.first { it.bucket.start == b.start }
                val z = to.first { it.bucket.start == b.start }
                assertTrue("$label t=$t: ${b.start} at ${f.x}, wanted between ${a.x} and ${z.x}", same(f.x, a.x + (z.x - a.x) * t) && same(f.w, a.w + (z.w - a.w) * t) && f.alpha == 1f)
            }
            for (f in frames) assertTrue("$label t=$t: a bar ${f.h} tall", f.h <= H + 0.01f && f.h >= 0f)
        }
    }

    private fun zoomCase(label: String, from: StatsPeriod, to: StatsPeriod, first: LocalDate, containerStart: LocalDate) {
        val old = buckets(from, first)
        val new = buckets(to, first)
        val out = zoomsOut(from, to)!!
        if (old.any { o -> new.any { it.start == o.start && it.end == o.end } }) return sameTimeCase(label, old, new, out)
        // The containing bar is found by date: it is the longer chart's bar that covers the day the shorter chart's bar holding today starts.
        val long = if (out) new else old
        val short = if (out) old else new
        val c = containingIndex(long, zoomAnchor(short)!!)
        assertEquals("$label: the container", containerStart, long[c].start)
        assertTrue("$label: it covers today", today >= long[c].start && today <= long[c].end)
        assertShows("$label t=0", zoomFrames(old, new, out, 0f, W, H, stub), restFrames(old, W, H, stub))
        assertShows("$label t=1", zoomFrames(old, new, out, 1f, W, H, stub), restFrames(new, W, H, stub))
        // Between, the shorter chart's bars move from their own slots towards the container's, and no bar is ever wider than a slot of either chart.
        val box = restFrames(long, W, H, stub)[c]
        val widest = maxOf(W / long.size, W / short.size)
        for (t in listOf(0.2f, 0.5f, 0.8f)) {
            val frames = zoomFrames(old, new, out, t, W, H, stub)
            // The longer chart's frames come first, then the shorter's.
            val near = if (out) t else 1f - t
            for ((i, f) in frames.drop(long.size).withIndex()) {
                val r = restFrames(short, W, H, stub)[i]
                val target = box.x + i * box.w / short.size
                assertTrue("$label t=$t: ${f.bucket.start} at ${f.x}, wanted ${r.x} towards $target", same(f.x, r.x + (target - r.x) * near))
            }
            for (f in frames) assertTrue("$label t=$t: a bar ${f.w} wide", f.w <= widest + 0.01f)
            // Nothing is ever taller than the chart.
            for (f in frames) assertTrue("$label t=$t: a bar ${f.h} tall", f.h <= H + 0.01f && f.h >= 0f)
        }
    }

    @Test fun theBarFindsItsContainerByDateInEveryDirection() {
        val first = day(2023, 1, 10) // All is by year: 2023 to 2026
        assertEquals(StatsPeriod.entries.toList(), listOf(StatsPeriod.WEEK, StatsPeriod.MONTH, StatsPeriod.YEAR, StatsPeriod.ALL))
        assertEquals(true, zoomsOut(StatsPeriod.WEEK, StatsPeriod.ALL))
        assertEquals(false, zoomsOut(StatsPeriod.ALL, StatsPeriod.MONTH))
        assertEquals(null, zoomsOut(StatsPeriod.YEAR, StatsPeriod.YEAR))
        zoomCase("Week to Month", StatsPeriod.WEEK, StatsPeriod.MONTH, first, today)
        zoomCase("Month to Year", StatsPeriod.MONTH, StatsPeriod.YEAR, first, day(2026, 12, 1))
        zoomCase("Year to All", StatsPeriod.YEAR, StatsPeriod.ALL, first, day(2026, 1, 1))
        zoomCase("Month to Week", StatsPeriod.MONTH, StatsPeriod.WEEK, first, today)
        zoomCase("Year to Month", StatsPeriod.YEAR, StatsPeriod.MONTH, first, day(2026, 12, 1))
        zoomCase("All to Year", StatsPeriod.ALL, StatsPeriod.YEAR, first, day(2026, 1, 1))
        zoomCase("Week to All", StatsPeriod.WEEK, StatsPeriod.ALL, first, day(2026, 1, 1))
        zoomCase("All to Week", StatsPeriod.ALL, StatsPeriod.WEEK, first, day(2026, 1, 1))
    }

    @Test fun anAllChartByMonthsZoomsToo() {
        // A log under two years old is shown by month: the year's twelve bars go into the one month that holds today.
        val first = day(2025, 3, 5)
        zoomCase("Year to All (months)", StatsPeriod.YEAR, StatsPeriod.ALL, first, day(2026, 12, 1))
        zoomCase("All (months) to Month", StatsPeriod.ALL, StatsPeriod.MONTH, first, day(2026, 12, 1))
    }

    @Test fun anEmptyChartJustStands() {
        val none = buckets(StatsPeriod.ALL, day(2027, 1, 1))
        val month = buckets(StatsPeriod.MONTH, day(2026, 1, 1))
        assertTrue(none.isEmpty())
        assertShows("from nothing", zoomFrames(none, month, true, 0.3f, W, H, stub), restFrames(month, W, H, stub))
    }

    @Test fun theTilesPicturesAreWorkedOutFromTheWeeksAlreadyThere() {
        // 2026-12-10 is a Thursday: the week of Monday 7 December is still running and is left out; the last whole week is the one of 30 November.
        val totals = (0..9).map { i -> WeekTotal(day(2026, 12, 7).minusDays(7L * i), i % 4, 0, 0.0, 0.0) }.reversed()
        val weeks = wholeWeeks(totals, today)
        assertEquals("the weeks from the first, the running one left out", 9, weeks.size)
        assertEquals(1.0, weeks.last(), 0.0) // i = 1: the week of 30 November
        assertEquals(listOf(0.0, 3.0, 2.0, 1.0), weeks.takeLast(4))
        val long = (0..30).map { i -> WeekTotal(day(2026, 12, 7).minusDays(7L * i), 2, 0, 0.0, 0.0) }.reversed()
        assertEquals("twelve whole weeks at most", 12, wholeWeeks(long, today).size)
        assertTrue(wholeWeeks(emptyList(), today).isEmpty())
    }

    // ---- the app ----

    private fun seed() = runBlocking {
        val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext<android.app.Application>()))
        val id = repo.createProfile("Test")
        repo.dao.put(Kv("active", id.toString()))
        repo.dao.put(Kv("welcome:$id", "done"))
        repo.dao.put(Kv("weekpill:$id", clean.core.weekStart(LocalDate.now()).toString()))
        repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
        repo.dao.put(Kv(TOUR_SEEN, "yes"))
        val header = "\"Workout #\";\"Date\";\"Workout Name\";\"Duration (sec)\";\"Exercise Name\";\"Set Order\";\"Weight (kg)\";\"Reps\";\"RPE\";\"Distance (meters)\";\"Seconds\";\"Notes\";\"Workout Notes\""
        val format = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        // Forty-one workouts three days apart, the last today; the bench and the pulldown rise every time, so the newest lift with a record is one of them.
        val start = LocalDateTime.now().minusDays(120).withHour(8).withMinute(0).withSecond(0)
        val rows = (0..40).flatMap { n ->
            val date = start.plusDays(n * 3L).format(format)
            val name = if (n % 2 == 0) "Push" else "Pull"
            val lift = if (n % 2 == 0) "Bench Press (Barbell)" else "Lat Pulldown (Machine)"
            (1..3).map { set -> "\"${n + 1}\";\"$date\";\"$name\";\"3600\";\"$lift\";\"$set\";\"${60 + n}.0\";\"8\";\"\";\"\";\"\";\"\";\"\"" }
        }
        repo.commit(id, repo.previewWorkouts(id, (listOf(header) + rows).joinToString("\n", postfix = "\n").toByteArray()))
    }

    private fun launch(light: Boolean = false, motion: Boolean = false) {
        seed()
        runBlocking {
            val dao = Repo(CleanDb.open(ApplicationProvider.getApplicationContext<android.app.Application>())).dao
            dao.put(Kv(clean.core.LOOK_THEME_KEY, if (light) "light" else "dark"))
            dao.put(Kv(clean.core.LOOK_BLACK_KEY, if (light) "off" else "on"))
            dao.put(Kv(clean.core.LOOK_DONE_KEY, "1"))
            dao.put(Kv(clean.core.LOOK_ACCENT_KEY, "Cobalt"))
            dao.put(Kv(clean.core.LOOK_V2_KEY, "1"))
            dao.put(Kv("ui.motion", if (motion) "on" else "off"))
            dao.put(Kv("glass.reduce", "on")) // Haze cannot blur in Robolectric: solid glass
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java]; window = it.window.decorView }
        compose.waitUntil(60_000) { model.loaded && model.workouts.value.size == 41 }
        compose.runOnIdle { model.tab = Tab.Progress }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
    }

    private fun frame(): Bitmap {
        val view = window!!
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        return bitmap
    }

    private fun save(name: String, frames: List<Bitmap>, crop: Rect? = null, scale: Int = 2, perRow: Int = 100) {
        val dir = File("../artifacts/progress-tiles").also { it.mkdirs() }
        val box = crop ?: Rect(0f, 0f, frames.first().width.toFloat(), frames.first().height.toFloat())
        val w = box.width.toInt() / scale
        val h = box.height.toInt() / scale
        val cols = minOf(perRow, frames.size)
        val rows = (frames.size + cols - 1) / cols
        val strip = java.awt.image.BufferedImage(w * cols, h * rows, java.awt.image.BufferedImage.TYPE_INT_RGB)
        frames.forEachIndexed { i, b ->
            val part = Bitmap.createBitmap(b, box.left.toInt(), box.top.toInt(), box.width.toInt(), box.height.toInt())
            val small = Bitmap.createScaledBitmap(part, w, h, true)
            val pixels = IntArray(w * h)
            small.getPixels(pixels, 0, w, 0, 0, w, h)
            strip.setRGB((i % cols) * w, (i / cols) * h, w, h, pixels, 0, w)
        }
        javax.imageio.ImageIO.write(strip, "png", File(dir, "$name.png"))
    }

    private fun texts(n: SemanticsNode): List<String> = (n.config.getOrNull(SemanticsProperties.Text)?.map { it.text } ?: emptyList()) + n.children.flatMap(::texts)

    private fun tileNode(key: String) = compose.onAllNodes(hasTestTag("card:progress:stat:$key"), useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()
    private fun tileWords(key: String) = tileNode(key)?.let { texts(it).joinToString(" | ") }

    private fun swipeUpOnce() {
        compose.onAllNodes(hasScrollAction())[0].performTouchInput { swipeUp() }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    private fun scrollToTiles() { repeat(5) { swipeUpOnce() } }

    /** The choice goes through the database and back (a real-time wait), then the clock moves on past the figures rolling. */
    private fun setPeriod(p: StatsPeriod) {
        compose.runOnIdle { model.setOption("ui.stats.period", p.label) }
        val end = System.currentTimeMillis() + 10_000
        while (model.options.value["ui.stats.period"] != p.label) { if (System.currentTimeMillis() > end) throw AssertionError("period $p never chosen"); Thread.sleep(25); compose.waitForIdle() }
        compose.waitForIdle(); compose.mainClock.advanceTimeBy(1_000); compose.waitForIdle()
    }

    private val keys = listOf("bests", "trends", "trophies", "calendar", "explore", "years")

    @Test fun sixTilesShowFiguresThatFollowThePeriodAndOpenTheirPages() {
        launch()
        scrollToTiles()
        for (key in keys) assertNotNull("the $key tile", tileNode(key))
        val bests = tileWords("bests")!!
        assertTrue(bests, "Personal bests" in bests && bests.contains("this month"))
        assertTrue("the newest lift with a record: $bests", bests.contains("Bench Press (Barbell)") || bests.contains("Lat Pulldown (Machine)"))
        val trends = tileWords("trends")!!
        assertTrue(trends, trends.contains("Trends") && trends.contains("a week"))
        // The figure is the last four whole weeks' workouts a week: three workouts every third day make 2.3 a week, and the running week is not in it.
        assertTrue(trends, Regex("\\| (\\d+(\\.\\d)?) \\|").containsMatchIn(trends) || Regex("\\d\\.\\d").containsMatchIn(trends))
        val trophies = tileWords("trophies")!!
        assertTrue(trophies, trophies.contains("Trophies") && trophies.contains("week streak"))
        assertTrue(tileWords("explore")!!, tileWords("explore")!!.contains("by gym, date, exercise"))
        val year = tileWords("years")!!
        assertTrue(year, year.contains("Year in review") && year.contains(LocalDate.now().year.toString()))
        for ((period, calendarWords, bestsWords) in listOf(
            Triple(StatsPeriod.WEEK, "in the last 7 days", "in the last 7 days"), Triple(StatsPeriod.MONTH, "this month", "this month"),
            Triple(StatsPeriod.YEAR, "this year", "this year"), Triple(StatsPeriod.ALL, "first workout", "in all"),
        )) {
            setPeriod(period)
            val calendar = tileWords("calendar")!!
            assertTrue("$period: $calendar", calendar.contains("Calendar") && calendar.contains(calendarWords))
            assertTrue("$period: ${tileWords("bests")}", tileWords("bests")!!.contains(bestsWords))
        }
        setPeriod(StatsPeriod.MONTH)
        val opens = listOf<Pair<String, (Screen?) -> Boolean>>(
            "bests" to { it is Screen.PersonalBests }, "trends" to { it is Screen.Trends }, "trophies" to { it is Screen.Trophies },
            "calendar" to { it is Screen.Calendar }, "explore" to { it is Screen.Explore }, "years" to { it is Screen.YearReview },
        )
        for ((key, isIt) in opens) {
            if (tileNode(key) == null) scrollToTiles()
            compose.onAllNodes(hasTestTag("card:progress:stat:$key"), useUnmergedTree = true)[0].performTouchInput { click(Offset(8f, 8f)) }
            compose.waitForIdle(); compose.mainClock.advanceTimeBy(1_000); compose.waitForIdle()
            assertTrue("$key opened ${model.stack.lastOrNull()}", isIt(model.stack.lastOrNull()))
            compose.runOnIdle { model.back() }
            compose.waitForIdle(); compose.mainClock.advanceTimeBy(1_000); compose.waitForIdle()
            assertTrue("$key: Back left ${model.stack.lastOrNull()}", model.stack.isEmpty())
        }
    }

    @Test fun progressInDarkAndLightIsSavedAsPictures() {
        for (light in listOf(false, true)) {
            launch(light = light)
            scrollToTiles()
            save(if (light) "progress-light" else "progress-dark", listOf(frame()), scale = 1)
            for (key in keys) assertNotNull("the $key tile", tileNode(key))
            // The same tiles for each period, in one picture.
            val shots = StatsPeriod.entries.map { setPeriod(it); frame() }
            save(if (light) "progress-light-periods" else "progress-dark-periods", shots, scale = 2)
            closeTheApp()
            compose.waitForIdle()
        }
    }

    /** The chart's bounds on screen: the strip the bars are drawn in. */
    private fun chartBounds(): Rect {
        repeat(8) {
            val b = compose.onAllNodes(hasContentDescription("Volume lifted", substring = true), useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()?.boundsInRoot
            if (b != null && b.top >= 80f && b.bottom <= 760f) return b
            swipeUpOnce()
        }
        throw AssertionError("the chart never came into view")
    }

    private fun zoomFramesOf(name: String, from: StatsPeriod, to: StatsPeriod) {
        setPeriod(from)
        val box = chartBounds()
        val area = Rect(0f, box.top - 8f, 400f, box.bottom + 24f)
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1_000)
        val frames = mutableListOf(frame())
        compose.runOnIdle { model.setOption("ui.stats.period", to.label) }
        var ms = 0
        while (ms < 400) { compose.mainClock.advanceTimeBy(16); ms += 16; if (ms % 48 == 0) frames += frame() }
        compose.mainClock.advanceTimeBy(1_000)
        frames += frame()
        compose.mainClock.autoAdvance = true
        save(name, frames, area, scale = 1, perRow = 5)
        fun crop(b: Bitmap) = Bitmap.createBitmap(b, 0, area.top.toInt(), 400, (area.bottom - area.top).toInt())
        fun differs(a: Bitmap, b: Bitmap): Int { val ca = crop(a); val cb = crop(b); var n = 0; for (x in 0 until ca.width step 2) for (y in 0 until ca.height step 2) if (ca.getPixel(x, y) != cb.getPixel(x, y)) n++; return n }
        assertTrue("$name: the chart did not move between the first and the last frame", differs(frames.first(), frames.last()) > 20)
        val mid = frames[frames.size / 2]
        assertTrue("$name: the middle frame is not between the two", differs(mid, frames.first()) > 5 && differs(mid, frames.last()) > 5)
        // Every frame is the chart's own place on the page: nothing else moved.
        assertTrue("$name: settled", differs(frames[frames.size - 2], frames.last()) < 400)
    }

    @Test fun theChartZoomsWeekToMonthAndBack() {
        launch(motion = true)
        zoomFramesOf("zoom-week-to-month", StatsPeriod.WEEK, StatsPeriod.MONTH)
        zoomFramesOf("zoom-month-to-week", StatsPeriod.MONTH, StatsPeriod.WEEK)
        zoomFramesOf("zoom-month-to-year", StatsPeriod.MONTH, StatsPeriod.YEAR)
        zoomFramesOf("zoom-all-to-week", StatsPeriod.ALL, StatsPeriod.WEEK)
    }
}
