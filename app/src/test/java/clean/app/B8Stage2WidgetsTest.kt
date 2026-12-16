package clean.app

import android.content.Context
import android.os.SystemClock
import android.view.View
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import clean.core.Block
import clean.core.SetItem
import clean.core.SetType
import clean.core.Workout
import clean.core.WorkoutRow
import clean.core.time.*
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * B8 stage 2 (audit 2026-12-16, WN-4, WN-5, WN-14): Workout live (idle and running with a clock, the workout's name and sets done), Week ring and
 * Last workout (best sets, a PR badge); the old receivers draw these. All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class B8Stage2WidgetsTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val colours = "-1,-1,-65536,-1,-1,-1"

    private fun inflate(views: android.widget.RemoteViews): View = views.apply(context, FrameLayout(context))
    private fun View.text(id: Int) = findViewById<TextView>(id).text.toString()
    private fun View.shown(id: Int) = findViewById<View>(id).visibility == View.VISIBLE

    private fun workout(day: String, name: String, vararg sets: Triple<String, Double, Int>): Workout {
        val date = "$day 10:00:00"
        val blocks = sets.map { (e, kg, reps) -> Block(e, listOf(SetItem(WorkoutRow("1", date, name, "3240", e, "1", kg.toString(), reps.toString(), "", "0.0", "0.0", "", ""), SetType.NORMAL))) }
        return Workout("1", date, name, 3240, blocks)
    }

    private fun draft(started: Long) = Draft("Push", started, listOf(
        DraftBlock("Bench press", listOf(DraftSet(SetType.NORMAL, "60", "8", true), DraftSet(SetType.NORMAL, "60", "8", true), DraftSet(SetType.NORMAL, "60", "8", false))),
        DraftBlock("Row", listOf(DraftSet(SetType.NORMAL, "50", "10", false))),
    )).toJson()

    private val templates = listOf(Triple(1L, "Push", ""))

    // --- Workout live ---

    @Test fun `Workout live idle names what comes next`() {
        val view = inflate(StartWidget().buildFor(context, WidgetData(emptyList(), templates, false, colours = colours), 150, 73))
        assertEquals("Start Push", view.text(R.id.live_title))
        assertTrue(view.shown(R.id.live_play))
        assertTrue(!view.shown(R.id.live_clock))
    }

    @Test fun `Workout live running shows a clock, the name, sets done and Resume`() {
        val start = System.currentTimeMillis() - 43 * 60_000L
        val data = WidgetData(emptyList(), templates, true, colours = colours, draftJson = draft(start))
        val view = inflate(StartWidget().buildFor(context, data, 150, 73))
        assertTrue(view.shown(R.id.live_clock))
        val ran = SystemClock.elapsedRealtime() - view.findViewById<Chronometer>(R.id.live_clock).base
        assertTrue("the clock runs from the workout's start: $ran ms", ran in 43 * 60_000L..44 * 60_000L)
        assertEquals("Push · 2 of 4 sets", view.text(R.id.live_sub))
        assertEquals("Resume", view.text(R.id.live_pill_label))
    }

    @Test fun `Workout live at 2 by 2 adds the next exercise and a bar of sets done`() {
        val data = WidgetData(emptyList(), templates, true, colours = colours, draftJson = draft(System.currentTimeMillis() - 60_000L))
        val view = inflate(StartWidget().buildFor(context, data, 150, 150))
        assertEquals("Next: Bench press", view.text(R.id.live_next))
        val bar = view.findViewById<ProgressBar>(R.id.live_bar)
        assertEquals(4, bar.max)
        assertEquals(2, bar.progress)
    }

    @Test fun `the old Up next widget draws Workout live`() {
        val view = inflate(NextWidget().buildFor(context, WidgetData(emptyList(), templates, false, colours = colours), 150, 73))
        assertEquals("Start Push", view.text(R.id.live_title))
    }

    // --- Week ring ---

    @Test fun `Week ring shows the week's count against the goal and the days`() {
        val today = LocalDate.now()
        val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
        val data = WidgetData(listOf(workout(today.toString(), "Push", Triple("Bench press", 60.0, 8))), emptyList(), false, goal = "$monday:4", colours = colours)
        val view = inflate(WeekWidget().buildFor(context, data, 150, 150))
        assertEquals("1/4", view.text(R.id.week_count))
        assertEquals("this week", view.text(R.id.week_label))
        assertEquals(4, view.findViewById<ProgressBar>(R.id.week_ring).max)
        assertEquals(1, view.findViewById<ProgressBar>(R.id.week_ring).progress)
        assertEquals("MTWTFSS", (0..6).joinToString("") { view.text(resId("day${it}_letter")) })
    }

    @Test fun `Week ring says goal met when it is`() {
        val today = LocalDate.now()
        val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
        val data = WidgetData(listOf(workout(today.toString(), "Push", Triple("Bench press", 60.0, 8))), emptyList(), false, goal = "$monday:1", colours = colours)
        assertEquals("goal met", inflate(WeekWidget().buildFor(context, data, 150, 150)).text(R.id.week_label))
    }

    @Test fun `Week ring at 4 by 1 says the count in words`() {
        val data = WidgetData(emptyList(), emptyList(), false, goal = "${LocalDate.now().minusDays(30)}:4", colours = colours)
        assertEquals("0 of 4 this week", inflate(WeekWidget().buildFor(context, data, 320, 73)).text(R.id.week_line))
    }

    @Test fun `the old Last 7 days widget draws the Week ring`() {
        val view = inflate(DaysWidget().buildFor(context, WidgetData(emptyList(), emptyList(), false, colours = colours), 150, 150))
        assertTrue(view.shown(R.id.week_count))
    }

    // --- Last workout ---

    private val history = listOf(
        workout("2026-12-01", "Pull", Triple("Deadlift", 130.0, 5), Triple("Barbell row", 85.0, 8)),
        workout("2026-12-08", "Pull", Triple("Deadlift", 140.0, 5), Triple("Barbell row", 80.0, 8)),
    )

    @Test fun `Last workout shows its name, its best sets and a PR badge on the record`() {
        val view = inflate(LastWidget().buildFor(context, WidgetData(history, emptyList(), false, colours = colours), 150, 150))
        assertEquals("Pull", view.text(R.id.last_name))
        assertEquals("Deadlift 140 kg x 5", view.text(R.id.last_line1))
        assertEquals("Barbell row 80 kg x 8", view.text(R.id.last_line2))
        assertTrue(view.shown(R.id.last_pr1))
        assertTrue(!view.shown(R.id.last_pr2))
    }

    @Test fun `Last workout with no history says so`() {
        val view = inflate(LastWidget().buildFor(context, WidgetData(emptyList(), emptyList(), false, colours = colours), 150, 150))
        assertEquals("No workouts yet", view.text(R.id.last_name))
    }

    @Test fun `the old Since last workout widget draws Last workout`() {
        val view = inflate(RestDaysWidget().buildFor(context, WidgetData(history, emptyList(), false, colours = colours), 150, 150))
        assertEquals("Pull", view.text(R.id.last_name))
    }

    @Test fun `the new layouts are in the look's colours`() {
        val data = WidgetData(history, templates, false, colours = colours)
        assertEquals(-65536, inflate(StartWidget().buildFor(context, data, 150, 73)).findViewById<TextView>(R.id.live_title).currentTextColor)
        assertEquals(-65536, inflate(LastWidget().buildFor(context, data, 150, 150)).findViewById<TextView>(R.id.last_name).currentTextColor)
        assertEquals(-65536, inflate(WeekWidget().buildFor(context, data, 150, 150)).findViewById<TextView>(R.id.week_count).currentTextColor)
    }

    @Test fun `every widget's size map can be built and drawn`() {
        val data = WidgetData(history, templates, true, colours = colours, coloursNight = colours, draftJson = draft(System.currentTimeMillis() - 60_000L))
        for (w in listOf(WeekWidget(), StartWidget(), LastWidget(), NextWidget(), DaysWidget(), RestDaysWidget(), TodayWidget())) inflate(w.build(context, data))
    }

    private fun resId(name: String) = context.resources.getIdentifier(name, "id", context.packageName)
}
