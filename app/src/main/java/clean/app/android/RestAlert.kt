package clean.app

import clean.app.android.*


import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.os.VibrationAttributes
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.RemoteViews
import clean.app.data.CleanDao
import clean.app.data.CleanDb
import clean.app.data.open
import clean.core.restEndFeedback
import clean.core.workoutNotifOn
import clean.core.workoutNotifText
import clean.app.platform.NoticeRest
import kotlinx.coroutines.runBlocking

/**
 * A rest that ends while the app is behind or the screen is off: two exact alarms, one five seconds
 * before the end for the buzzes and one at the end for the bell, and a quiet notification counting
 * down meanwhile. All of it is on the phone; nothing here goes online.
 */
object RestAlert {
    internal const val COUNTDOWN = "clean.app.REST_COUNTDOWN"
    internal const val END = "clean.app.REST_END"
    /** Fifteen seconds before the end: the notification is posted again with the timer in amber (the one at the end less five seconds, [COUNTDOWN], posts it in red). */
    internal const val AMBER = "clean.app.REST_AMBER"
    /** The warning buzz before the end is gone (2026-12-08); an alarm set for it by an older version is only ever taken back, by this name. */
    private const val OLD_WARN = "clean.app.REST_WARN"
    private const val AMBER_COLOUR = 0xFFFFB300.toInt()
    private const val RED_COLOUR = 0xFFE53935.toInt()
    /** The timer once the rest is over and it counts the time since. */
    internal const val GREY = 0xFF9AA0A6.toInt()
    internal const val BUZZ = "buzz"
    internal const val TONE = "tone"
    internal const val ACCENT = "accent"
    internal const val ADD = "clean.app.REST_ADD"
    internal const val SKIP = "clean.app.REST_SKIP"
    /** Seconds the notification's "+15 s" adds. */
    internal const val MORE = 15
    /** The running app's own way of changing its rest (true adds [MORE] seconds, false skips); null when the app is not alive. */
    var onAction: ((Boolean) -> Unit)? = null
    private const val RUNNING_ID = 7001
    private const val OVER_ID = 7002
    /**
     * A channel's sound cannot be changed once it is made, so the sound has a channel named by its tone, and only the chosen tone's exists (B4, WN-9).
     * Its importance is the ordinary one, not high: a high one slid the bell over the app (WN-21). A channel's importance cannot be changed either,
     * which is why the id is new, and `rest_over` and `rest_over_<tone>` of the older versions are taken away.
     */
    private const val BELL_PREFIX = "rest_bell_"
    private val OLD_BELL_PREFIXES = listOf("rest_over")
    private fun bellChannel(tone: RestTone) = "$BELL_PREFIX${tone.key}"
    private const val QUIET_CHANNEL = "rest_running"

    /** The rest's timer colour: the look's accent, amber in the last 15 s, red in the last 5 s. */
    internal fun restColour(end: Long, now: Long, accent: Int): Int = when {
        end - now <= 5000 -> RED_COLOUR
        end - now <= 15000 -> AMBER_COLOUR
        else -> accent
    }

    /**
     * The status bar's icon for the rest's moment, as [restColour] has its colour (2026-12-09: the chip in the status bar takes no colour, only the
     * icon, so the icon itself changes): a stopwatch, an hourglass in the last 15 s, a bell in the last 5 s.
     */
    internal fun restIcon(end: Long, now: Long): Int = when {
        end - now <= 5000 -> R.drawable.ic_stat_rest_now
        end - now <= 15000 -> R.drawable.ic_stat_rest_soon
        else -> R.drawable.ic_stat_rest
    }

    /** The look's accent as the app stored it (kv `widget.colors`, as the widgets read it), or its default. */
    internal suspend fun accentOf(dao: CleanDao): Int = TodayColours.of(dao.get("widget.colors")).accent

    private fun accentNow(context: Context): Int =
        runCatching { runBlocking { accentOf(CleanDb.open(context).dao()) } }.getOrElse { TodayColours.of(null).accent }

    /**
     * The colour of the rest's timer right now. The app passes the look's accent in [accent] (2026-12-09: it posts from the main thread, where the
     * database read below blocked it); the receivers, on their own threads with the app gone, pass none and read it.
     */
    internal fun colourNow(context: Context, end: Long, accent: Int? = null): Int = restColour(end, System.currentTimeMillis(), accent ?: accentNow(context))

    /** An alarm; it carries what the notification posted again at that moment needs, for when the app is gone. */
    private fun alarmFor(
        context: Context, action: String, end: Long, flags: Int, key: String? = null, total: Int = 0, next: String? = null, inWorkoutNotice: Boolean = false,
        buzz: Boolean? = null, tone: RestTone? = null, accent: Int? = null,
    ): PendingIntent? =
        PendingIntent.getBroadcast(
            context, action.hashCode(),
            Intent(context, RestAlertReceiver::class.java).setAction(action).putExtra("end", end).putExtra("key", key).putExtra("total", total).putExtra("next", next).putExtra("notice", inWorkoutNotice)
                .apply {
                    // What the alarm needs to buzz, ring and colour the timer without the database (B4, WN-7); an alarm from an older version has none and the receiver reads them.
                    if (buzz != null) putExtra(BUZZ, buzz).putExtra(TONE, tone?.key.orEmpty())
                    if (accent != null) putExtra(ACCENT, accent)
                },
            flags or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun channels(context: Context, tone: RestTone? = null) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val keep = tone?.let { bellChannel(it) }
        for (channel in manager.notificationChannels) if (channel.id != keep && OLD_BELL_PREFIXES.plus(BELL_PREFIX).any { channel.id.startsWith(it) }) manager.deleteNotificationChannel(channel.id)
        if (tone != null) manager.createNotificationChannel(
            NotificationChannel(bellChannel(tone), "Rest over: ${tone.label}", NotificationManager.IMPORTANCE_DEFAULT).apply {
                setSound(Uri.parse("android.resource://${context.packageName}/${tone.raw}"), AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                enableVibration(false)
            },
        )
        manager.createNotificationChannel(NotificationChannel(QUIET_CHANNEL, "Rest in progress", NotificationManager.IMPORTANCE_LOW).apply { setSound(null, null); enableVibration(false); lockscreenVisibility = Notification.VISIBILITY_PUBLIC })
    }

    private fun builder(context: Context, channel: String): Notification.Builder {
        val open = Intent(context, MainActivity::class.java).putExtra("widget", "workout").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return Notification.Builder(context, channel).setSmallIcon(R.drawable.ic_stat_rest)
            .setContentIntent(PendingIntent.getActivity(context, 3, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
    }

    private fun set(alarms: AlarmManager, at: Long, pending: PendingIntent?) {
        if (pending == null) return
        // From Android 12 an exact alarm may need the user's say-so (Android 13 and later grant it to USE_EXACT_ALARM); without it, an inexact one.
        val exact = Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()
        runCatching {
            if (exact) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending) else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
    }

    /** A button on the countdown notification; it carries the rest's end and where the rest is stored, for when the app is gone. */
    internal fun button(context: Context, title: String, action: String, end: Long, key: String?, total: Int, next: String?): Notification.Action {
        val intent = Intent(context, RestAlertReceiver::class.java).setAction(action).putExtra("end", end).putExtra("key", key).putExtra("total", total).putExtra("next", next)
        return Notification.Action.Builder(null as android.graphics.drawable.Icon?, title, PendingIntent.getBroadcast(context, action.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)).build()
    }

    /**
     * Sets the alarms for a rest ending at [end] (clock milliseconds) and shows the countdown in a notification,
     * with "+15 s" and "Skip" on it so the rest can be changed from the lock screen. [key] is the kv key the rest is kept under,
     * [total] the rest's length in seconds and [next] the next set in words; the buttons carry them for when the app is gone.
     * With [inWorkoutNotice] no notification of its own is shown, only the alarms.
     */
    fun schedule(context: Context, end: Long, key: String? = null, total: Int = 0, next: String? = null, inWorkoutNotice: Boolean = false, accent: Int? = null, buzz: Boolean? = null, tone: RestTone? = null) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val now = System.currentTimeMillis()
        set(alarms, maxOf(now, end - 5000), alarmFor(context, COUNTDOWN, end, PendingIntent.FLAG_UPDATE_CURRENT, key, total, next, inWorkoutNotice, buzz, tone, accent))
        set(alarms, end, alarmFor(context, END, end, PendingIntent.FLAG_UPDATE_CURRENT, buzz = buzz, tone = tone))
        // The timer turns amber 15 s before the end, if that is still to come.
        if (end - 15_000 > now) set(alarms, end - 15_000, alarmFor(context, AMBER, end, PendingIntent.FLAG_UPDATE_CURRENT, key, total, next, inWorkoutNotice, accent = accent))
        else alarmFor(context, AMBER, 0, PendingIntent.FLAG_NO_CREATE)?.let { alarms.cancel(it); it.cancel() }
        // With the workout notification on, it carries the countdown and the buttons itself (WorkoutNotice), so there is only one notification.
        if (inWorkoutNotice) context.getSystemService(NotificationManager::class.java).cancel(RUNNING_ID) else post(context, end, key, total, next, accent)
    }

    /**
     * The notification alone: silent and ongoing, public on the lock screen (it holds only the countdown and the next set). Its own
     * layout is the larger form (countdown, how far the rest has gone, the next set), the one form since 1.1.0; the collapsed view is one line.
     * The bar is set when this is posted and when the rest changes, never every second.
     */
    internal fun post(context: Context, end: Long, key: String?, total: Int, next: String?, accent: Int? = null) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return
        channels(context)
        val left = (end - System.currentTimeMillis()).coerceAtLeast(0)
        if (Build.VERSION.SDK_INT >= 36) {
            manager.notify(RUNNING_ID, liveUpdate(context, QUIET_CHANNEL, "Rest", next, end, total, key, next, accent).build())
            return
        }
        // The collapsed view is the one-line form, since the shade shows a silent notification collapsed and the larger
        // layout does not fit there; the system's own arrow opens the larger one.
        val small = RemoteViews(context.packageName, R.layout.notif_rest_compact)
        small.setChronometer(R.id.notif_clock, SystemClock.elapsedRealtime() + left, null, true)
        small.setChronometerCountDown(R.id.notif_clock, true)
        val large = RemoteViews(context.packageName, R.layout.notif_rest_expanded).apply {
            setChronometer(R.id.notif_clock, SystemClock.elapsedRealtime() + left, null, true)
            setChronometerCountDown(R.id.notif_clock, true)
            val done = if (total > 0) (1000 - left / total).toInt().coerceIn(0, 1000) else 0
            setProgressBar(R.id.notif_progress, 1000, done, false)
            setTextViewText(R.id.notif_next, next ?: "")
            setViewVisibility(R.id.notif_next, if (next == null) android.view.View.INVISIBLE else android.view.View.VISIBLE)
        }
        manager.notify(
            RUNNING_ID,
            builder(context, QUIET_CHANNEL).setSmallIcon(restIcon(end, System.currentTimeMillis())).setContentTitle("Rest").setContentText(next).setCustomContentView(small).setCustomBigContentView(large).setStyle(Notification.DecoratedCustomViewStyle())
                .setVisibility(Notification.VISIBILITY_PUBLIC).setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false).setColor(colourNow(context, end, accent))
                .addAction(button(context, "+$MORE s", ADD, end, key, total, next)).addAction(button(context, "Skip", SKIP, end, key, total, next)).build(),
        )
    }

    /**
     * Round 55 (the user's ask: a rest timer "similar to how BeReal uses it and Zomato uses it"): on Android 16 and later the countdown is a Live
     * Update, the kind of notification Android promotes to a chip in the status bar counting down, kept at the top of the lock screen and the shade.
     * Android only promotes a notification in its own standard look, so this one has no layout of its own: the title, the next set and a
     * countdown to [end], which the status-bar chip shows, with "+15 s" and "Skip". No progress bar: Android does not move one by itself,
     * and redrawing it every second would wake the phone for nothing. It needs the
     * POST_PROMOTED_NOTIFICATIONS permission (in the manifest, granted on install; the user can turn Live Updates off for the app in Settings,
     * and then it is an ordinary notification). As before, only while the app is behind or the screen is off.
     */
    internal fun liveUpdate(context: Context, channel: String, title: String, text: String?, end: Long, total: Int, key: String?, next: String?, accent: Int? = null): Notification.Builder {
        val builder = builder(context, channel).setContentTitle(title).setContentText(text)
            .setWhen(end).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC).setOngoing(true).setOnlyAlertOnce(true)
            .addAction(button(context, "+$MORE s", ADD, end, key, total, next)).addAction(button(context, "Skip", SKIP, end, key, total, next))
        // Never colorized (Android will not promote a colorized notification): the colour only tints the icon and the time, and may or may not reach the status-bar chip.
        builder.setColor(colourNow(context, end, accent)).setSmallIcon(restIcon(end, System.currentTimeMillis()))
        if (Build.VERSION.SDK_INT >= 36) builder.setRequestPromotedOngoing(true)
        return builder
    }

    /** Takes back the alarms and both notifications: the app is in front again, or the rest is over or skipped. */
    fun cancel(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        for (action in listOf(COUNTDOWN, END, AMBER, OLD_WARN)) alarmFor(context, action, 0, PendingIntent.FLAG_NO_CREATE)?.let { alarms.cancel(it); it.cancel() }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.cancel(RUNNING_ID)
        manager.cancel(OVER_ID)
    }

    /** One buzz pattern for the whole countdown: a pulse a second apart for what is left of the last five seconds, the last one longer. */
    @Suppress("DEPRECATION")
    internal fun countdown(context: Context, end: Long) {
        val left = ((end - System.currentTimeMillis() + 999) / 1000).toInt().coerceAtMost(5)
        if (left < 1) return
        val timings = LongArray(2 * left)
        for (i in 0 until left) {
            val on = if (i == left - 1) 600L else 150L
            timings[2 * i + 1] = on
            if (i > 0) timings[2 * i] = 850L
        }
        val effect = VibrationEffect.createWaveform(timings, -1)
        val vibrator = context.getSystemService(Vibrator::class.java) ?: return
        // Alarm usage, so the phone does not drop the buzzes because the app is not in front.
        if (Build.VERSION.SDK_INT >= 33) vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        else vibrator.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
    }

    /** "Rest over", with the sound chosen, or quietly when [tone] is null. */
    internal fun over(context: Context, tone: RestTone?) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.cancel(RUNNING_ID)
        if (!manager.areNotificationsEnabled()) return
        channels(context, tone)
        manager.notify(
            OVER_ID,
            builder(context, tone?.let { bellChannel(it) } ?: QUIET_CHANNEL).setContentTitle("Rest over").setContentText("Back to your workout.").setAutoCancel(true).setTimeoutAfter(60_000).build(),
        )
    }
}

/**
 * Receives the alarms of [RestAlert]. It reads the options it needs from the database, as the widgets do, since the app may not be running.
 * A failure in the background (an unreadable database) is swallowed: it must never take the app down.
 */
class RestAlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // The app itself changes its rest when it is alive, on the main thread where it runs.
        if (intent.action == RestAlert.ADD || intent.action == RestAlert.SKIP) RestAlert.onAction?.let { it(intent.action == RestAlert.ADD); return }
        // The rest reads or writes the database, never on the main thread: on a thread of its own, as the widgets do.
        val pending = goAsync()
        Thread {
            try {
                runBlocking { handle(context, intent) }
            } catch (e: Exception) {
                // Nothing to show for it; the next rest sets its alarms again.
            } finally {
                pending.finish()
            }
        }.start()
    }

    internal suspend fun handle(context: Context, intent: Intent) {
        // Opened only when something below needs it: the buzz and the bell come first and do not (B4, WN-7), so a slow or broken database cannot delay or lose them.
        val daoLazy = lazy { CleanDb.open(context).dao() }
        val dao by daoLazy
        val carried = intent.hasExtra(RestAlert.BUZZ)
        when (intent.action) {
            RestAlert.COUNTDOWN -> {
                if (if (carried) intent.getBooleanExtra(RestAlert.BUZZ, true) else restEndOf(dao).vibrate) RestAlert.countdown(context, intent.getLongExtra("end", 0))
                repost(context, daoLazy, intent)
            }
            RestAlert.AMBER -> repost(context, daoLazy, intent)
            RestAlert.ADD, RestAlert.SKIP -> {
                // The app is gone: the alarms and the stored rest are changed here.
                val add = intent.action == RestAlert.ADD
                val key = intent.getStringExtra("key")
                val end = intent.getLongExtra("end", 0) + RestAlert.MORE * 1000L
                val notice = noticeOf(dao)
                // Skipped: the rest is over now, and the clock counts from here.
                if (!add) putRestOver(dao, System.currentTimeMillis())
                RestAlert.cancel(context)
                if (add && end > System.currentTimeMillis()) {
                    val shown = intent.getIntExtra("total", 0) + RestAlert.MORE
                    val next = intent.getStringExtra("next")
                    val feel = restEndOf(dao)
                    RestAlert.schedule(context, end, key, shown, next, inWorkoutNotice = notice != null, buzz = feel.vibrate, tone = if (feel.sound) RestTone.of(dao.get("rest.tone")) else null)
                    if (notice != null) WorkoutNotice.post(context, notice.name, notice.startMillis, null, rest = NoticeRest(end, key, shown, next))
                } else if (notice != null) postPlain(context, dao, notice)
                if (key != null) {
                    val total = dao.get(key)?.substringAfter('|', "")?.toIntOrNull() ?: 0
                    if (add) dao.put(clean.app.data.Kv(key, "$end|${total + RestAlert.MORE}")) else dao.remove(key)
                }
            }
            RestAlert.END -> {
                // The bell first, from what the alarm carries; only an alarm from an older version reads it from the database.
                val tone = if (carried) RestTone.entries.firstOrNull { it.key == intent.getStringExtra(RestAlert.TONE) } else if (restEndOf(dao).sound) RestTone.of(dao.get("rest.tone")) else null
                RestAlert.over(context, tone)
                putRestOver(dao, intent.getLongExtra("end", System.currentTimeMillis()))
                // The workout notification goes back to its plain form.
                noticeOf(dao)?.let { postPlain(context, dao, it) }
            }
        }
    }

    /** The workout in progress as the workout notification shows it (the setting on, a workout of today stored); null when there is none to show. */
    private suspend fun noticeOf(dao: CleanDao): Draft? {
        if (!workoutNotifOn(dao.get("workout.notif"))) return null
        val profile = dao.get("active")?.toLongOrNull() ?: return null
        val draft = dao.get("draft:$profile")?.let { runCatching { Draft.fromJson(it) }.getOrNull() } ?: return null
        return draft.takeIf { it.pastDate == null && it.editOf == null }
    }

    /** Where the last rest ended is kept for the workout notification's clock (kv `draft:restover:<profile>`, as AppModel keeps it). */
    private suspend fun putRestOver(dao: CleanDao, at: Long) {
        val profile = dao.get("active")?.toLongOrNull() ?: return
        dao.put(clean.app.data.Kv("draft:restover:$profile", at.toString()))
    }

    private suspend fun postPlain(context: Context, dao: CleanDao, d: Draft) {
        val over = dao.get("active")?.toLongOrNull()?.let { dao.get("draft:restover:$it")?.toLongOrNull() } ?: 0L
        WorkoutNotice.post(context, d.name, maxOf(over, d.startMillis), workoutNotifText(nextSetOf(d)?.words(), null), afterRest = over > d.startMillis)
    }

    /** The rest's notification again, in the colour of the moment (amber, red); the same content and buttons, and no sound. */
    private suspend fun repost(context: Context, daoLazy: Lazy<CleanDao>, intent: Intent) {
        val end = intent.getLongExtra("end", 0)
        if (end <= System.currentTimeMillis()) return
        val key = intent.getStringExtra("key")
        val total = intent.getIntExtra("total", 0)
        val next = intent.getStringExtra("next")
        val accent = if (intent.hasExtra(RestAlert.ACCENT)) intent.getIntExtra(RestAlert.ACCENT, 0) else null
        if (!intent.getBooleanExtra("notice", false)) { RestAlert.post(context, end, key, total, next, accent); return }
        noticeOf(daoLazy.value)?.let { WorkoutNotice.post(context, it.name, it.startMillis, null, rest = NoticeRest(end, key, total, next)) }
    }

    /** How a rest ends, read from the database (the app may not be running). */
    private suspend fun restEndOf(dao: CleanDao) = restEndFeedback(dao.get("feedback.restEnd"), dao.get("rest.sound"), dao.get("rest.alert"))
}
