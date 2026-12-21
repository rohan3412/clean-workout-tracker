// Kept in package clean.app although the file is with the other Android code: the home-screen widgets the user has placed are stored by these class names.
package clean.app


import clean.core.time.*
import android.graphics.drawable.Icon
import android.content.pm.ShortcutManager
import android.content.pm.ShortcutInfo
import android.app.PendingIntent
import android.net.Uri
import android.view.View
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.os.Build
import clean.app.android.AppIcon
import clean.app.android.AndroidPlatform
import clean.app.data.CleanDb
import clean.app.data.open
import clean.core.DayMark
import clean.core.ShortcutKind
import clean.core.decodeArgb
import clean.core.shortcutsShown
import clean.core.weekMarks
import clean.core.TemplateRef
import clean.core.Workout
import clean.core.ProgramTemplateRow
import clean.core.rotationOf
import clean.core.upNextTemplate
import clean.core.buildWorkouts
import clean.core.consistency
import clean.core.decodeTargets
import clean.core.targetsOrDefault
import kotlinx.datetime.LocalDate
import kotlinx.coroutines.runBlocking

/** What the home-screen widgets are filled from: the active profile's workouts and templates, read straight from the database. */
class WidgetData(
    val workouts: List<Workout>,
    /** Id, name and folder. */
    val templates: List<Triple<Long, String, String>>,
    val inProgress: Boolean,
    /** The weekly target as stored (kv `goal.week:<profileId>`). */
    val goal: String? = null,
    /** The hidden legacy weekly program as stored (kv `program:<profileId>`); nothing reads it any more, Up next goes by the current program's rotation. */
    val program: String? = null,
    /** The overall exercise the user stored for an exercise, by exercise name. */
    val overalls: Map<String, String> = emptyMap(),
    /** The look's colours as stored (kv `widget.colors`, see [TodayColours]). */
    val colours: String? = null,
    /** The current program's templates in order (kv `programs.current:<profileId>`), empty for none: what Up next goes round. */
    val rotation: List<Triple<Long, String, String>> = emptyList(),
    /** The night set of the colours when the theme is "phone" (kv `widget.colors.dark`), else null. */
    val coloursNight: String? = null,
    /** The running workout as stored (kv `draft:<profileId>`), null for none: its name, start and sets are what Workout live shows. */
    val draftJson: String? = null,
    /** The profile's unit, `kg` or `lb`. */
    val unit: String = "kg",
    /** Kv `units.keep` is "on": weights show in the unit each exercise is logged in. */
    val keepUnits: Boolean = false,
    /** The unit an exercise is logged in where it differs from the profile's, by exercise name. */
    val units: Map<String, String> = emptyMap(),
) {
    /** The unit a weight of [exercise] is shown in, as the app's History and exercise pages choose it (`AppModel.shownUnitOf`). */
    fun shownUnitOf(exercise: String): String = if (keepUnits) units[exercise] ?: unit else unit

    /** The running workout, null when none runs or it cannot be read. */
    val draft: Draft? by lazy { draftJson?.let { runCatching { Draft.fromJson(it) }.getOrNull() } }

    companion object {
        fun load(context: Context): WidgetData = runBlocking {
            ensureFormats(context)
            val dao = CleanDb.open(context).dao()
            val id = dao.get("active")?.toLongOrNull() ?: return@runBlocking WidgetData(emptyList(), emptyList(), false)
            val templates = dao.templatesNow(id)
            val draftJson = dao.get("draft:$id")
            val settings = dao.settingsNow(id)
            WidgetData(
                buildWorkouts(dao.rowsNow(id).map { it.toRow() }), templates.filter { it.programId == 0L }.map { Triple(it.id, it.name, it.folder) }, draftJson != null, dao.get("goal.week:$id"),
                dao.get("program:$id"), settings.filter { it.overall.isNotEmpty() }.associate { it.name to it.overall },
                dao.get("widget.colors"), rotationOf(templates.map { ProgramTemplateRow(it.id, it.name, it.programId, it.copyOf, it.position, it.programNote) }, dao.get("programs.current:$id")?.toLongOrNull() ?: 0).map { Triple(it.id, it.name, "") }, dao.get("widget.colors.dark"), draftJson,
                dao.profilesNow().firstOrNull { it.id == id }?.unit ?: "kg", dao.get("units.keep") == "on", settings.mapNotNull { s -> s.unit?.let { s.name to it } }.toMap(),
            )
        }
    }
}

private fun ago(day: String): String = when (val days = ChronoUnit.DAYS.between(LocalDate.parse(day), LocalDate.now())) {
    // A workout dated after today (a clock set back, an imported future date) is "today", not "-1 days ago".
    in Long.MIN_VALUE..0L -> "today"
    1L -> "yesterday"
    else -> "$days days ago"
}

/**
 * A home-screen widget: three lines of text on a dark tile. Each kind says what its lines are and
 * what a tap does (an action for [AppModel.widgetAction]). They are redrawn when a workout is
 * saved, deleted, started or cancelled, and every half hour.
 */
abstract class CleanWidget : AppWidgetProvider() {
    /** Title, main line, small line, and the action a tap sends to the app. */
    abstract fun content(data: WidgetData): List<String>

    /** Everything this widget shows from [data], as text (Round 48): when the app's refresh finds it the same as last drawn, the widget is left alone. */
    open fun signature(data: WidgetData): String = content(data).joinToString("\u0001") + "\u0001" + lookSignature(data)

    /** The widget as it is drawn from [data]. */
    open fun build(context: Context, data: WidgetData): RemoteViews = card(context, data)

    /** The widget as it is drawn when it is [widthDp] by [heightDp] (what the launcher picks from the sizes of [build]). */
    open fun buildFor(context: Context, data: WidgetData, widthDp: Int, heightDp: Int): RemoteViews = build(context, data)

    /** The shared card in the look's colours (by day and by night): three lines of text and a tap. */
    internal fun card(context: Context, data: WidgetData): RemoteViews {
        ensureFormats(context)
        val (title, main, small, action) = content(data)
        val views = RemoteViews(context.packageName, R.layout.widget)
        val look = Look.of(data)
        views.setTextViewText(R.id.widget_title, title)
        views.setTextViewText(R.id.widget_main, main)
        views.setTextViewText(R.id.widget_small, small)
        look.paint(views, R.id.widget_bg, "setColorFilter") { it.page }
        look.paint(views, R.id.widget_title, "setTextColor") { it.muted }
        look.paint(views, R.id.widget_main, "setTextColor") { it.text }
        look.paint(views, R.id.widget_small, "setTextColor") { it.accent }
        val open = Intent(context, MainActivity::class.java).putExtra("widget", action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context, javaClass.name.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        return views
    }

    /** Draws this widget on each of [ids] from [data], which the caller has already read. */
    open fun render(context: Context, manager: AppWidgetManager, ids: IntArray, data: WidgetData) {
        val views = build(context, data)
        for (id in ids) manager.updateAppWidget(id, views)
    }

    /** What [build] draws from besides [content]: the look's colours, day and night. */
    open fun lookSignature(data: WidgetData): String = "${data.colours}\u0001${data.coloursNight}"

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        WidgetMidnight.schedule(context)
        val pending = goAsync()
        Thread {
            try {
                val data = WidgetData.load(context)
                render(context, manager, ids, data)
                noteDrawn(context, manager, this, ids, data)
            } catch (e: Exception) {
                // A widget that cannot be filled keeps what it showed before.
            } finally {
                pending.finish()
            }
        }.start()
    }

    override fun onEnabled(context: Context) = WidgetMidnight.schedule(context)

    override fun onDisabled(context: Context) {
        if (!anyWidget(context)) WidgetMidnight.cancel(context)
    }
}

/** This week's workouts against the weekly target and the streak of weeks that met it, as the Profile tab has them; opens the week's report. */
class WeekWidget : CleanWidget() {
    override fun build(context: Context, data: WidgetData) = weekViews(this, context, data)
    override fun buildFor(context: Context, data: WidgetData, widthDp: Int, heightDp: Int) = weekViewsFor(this, context, data, widthDp, heightDp)
    override fun signature(data: WidgetData) = weekSignature(data)
    override fun content(data: WidgetData): List<String> {
        val today = LocalDate.now()
        val c = consistency(data.workouts, targetsOrDefault(decodeTargets(data.goal), data.workouts, today), today)
        return listOf("This week", "${c.now.count} of ${c.now.target}", "${c.streak.length} week streak", "week")
    }
}

/** Starts an empty workout, or goes back to the one in progress. */
class StartWidget : CleanWidget() {
    override fun build(context: Context, data: WidgetData) = liveViews(this, context, data)
    override fun buildFor(context: Context, data: WidgetData, widthDp: Int, heightDp: Int) = liveViewsFor(context, data, heightDp)
    override fun signature(data: WidgetData) = liveSignature(data)
    override fun content(data: WidgetData) =
        listOf("Clean", if (data.inProgress) "Resume workout" else "Start workout", if (data.inProgress) "one is in progress" else "an empty one", "start")
}

/** The last workout done; opens it. */
class LastWidget : CleanWidget() {
    override fun build(context: Context, data: WidgetData) = lastViews(this, context, data)
    override fun buildFor(context: Context, data: WidgetData, widthDp: Int, heightDp: Int) = lastViewsFor(this, context, data, heightDp)
    override fun signature(data: WidgetData) = lastSignature(data)
    override fun content(data: WidgetData): List<String> {
        val last = data.workouts.lastOrNull() ?: return listOf("Last workout", "None yet", "", "")
        return listOf("Last workout", last.name, "${ago(last.day)} · ${duration(last.durationSeconds)}", "last")
    }
}

/** The program's next training day when there is a program, else the template that has waited longest; a tap starts it. */
class NextWidget : CleanWidget() {
    override fun build(context: Context, data: WidgetData) = liveViews(this, context, data)
    override fun buildFor(context: Context, data: WidgetData, widthDp: Int, heightDp: Int) = liveViewsFor(context, data, heightDp)
    override fun signature(data: WidgetData) = liveSignature(data)
    override fun content(data: WidgetData) = upNext(data)
}

/** Title, name, small line and action of what comes next, as the Today card works it out; also what the Today widget and the Start shortcut name. */
internal fun upNext(data: WidgetData): List<String> {
    val today = LocalDate.now()
    // See [upNextTemplate]: with a current program, the rotation through its templates; without one, the template done longest ago among those used lately.
    val next = upNextTemplate(data.templates.map { TemplateRef(it.first, it.second, it.third) }, data.workouts, data.rotation.map { TemplateRef(it.first, it.second, it.third) }, today)
        ?: return listOf("Up next", "No template yet", "", "")
    return listOf(if (next.fromSplit) "Up next · current split" else "Up next", next.template.name, next.reason, "template:${next.template.id}")
}

/** The look's colours the Today widget is drawn in, kept in kv `widget.colors` (page, raised, text, muted, accent, on accent: ARGB) so a widget redrawn with the app gone still has them. */
class TodayColours(val page: Int, val raised: Int, val text: Int, val muted: Int, val accent: Int, val onAccent: Int) {
    companion object {
        /** The dark tile the other widgets use, until the app has stored the look. */
        private val DARK = TodayColours(0xFF121316.toInt(), 0xFF1E2025.toInt(), 0xFFF2F3F5.toInt(), 0xFFA0A4AE.toInt(), 0xFF8AB4FF.toInt(), 0xFF000000.toInt())
        fun of(stored: String?): TodayColours = decodeArgb(stored, 6)?.let { TodayColours(it[0], it[1], it[2], it[3], it[4], it[5]) } ?: DARK

        /** The night set stored beside the day one with the theme "phone"; null when there is none. */
        fun ofNight(stored: String?): TodayColours? = decodeArgb(stored, 6)?.let { TodayColours(it[0], it[1], it[2], it[3], it[4], it[5]) }
    }

    fun list() = listOf(page, raised, text, muted, accent, onAccent)
}

private fun withAlpha(colour: Int, alpha: Int) = (colour and 0x00FFFFFF) or (alpha shl 24)

/**
 * The look's colours for a widget: the day set, and from Android 12 the night set too when the theme is "phone" (the launcher picks the set
 * itself when the phone's mode changes). [paint] sets a colour through [method] of a view as [colour] picks it from a set.
 */
internal class Look(val day: TodayColours, val night: TodayColours?) {
    companion object {
        fun of(data: WidgetData) = Look(TodayColours.of(data.colours), if (Build.VERSION.SDK_INT >= 31) TodayColours.ofNight(data.coloursNight) else null)
    }

    fun paint(views: RemoteViews, id: Int, method: String, colour: (TodayColours) -> Int) {
        if (night != null && Build.VERSION.SDK_INT >= 31) views.setColorInt(id, method, colour(day), colour(night)) else views.setInt(id, method, colour(day))
    }
}

/** Sets a tint list (a progress bar's) the same way as [Look.paint], each set as one colour. */
internal fun Look.paintTint(views: RemoteViews, id: Int, method: String, colour: (TodayColours) -> Int) {
    if (Build.VERSION.SDK_INT < 31) return
    val d = android.content.res.ColorStateList.valueOf(colour(day))
    views.setColorStateList(id, method, d, night?.let { android.content.res.ColorStateList.valueOf(colour(it)) } ?: d)
}

/** The Today layout for a widget [widthDp] by [heightDp] (a cell is about 73 dp): name and button only, plus the week's dots, plus the streak and the week line. */
internal fun todayLayoutFor(widthDp: Int, heightDp: Int): Int = when {
    widthDp < 250 -> R.layout.widget_today_2x1
    heightDp < 110 -> R.layout.widget_today_4x1
    else -> R.layout.widget_today
}

/**
 * Today's template and a Start button, the seven days of the week and the week streak, in the colours of the look (stored by the
 * app whenever the look changes). The slot is the one the Today card shows; with a workout running the button reads Resume.
 */
class TodayWidget : CleanWidget() {
    /** Unused: this widget draws its own layout. */
    override fun content(data: WidgetData): List<String> = emptyList()

    private val dayIds = listOf(
        R.id.day0_letter to R.id.day0_dot, R.id.day1_letter to R.id.day1_dot, R.id.day2_letter to R.id.day2_dot, R.id.day3_letter to R.id.day3_dot,
        R.id.day4_letter to R.id.day4_dot, R.id.day5_letter to R.id.day5_dot, R.id.day6_letter to R.id.day6_dot,
    )

    /** What [build] draws from: the slot, the streak, the week's dots and the look's colours. */
    override fun signature(data: WidgetData): String {
        val today = LocalDate.now()
        val streak = consistency(data.workouts, targetsOrDefault(decodeTargets(data.goal), data.workouts, today), today).streak.length
        val marks = weekMarks(today, data.workouts.mapTo(HashSet()) { it.day })
        return listOf(data.inProgress, upNext(data), streak, marks, data.colours, data.coloursNight).joinToString("\u0001")
    }

    /** The widget as it is drawn from [data]: on Android 12 and later all three layouts, the launcher picking by the size it gives the widget; before, the 4 by 2 one. */
    override fun build(context: Context, data: WidgetData): RemoteViews =
        if (Build.VERSION.SDK_INT >= 31) RemoteViews(mapOf(
            android.util.SizeF(110f, 40f) to fill(context, data, R.layout.widget_today_2x1),
            android.util.SizeF(250f, 40f) to fill(context, data, R.layout.widget_today_4x1),
            android.util.SizeF(250f, 110f) to fill(context, data, R.layout.widget_today),
        )) else fill(context, data, R.layout.widget_today)

    /** The layout for a widget of this size, drawn from [data]. */
    override fun buildFor(context: Context, data: WidgetData, widthDp: Int, heightDp: Int): RemoteViews = fill(context, data, todayLayoutFor(widthDp, heightDp))

    private fun fill(context: Context, data: WidgetData, layout: Int): RemoteViews {
        ensureFormats(context)
        val look = Look.of(data)
        val next = upNext(data)
        val today = LocalDate.now()
        val running = data.inProgress
        val action = if (running) "workout" else next[3].ifEmpty { "start" }
        val c = consistency(data.workouts, targetsOrDefault(decodeTargets(data.goal), data.workouts, today), today)
        val streak = c.streak.length
        val views = RemoteViews(context.packageName, layout)
        fun paint(id: Int, method: String, colour: (TodayColours) -> Int) = look.paint(views, id, method, colour)
        paint(R.id.today_bg, "setColorFilter") { it.page }
        paint(R.id.today_pill, "setColorFilter") { it.accent }
        views.setTextViewText(R.id.today_title, if (running) "In progress" else "Today")
        paint(R.id.today_title, "setTextColor") { it.muted }
        views.setTextViewText(R.id.today_streak, "$streak wk streak")
        paint(R.id.today_streak, "setTextColor") { it.accent }
        views.setContentDescription(R.id.today_streak, "$streak week streak")
        views.setTextViewText(R.id.today_week_line, "${c.now.count} of ${c.now.target} this week")
        paint(R.id.today_week_line, "setTextColor") { it.muted }
        val first = !running && data.workouts.isEmpty() && data.templates.isEmpty()
        views.setTextViewText(R.id.today_name, if (running) "Workout" else if (first) "Start your first workout" else next[1])
        paint(R.id.today_name, "setTextColor") { it.text }
        views.setTextViewText(R.id.today_note, if (running) "one is in progress" else next[2])
        paint(R.id.today_note, "setTextColor") { it.muted }
        views.setTextViewText(R.id.today_start_label, if (running) "Resume" else "Start")
        paint(R.id.today_start_label, "setTextColor") { it.onAccent }
        val trained = data.workouts.mapTo(HashSet()) { it.day }
        for ((i, mark) in weekMarks(today, trained).withIndex()) {
            val (letter, dot) = dayIds[i]
            val day = weekdayName(i)
            views.setTextViewText(letter, day.take(1))
            // The dot, its letter, whether it is a ring, and the word for the day.
            val ring = mark == DayMark.TODAY || mark == DayMark.FUTURE
            val word = when (mark) { DayMark.TRAINED -> "trained"; DayMark.TODAY -> "today"; DayMark.PAST -> "rest"; DayMark.FUTURE -> "to come" }
            views.setImageViewResource(dot, if (ring) R.drawable.widget_ring else R.drawable.widget_dot)
            paint(dot, "setColorFilter") {
                when (mark) { DayMark.TRAINED, DayMark.TODAY -> it.accent; DayMark.PAST -> dimFor(it.page, it.muted, 0x55); DayMark.FUTURE -> dimFor(it.page, it.muted, 0x70) }
            }
            paint(letter, "setTextColor") {
                when (mark) { DayMark.TRAINED -> it.text; DayMark.TODAY -> it.accent; DayMark.PAST -> it.muted; DayMark.FUTURE -> dimFor(it.page, it.muted, 0x90) }
            }
            views.setContentDescription(letter, "$day, $word")
            // A tap on a day (its letter or its dot) opens the calendar; one request code each, so the taps do not replace each other.
            val calendar = tap(context, this, "calendar", "today.day$i".hashCode())
            views.setOnClickPendingIntent(letter, calendar)
            views.setOnClickPendingIntent(dot, calendar)
        }
        val open = Intent(context, MainActivity::class.java).putExtra("widget", action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val tap = PendingIntent.getActivity(context, javaClass.name.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        views.setOnClickPendingIntent(R.id.today_root, tap)
        views.setOnClickPendingIntent(R.id.today_start, tap)
        views.setContentDescription(R.id.today_start, if (running) "Resume workout" else "Start ${next[1]}".takeIf { next[3].isNotEmpty() } ?: "Start workout")
        return views
    }
}

/** The last seven days as dots, filled on the days with a workout; opens the calendar. */
class DaysWidget : CleanWidget() {
    override fun build(context: Context, data: WidgetData) = weekViews(this, context, data)
    override fun buildFor(context: Context, data: WidgetData, widthDp: Int, heightDp: Int) = weekViewsFor(this, context, data, widthDp, heightDp)
    override fun signature(data: WidgetData) = weekSignature(data)
    override fun content(data: WidgetData): List<String> {
        val days = data.workouts.mapTo(HashSet()) { it.day }
        val week = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()).toString() in days }
        return listOf("Last 7 days", "${week.count { it }} of 7 days", "trained", "calendar")
    }
}

/** How long ago the last workout was, for a nudge; opens the app. */
class RestDaysWidget : CleanWidget() {
    override fun build(context: Context, data: WidgetData) = lastViews(this, context, data)
    override fun buildFor(context: Context, data: WidgetData, widthDp: Int, heightDp: Int) = lastViewsFor(this, context, data, heightDp)
    override fun signature(data: WidgetData) = lastSignature(data)
    override fun content(data: WidgetData): List<String> {
        val last = data.workouts.lastOrNull() ?: return listOf("Since last workout", NONE, "", "")
        val days = ChronoUnit.DAYS.between(LocalDate.parse(last.day), LocalDate.now())
        return listOf("Since last workout", if (days == 0L) "Trained today" else "$days ${if (days == 1L) "day" else "days"}", last.name, "last")
    }
}

private val WIDGETS: List<CleanWidget> = listOf(WeekWidget(), StartWidget(), LastWidget(), NextWidget(), DaysWidget(), RestDaysWidget(), TodayWidget())

/**
 * The launcher icon's shortcuts: Start, Resume (while a workout runs) and Log weight. Start names the template the Today card
 * would start, Resume shows only while a workout runs, Log bodyweight opens the weight ruler. The links are the app's own, `clean://`.
 */
internal fun applyShortcuts(context: Context, data: WidgetData) {
    val next = upNext(data)
    val named = next[3].isNotEmpty()
    fun open(link: Uri?, action: String?): Intent = Intent(Intent.ACTION_VIEW, link, context, MainActivity::class.java).also { if (action != null) it.putExtra("widget", action) }
    // Shortcuts name the launcher activity they belong to: the icon alias that is enabled now (AppIcon), since a disabled alias takes its shortcuts with it.
    val activity = AppIcon.enabledComponent(context)
    fun build(kind: ShortcutKind, rank: Int): ShortcutInfo {
        // Some launchers show only the short label, and a bare "Pull" beside the app icon is unclear: "Start Pull" when it fits in 24 (B4, WN-26).
        val (short, long, intent) = when (kind) {
            ShortcutKind.START -> Triple(if (named) "Start ${next[1]}".takeIf { it.length <= 24 } ?: next[1].take(24) else "Start workout", if (named) "Start ${next[1]}".take(40) else "Start workout", open(null, if (named) next[3] else "start"))
            ShortcutKind.RESUME -> Triple("Resume workout", "Resume workout", open(Uri.parse("clean://resume"), null))
            ShortcutKind.WEIGHT -> Triple("Log bodyweight", "Log bodyweight", open(Uri.parse("clean://weight"), null))
        }
        // One glyph each, so the long-press menu is not three copies of the app icon (B4, WN-10).
        val glyph = when (kind) { ShortcutKind.START -> R.drawable.ic_shortcut_start; ShortcutKind.RESUME -> R.drawable.ic_shortcut_resume; ShortcutKind.WEIGHT -> R.drawable.ic_shortcut_weight }
        return ShortcutInfo.Builder(context, kind.key).setShortLabel(short).setLongLabel(long).setRank(rank).setActivity(activity)
            .setIcon(Icon.createWithResource(context, glyph)).setIntent(intent).build()
    }
    val manager = context.getSystemService(ShortcutManager::class.java) ?: return
    manager.dynamicShortcuts = shortcutsShown(data.inProgress).mapIndexed { rank, kind -> build(kind, rank) }
    // Shortcuts the user has pinned to the home screen are moved to the same activity.
    runCatching {
        val pinned = manager.pinnedShortcuts.map { it.id }.toSet()
        val again = ShortcutKind.entries.filter { it.key in pinned }.map { build(it, 0) }
        if (again.isNotEmpty()) manager.updateShortcuts(again)
    }
}

/** [done] is called when the work has finished (the midnight receiver holds its broadcast open until then: 2026-12-09, a bare thread let the phone reclaim the process mid-refresh). Redraws every widget on the home screen and brings the launcher shortcuts up to date (this is also what a change of look, of the shortcuts chosen or of the next template goes through); the data is read once for all of them. */
fun refreshWidgets(context: Context, done: (() -> Unit)? = null) {
    val manager = AppWidgetManager.getInstance(context)
    Thread {
        try { runCatching {
            val data = WidgetData.load(context)
            val stamps = widgetStamps(context)
            val edit = stamps.edit()
            val stamp = widgetStamp(context)
            // Round 48: a widget, or the shortcuts, whose words are the same as when last drawn (by this version, on the same widgets) are left alone,
            // so the launcher does not redraw them for nothing. A widget the system asks to draw (onUpdate: added, resized, after a restart) always is.
            val shortcuts = "$stamp|${data.inProgress}|${upNext(data)}|${AppIcon.enabledComponent(context)}"
            if (stamps.getString("sig:shortcuts", null) != shortcuts) {
                runCatching { applyShortcuts(context, data) }.onSuccess { edit.putString("sig:shortcuts", shortcuts) }
            }
            WidgetMidnight.schedule(context)
            if (manager != null) for (widget in WIDGETS) {
                val ids = manager.getAppWidgetIds(ComponentName(context, widget.javaClass))
                if (ids.isEmpty()) continue
                val sig = drawnSignature(stamp, ids, widget, data)
                if (stamps.getString(widget.sigKey, null) == sig) continue
                widget.render(context, manager, ids, data)
                edit.putString(widget.sigKey, sig)
            }
            if (manager != null) {
                val key = "$stamp|${data.colours}|${data.coloursNight}"
                if (stamps.getString("sig:preview", null) != key) { setPickerPreviews(context, manager, data); edit.putString("sig:preview", key) }
            }
            edit.putString(STAMP, stamp).apply()
        } } finally { done?.invoke() }
    }.start()
}

/** From Android 15 the widget picker shows the widgets as drawn now (the look, today's next workout), not the fixed sample layouts; asked for only when the look changes, since the system limits how often it is allowed. */
internal fun setPickerPreviews(context: Context, manager: AppWidgetManager, data: WidgetData) {
    if (Build.VERSION.SDK_INT < 35) return
    for ((widget, size) in listOf(TodayWidget() to (320 to 150), WeekWidget() to (150 to 150), StartWidget() to (150 to 73), LastWidget() to (150 to 150))) {
        runCatching { manager.setWidgetPreview(ComponentName(context, widget.javaClass), android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN, widget.buildFor(context, data, size.first, size.second)) }
    }
}

/**
 * The refresh the app asks for as it starts (Round 47, the user's pick): only when the widgets were last drawn by another version of the app or on
 * another day. Everything that changes what they show goes through the app, which redraws them there and then (and the midnight alarm takes the
 * day), so at a start they are almost always current; reading and building every workout again for nothing cost CPU in the first seconds.
 */
fun refreshWidgetsIfStale(context: Context) {
    if (widgetStamps(context).getString(STAMP, null) != widgetStamp(context)) refreshWidgets(context)
}

private const val STAMP = "drawn"

/** Where what a kind of widget last showed is kept: [drawnSignature]. */
private val CleanWidget.sigKey get() = "sig:${javaClass.simpleName}"

/** What a kind of widget shows on [ids] from [data], drawn by this version on this day; the same text means the same widget. */
private fun drawnSignature(stamp: String, ids: IntArray, widget: CleanWidget, data: WidgetData) = "$stamp|${ids.sorted()}|${widget.signature(data)}"

/** Notes what [widget] now shows on every one of its widgets, after the system asked for them to be drawn; a part redraw notes nothing. */
private fun noteDrawn(context: Context, manager: AppWidgetManager, widget: CleanWidget, ids: IntArray, data: WidgetData) {
    val all = manager.getAppWidgetIds(ComponentName(context, widget.javaClass))
    val stamps = widgetStamps(context)
    if (all.sorted() == ids.sorted()) stamps.edit().putString(widget.sigKey, drawnSignature(widgetStamp(context), all, widget, data)).apply()
    else stamps.edit().remove(widget.sigKey).apply()
}
private fun widgetStamps(context: Context) = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)

/** This version of the app and today: what the widgets were last drawn by and for. */
private fun widgetStamp(context: Context): String {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    @Suppress("DEPRECATION")
    val version = if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
    return "$version|${LocalDate.now()}"
}

/** Whether any widget of Clean is on the home screen. */
private fun anyWidget(context: Context): Boolean {
    val manager = AppWidgetManager.getInstance(context) ?: return false
    return WIDGETS.any { manager.getAppWidgetIds(ComponentName(context, it.javaClass)).isNotEmpty() }
}

/**
 * The widgets say "today", so they are drawn again just after midnight and not up to half an hour later: one inexact alarm
 * (no permission needed) for the next local midnight and a minute, set again by [WidgetMidnightReceiver] each time it goes off,
 * when a widget is placed or redrawn, and after a restart or a change of clock or time zone. Taken back when no widget is left.
 */
object WidgetMidnight {
    private const val FIRE = "clean.app.WIDGET_MIDNIGHT"

    private fun pending(context: Context, flags: Int): PendingIntent? =
        PendingIntent.getBroadcast(context, FIRE.hashCode(), Intent(context, WidgetMidnightReceiver::class.java).setAction(FIRE), flags or PendingIntent.FLAG_IMMUTABLE)

    /** The next midnight and a minute after [now], in clock milliseconds. */
    internal fun nextMillis(now: java.time.ZonedDateTime = java.time.ZonedDateTime.now()): Long =
        now.toLocalDate().plusDays(1).atStartOfDay(now.zone).plusMinutes(1).toInstant().toEpochMilli()

    /** Sets the alarm, when a widget is on the home screen; takes it back when none is. */
    fun schedule(context: Context) {
        if (!anyWidget(context)) { cancel(context); return }
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        pending(context, PendingIntent.FLAG_UPDATE_CURRENT)?.let { runCatching { alarms.setAndAllowWhileIdle(AlarmManager.RTC, nextMillis(), it) } }
    }

    fun cancel(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        pending(context, PendingIntent.FLAG_NO_CREATE)?.let { alarms.cancel(it); it.cancel() }
    }
}

/** The midnight alarm: redraws the widgets and sets the next one. Not exported; Android stores it by this class name. */
class WidgetMidnightReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // 2026-12-09: the broadcast stays open (goAsync) until the redraw, which runs on its own thread, has finished.
        val pending = goAsync()
        runCatching {
            WidgetMidnight.schedule(context)
            refreshWidgets(context) { pending.finish() }
        }.onFailure { pending.finish() }
    }
}

/**
 * The widgets' weekday names and dates come through the app's [Formats.platform], which only the running app sets; a widget redrawn in a
 * process the app is not running in (an update from the launcher, the midnight alarm) would otherwise find it unset and stay as it was.
 */
internal fun ensureFormats(context: Context) {
    if (!Formats.ready) Formats.platform = (context.applicationContext as? clean.app.CleanApplication)?.platform ?: AndroidPlatform(context.applicationContext as android.app.Application)
}
