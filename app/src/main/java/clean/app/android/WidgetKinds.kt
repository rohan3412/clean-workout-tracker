package clean.app

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.SystemClock
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import clean.core.DayMark
import clean.core.time.*
import clean.core.SetType
import clean.core.Workout
import clean.core.consistency
import clean.core.decodeTargets
import clean.core.durationLong
import clean.core.targetsOrDefault
import clean.core.weekMarks
import kotlinx.datetime.LocalDate

// B8 (audit 2026-12-16, WN-4, WN-5, WN-14): the three kinds of widget besides Today, each with layouts for the sizes it can be. The old receivers
// (Week, Days; Start, Next; Last, Since last workout) draw these, so a widget already on a home screen keeps working.

internal fun tap(context: Context, widget: CleanWidget, action: String, requestCode: Int = widget.javaClass.name.hashCode()): PendingIntent {
    val open = Intent(context, MainActivity::class.java).putExtra("widget", action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    return PendingIntent.getActivity(context, requestCode, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
}

/** The sizes the launcher chooses between from Android 12; before it, the plain card. */
private fun sized(widget: CleanWidget, context: Context, data: WidgetData, views: List<Pair<SizeF, () -> RemoteViews>>): RemoteViews =
    if (Build.VERSION.SDK_INT >= 31) RemoteViews(views.associate { (size, make) -> size to make() }) else widget.card(context, data)

private fun dim(colour: Int, alpha: Int) = (colour and 0x00FFFFFF) or (alpha shl 24)

// ---------------------------------------------------------------- Workout live

/** The running workout as the widget shows it. */
internal class LiveState(val name: String, val startMillis: Long?, val done: Int, val total: Int, val next: String?)

internal fun liveState(data: WidgetData): LiveState? {
    if (!data.inProgress) return null
    val draft = data.draft ?: return LiveState("Workout", null, 0, 0, null)
    val sets = draft.blocks.flatMap { b -> b.items.filterIsInstance<DraftSet>().filter { it.type != SetType.WARMUP }.map { b to it } }
    val next = sets.firstOrNull { !it.second.done }?.first?.exercise
    return LiveState(draft.name.ifBlank { "Workout" }, if (draft.pastDate == null) draft.startMillis else null, sets.count { it.second.done }, sets.size, next)
}

internal fun liveSignature(data: WidgetData): String {
    val s = liveState(data)
    return listOf(data.inProgress, if (s == null) upNext(data) else listOf(s.name, s.startMillis, s.done, s.total, s.next), data.colours, data.coloursNight).joinToString("\u0001")
}

internal fun liveViews(widget: CleanWidget, context: Context, data: WidgetData): RemoteViews = sized(widget, context, data, listOf(
    SizeF(110f, 40f) to { liveFill(context, data, R.layout.widget_live) },
    SizeF(110f, 110f) to { liveFill(context, data, R.layout.widget_live_2x2) },
))

internal fun liveViewsFor(context: Context, data: WidgetData, heightDp: Int): RemoteViews =
    liveFill(context, data, if (heightDp < 110) R.layout.widget_live else R.layout.widget_live_2x2)

private fun liveFill(context: Context, data: WidgetData, layout: Int): RemoteViews {
    ensureFormats(context)
    val look = Look.of(data)
    val big = layout == R.layout.widget_live_2x2
    val views = RemoteViews(context.packageName, layout)
    val state = liveState(data)
    val next = upNext(data)
    val named = next[3].isNotEmpty()
    look.paint(views, R.id.live_bg, "setColorFilter") { it.page }
    look.paint(views, R.id.live_play, "setColorFilter") { it.accent }
    look.paint(views, R.id.live_title, "setTextColor") { it.text }
    look.paint(views, R.id.live_clock, "setTextColor") { it.text }
    look.paint(views, R.id.live_head, "setTextColor") { it.muted }
    look.paint(views, R.id.live_sub, "setTextColor") { it.muted }
    look.paint(views, R.id.live_next, "setTextColor") { it.muted }
    look.paint(views, R.id.live_pill_bg, "setColorFilter") { it.accent }
    look.paint(views, R.id.live_pill_label, "setTextColor") { it.onAccent }
    look.paintTint(views, R.id.live_bar, "setProgressTintList") { it.accent }
    look.paintTint(views, R.id.live_bar, "setProgressBackgroundTintList") { dimFor(it.page, it.muted, 0x55) }
    val action: String
    if (state == null) {
        action = next[3].ifEmpty { "start" }
        val title = if (named) "Start ${next[1]}" else "Start workout"
        views.setTextViewText(R.id.live_title, title)
        views.setViewVisibility(R.id.live_title, View.VISIBLE)
        views.setViewVisibility(R.id.live_clock, View.GONE)
        views.setViewVisibility(R.id.live_play, View.VISIBLE)
        views.setTextViewText(R.id.live_head, "Up next")
        views.setTextViewText(R.id.live_sub, if (!named) "an empty one" else if (next[2].isBlank()) "Up next" else "Up next · ${next[2]}")
        views.setViewVisibility(R.id.live_next, View.GONE)
        views.setViewVisibility(R.id.live_bar, View.GONE)
        views.setViewVisibility(R.id.live_pill, if (big) View.VISIBLE else View.GONE)
        views.setTextViewText(R.id.live_pill_label, "Start")
        views.setContentDescription(R.id.live_root, title)
    } else {
        action = "workout"
        val sets = if (state.total > 0) "${state.done} of ${state.total} sets" else "one is in progress"
        views.setViewVisibility(R.id.live_title, View.GONE)
        views.setViewVisibility(R.id.live_play, View.GONE)
        if (state.startMillis != null) {
            views.setViewVisibility(R.id.live_clock, View.VISIBLE)
            views.setChronometer(R.id.live_clock, SystemClock.elapsedRealtime() - (System.currentTimeMillis() - state.startMillis).coerceAtLeast(0), null, true)
        } else views.setViewVisibility(R.id.live_clock, View.GONE)
        views.setTextViewText(R.id.live_head, "In progress")
        views.setTextViewText(R.id.live_sub, if (state.total > 0) "${state.name} · $sets" else state.name)
        views.setTextViewText(R.id.live_next, state.next?.let { "Next: $it" } ?: "")
        views.setViewVisibility(R.id.live_next, if (state.next != null) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.live_bar, if (state.total > 0) View.VISIBLE else View.GONE)
        if (state.total > 0) views.setProgressBar(R.id.live_bar, state.total, state.done, false)
        views.setViewVisibility(R.id.live_pill, View.VISIBLE)
        views.setTextViewText(R.id.live_pill_label, "Resume")
        views.setContentDescription(R.id.live_root, "Resume ${state.name}, $sets")
    }
    views.setOnClickPendingIntent(R.id.live_root, tap(context, StartWidget(), action))
    return views
}

// ---------------------------------------------------------------- Week ring

internal fun weekSignature(data: WidgetData): String {
    val today = LocalDate.now()
    val c = consistency(data.workouts, targetsOrDefault(decodeTargets(data.goal), data.workouts, today), today)
    return listOf(c.now.count, c.now.target, c.streak.length, noWeeklyGoal(data), weekMarks(today, data.workouts.mapTo(HashSet()) { it.day }), data.colours, data.coloursNight).joinToString("\u0001")
}

/** No weekly target has been set: the ring counts against a default, and says so with a line asking for one (B8 gap, 2026-12-21). */
internal fun noWeeklyGoal(data: WidgetData) = decodeTargets(data.goal).isEmpty()

internal fun weekViews(widget: CleanWidget, context: Context, data: WidgetData): RemoteViews = sized(widget, context, data, listOf(
    SizeF(110f, 40f) to { widget.card(context, data) },
    SizeF(110f, 110f) to { weekFill(context, data, R.layout.widget_week_2x2) },
    SizeF(250f, 40f) to { weekFill(context, data, R.layout.widget_week_4x1) },
    SizeF(250f, 110f) to { weekFill(context, data, R.layout.widget_week_2x2) },
))

internal fun weekViewsFor(widget: CleanWidget, context: Context, data: WidgetData, widthDp: Int, heightDp: Int): RemoteViews = when {
    heightDp < 110 && widthDp < 250 -> widget.card(context, data)
    heightDp < 110 -> weekFill(context, data, R.layout.widget_week_4x1)
    else -> weekFill(context, data, R.layout.widget_week_2x2)
}

private val DAY_IDS = listOf(
    R.id.day0_letter to R.id.day0_dot, R.id.day1_letter to R.id.day1_dot, R.id.day2_letter to R.id.day2_dot, R.id.day3_letter to R.id.day3_dot,
    R.id.day4_letter to R.id.day4_dot, R.id.day5_letter to R.id.day5_dot, R.id.day6_letter to R.id.day6_dot,
)

private fun weekFill(context: Context, data: WidgetData, layout: Int): RemoteViews {
    ensureFormats(context)
    val look = Look.of(data)
    val today = LocalDate.now()
    val c = consistency(data.workouts, targetsOrDefault(decodeTargets(data.goal), data.workouts, today), today)
    val count = c.now.count
    val target = c.now.target
    val met = count >= target
    val streak = c.streak.length
    val views = RemoteViews(context.packageName, layout)
    look.paint(views, R.id.week_bg, "setColorFilter") { it.page }
    look.paintTint(views, R.id.week_ring, "setProgressTintList") { it.accent }
    look.paintTint(views, R.id.week_ring, "setProgressBackgroundTintList") { dimFor(it.page, it.muted, 0x55) }
    views.setProgressBar(R.id.week_ring, target, count.coerceAtMost(target), false)
    views.setTextViewText(R.id.week_count, if (met) "✓" else "$count/$target")
    look.paint(views, R.id.week_count, "setTextColor") { it.text }
    views.setContentDescription(R.id.week_ring, "$count of $target workouts this week")
    val noGoal = noWeeklyGoal(data)
    views.setTextViewText(R.id.week_label, if (noGoal) "Set a weekly goal" else if (met) "goal met" else "this week")
    look.paint(views, R.id.week_label, "setTextColor") { it.muted }
    views.setTextViewText(R.id.week_chip, "★ $streak wk")
    views.setViewVisibility(R.id.week_chip, if (streak > 0) View.VISIBLE else View.GONE)
    look.paint(views, R.id.week_chip, "setTextColor") { it.accent }
    views.setContentDescription(R.id.week_chip, "$streak week streak")
    views.setTextViewText(R.id.week_line, if (noGoal) "Set a weekly goal" else "$count of $target this week")
    look.paint(views, R.id.week_line, "setTextColor") { it.text }
    views.setTextViewText(R.id.week_streak, "$streak week streak")
    look.paint(views, R.id.week_streak, "setTextColor") { it.muted }
    val trained = data.workouts.mapTo(HashSet()) { it.day }
    for ((i, mark) in weekMarks(today, trained).withIndex()) {
        val (letter, dot) = DAY_IDS[i]
        val day = weekdayName(i)
        views.setTextViewText(letter, day.take(1))
        val ring = mark == DayMark.TODAY || mark == DayMark.FUTURE
        val word = when (mark) { DayMark.TRAINED -> "trained"; DayMark.TODAY -> "today"; DayMark.PAST -> "rest"; DayMark.FUTURE -> "to come" }
        views.setImageViewResource(dot, if (ring) R.drawable.widget_ring else R.drawable.widget_dot)
        look.paint(views, dot, "setColorFilter") {
            when (mark) { DayMark.TRAINED, DayMark.TODAY -> it.accent; DayMark.PAST -> dimFor(it.page, it.muted, 0x55); DayMark.FUTURE -> dimFor(it.page, it.muted, 0x70) }
        }
        look.paint(views, letter, "setTextColor") {
            when (mark) { DayMark.TRAINED -> it.text; DayMark.TODAY -> it.accent; DayMark.PAST -> it.muted; DayMark.FUTURE -> dimFor(it.page, it.muted, 0x90) }
        }
        views.setContentDescription(letter, "$day, $word")
        val calendar = tap(context, WeekWidget(), "calendar", "week.day$i".hashCode())
        views.setOnClickPendingIntent(letter, calendar)
        views.setOnClickPendingIntent(dot, calendar)
    }
    views.setOnClickPendingIntent(R.id.week_root, tap(context, WeekWidget(), "week"))
    return views
}

// ---------------------------------------------------------------- Last workout

/** The score that ranks sets, as [clean.core.bestSetOf] does (Epley, no rep limit). */
private fun score(weight: Double?, reps: Int?) = (weight ?: 0.0) * (1 + (reps ?: 0) / 30.0)

/** A line of the last workout: the exercise with its best set, and whether that set beat everything done before in that exercise. */
internal class LastLine(val text: String, val pr: Boolean)

internal fun lastLines(data: WidgetData): List<LastLine> {
    val workouts = data.workouts
    val last = workouts.lastOrNull() ?: return emptyList()
    val before = workouts.dropLast(1)
    return last.blocks.mapNotNull { block ->
        val best = block.bestSet ?: return@mapNotNull null
        val earlier = before.flatMap { w -> w.blocks.filter { it.exercise == block.exercise }.mapNotNull { it.bestSet } }
        val pr = earlier.isNotEmpty() && score(best.weight, best.reps) > earlier.maxOf { score(it.weight, it.reps) }
        val weight = best.weight?.takeIf { it > 0 }
        val text = when {
            weight != null && best.reps != null -> data.shownUnitOf(block.exercise).let { unit -> "${block.exercise} ${showWeight(weight, unit)} $unit x ${best.reps}" }
            best.reps != null -> "${block.exercise} ${best.reps} reps"
            else -> block.exercise
        }
        LastLine(text, pr)
    }.take(2)
}

private fun lastDay(day: String): String = java.time.LocalDate.parse(day).format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM"))

internal fun lastSignature(data: WidgetData): String {
    val last = data.workouts.lastOrNull()
    return listOf(last?.name, last?.day, last?.durationSeconds, lastLines(data).map { it.text to it.pr }, data.colours, data.coloursNight).joinToString("\u0001")
}

internal fun lastViews(widget: CleanWidget, context: Context, data: WidgetData): RemoteViews = sized(widget, context, data, listOf(
    SizeF(110f, 40f) to { widget.card(context, data) },
    SizeF(110f, 110f) to { lastFill(context, data) },
))

internal fun lastViewsFor(widget: CleanWidget, context: Context, data: WidgetData, heightDp: Int): RemoteViews =
    if (heightDp < 110) widget.card(context, data) else lastFill(context, data)

private fun lastFill(context: Context, data: WidgetData): RemoteViews {
    ensureFormats(context)
    val look = Look.of(data)
    val views = RemoteViews(context.packageName, R.layout.widget_last_2x2)
    val last = data.workouts.lastOrNull()
    look.paint(views, R.id.last_bg, "setColorFilter") { it.page }
    look.paint(views, R.id.last_head, "setTextColor") { it.muted }
    look.paint(views, R.id.last_name, "setTextColor") { it.text }
    look.paint(views, R.id.last_sub, "setTextColor") { it.muted }
    look.paint(views, R.id.last_rule, "setColorFilter") { dimFor(it.page, it.muted, 0x55) }
    look.paint(views, R.id.last_line1, "setTextColor") { it.text }
    look.paint(views, R.id.last_line2, "setTextColor") { it.text }
    views.setTextViewText(R.id.last_head, "Last workout")
    val lines = lastLines(data)
    views.setTextViewText(R.id.last_name, last?.name ?: "No workouts yet")
    views.setTextViewText(R.id.last_sub, last?.let { "${lastDay(it.day)} · ${durationLong(it.durationSeconds / 60)}" } ?: "")
    for ((i, ids) in listOf(R.id.last_line1 to R.id.last_pr1, R.id.last_line2 to R.id.last_pr2).withIndex()) {
        val line = lines.getOrNull(i)
        views.setTextViewText(ids.first, line?.text ?: "")
        views.setViewVisibility(ids.second, if (line?.pr == true) View.VISIBLE else View.GONE)
        if (line?.pr == true) views.setContentDescription(ids.second, "personal record")
    }
    views.setOnClickPendingIntent(R.id.last_root, tap(context, LastWidget(), if (last == null) "" else "last"))
    return views
}

/** A dimmed [muted] for rings, dots and letters; [alpha] is for a dark card. */
internal fun dimFor(page: Int, muted: Int, alpha: Int): Int {
    val light = (0.299 * Color.red(page) + 0.587 * Color.green(page) + 0.114 * Color.blue(page)) > 140
    return dim(muted, if (light) (alpha + 0x30).coerceAtMost(0xFF) else alpha)
}
