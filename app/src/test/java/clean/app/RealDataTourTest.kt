package clean.app

import android.graphics.Bitmap
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.swipeDown
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.android.Backup
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.open
import clean.core.Head
import clean.core.Muscle
import clean.core.weekStart
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Assume
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * A picture of every page of the app over Rohan's real data (the backup zip `D:/Tools/clean-real/backup.zip`), Dark and Light, saved to
 * `D:/Tools/clean-real/shots/<dark|light>/NN-name.png` with an `index.md`. It checks nothing, skips itself when the zip is absent,
 * is not a Regression test, and never changes the zip (a temp copy is restored into the test's own phone). The pictures hold personal data: they stay outside the repo.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h860dp-xhdpi")
class RealDataTourTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val zip = File("D:/Tools/clean-real/backup.zip")
    private val out = File("D:/Tools/clean-real/shots")
    private lateinit var model: AppModel
    private var window: android.view.View? = null
    private var mode = "dark"
    private var n = 0
    private val index = ArrayList<Pair<String, String>>()

    private fun go(action: () -> Unit) = compose.runOnIdle(action)

    private fun settle(rounds: Int = 3) = repeat(rounds) { Thread.sleep(250); compose.waitForIdle(); compose.mainClock.advanceTimeBy(200) }

    private fun look(theme: String) {
        go { model.setOption(clean.core.LOOK_THEME_KEY, theme) }
        repeat(200) { if (model.look.value.dark == (theme == "dark")) return@repeat; Thread.sleep(50); compose.waitForIdle() }
        check(model.look.value.dark == (theme == "dark")) { "the look did not change to $theme" }
    }

    private fun swipeUpRoot(times: Int = 1) = repeat(times) {
        compose.onAllNodes(isRoot()).onFirst().performTouchInput { swipeUp(startY = height * 0.85f, endY = height * 0.2f, durationMillis = 1_500) }
    }

    private fun swipeDownRoot() = compose.onAllNodes(isRoot()).onFirst().performTouchInput { swipeDown() }

    /** One picture, under a name and a line saying what it shows; a failure writes `<name>.failed.txt` and the tour goes on. */
    private fun shoot(name: String, what: String, dialogs: Boolean = false, prepare: () -> Unit) {
        n++
        val label = "%02d-%s".format(n, name)
        val dir = File(out, mode).apply { mkdirs() }
        try {
            prepare()
            settle()
            val view = window!!
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            view.draw(canvas)
            if (dialogs) {
                val global = Class.forName("android.view.WindowManagerGlobal").getMethod("getInstance").invoke(null)
                @Suppress("UNCHECKED_CAST")
                val roots = global.javaClass.getDeclaredField("mViews").apply { isAccessible = true }.get(global) as List<android.view.View>
                for (root in roots) if (root !== view && root.width > 0) root.draw(canvas)
            }
            File(dir, "$label.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            if (mode == "dark") index += "$label.png" to what
        } catch (e: Throwable) {
            File(dir, "$label.failed.txt").writeText(e.stackTraceToString())
            if (mode == "dark") index += "$label.failed.txt" to "FAILED: $what (${e.javaClass.simpleName}: ${e.message?.take(120)})"
        } finally {
            // Whatever a step left floating or held is put away so the next page starts clean.
            try { compose.mainClock.autoAdvance = true; go { model.holds.hold = null; model.notice = null } } catch (_: Throwable) {}
        }
    }

    private fun page(name: String, what: String, screen: () -> Screen) = shoot(name, what) { go { model.stack.clear(); model.open(screen()) } }

    @Test fun realDataTour() {
        Assume.assumeTrue("no real backup at $zip", zip.exists())
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val copy = File(context.cacheDir, "real-backup.zip").also { zip.copyTo(it, overwrite = true) }
        Backup.apply(context, copy)
        runBlocking {
            val repo = Repo(CleanDb.open(context))
            val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
            if (version != null) repo.dao.put(Kv("whatsnew.seen", version))
            // Solid glass: Haze cannot blur on the software canvas the pictures are drawn on.
            repo.dao.put(Kv("glass.reduce", "on"))
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java]; window = it.window.decorView }
        compose.waitUntil(120_000) { model.allWorkouts.value.isNotEmpty() && model.consistency.value != null }
        go { if (model.whatsNew != null) model.closeWhatsNew() }
        settle(4)

        val workouts = model.allWorkouts.value
        val last = workouts.last()
        val byCount = workouts.flatMap { w -> w.blocks.map { it.exercise } }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }
        val ex = byCount.first()
        val ex2 = byCount.getOrElse(1) { ex }
        val longest = workouts.maxByOrNull { it.blocks.size } ?: last
        val template = model.templates.value.firstOrNull()

        for (m in listOf("dark", "light")) {
            mode = m; n = 0
            look(m)
            go { model.stack.clear(); model.tab = Tab.Home }
            shoot("home", "Home tab") { go { model.stack.clear(); model.tab = Tab.Home } }
            shoot("home-lower", "Home scrolled down") { swipeUpRoot() }
            shoot("home-lowest", "Home scrolled further") { swipeUpRoot(2) }
            go { model.tab = Tab.Home }
            shoot("progress", "Progress (stats and charts) tab") { go { model.stack.clear(); model.tab = Tab.Progress } }
            shoot("progress-lower", "Progress scrolled down") { swipeUpRoot() }
            shoot("progress-lowest", "Progress scrolled further") { swipeUpRoot(3) }
            go { runBlocking { model.tabLists.getValue(Tab.Progress).scrollToItem(0) } }
            shoot("library", "Exercises (Library) tab") { go { model.stack.clear(); model.tab = Tab.Exercises } }
            shoot("library-lower", "Library scrolled down") { swipeUpRoot(2) }
            go { runBlocking { model.tabLists.getValue(Tab.Exercises).scrollToItem(0) } }
            shoot("profile", "Profile tab") { go { model.stack.clear(); model.tab = Tab.Profile } }
            shoot("profile-lower", "Profile scrolled down") { swipeUpRoot() }
            shoot("profile-lowest", "Profile scrolled further") { swipeUpRoot(2) }
            go { runBlocking { model.tabLists.getValue(Tab.Profile).scrollToItem(0) } }
            shoot("workout-sheet", "The workout sheet (the plus)", dialogs = true) { go { model.stack.clear(); model.tab = Tab.Home; model.openWorkoutSheet() } }
            go { model.workoutSheet = false }
            shoot("history", "History") { go { model.stack.clear(); model.tab = Tab.Home; model.openHistory() } }
            shoot("history-lower", "History scrolled down") { swipeUpRoot(2) }
            shoot("history-hold", "A hold on a History card (menu)") {
                swipeDownRoot(); swipeDownRoot()
                compose.onAllNodes(isRoot()).onFirst().performTouchInput { down(androidx.compose.ui.geometry.Offset(centerX, height * 0.45f)) }
            }
            compose.onAllNodes(isRoot()).onFirst().performTouchInput { up() }
            go { model.holds.hold = null }
            page("body", "Body (muscle figure)") { Screen.Body }
            page("measurements", "Measurements") { Screen.Measurements }
            page("weight", "Weight page") { Screen.MeasurementDetail("weight.csv") }
            shoot("weight-scrolled", "Weight page scrolled down") { swipeUpRoot(2) }
            shoot("weigh-in-sheet", "The weigh-in sheet", dialogs = true) { go { model.stack.clear(); model.tab = Tab.Home; model.logWeight() } }
            go { model.stack.clear() }
            page("bmi", "BMI") { Screen.Bmi }
            page("photos", "Photos") { Screen.Photos }
            shoot("photo", "One photo full screen") { go { model.stack.clear(); model.open(Screen.Photo(model.photos.value.first().name)) } }
            page("photo-compare", "Photo compare") { Screen.PhotoCompare(model.photos.value.firstOrNull()?.pose) }
            page("moments", "Snapshots (Moments)") { Screen.Moments }
            page("workout-detail-last", "Latest workout's page") { Screen.WorkoutDetail(last.date) }
            shoot("workout-detail-last-lower", "Latest workout, scrolled") { swipeUpRoot(2) }
            page("workout-detail-long", "The workout with the most exercises") { Screen.WorkoutDetail(longest.date) }
            shoot("workout-detail-long-lower", "That workout, scrolled") { swipeUpRoot(3) }
            page("summary", "Workout summary") { Screen.Summary(last.date) }
            page("exercise-info", "Most-logged exercise: info") { Screen.ExerciseDetail(ex) }
            shoot("exercise-info-lower", "Exercise info scrolled") { swipeUpRoot(2) }
            page("exercise-history", "Exercise history tab") { Screen.ExerciseDetail(ex, tab = 1) }
            page("exercise-charts", "Exercise charts tab") { Screen.ExerciseDetail(ex, tab = 2) }
            shoot("exercise-charts-lower", "Exercise charts scrolled") { swipeUpRoot(3) }
            page("exercise-prs", "Exercise PRs tab") { Screen.ExerciseDetail(ex, tab = 3) }
            page("exercise2-charts", "Second exercise: charts") { Screen.ExerciseDetail(ex2, tab = 2) }
            page("exercise-edit", "Exercise page in editing") { Screen.ExerciseDetail(ex, edit = true) }
            page("exercise-setup", "Exercise setup (new exercise)") { Screen.ExerciseSetup }
            page("pr-timeline", "PR timeline of the exercise") { Screen.PrTimeline(ex) }
            page("overall", "All variations together") { Screen.Overall(ex) }
            page("family", "Exercise family") { Screen.Family(ex.substringBefore(" (")) }
            page("note-review", "Notes that look like variations") { Screen.NoteReview() }
            page("muscle", "A muscle's page") { Screen.MuscleDetail(Muscle.entries.first()) }
            shoot("muscle-lower", "Muscle page scrolled") { swipeUpRoot(2) }
            page("head", "A muscle head's page") { Screen.HeadDetail(Head.entries.first()) }
            page("template-stats", "Template stats") { Screen.TemplateStats(template!!.id) }
            page("template-edit", "Template editor") { Screen.TemplateEdit(template!!.id) }
            page("template-new", "New template editor") { Screen.TemplateEdit(null) }
            page("program", "A program's page") { Screen.ProgramPage(model.programs.value.first().id) }
            page("program-eras", "Program eras and PRs") { Screen.ProgramEras }
            page("routine", "Routine page") { Screen.Routine(last.name) }
            page("week", "A week of training") { Screen.Week(weekStart(LocalDate.parse(last.day)).toString()) }
            page("month", "A month") { Screen.Month(last.day.take(7)) }
            page("trends", "Trends (week by week)") { Screen.Trends }
            shoot("trends-lower", "Trends scrolled") { swipeUpRoot(3) }
            page("explore", "Explore (filtered history)") { Screen.Explore }
            page("calendar", "Calendar") { Screen.Calendar() }
            shoot("calendar-lower", "Calendar scrolled") { swipeUpRoot(2) }
            page("calendar-day", "Calendar on the latest workout's day") { Screen.Calendar(last.day) }
            page("trophies", "Trophies") { Screen.Trophies }
            shoot("trophies-lower", "Trophies scrolled") { swipeUpRoot(2) }
            page("personal-bests", "Personal bests") { Screen.PersonalBests }
            shoot("personal-bests-lower", "Personal bests scrolled") { swipeUpRoot(3) }
            page("training-split", "Push pull legs split") { Screen.TrainingSplit }
            page("chart", "Chart page") { Screen.Chart }
            page("year-review", "Year in review") { Screen.YearReview(LocalDate.parse(last.day).year) }
            shoot("year-review-lower", "Year in review scrolled") { swipeUpRoot(3) }

            // Settings: every page from the top, then scrolled a screen or two at a time.
            for ((key, title) in listOf(
                null to "main", PAGE_WORKOUT to "workout", PAGE_TRAINING to "training", PAGE_LOOK to "look", PAGE_SOUND to "sound",
                PAGE_PRIVACY to "privacy", PAGE_BACKUP to "backup", PAGE_TRANSFER to "transfer", PAGE_LIBRARY to "library-upkeep", PAGE_ABOUT to "about",
            )) {
                go { model.stack.clear() }; compose.waitForIdle(); compose.mainClock.advanceTimeBy(1_000)
                shoot("settings-$title", "Settings: ${key ?: "main list"}") { go { model.settingsPage = key; model.open(Screen.Settings) } }
                if (key != null) for (i in 1..3) shoot("settings-$title-$i", "Settings: $key, scrolled $i") { swipeUpRoot() }
            }
            go { model.stack.clear() }; compose.waitForIdle(); compose.mainClock.advanceTimeBy(1_000)
            shoot("whats-new", "What's new pop-up", dialogs = true) { go { model.showWhatsNew() } }
            go { model.closeWhatsNew() }
            shoot("delete-everything", "Delete everything slide (nothing is deleted)", dialogs = true) {
                go { model.settingsPage = PAGE_BACKUP; model.open(Screen.Settings) }; compose.waitForIdle(); compose.mainClock.advanceTimeBy(1_000)
                swipeUpRoot(8)
                compose.onAllNodesWithText("Delete everything…").onFirst().performClick()
            }
            go { model.stack.clear() }; compose.waitForIdle()
            shoot("saved-toast", "The saved-workout toast") { go { model.stack.clear(); model.tab = Tab.Home; model.saidSaved(last.name, last.date) } }
            go { model.notice = null }

            // A workout started from a template, shot, then thrown away without saving.
            shoot("active", "Running workout from a template") {
                go { model.stack.clear(); model.tab = Tab.Home; if (template != null) model.start(template) else model.startWorkout() }
            }
            shoot("active-lower", "Running workout scrolled") { swipeUpRoot(2) }
            shoot("active-rest-bar", "Running workout with the rest bar") {
                swipeDownRoot(); swipeDownRoot()
                compose.mainClock.autoAdvance = false
                go { model.startRest(90) }
            }
            go { model.startRest(0) }
            shoot("active-picker", "Add exercise picker", dialogs = true) { swipeUpRoot(6); compose.onAllNodesWithText("Add exercise").onFirst().performClick() }
            shoot("home-running", "Home with a workout running") { go { model.stack.clear(); model.tab = Tab.Home } }
            shoot("progress-running", "Progress with a workout running") { go { model.tab = Tab.Progress } }
            shoot("library-running", "Library with a workout running") { go { model.tab = Tab.Exercises } }
            go { model.cancelWorkout(undoable = false); model.stack.clear(); model.tab = Tab.Home; model.notice = null }
            compose.waitForIdle()
        }
        scenario.close()
        File(out, "index.md").writeText(buildString {
            appendLine("# Real-data tour"); appendLine()
            appendLine("Each file exists in `dark/` and `light/` with the same name. `*.failed.txt` means the page failed (the trace is in the file).")
            appendLine(); for ((f, what) in index) appendLine("- `$f`: $what")
        })
    }
}
