package clean.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import clean.app.platform.NoticeRest
import clean.core.SetType
import clean.core.workoutNotifOn
import clean.core.workoutNotifText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * What the rest timer needs from the rest of the app (audit round 7: the first piece split out of [AppModel]). [AppModel] implements it;
 * a test implements it with a few fields, so the clock runs without Compose, a database or a phone.
 */
interface RestHost {
    /** The stored options (kv), read at the moment they are needed. */
    val options: Map<String, String>
    /** The profile the rest is kept for; null before one is known. */
    val activeId: Long?
    /** The workout in progress, if any. */
    val draft: Draft?
    /** The rest length set on [exercise] (-1 follows the app's default, 0 is off); null when it has no settings. */
    fun exerciseRest(exercise: String): Int?
    /** The look's accent as an ARGB int, for the notifications. */
    fun accent(): Int
    /** A haptic that checks Settings' Haptic ticks. */
    fun buzz(kind: Haptic)
    fun pulse(millis: Long)
    fun bell(tone: RestTone)
    fun scheduleRestAlert(end: Long, key: String?, total: Int, next: String?, inWorkoutNotice: Boolean, accent: Int, buzz: Boolean, tone: RestTone?)
    fun cancelRestAlert()
    fun postWorkoutNotice(name: String, since: Long, text: String?, rest: NoticeRest?, afterRest: Boolean)
    fun cancelWorkoutNotice()
    /** Reads a stored value. */
    suspend fun read(key: String): String?
    /** Writes a stored value, or removes it when [value] is null (not waited for). */
    fun write(key: String, value: String?)
    /** Back to the workout, unless it is already in front or there is none. */
    fun returnToWorkout()
}

/**
 * The rest timer and the stopwatch for timed sets: how long a rest is, its countdown with the pulses and bell, the alarm and notification that carry it
 * while the app is behind, and the stored copy that lets a restarted app carry on. Plain class: [scope] runs the countdown, [now] is the clock.
 */
class RestClock(
    private val scope: CoroutineScope,
    private val host: RestHost,
    private val now: () -> Long = ::currentMillis,
) {
    /** When the rest in progress ends, in clock milliseconds; null when none is running. */
    var restEnd by mutableStateOf<Long?>(null)
        private set
    /** How many rests have run out by themselves (not skipped) since the app started; the next set's row glows once on each (Active.kt). */
    var restRanOut by mutableIntStateOf(0)
        private set
    /** The whole length of the rest in progress, in seconds, for showing how much of it is left. */
    var restTotal by mutableStateOf(0)
        private set
    private var restJob: Job? = null

    /** Whether the activity is on screen; set from its onStart and onStop. */
    var started = true
    private var restOverAt = 0L

    /**
     * The rest after a set of [exercise]: the exercise's own length if it has one (off means off for
     * every set), else the length set for that [type] of set, else the one for all; a warm-up with no length
     * of its own has no rest (Settings, Rest by set type, brings one back; before 2026-12-01 it rested half as long as the others). After a hard set
     * (RPE 9 or more, or to failure) the extra time from Settings is added, to any rest that is not off.
     */
    fun restFor(exercise: String, type: SetType = SetType.NORMAL, rpe: String = ""): Int {
        val options = host.options
        val own = host.exerciseRest(exercise)?.takeIf { it >= 0 }
        if (own == 0) return 0
        val byType = when (type) {
            SetType.WARMUP -> "rest.warmup"
            SetType.FAILURE -> "rest.failure"
            SetType.DROP -> "rest.drop"
            SetType.NORMAL -> null
        }?.let { options[it]?.toIntOrNull() }
        val usual = own ?: (options["rest.seconds"]?.toIntOrNull() ?: 120)
        val base = byType ?: if (type == SetType.WARMUP) 0 else usual
        val hard = type == SetType.FAILURE || (parseNumber(rpe) ?: 0.0) >= 9.0
        return if (hard && base > 0) base + (options["rest.hard"]?.toIntOrNull() ?: 0) else base
    }

    /**
     * The rest after the first of a left and right pair is ticked, before the other side (kv `rest.sides`, seconds,
     * 60 unless set; 0 is none). An exercise whose own rest is off has none, as for any set.
     */
    fun restBetweenSides(exercise: String): Int {
        if (host.exerciseRest(exercise) == 0) return 0
        return host.options["rest.sides"]?.toIntOrNull() ?: 60
    }

    fun restKey() = host.activeId?.let { "draft:rest:$it" }
    /** Where the last rest ended is kept (ms, kv `draft:restover:<profile>`, left out of the options like the rest's own key); the workout notification's clock counts from it. */
    private fun restOverKey() = host.activeId?.let { "draft:restover:$it" }
    private fun storeRestOver(at: Long) {
        restOverAt = at
        val key = restOverKey() ?: return
        host.write(key, at.toString())
    }
    /** The in-app buzzes and bell sound only while the app is in front, or when no background alert is wanted, so nothing sounds twice. */
    private fun alertsHere() = started || host.options["rest.background"] != "on"

    /** How a rest ends (kv `feedback.restEnd`; before it was chosen, what the two older switches `rest.sound` and `rest.alert` said). */
    private fun restEndFeedback() = clean.core.restEndFeedback(host.options["feedback.restEnd"], host.options["rest.sound"], host.options["rest.alert"])

    /** [from] is when the rest began: now, or the tick it follows when a later change to the card brings it on, so only what is left of it runs. */
    fun startRest(seconds: Int, changing: Boolean = false, from: Long = now()) {
        restJob?.cancel()
        if (seconds <= 0 || from + seconds * 1000L <= now()) {
            // A rest stopped early (skipped) is over now.
            if (restEnd != null && seconds <= 0) storeRestOver(now())
            restEnd = null
        } else {
            restEnd = from + seconds * 1000L
            // Adding time to a rest makes it longer in all; taking time off leaves the bar where it was.
            if (!changing || seconds > restTotal) restTotal = seconds
            countDown()
        }
        storeRest()
        syncAlerts()
    }

    /** A rest that was running when the app was closed carries on (only the clock and the bar; nothing is written or posted). */
    fun restore(end: Long, total: Int) {
        restEnd = end
        restTotal = total
        countDown()
    }

    /** The same, written down and handed to the alarm and notification: a cancelled workout brought back with its rest. */
    fun resume(end: Long, total: Int) {
        restore(end, total)
        storeRest()
        syncAlerts()
    }

    private fun countDown() {
        val end = restEnd ?: return
        restJob = scope.launch {
            // The last five seconds are counted down, a pulse on each and a longer one on the last, and a bell as the rest ends.
            val seconds = ((end - now() + 999) / 1000).toInt().coerceAtLeast(0)
            val lead = minOf(5, seconds)
            delay((seconds - lead) * 1000L)
            for (left in lead downTo 1) {
                if (alertsHere() && restEndFeedback().vibrate) host.pulse(if (left == 1) 600 else 150)
                // E2: three soft ticks, one a second, for the last 3 s (Buzz already pulses through them; off with Haptic ticks).
                else if (left <= 3 && alertsHere()) host.buzz(Haptic.Tick)
                delay(1000)
            }
            if (alertsHere() && restEndFeedback().sound) host.bell(RestTone.of(host.options["rest.tone"]))
            // Rest over: a confirm unless the rest is set to Buzz, which pulses by itself.
            if (alertsHere() && !restEndFeedback().vibrate) host.buzz(Haptic.Confirm)
            restRanOut++
            // Any alarm set for a rest that ends while the app is behind is left to ring; it is cancelled when the app returns.
            storeRestOver(end)
            restEnd = null
            storeRest()
            syncWorkoutNotice()
            // Back to the workout, wherever in the app the rest was spent.
            if (host.options["rest.return"] != "off") host.returnToWorkout()
        }
    }

    /** The running rest is kept (under a `draft:` key, which the options flow leaves out) so a restarted app carries on with it. */
    private fun storeRest() {
        val key = restKey() ?: return
        val end = restEnd
        host.write(key, if (end == null) null else "$end|$restTotal")
    }

    /** Whether the workout notification is shown now: behind the app, with a workout of today in progress, unless Settings says no. */
    private fun noticeShown(d: Draft?) = !started && d != null && d.pastDate == null && workoutNotifOn(host.options["workout.notif"])

    /** Whether a rest running behind the app is shown inside the workout notification (its countdown and buttons) and not as a notification of its own. */
    private fun restInNotice() = noticeShown(host.draft) && restEnd != null && host.options["rest.background"] == "on"

    /** Behind the app a rest is carried by an alarm (if Settings asks for one); in front, or with no rest, there is none. */
    fun syncAlerts() {
        val end = restEnd
        if (!started && end != null && host.options["rest.background"] == "on") host.scheduleRestAlert(end, restKey(), restTotal, host.draft?.let { nextSetOf(it) }?.words(), restInNotice(), host.accent(), restEndFeedback().vibrate, if (restEndFeedback().sound) RestTone.of(host.options["rest.tone"]) else null) else host.cancelRestAlert()
        syncWorkoutNotice()
    }

    /** Behind the app the workout in progress is a notification (unless Settings says no); in front, or with none or one entered after the fact, there is none. A rest carried by an alarm is shown in it, so there is one notification. */
    fun syncWorkoutNotice() {
        if (!noticeShown(host.draft)) { host.cancelWorkoutNotice(); return }
        // The notice's clock counts from the last rest's end (read from the store, as the background receiver may have written it), else the workout's start; all of it is looked at again once that is read.
        val key = restOverKey()
        scope.launch {
            val stored = key?.let { host.read(it)?.toLongOrNull() } ?: 0L
            val d = host.draft
            if (!noticeShown(d) || d == null) { host.cancelWorkoutNotice(); return@launch }
            val since = maxOf(stored, restOverAt, d.startMillis)
            val next = nextSetOf(d)?.words()
            val end = restEnd
            if (restInNotice() && end != null) host.postWorkoutNotice(d.name, since, workoutNotifText(next, null), NoticeRest(end, restKey(), restTotal, next, host.accent()), false)
            else host.postWorkoutNotice(d.name, since, workoutNotifText(next, end?.let { localTimeOf(it) }), null, since > d.startMillis)
        }
    }

    /** Lengthens or shortens the rest in progress; shortened to nothing it just stops. */
    fun changeRest(bySeconds: Int) {
        val end = restEnd ?: return
        startRest(((end - now()) / 1000).toInt() + bySeconds, changing = true)
    }

    // --- Stopwatch for timed sets ---

    /** When the stopwatch of a timed set was started, in clock milliseconds; null when none runs. Not stored: it is gone with the app. */
    var stopwatchStart by mutableStateOf<Long?>(null)
        private set
    private var stopwatchBell: Job? = null

    /** Starts the clock if it is not running. [target] (seconds) is what it counts down to, with a bell on reaching it; null just counts up. */
    fun startStopwatch(target: Int? = null) {
        val begun = stopwatchStart ?: now().also { stopwatchStart = it }
        stopwatchBell?.cancel()
        val left = if (target == null) 0L else begun + target * 1000L - now()
        stopwatchBell = if (left <= 0) null else scope.launch {
            delay(left)
            host.bell(RestTone.of(host.options["rest.tone"]))
        }
    }

    /** Stops the clock and gives the whole seconds it counted. */
    fun stopStopwatch(): Int {
        val begun = stopwatchStart ?: return 0
        stopwatchBell?.cancel()
        stopwatchStart = null
        return ((now() - begun) / 1000).toInt()
    }
}
