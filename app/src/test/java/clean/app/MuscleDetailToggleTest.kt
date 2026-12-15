package clean.app

import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.core.Head
import clean.core.Muscle
import clean.core.NewBlock
import clean.core.NewSet
import clean.core.STRONG_DATE_FORMAT
import clean.core.Side
import clean.core.SetType
import clean.core.rowsFor
import clean.core.shapesOf
import clean.core.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The Body page's Simple / Detailed switch (muscle detail, stage 3): the switch is under the figure, the choice is kept, Detailed lists every
 * group by its parts and draws them all, and a part opens its page. Also takes the pictures for `artifacts/muscle-detail/` (build/screens/muscle-detail).
 * All data invented.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class MuscleDetailToggleTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var window: android.view.View? = null
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private val log = listOf(
        "Bench Press (Barbell)", "Incline Bench Press (Barbell)", "Squat (Barbell)", "Bent Over Row (Barbell)", "Lateral Raise (Dumbbell)",
        "Bicep Curl (Dumbbell)", "Triceps Pushdown (Cable)", "Standing Calf Raise (Machine)", "Leg Extension (Machine)",
    )

    private fun launch(kv: Map<String, String> = emptyMap(), mode: String = "Balance", paired: Boolean = true) {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            val profile = repo.createProfile("Invented Lifter")
            repo.dao.put(Kv("active", profile.toString()))
            repo.dao.put(Kv("welcome:$profile", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
            repo.dao.put(Kv(TOUR_SEEN, "yes"))
            repo.dao.put(Kv("ui.bodyMode", mode))
            // The database outlives a test in this class, so the choice starts from Simple unless the test says otherwise.
            repo.dao.put(Kv("ui.bodyDetail", "Simple"))
            for ((k, v) in kv) repo.dao.put(Kv(k, v))
            val rows = ArrayList<clean.core.WorkoutRow>()
            for (w in 0 until 8) {
                val at = LocalDate.now().minusDays(1L + w * 3).atTime(18, 0).format(STRONG_DATE_FORMAT)
                val blocks = log.mapIndexedNotNull { e, name ->
                    if ((w + e) % 3 == 2) return@mapIndexedNotNull null
                    val sets = List(3) { NewSet(SetType.NORMAL, 30.0 + e * 5, 8 + it) }
                    if (paired && name.startsWith("Lateral")) NewBlock(name, List(4) { NewSet(SetType.NORMAL, 10.0, 12) }, paired = true, shapes = shapesOf(listOf(Side.LEFT, Side.RIGHT, Side.LEFT, Side.LEFT)))
                    else NewBlock(name, sets)
                }
                rows += rowsFor(w + 1, at, "Day", 3600, blocks)
            }
            repo.dao.insertRows(rows.map { RowEntity.of(profile, it) })
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java]; window = it.window.decorView }
        compose.waitUntil(10_000) { model.loaded && model.workouts.value.size == 8 }
        compose.runOnIdle { model.stack.clear(); model.openBody() }
        settle()
    }

    private fun settle() {
        val end = System.currentTimeMillis() + 3_000
        while (System.currentTimeMillis() < end) { compose.waitForIdle(); Thread.sleep(50) }
    }

    private fun waitReal(what: String, ms: Long = 10_000, until: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!until()) {
            if (System.currentTimeMillis() > end) throw AssertionError("timed out: $what")
            compose.waitForIdle(); Thread.sleep(50)
        }
    }

    private fun shows(text: String) = compose.onAllNodesWithText(text, ignoreCase = false).fetchSemanticsNodes().isNotEmpty()

    @Test fun switchingToDetailedListsGroupsByTheirPartsAndTheChoiceIsKept() {
        launch()
        // Simple is the page as it was: no part rows until a group is opened.
        assertTrue(shows("Simple") && shows("Detailed"))
        assertFalse("detail=" + model.options.value["ui.bodyDetail"], shows("Mid chest"))
        compose.onAllNodesWithText("Detailed").onFirst().performClick()
        waitReal("the choice stored") { model.options.value["ui.bodyDetail"] == "Detailed" }
        settle()
        // Every group with parts shows them, trained or not; a group with one part is a single row.
        for (part in listOf("Upper chest", "Mid chest", "Lower chest", "Upper lats", "Lower lats", "Adductor magnus", "Brachioradialis", "Rear delt")) assertTrue(part, shows(part))
        assertTrue(shows("Neck"))
        // A part with sets says so; one without says it is not trained.
        assertTrue(shows("not trained"))
        compose.onAllNodesWithText("Simple").onFirst().performClick()
        waitReal("back to Simple") { model.options.value["ui.bodyDetail"] == "Simple" }
        settle()
        assertFalse(shows("Mid chest"))
    }

    @Test fun theChoiceIsRememberedWhenThePageOpensAgain() {
        launch(mapOf("ui.bodyDetail" to "Detailed"))
        assertTrue(shows("Mid chest"))
        compose.runOnIdle { model.back() }
        compose.runOnIdle { model.openBody() }
        settle()
        assertTrue(shows("Mid chest"))
    }

    @Test fun everyViewListsParts() {
        launch(mapOf("ui.bodyDetail" to "Detailed"), mode = "Fatigue")
        waitReal("head levels") { model.headLevels.value != null }
        settle()
        // The bench and the incline press were done a day ago: the chest is listed with its parts, ready or not.
        assertTrue(shows("Upper chest"))
        compose.runOnIdle { model.setOption("ui.bodyMode", "Strength") }
        waitReal("strength") { shows("weeks since training") || shows("never trained") }
        // Strength lists the groups that faded: the squat trained the adductors this week, the neck was never trained.
        assertTrue(shows("Neck"))
        compose.runOnIdle { model.setOption("ui.bodyMode", "Sides") }
        waitReal("sides") { shows("Lateral raise") || shows("Side delt") }
        assertTrue(shows("Side delt"))
    }

    @Test fun aPartOpensItsPage() {
        launch(mapOf("ui.bodyDetail" to "Detailed"))
        compose.onAllNodesWithText("Upper chest").onFirst().performClick()
        waitReal("the head's page") { compose.runOnIdle { model.stack.lastOrNull() == Screen.HeadDetail(Head.UPPER_CHEST) } }
        compose.runOnIdle { model.back() }
        settle()
        // A one-part group opens its page, and so does a group's heading.
        compose.onAllNodesWithText("Neck").onFirst().performScrollTo().performClick()
        waitReal("the group's page") { compose.runOnIdle { model.stack.lastOrNull() == Screen.MuscleDetail(Muscle.NECK) } }
    }

    private fun shot(name: String) {
        settle()
        val view = window!!
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        val out = File("build/screens/muscle-detail").apply { mkdirs() }
        File(out, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun pictures() {
        launch(mapOf("ui.bodyDetail" to "Simple", "figure:1" to "male"))
        for (dark in listOf(true, false)) {
            val tag = if (dark) "dark" else "light"
            compose.runOnIdle { model.setOption(clean.core.LOOK_THEME_KEY, if (dark) "dark" else "light") }
            repeat(200) { if (model.look.value.dark == dark) return@repeat; Thread.sleep(50); compose.waitForIdle() }
            for (detail in listOf("Simple", "Detailed")) {
                compose.runOnIdle { model.setOption("ui.bodyDetail", detail) }
                waitReal("detail") { model.options.value["ui.bodyDetail"] == detail }
                for (mode in listOf("Balance", "Fatigue")) {
                    compose.runOnIdle { model.setOption("ui.bodyMode", mode) }
                    waitReal("mode") { model.options.value["ui.bodyMode"] == mode }
                    shot("${detail.lowercase()}-${mode.lowercase()}-$tag")
                }
            }
        }
    }
}
