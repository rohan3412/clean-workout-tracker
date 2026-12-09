package clean.app

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.lifecycle.viewModelScope
import clean.app.platform.FrameTime
import clean.app.platform.FrameWatch
import clean.core.time.*
import clean.core.weekStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.math.roundToInt

/**
 * Round 49: Settings, About and help, "Run the speed check". The app does things on its own, the way a finger would, and notes how long
 * the phone took to draw each frame meanwhile (Android's own frame timings). The lines stay on the phone; the user copies them if they
 * like. Where the phone reports no frame times (iOS for now) the button is not there.
 *
 * Round 50: each step is tried three times and the middle try is the one reported, with the spread of the three, since one try could
 * read 92 ms and the next 183 ms. A page is opened as a finger would open it the first time (what it worked out is forgotten, its work
 * starts at the touch, and the tap follows a moment later). The muscle and week pages, the Progress tab and a fling through History were added.
 *
 * Round 55: each step also counts the late frames of all its tries, a last line sums the run up (steps within one frame, late frames in
 * all), and "last time" gives the late frames of the run before beside its milliseconds.
 */
fun AppModel.checkSpeed() {
    if (speedChecking) return
    speedChecking = true
    viewModelScope.launch {
        val pages = stack.toList()
        val tabBefore = tab
        val lines = ArrayList<String>()
        // Round 55: every try of every step, for the line that sums the run up.
        val steps = ArrayList<List<List<FrameTime>>>()
        try {
            lines += speedHead()
            lines += startupLine(platform.startupMillis(firstFullFrameAt ?: 0L).takeIf { firstFullFrameAt != null })
            stack.clear()
            tab = Tab.Home
            delay(SETTLE)
            // Round 55: as a thumb opens it, from the dock's pill, the page growing out of it (with its work started as the finger lands). Before,
            // the page slid in plainly, which no tap does and which cost about 4 ms less in its first frame; the new name keeps the two apart.
            lines += if (draft != null) tried(steps, "Opening the workout from the dock", step = { warmWorkout(); delay(TAP); fromCard(DOCK_WORKOUT) { resumeWorkout() } })
            else "Opening the workout: no workout running, not checked"
            val exercise = mostLogged()
            lines += if (exercise != null) tried(steps, "Opening $exercise", Screen.ExerciseDetail(exercise)) else "Opening an exercise: nothing logged yet, not checked"
            // A tie goes to the muscle first in the list, so each run opens the same page whatever order the counts come in.
            val muscle = muscleSetCounts.value.filterValues { it > 0 }.entries.sortedBy { it.key.ordinal }.maxByOrNull { it.value }?.key
            lines += if (muscle != null) tried(steps, "Opening ${muscle.label}", Screen.MuscleDetail(muscle))
            else "Opening a muscle: none trained in the Body tab's time frame, not checked"
            lines += tried(steps, "Opening this week", Screen.Week(weekStart(LocalDate.now()).toString()))
            // Round 52: the pages Rounds 51 and 52 made ready at the touch and drawn top first. The year is the newest workout's.
            lines += tried(steps, "Opening Personal bests", Screen.PersonalBests)
            val year = workouts.value.lastOrNull()?.day?.take(4)?.toIntOrNull()
            lines += if (year != null) tried(steps, "Opening Year in review", Screen.YearReview(year)) else "Opening Year in review: nothing logged yet, not checked"
            lines += tried(steps, "Opening Trends", Screen.Trends)
            lines += tried(steps, "Switching to Progress", setUp = { tab = Tab.Home }, undo = { tab = Tab.Home }, step = { tab = Tab.Progress })
            // A scroll that animates needs the screen's frame clock, which the model's own scope lacks: the root of the app hands it over.
            val clock = frameClock ?: error("no frame clock")
            val distance = platform.screenLongSidePx * 4f
            suspend fun LazyListState.fling() = withContext(clock) { animateScrollBy(distance, tween(1400, easing = LinearOutSlowInEasing)) }
            tab = Tab.Exercises
            delay(SETTLE)
            val library = tabLists.getValue(Tab.Exercises)
            val at = library.firstVisibleItemIndex to library.firstVisibleItemScrollOffset
            lines += tried(steps, "A fling through the Library", after = 0, setUp = { library.scrollToItem(0) }, undo = {}, step = { library.fling() })
            library.scrollToItem(at.first, at.second)
            tab = Tab.Home
            open(Screen.History)
            val history = withTimeoutOrNull(5_000) { while (historyList == null) delay(50); historyList }
            lines += if (history == null) "A fling through History: the page did not open, not checked"
            else tried(steps, "A fling through History", after = 0, setUp = { history.scrollToItem(0) }, undo = {}, step = { history.fling() })
            back()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            lines += "The check stopped: ${e.message ?: e::class.simpleName}"
        } finally {
            tab = tabBefore
            settingsPage = PAGE_ABOUT
            stack.clear(); stack.addAll(pages)
            speedChecking = false
        }
        summaryLine(steps)?.let { lines += it }
        // Round 51: kept on the phone with the runs before it, and each line read against the same line of the last run.
        val run = "@" + LocalDateTime.now().toString() + "\n" + lines.joinToString("\n")
        val runs = listOf(run) + speedRuns(options.value[SPEED_RUNS])
        setOption(SPEED_RUNS, runs.take(RUNS_KEPT).joinToString(RUN_SEP))
        speedReport = againstLast(runs, 0)
    }
}

/** Round 51: the stored runs of the speed check (kv), newest first, each its time as `@<date-time>` then its lines; never leaves the phone. */
const val SPEED_RUNS = "speed.runs"
/** How many runs are kept. */
private const val RUNS_KEPT = 5
/** Between two stored runs (a record separator, which no line has). */
private const val RUN_SEP = "\n\u001E\n"

fun speedRuns(stored: String?): List<String> = stored?.split(RUN_SEP)?.filter { it.isNotBlank() }.orEmpty()

/** A run's lines without its time. */
private fun runLines(run: String) = run.lines().filter { !it.startsWith("@") }

/** When a run was made, as "4 Dec, 18:20"; null for one stored without a time. */
private fun runTime(run: String): String? =
    run.lineSequence().firstOrNull { it.startsWith("@") }?.drop(1)?.let { runCatching { LocalDateTime.parse(it).format(LocalePattern("d MMM, HH:mm")) }.getOrNull() }

/** Round 55: a line's late frames: of all its tries where it says so, otherwise its one count (a line written before Round 55). */
private val LINE_LATE_ALL = Regex("""(\d+) of \d+ frames late in all""")
private val LINE_LATE = Regex("""(\d+) of \d+ frames late""")
private fun lateOf(line: String): String? = (LINE_LATE_ALL.find(line) ?: LINE_LATE.find(line))?.groupValues?.get(1)

/** The milliseconds a line leads with: the slowest frame of a step, or the start-up time. */
private val LINE_MS = Regex("""^[^:]+: (?:slowest frame )?(\d+) ms""")

/**
 * Round 51: run [index] of [runs] (newest first) as it is shown: its lines, each with the same step's number from the run before it
 * beside it ("last time 61 ms"), and a line under the first saying which run that was. The first run on a phone is shown as it is.
 * Round 55: a step's late frames from the run before are said too ("last time 61 ms, 3 late").
 */
fun againstLast(runs: List<String>, index: Int): String {
    val lines = runLines(runs.getOrNull(index) ?: return "")
    val before = runs.getOrNull(index + 1) ?: return lines.joinToString("\n")
    val earlier = runLines(before).mapNotNull { l -> LINE_MS.find(l)?.let { l.substringBefore(": ") to it.groupValues[1] } }.toMap()
    val earlierLate = runLines(before).mapNotNull { l -> lateOf(l)?.let { l.substringBefore(": ") to it } }.toMap()
    val shown = lines.map { l ->
        val ms = LINE_MS.find(l) ?: return@map l
        val label = l.substringBefore(": ")
        earlier[label]?.takeIf { ms.groupValues[1].isNotEmpty() }?.let { was ->
            earlierLate[label]?.let { "$l (last time $was ms, $it late)" } ?: "$l (last time $was ms)"
        } ?: l
    }
    val head = runTime(before)?.let { "Last time is the check of $it." } ?: "Last time is the check before this one."
    return (shown.take(1) + head + shown.drop(1)).joinToString("\n")
}

/**
 * Round 55: the run's last line: in how many steps the app's own part of every frame of the middle try (the try each step's line is about) fit in
 * one frame of the screen it was drawn for (16.7 ms at 60 Hz, 8.3 ms at 120 Hz: [FrameTime.frameMs]), and how many of all the frames watched
 * were late. It names the screen's frame, so a run on a 120 Hz phone is read against 8.3 ms, not 16.7. Null when no frames were watched.
 */
fun summaryLine(steps: List<List<List<FrameTime>>>): String? {
    val drawn = steps.map { tries -> tries.filter { it.isNotEmpty() } }.filter { it.isNotEmpty() }
    if (drawn.isEmpty()) return null
    val within = drawn.count { tries ->
        val middle = tries.sortedBy { t -> t.maxOf { it.totalMs } }.let { it[it.size / 2] }
        middle.all { it.appMs <= it.frameMs }
    }
    val frames = drawn.flatten().flatten()
    val frame = frames.map { it.frameMs }.sorted()[frames.size / 2]
    val hz = (1000 / frame).roundToInt()
    return "In all: the app's own part within one frame in $within of ${drawn.size} steps (a frame is ${tenths(frame)} ms on this screen, $hz Hz); " +
        "${frames.count { it.late }} of ${frames.size} frames late"
}

/** A number of milliseconds to one decimal place, as "16.7". */
private fun tenths(ms: Double): String = (ms * 10).roundToInt().let { "${it / 10}.${it % 10}" }

/** How long each try is left to settle before it starts, so one try's tail is not counted in the next. */
private const val SETTLE = 600L
/** How long the frames are watched after a step, for what it set moving (a page's entrance) to finish. */
private const val WATCH_AFTER = 1000L
/** How long a finger rests on a row before the tap ends, about. */
private const val TAP = 90L
/** How many times each step is tried. */
private const val TRIES = 3

/** The first line: the app's version and the phone. */
private fun AppModel.speedHead(): String {
    val version = platform.appVersionName?.let { "Clean $it" } ?: "Clean"
    val build = if (platform.isDebuggable) ", debug build (slower than the one handed out)" else ""
    return listOf(version + build, platform.deviceLabel).filter { it.isNotEmpty() }.joinToString(", ")
}

/** Start-up: from the app's process starting to its first frame with the stored data in it. Very long when Android started the app in the background first (for a widget, say), so then it is not counted. */
fun startupLine(ms: Long?): String = when {
    ms == null || ms < 0 -> "Start-up: not measured on this phone"
    ms > 20_000 -> "Start-up: not measured (the app was started in the background before it was opened)"
    else -> "Start-up: $ms ms to the first full screen, when the app last started from scratch"
}

/**
 * One step's line from the frames drawn while it ran: the slowest frame as the eye saw it, the most the app's own thread spent on one frame
 * (when that is much less than the slowest, the time went on the phone drawing, the blur included), and how many frames were late.
 */
fun frameLine(label: String, frames: List<FrameTime>?): String {
    if (frames == null) return "$label: no frame times on this phone"
    if (frames.isEmpty()) return "$label: no frames drawn"
    val slowest = frames.maxOf { it.totalMs }.roundToInt()
    val app = frames.maxOf { it.appMs }.roundToInt()
    val late = frames.count { it.late }
    return "$label: slowest frame $slowest ms (the app's own part at most $app ms), $late of ${frames.size} frames late"
}

/**
 * Round 50: the line of a step tried more than once: the middle try by its slowest frame, then the slowest frames of the fastest and slowest
 * tries. Round 55: then the late frames of all the tries together, so a stutter in one try shows even when the middle try was smooth.
 */
fun triedLine(label: String, tries: List<List<FrameTime>>): String {
    val drawn = tries.filter { it.isNotEmpty() }.sortedBy { t -> t.maxOf { it.totalMs } }
    if (drawn.isEmpty()) return frameLine(label, emptyList())
    val line = frameLine(label, drawn[drawn.size / 2])
    if (drawn.size < 2) return line
    val low = drawn.first().maxOf { it.totalMs }.roundToInt()
    val high = drawn.last().maxOf { it.totalMs }.roundToInt()
    val all = drawn.flatten()
    return "$line (middle of ${drawn.size} tries, slowest frames $low to $high ms; ${all.count { it.late }} of ${all.size} frames late in all)"
}

/**
 * Tries a step [TRIES] times and gives its line. With [page], the step opens that page as a first visit does: what it worked out is
 * forgotten, its work starts as the finger would land and the page opens a tap later; [undo] (Back, by default) closes it again.
 */
private suspend fun AppModel.tried(
    steps: MutableList<List<List<FrameTime>>>, label: String, page: Screen? = null, after: Long = WATCH_AFTER, setUp: suspend () -> Unit = {}, undo: suspend () -> Unit = { back() },
    step: suspend () -> Unit = { open(page!!) },
): String {
    val tries = ArrayList<List<FrameTime>>()
    repeat(TRIES) {
        setUp()
        if (page != null) forgetPage(page)
        delay(SETTLE)
        val frames = watched(after) {
            if (page != null) { warm(page); delay(TAP) }
            step()
        }
        undo()
        if (frames == null) { delay(SETTLE); return frameLine(label, null) }
        tries += frames
    }
    delay(SETTLE)
    steps += tries
    return triedLine(label, tries)
}

/** Runs [step] with the frames watched, then waits [after] ms for what it set moving to finish. */
private suspend fun AppModel.watched(after: Long, step: suspend () -> Unit): List<FrameTime>? {
    val watch: FrameWatch = platform.watchFrames() ?: run { step(); return null }
    try {
        step()
        delay(after)
    } catch (e: Exception) {
        watch.stop()
        throw e
    }
    return watch.stop()
}

/** The exercise with the most workouts in the log. */
private fun AppModel.mostLogged(): String? =
    workouts.value.flatMap { w -> w.blocks.map { it.exercise }.distinct() }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
