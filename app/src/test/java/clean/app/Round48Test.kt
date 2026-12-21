package clean.app

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider

import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.core.STRONG_DATE_FORMAT
import clean.core.SetType
import clean.core.WorkoutRow
import clean.core.decimalText
import clean.core.prsOf
import clean.core.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Round 48 (2026-12-04, the user's picks): a save keeps what was worked out from the other workouts, Finish finds its records worked out ahead,
 * the Finish button's breath ends, and the widgets are left alone when their words are the same. All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round48Test {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private val bench = "Bench Press (Barbell)"
    private val squat = "Squat (Barbell)"

    /** Six invented "Push" workouts of bench and squat, behind a fresh profile; [motion] for the tests that watch something move. */
    private fun launch(motion: Boolean = false) {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            val id = repo.createProfile("Invented Lifter")
            repo.dao.put(Kv("active", id.toString()))
            repo.dao.put(Kv("welcome:$id", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", if (motion) "on" else "off"))
            repo.dao.put(Kv(TOUR_SEEN, "yes"))
            val rows = ArrayList<WorkoutRow>()
            for (w in 0 until 6) {
                val date = LocalDate.now().minusDays(30L - w * 4L).atTime(18, 0).format(STRONG_DATE_FORMAT)
                for ((e, exercise) in listOf(bench, squat).withIndex()) {
                    for (s in 1..3) rows += WorkoutRow((w + 1).toString(), date, "Push", "3600", exercise, s.toString(), decimalText(50.0 + w * 2.5 + e * 30), "8", "", "", "", "", "")
                }
            }
            repo.dao.insertRows(rows.map { RowEntity.of(id, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(10_000) { model.loaded && model.workouts.value.size == 6 }
    }

    /** Waits in real time, for work the model does off the main thread. */
    private fun waitReal(what: String, ms: Long = 10_000, until: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!until()) {
            if (System.currentTimeMillis() > end) throw AssertionError("timed out: $what")
            compose.waitForIdle()
            Thread.sleep(50)
        }
    }

    private fun finish(blocks: List<DraftBlock>): String {
        compose.runOnIdle { model.putDraft(Draft("Push", System.currentTimeMillis() - 3_600_000, blocks)) }
        // The records are worked out half a second after the last tick; the main thread is kept turning meanwhile.
        val end = System.currentTimeMillis() + 1_500
        while (System.currentTimeMillis() < end) { compose.waitForIdle(); Thread.sleep(50) }
        var date: String? = null
        compose.runOnIdle { date = model.finishWorkout() }
        return date!!
    }

    @Test fun aFinishedWorkoutFindsItsRecordsWorkedOutAhead() {
        launch()
        val before = model.prsTakenAhead
        val date = finish(listOf(DraftBlock(bench, listOf(DraftSet(SetType.NORMAL, "100", "8", done = true), DraftSet(SetType.NORMAL, "60", "8", done = true)))))
        waitReal("the workout is in the history") { model.workouts.value.size == 7 && model.prs.value.containsKey(date) }
        assertEquals("taken from the work done ahead", before + 1, model.prsTakenAhead)
        // And they are the records a full pass gives.
        val full = prsOf(model.workouts.value, model.oneRm.value, model::loadTypeOf, model.bodyweights.value::at)
        assertEquals(full, model.prs.value)
        assertTrue("the 100 kg set is a record", model.prs.value.getValue(date)[0].isNotEmpty())
    }

    @Test fun savingAnotherWorkoutKeepsAnExercisesFigures() {
        launch()
        val rule = model.oneRm.value
        val weights = model.bodyweights.value
        val first = runBlocking { model.exerciseStats(squat, model.workouts.value, model.loadTypeOf(squat), weights, rule) }
        val benchFirst = runBlocking { model.exerciseStats(bench, model.workouts.value, model.loadTypeOf(bench), weights, rule) }
        val oldList = model.workouts.value
        // A bench-only workout: the squat's figures still stand, the bench's do not.
        finish(listOf(DraftBlock(bench, listOf(DraftSet(SetType.NORMAL, "70", "8", done = true)))))
        waitReal("the workout is in the history") { model.workouts.value.size == 7 }
        val now = model.workouts.value
        assertNotSame(oldList, now)
        // The six workouts that were there are the same objects as before the save.
        for (i in 0 until 6) assertSame(oldList[i], now[i])
        assertSame(first, model.cachedExerciseStats(squat, now, model.loadTypeOf(squat), weights, rule))
        // The bench's old figures are not reused. (The running workout's warm-up may already have worked them out again against the new
        // history, as it sees the new list a moment before the workout is cleared; then the cache holds the new ones.)
        assertNotSame(benchFirst, model.cachedExerciseStats(bench, now, model.loadTypeOf(bench), weights, rule))
        val benchNow = runBlocking { model.exerciseStats(bench, now, model.loadTypeOf(bench), weights, rule) }
        assertEquals(benchFirst.sessions.size + 1, benchNow.sessions.size)
    }

    @Test fun theFinishButtonsBreathEnds() {
        launch(motion = true)
        compose.runOnIdle {
            model.putDraft(Draft("Push", System.currentTimeMillis(), listOf(DraftBlock(bench, listOf(DraftSet(SetType.NORMAL, "60", "8", done = true))))))
            model.open(Screen.Active)
        }
        // Breathing for ever, the page would never be idle and this would time out.
        compose.mainClock.advanceTimeBy(4 * 2 * 1_400L + 2_000L)
        compose.waitForIdle()
    }

    @Test fun aWidgetWhoseWordsAreTheSameIsNotDrawnAgain() {
        launch()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = shadowOf(AppWidgetManager.getInstance(context))
        val id = manager.createWidget(WeekWidget::class.java, R.layout.widget_week_2x2)
        val prefs = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        refreshWidgets(context)
        waitReal("drawn") { prefs.getString("sig:WeekWidget", null) != null }
        val drawn = manager.getViewFor(id)
        assertNotNull(drawn)
        val sig = prefs.getString("sig:WeekWidget", null)
        refreshWidgets(context)
        // The refresh runs on its own thread; give it the time it took the first time and more.
        Thread.sleep(1_500)
        assertSame("redrawn with the same words", drawn, manager.getViewFor(id))
        assertEquals(sig, prefs.getString("sig:WeekWidget", null))
    }
}
