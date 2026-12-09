package clean.app.android

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import clean.app.TOUR_SEEN
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.core.WorkoutRow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

/**
 * Round 55: fills an empty benchmark build with invented workouts, so the start-up and frame timings (the benchmark module) and the
 * recorded start-up profile run against a history like a real one. Only in the benchmark and profiling builds (src/benchmark), whose
 * app id is clean.app.benchmark, so it can never touch the real app's data. Nothing here is copied from anyone's log: every row is made
 * up from the rules below. A database that already has a profile is left as it is.
 *
 * `adb shell am broadcast -a clean.app.SEED -n clean.app.benchmark/clean.app.android.BenchmarkSeed` waits until it is done.
 */
class BenchmarkSeed : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = Repo(CleanDb.open(context))
                val dao = repo.dao
                if (dao.profilesNow().isEmpty()) {
                    val id = repo.createProfile("Benchmark")
                    dao.insertRows(seedRows().map { RowEntity.of(id, it) })
                    dao.put(Kv("active", id.toString()))
                    dao.put(Kv("welcome:$id", "done"))
                    dao.put(Kv(TOUR_SEEN, "yes"))
                    dao.put(Kv("whatsnew.seen", "1.1.0"))
                }
                pending.resultData = "seeded"
            } finally {
                pending.finish()
            }
        }
    }
}

private class Lift(val name: String, val start: Double, val step: Double)

private val UPPER = listOf(
    Lift("Bench Press (Barbell)", 50.0, 2.5), Lift("Bent Over Row (Barbell)", 45.0, 2.5), Lift("Overhead Press (Barbell)", 30.0, 1.25),
    Lift("Lat Pulldown (Cable)", 40.0, 2.5), Lift("Bicep Curl (Dumbbell)", 10.0, 1.0), Lift("Triceps Pushdown (Cable)", 20.0, 1.25),
)
private val LOWER = listOf(
    Lift("Squat (Barbell)", 60.0, 2.5), Lift("Romanian Deadlift (Barbell)", 50.0, 2.5), Lift("Leg Press", 100.0, 5.0),
    Lift("Leg Extension (Machine)", 30.0, 2.5), Lift("Seated Leg Curl (Machine)", 25.0, 2.5), Lift("Standing Calf Raise (Machine)", 40.0, 2.5),
)

/** About three years of Upper and Lower days, four a week (Monday, Tuesday, Thursday, Friday), each lift with a warm-up and three sets, rising slowly. */
internal fun seedRows(weeks: Int = 156, end: LocalDate = LocalDate.of(2026, 11, 27)): List<WorkoutRow> {
    val rows = ArrayList<WorkoutRow>()
    val firstMonday = end.minusWeeks(weeks.toLong()).let { it.minusDays((it.dayOfWeek.value - 1).toLong()) }
    var number = 0
    for (w in 0 until weeks) {
        for ((i, offset) in listOf(0L, 1L, 3L, 4L).withIndex()) {
            val day = firstMonday.plusWeeks(w.toLong()).plusDays(offset)
            if (day.isAfter(end)) continue
            // Skip one week in thirteen, as people do.
            if (w % 13 == 12) continue
            number++
            val upper = i % 2 == 0
            val name = if (upper) "Upper" else "Lower"
            val date = String.format(Locale.ROOT, "%s %02d:%02d:00", day, 17 + number % 3, (number * 7) % 60)
            val duration = (3300 + (number * 37) % 900).toString()
            for (lift in if (upper) UPPER else LOWER) {
                val work = roundTo(lift.start + lift.step * (w / 4), 1.25)
                rows += row(number, date, name, duration, lift.name, "W", roundTo(work / 2, 1.25), 10)
                for (set in 1..3) rows += row(number, date, name, duration, lift.name, set.toString(), work, if (set == 3) 7 + w % 2 else 8)
            }
        }
    }
    return rows
}

private fun roundTo(x: Double, step: Double) = Math.round(x / step) * step

private fun row(n: Int, date: String, name: String, duration: String, exercise: String, set: String, kg: Double, reps: Int) =
    WorkoutRow(n.toString(), date, name, duration, exercise, set, String.format(Locale.ROOT, "%.1f", kg), reps.toString(), "", "", "", "", "")
