package clean.app

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.android.Backup
import clean.app.data.CleanDb
import clean.app.data.DB_FILE
import clean.app.data.Kv
import clean.app.data.MeasurementEntity
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.core.LOGGED_LOAD
import clean.core.NewBlock
import clean.core.NewSet
import clean.core.SetType
import clean.core.Workout
import clean.core.WorkoutRow
import clean.core.buildWorkouts
import clean.core.volumeByDay
import clean.core.volumeByDayOf
import clean.core.volumeByDaySince
import clean.core.volumeOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.zip.ZipFile

/**
 * B7 (audit 2026-12-16, speed): each test counts work, not time, on the realistic histories in [RealisticHistories]: rows read from the table,
 * sets gone through, figures worked out again, indexes built. The tests named in the commit fail on the old code; the others check that what the
 * faster code gives is what the slower code gave. No timings, nothing run on a phone.
 */
private const val BENCH = "Bench Press (Barbell)"

/** One workout of three sets per day of [series] (the day's value is the weight), numbered in date order as the app stores them. */
private fun rowsOf(series: List<Pair<java.time.LocalDate, Double>>): List<WorkoutRow> =
    series.associate { it.first.toString() to it.second }.toSortedMap().entries.withIndex().flatMap { (n, e) ->
        (1..3).map { s -> WorkoutRow((n + 1).toString(), "${e.key} 18:00:00", "Push", "3600", BENCH, s.toString(), e.value.toString(), "5", "", "", "", "", "") }
    }

/** What the pure parts do with the histories: no database, no screen. */
@Category(Regression::class)
class B7SpeedPureTest {
    private val today = java.time.LocalDate.now()

    /** SP-3: the Volume tile read every set of the whole history to use two weeks. Fails on the old code (no `volumeByDaySince`; it went through every workout). */
    @Test fun twoWeeksOfVolumeGoThroughOnlyTheLastTwoWeeksOfWorkouts() {
        for ((name, series) in RealisticHistories.all(today)) {
            val workouts = buildWorkouts(rowsOf(series))
            val from = LocalDate.parse(today.minusDays(13).toString())
            var worked = 0
            val got = volumeByDaySince(workouts, from) { worked++; volumeOf(it, LOGGED_LOAD) }
            val old = volumeByDay(workouts, LOGGED_LOAD).filterKeys { it >= from }
            assertEquals("$name: the same days and volumes as going through everything", old, got)
            val inWindow = workouts.count { it.day >= from.toString() }
            assertEquals("$name: only the workouts of the window were worked out", inWindow, worked)
            if (workouts.size > inWindow) assertTrue("$name: strictly less than the ${workouts.size} workouts of the history", worked < workouts.size)
        }
    }

    /** SP-3 and SP-11: the tile's two sums (this week to today, the same days a week ago) are the same by either way. */
    @Test fun theTilesNowAndBeforeAreUnchanged() {
        for ((name, series) in RealisticHistories.all(today)) {
            val workouts = buildWorkouts(rowsOf(series))
            val monday = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
            val sofar = java.time.temporal.ChronoUnit.DAYS.between(monday, today)
            fun sums(perDay: Map<LocalDate, Double>): Pair<Double, Double> {
                fun sum(from: java.time.LocalDate) = (0..sofar).sumOf { perDay[LocalDate.parse(from.plusDays(it).toString())] ?: 0.0 }
                return sum(monday) to sum(monday.minusWeeks(1))
            }
            val old = sums(volumeByDay(workouts, LOGGED_LOAD))
            val fresh = sums(volumeByDaySince(workouts, LocalDate.parse(monday.minusWeeks(1).toString())) { volumeOf(it, LOGGED_LOAD) })
            assertEquals(name, old, fresh)
            // Activity's Volume mode: the per-workout form gives what the per-set form gave.
            assertEquals(name, volumeByDay(workouts, LOGGED_LOAD), volumeByDayOf(workouts) { volumeOf(it, LOGGED_LOAD) })
        }
    }
}

/** The table reads of a [Repo] on a database that tells a log each statement it runs. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B7SpeedRepoTest {
    private val log = CopyOnWriteArrayList<String>()
    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Before fun fresh() { CleanDb.close() }
    @After fun closeIt() { CleanDb.close() }

    private fun repo() = Repo(CleanDb.shared {
        Room.databaseBuilder<CleanDb>(context, DB_FILE).addMigrations(*CleanDb.MIGRATIONS)
            .setQueryCallback(Dispatchers.Unconfined, object : RoomDatabase.QueryCallback {
                override fun onQuery(sqlQuery: String, bindingArgs: List<Any?>) { log += sqlQuery }
            }).build()
    })

    /** Statements that read the whole of a profile's rows (the table query is one text for `rows` and `rowsNow`). */
    private fun wholeTableReads() = log.count { it.contains("FROM workout_row WHERE profileId") && !it.contains("AND date") && it.trimStart().startsWith("SELECT *") }

    private fun seed(repo: Repo, series: List<Pair<java.time.LocalDate, Double>>): Long = runBlocking {
        val id = repo.createProfile("Test")
        repo.dao.insertRows(rowsOf(series).map { RowEntity.of(id, it) })
        id
    }

    private fun assertNumbered(repo: Repo, id: Long, what: String) = runBlocking {
        val rows = repo.dao.rowsNow(id)
        val dates = rows.map { it.date }.distinct()
        for (r in rows) assertEquals("$what: workout # of ${r.date}", (dates.indexOf(r.date) + 1).toString(), r.workoutNumber)
    }

    private fun block(kg: Double) = NewBlock(BENCH, (1..3).map { NewSet(SetType.NORMAL, kg, 5) })

    /** SP-1: finishing read the whole table twice to look at one day and number it. Fails on the old code (2 whole reads). */
    @Test fun finishingANewestWorkoutReadsNoWholeTable() {
        for ((name, series) in RealisticHistories.all()) {
            CleanDb.close(); log.clear()
            val repo = repo()
            val id = seed(repo, series)
            val newest = "${java.time.LocalDate.now().plusDays(1)} 18:00:00"
            log.clear()
            runBlocking { repo.saveWorkout(id, newest, "Push", 3600, listOf(block(80.0))) }
            assertEquals("$name: whole-table reads while saving", 0, wholeTableReads())
            assertNumbered(repo, id, name)
            val last = runBlocking { repo.dao.rowsOn(id, newest) }
            assertEquals("$name: its three sets are in", 3, last.size)
            assertEquals("$name: the next number", (series.map { it.first }.distinct().size + 1).toString(), last.first().workoutNumber)
        }
    }

    /** SP-1, the other cases keep the full pass: a workout between older ones, and the same day saved again, number everything as before. Passes on old and new. */
    @Test fun anOlderWorkoutAndARepeatedDayAreStillNumberedByTheFullPass() {
        for ((name, series) in RealisticHistories.all()) {
            CleanDb.close(); log.clear()
            val repo = repo()
            val id = seed(repo, series)
            val days = series.map { it.first.toString() }.distinct().sorted()
            val between = "${days[days.size / 2]} 19:30:00"
            runBlocking { repo.saveWorkout(id, between, "Pull", 3000, listOf(block(70.0))) }
            assertNumbered(repo, id, "$name, in the middle")
            runBlocking { repo.saveWorkout(id, "${days.last()} 18:00:00", "Push", 3600, listOf(block(75.0))) }
            assertNumbered(repo, id, "$name, on the newest day")
        }
    }

    /** SP-1: saving the same finished workout twice adds it once (the check looks at the one day only). Passes on old and new. */
    @Test fun theSameWorkoutSavedTwiceIsAddedOnce() {
        val repo = repo()
        val id = seed(repo, RealisticHistories.steadyYear(java.time.LocalDate.now()))
        val date = "${java.time.LocalDate.now().plusDays(1)} 18:00:00"
        runBlocking {
            repo.saveWorkout(id, date, "Push", 3600, listOf(block(80.0)))
            repo.saveWorkout(id, date, "Push", 3600, listOf(block(80.0)))
            assertEquals(3, repo.dao.rowsOn(id, date).size)
        }
    }

    /** A 10 000-row Strong file into a profile that has history: the preview and the write together read the whole table at most once (the renumber pass). A guard; passes on old and new. */
    @Test fun aTenThousandRowImportReadsTheWholeTableAtMostOnce() {
        val repo = repo()
        val id = seed(repo, RealisticHistories.steadyYear(java.time.LocalDate.now().minusYears(2)))
        val header = "\"Workout #\";\"Date\";\"Workout Name\";\"Duration (sec)\";\"Exercise Name\";\"Set Order\";\"Weight (kg)\";\"Reps\";\"RPE\";\"Distance (meters)\";\"Seconds\";\"Notes\";\"Workout Notes\""
        val start = java.time.LocalDate.now().minusDays(2000)
        val lines = (0 until 2000).flatMap { w -> (1..5).map { s -> "\"${w + 1}\";\"${start.plusDays(w.toLong())} 18:00:00\";\"Push\";\"3600\";\"$BENCH\";\"$s\";\"60.0\";\"5\";\"\";\"\";\"\";\"\";\"\"" } }
        val csv = (listOf(header) + lines).joinToString("\n", postfix = "\n").toByteArray()
        log.clear()
        runBlocking { repo.commit(id, repo.previewWorkouts(id, csv)) }
        assertTrue("whole-table reads: ${wholeTableReads()}", wholeTableReads() <= 1)
        assertNumbered(repo, id, "after the import")
    }
}

/** SP-7: the backup's photos are stored as they are, its database still deflated. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B7BackupPhotosTest {
    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Before fun fresh() { CleanDb.close() }

    /** Fails on the old code: a compressible "photo" shrank to a fraction of its size in the zip, so deflate had worked on it. */
    @Test fun photosAreNotDeflatedAndComeBackByteForByte() {
        runBlocking { CleanDb.open(context).dao().put(Kv("marker", "x")) }
        val photo = File(context.filesDir, "photos/1/a.jpg").also { it.parentFile!!.mkdirs(); it.writeBytes(ByteArray(300_000) { (it % 7).toByte() }) }
        val zip = File(context.cacheDir, "b7.zip").also { f -> f.outputStream().use { Backup.write(context, it) } }
        ZipFile(zip).use { z ->
            val entry = z.entries().asSequence().first { it.name.endsWith("photos/1/a.jpg") }
            assertTrue("stored ${entry.compressedSize} of ${entry.size}", entry.compressedSize >= entry.size)
            assertTrue("the photo is whole", z.getInputStream(entry).readBytes().contentEquals(photo.readBytes()))
            val db = z.entries().asSequence().first { it.name == "clean.db" }
            assertTrue("the database still deflates: ${db.compressedSize} of ${db.size}", db.compressedSize < db.size)
        }
    }
}

/** The model's own work at start-up, on a switch of exercise settings, on opening History and on reading the weigh-ins. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B7SpeedModelTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val log = CopyOnWriteArrayList<String>()
    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private lateinit var model: AppModel
    private lateinit var repo: Repo
    private var profile = 0L
    private var launched: ActivityScenario<MainActivity>? = null

    @Before fun fresh() { CleanDb.close() }
    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null; CleanDb.close() }

    private fun launch(series: List<Pair<java.time.LocalDate, Double>>) {
        runBlocking {
            repo = Repo(CleanDb.shared {
                Room.databaseBuilder<CleanDb>(context, DB_FILE).addMigrations(*CleanDb.MIGRATIONS)
                    .setQueryCallback(Dispatchers.Unconfined, object : RoomDatabase.QueryCallback {
                        override fun onQuery(sqlQuery: String, bindingArgs: List<Any?>) { log += sqlQuery }
                    }).build()
            })
            profile = repo.createProfile("Invented Lifter")
            repo.dao.put(Kv("active", profile.toString()))
            repo.dao.put(Kv("welcome:$profile", "done"))
            repo.dao.put(Kv("glass.reduce", "on"))
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
            repo.dao.put(Kv(TOUR_SEEN, "yes"))
            repo.dao.insertRows(rowsOf(series).map { RowEntity.of(profile, it) })
        }
        start(series.map { it.first }.distinct().size)
    }

    private fun start(workouts: Int) {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(20_000) { model.loaded && model.workouts.value.size == workouts }
    }

    private fun waitReal(what: String, ms: Long = 15_000, until: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!until()) {
            if (System.currentTimeMillis() > end) throw AssertionError("timed out: $what")
            compose.waitForIdle()
            Thread.sleep(50)
        }
    }

    private fun wholeTableReads() = log.count { it.contains("FROM workout_row WHERE profileId") && !it.contains("AND date") && it.trimStart().startsWith("SELECT *") }

    /** SP-2: with the three marks set, a start reads the history only for the flow that fills the model (one read), not again to check the marks. Fails on the old code (two or more). */
    @Test fun aStartWithTheMarksSetReadsTheHistoryOnce() {
        val series = RealisticHistories.steadyYear(java.time.LocalDate.now())
        launch(series)
        // The first start sets the marks itself; wait for them, then start again.
        waitReal("the three marks") { runBlocking { listOf("goal.week:$profile", "glint.seen:$profile", "reward.seen:$profile").all { repo.dao.get(it) != null } } }
        launched?.close(); launched = null
        log.clear()
        start(series.map { it.first }.distinct().size)
        waitReal("the start to settle") { model.prs.value.isNotEmpty() }
        compose.waitForIdle()
        assertTrue("whole-table reads in the second start: ${wholeTableReads()}", wholeTableReads() <= 1)
    }

    /** SP-8: a star on an exercise changes no figure, so no History figure is worked out again. Fails on the old code (every workout's figures were made again). */
    @Test fun starringAnExerciseKeepsEveryWorkoutsFigures() {
        launch(RealisticHistories.comeback(java.time.LocalDate.now()))
        waitReal("the figures") { model.workoutFigures.value.size == model.allWorkouts.value.size && model.workoutFigures.value.isNotEmpty() }
        val before = model.workoutFigures.value
        val made = model.figuresWorkedOut
        compose.runOnIdle { model.putSetting(BENCH) { it.copy(favourite = true) } }
        waitReal("the star is stored") { model.settings.value[BENCH]?.favourite == true }
        Thread.sleep(1200); compose.waitForIdle()
        val after = model.workoutFigures.value
        assertEquals(before.keys, after.keys)
        for ((day, f) in before) assertSame("figures of $day", f, after[day])
        assertEquals("figures worked out again", made, model.figuresWorkedOut)
    }

    /** SP-9: History makes its search index when the search is opened, not when the page opens. Fails on the old code (one per workout at once). */
    @Test fun historyBuildsItsSearchIndexOnlyWhenSearching() {
        launch(RealisticHistories.irregular(java.time.LocalDate.now()))
        val before = searchablesBuilt
        compose.runOnIdle { model.open(Screen.History) }
        compose.waitForIdle(); Thread.sleep(500); compose.waitForIdle()
        assertEquals("indexes made by only opening History", before, searchablesBuilt)
        compose.onNodeWithContentDescription("Search history").performClick()
        waitReal("the index after opening the search") { searchablesBuilt > before }
    }

    /** SP-16: eleven pages asking for the weigh-ins in one frame parse the log once, and get what a plain reading gives. Fails on the old code (no shared reading). */
    @Test fun theWeighInLogIsReadOnceForAllWhoAsk() {
        launch(RealisticHistories.steadyYear(java.time.LocalDate.now()))
        val log = RealisticHistories.sporadicWeighIns(java.time.LocalDateTime.now()).sortedByDescending { it.first }
            .mapIndexed { i, (at, kg) -> MeasurementEntity(i.toLong() + 1, profile, "weight.csv", at.toString().replace('T', ' ').take(19), kg.toString()) }
        val before = model.weighInParses
        val reads = (1..11).map { model.weighInsOf(log) }
        assertEquals("parses for eleven callers", before + 1, model.weighInParses)
        assertEquals(clean.app.measurementSeriesOf(log, "weight.csv"), reads.first())
        reads.forEach { assertSame(reads.first(), it) }
    }
}
