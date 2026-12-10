package clean.app.ios

import clean.app.data.CleanDb
import clean.app.data.DB_FILE
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.open
import clean.core.NewBlock
import clean.core.NewSet
import clean.core.SetType
import clean.core.time.now
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import platform.Foundation.NSUserDefaults

/**
 * The screenshot tour of the CI's simulator (audit round 10, P-1), debug builds only. The tour starts the app with launch arguments
 * (`-cleanTour 1`, then `-cleanTab progress` for a tab, or `-cleanAction weight` for an action of `AppModel.widgetAction`), so the
 * welcome questions are out of the way and no "Open in Clean?" alert appears as it does for a `clean://` link. Everything seeded here
 * is invented; nothing comes from a real export.
 */
internal object IosTour {
    private fun argument(name: String): String? = NSUserDefaults.standardUserDefaults.stringForKey(name)

    /** Whether the app was launched for the tour; false in every release build. */
    fun requested(debuggable: Boolean): Boolean = debuggable && argument("cleanTour") == "1"

    /** The action the tour asks to open once the model is there, if any. */
    fun action(): String? = argument("cleanAction") ?: argument("cleanTab")?.let { "tab:$it" }

    /** Gives a fresh install a profile and a few weeks of workouts and weigh-ins, and ends the welcome; a profile that exists is left as it is. */
    fun seed() = runBlocking {
        // The app's one database (`CleanDb.open` hands out a shared instance), so it is never closed here: the model goes on using it.
        val db = CleanDb.open(Fs.join(Fs.root, DB_FILE))
        run {
            val repo = Repo(db)
            val dao = db.dao()
            if (dao.profilesNow().isNotEmpty()) return@runBlocking
            val id = repo.createProfile("Sample")
            dao.update(dao.profilesNow().first { it.id == id }.copy(heightCm = 178.0))
            val today = LocalDate.now()
            fun at(daysAgo: Int, time: String) = today.minus(DatePeriod(days = daysAgo)).toString() + " $time"
            fun sets(weight: Double, vararg reps: Int) = reps.map { NewSet(SetType.NORMAL, weightKg = weight, reps = it) }
            val workouts = listOf(
                Triple(1, "Push", listOf(NewBlock("Bench Press (Barbell)", sets(80.0, 8, 8, 7)), NewBlock("Overhead Press (Barbell)", sets(50.0, 8, 6, 6)), NewBlock("Triceps Pushdown (Cable)", sets(30.0, 12, 12, 10)))),
                Triple(3, "Pull", listOf(NewBlock("Deadlift (Barbell)", sets(120.0, 5, 5, 5)), NewBlock("Bent Over Row (Barbell)", sets(65.0, 8, 8, 8)), NewBlock("Bicep Curl (Dumbbell)", sets(14.0, 10, 10, 9)))),
                Triple(5, "Legs", listOf(NewBlock("Squat (Barbell)", sets(100.0, 6, 6, 6)), NewBlock("Leg Press", sets(160.0, 10, 10, 10)))),
                Triple(8, "Push", listOf(NewBlock("Bench Press (Barbell)", sets(77.5, 8, 8, 8)), NewBlock("Overhead Press (Barbell)", sets(50.0, 7, 6, 6)))),
                Triple(10, "Pull", listOf(NewBlock("Deadlift (Barbell)", sets(117.5, 5, 5, 5)), NewBlock("Bent Over Row (Barbell)", sets(62.5, 8, 8, 8)))),
                Triple(12, "Legs", listOf(NewBlock("Squat (Barbell)", sets(97.5, 6, 6, 6)), NewBlock("Leg Press", sets(150.0, 10, 10, 10)))),
                Triple(15, "Push", listOf(NewBlock("Bench Press (Barbell)", sets(75.0, 8, 8, 8)), NewBlock("Triceps Pushdown (Cable)", sets(27.5, 12, 12, 10)))),
                Triple(19, "Pull", listOf(NewBlock("Deadlift (Barbell)", sets(115.0, 5, 5, 5)), NewBlock("Bicep Curl (Dumbbell)", sets(12.0, 10, 10, 10)))),
            )
            workouts.forEach { (ago, name, blocks) -> repo.saveWorkout(id, at(ago, "18:00:00"), name, 3_600L, blocks) }
            listOf(21 to 80.4, 14 to 80.1, 7 to 79.8, 2 to 79.6).forEach { (ago, kg) -> repo.addMeasurement(id, "weight.csv", at(ago, "08:00:00"), kg) }
            dao.put(Kv("welcome:$id", "done"))
            dao.put(Kv("active", id.toString()))
        }
    }
}
