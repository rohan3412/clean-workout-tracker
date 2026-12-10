package clean.app

import clean.app.android.*


import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import clean.app.platform.NoticeRest

/**
 * The workout in progress as a quiet, ongoing notification while the app is behind (Settings, Workout, "Workout on the lock screen",
 * kv `workout.notif`): its name, the time since the last rest ended counting up (since the workout started, before the first rest), and a line with the rest (when it ends) and the next set. A rest carried by an alarm is shown in it (countdown, next set, "+15 s", "Skip") when it is on.
 * Public on the lock screen, like the rest's countdown; a tap opens the workout. Its colour is grey, and the rest's timer colour (RestAlert.restColour) during a rest. Nothing here goes online.
 */
object WorkoutNotice {
    private const val ID = 7003
    private const val CHANNEL = "workout_running"

    /**
     * The clock counts up from [since]: when the last rest ended, or the workout's start before the first one. With [rest] (a rest carried by an alarm while
     * the app is behind) the notification shows that rest in place of a separate one: a countdown to its end, the next set, and "+15 s" and "Skip".
     */
    fun post(context: Context, name: String, since: Long, text: String?, rest: NoticeRest? = null, afterRest: Boolean = false) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Workout in progress", NotificationManager.IMPORTANCE_LOW).apply {
                setSound(null, null); enableVibration(false); lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
        )
        val open = Intent(context, MainActivity::class.java).putExtra("widget", "workout").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val builder = Notification.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_stat_rest)
                .setContentTitle(name.ifBlank { "Workout" })
                .setContentIntent(PendingIntent.getActivity(context, 4, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                .setVisibility(Notification.VISIBILITY_PUBLIC).setOngoing(true).setOnlyAlertOnce(true)
        if (rest != null && android.os.Build.VERSION.SDK_INT >= 36) {
            // Round 55: on Android 16 and later the rest is a Live Update, a counting-down chip in the status bar (RestAlert.liveUpdate).
            manager.notify(ID, RestAlert.liveUpdate(context, CHANNEL, name.ifBlank { "Workout" }, listOfNotNull("Rest", rest.next).joinToString(" · "), rest.end, rest.total, rest.key, rest.next, rest.accent)
                .setContentIntent(PendingIntent.getActivity(context, 4, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)).build())
            return
        }
        if (rest != null) {
            // The chronometer counts down to the end of the rest, as the rest notification's own does.
            builder.setContentText(listOfNotNull("Rest", rest.next).joinToString(" · "))
                .setWhen(rest.end).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true).setColor(RestAlert.colourNow(context, rest.end, rest.accent))
                .setSmallIcon(RestAlert.restIcon(rest.end, System.currentTimeMillis()))
                .addAction(RestAlert.button(context, "+${RestAlert.MORE} s", RestAlert.ADD, rest.end, rest.key, rest.total, rest.next))
                .addAction(RestAlert.button(context, "Skip", RestAlert.SKIP, rest.end, rest.key, rest.total, rest.next))
        } else {
            // 2026-12-09, the user's ask: once a rest is over the clock goes on past zero into minus (a countdown to the rest's end, now behind it:
            // "-0:12"); before the first rest it counts the workout up. The dumbbell icon says no rest is running.
            builder.setContentText(text).setColor(RestAlert.GREY).setSmallIcon(R.drawable.ic_stat_lift).setWhen(since).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(afterRest)
            // Round 56 (the user's pick): on Android 16 and later the whole workout is a Live Update too, its time since the last rest counting up in the status bar's
            // chip, and during a rest the same notification counts the rest down (above). Shown only while the app is behind, as before.
            if (android.os.Build.VERSION.SDK_INT >= 36) builder.setRequestPromotedOngoing(true)
        }
        manager.notify(ID, builder.build())
    }

    fun cancel(context: Context) = context.getSystemService(NotificationManager::class.java).cancel(ID)
}
