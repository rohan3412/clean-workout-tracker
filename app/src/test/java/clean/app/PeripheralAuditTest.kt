package clean.app

import org.junit.experimental.categories.Category
import clean.app.android.*

import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.TemplateEntity
import clean.app.data.open
import clean.app.platform.NoticeRest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The peripheral audit's fixes that can be checked without a phone: reminders, the one notification during a rest, midnight, widget colours, the icon switch. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PeripheralAuditTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val notifications get() = shadowOf(context.getSystemService(NotificationManager::class.java))

    private fun seed(draft: Draft? = null, templates: List<String> = emptyList(), extra: Map<String, String> = emptyMap()): Long {
        CleanDb.close()
        return runBlocking {
            val db = CleanDb.open(context)
            val id = Repo(db).createProfile("Rohan")
            val dao = db.dao()
            dao.put(Kv("active", id.toString()))
            for ((k, v) in extra) dao.put(Kv(k, v))
            for (name in templates) dao.put(TemplateEntity(profileId = id, name = name, blocks = ""))
            if (draft != null) dao.put(Kv("draft:$id", draft.toJson()))
            id
        }
    }

    private val everyDay = mapOf("remind.days" to "1,2,3,4,5,6,7")

    @Test fun `the reminder is skipped while a workout is running`() {
        seed(draft = Draft(name = "Push", startMillis = 1_000L), extra = everyDay)
        val posted = runBlocking { WorkoutReminder.remindIfDue(context, CleanDb.open(context).dao()) }
        assertFalse(posted)
        assertNull(notifications.getNotification(7004))
    }

    @Test fun `the reminder names what is up next and has a Start button`() {
        seed(templates = listOf("Push"), extra = everyDay)
        val posted = runBlocking { WorkoutReminder.remindIfDue(context, CleanDb.open(context).dao()) }
        assertTrue(posted)
        val n = notifications.getNotification(7004)!!
        assertEquals("Workout day", n.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Up next: Push", n.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
        assertEquals(listOf("Start"), n.actions.map { it.title.toString() })
        val start = shadowOf(n.actions[0].actionIntent)
        assertTrue(start.isActivityIntent)
        assertEquals("template:1", start.savedIntent.getStringExtra("widget"))
    }

    @Test fun `without a template the reminder keeps its old sentence`() {
        seed(extra = everyDay)
        runBlocking { WorkoutReminder.remindIfDue(context, CleanDb.open(context).dao()) }
        assertEquals("Today is one of your training days.", notifications.getNotification(7004)!!.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
    }

    @Test fun `a rest shows inside the workout notification with its own buttons and no second notification`() {
        RestAlert.schedule(context, System.currentTimeMillis() + 60_000, "draft:rest:1", 60, "Next: Squat · set 1", inWorkoutNotice = true)
        assertNull(notifications.getNotification(7001))
        WorkoutNotice.post(context, "Push", 1_000L, null, rest = NoticeRest(System.currentTimeMillis() + 60_000, "draft:rest:1", 60, "Next: Squat · set 1"))
        val n = notifications.getNotification(7003)!!
        assertTrue(n.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN))
        assertEquals(listOf("+15 s", "Skip"), n.actions.map { it.title.toString() })
        assertEquals("Rest · Next: Squat · set 1", n.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
        // Not in the workout notice: the rest has a notification of its own, as before.
        RestAlert.schedule(context, System.currentTimeMillis() + 60_000, null, 60, null)
        assertNotNull(notifications.getNotification(7001))
    }

    @Test fun `skipping the rest with the app gone puts the workout notification back to plain`() {
        val id = seed(draft = Draft(name = "Push", startMillis = 1_000L))
        val end = System.currentTimeMillis() + 60_000
        runBlocking { CleanDb.open(context).dao().put(Kv("draft:rest:$id", "$end|60")) }
        WorkoutNotice.post(context, "Push", 1_000L, null, rest = NoticeRest(end, "draft:rest:$id", 60, null))
        val skip = Intent(context, RestAlertReceiver::class.java).setAction(RestAlert.SKIP).putExtra("end", end).putExtra("key", "draft:rest:$id").putExtra("total", 60)
        runBlocking { RestAlertReceiver().handle(context, skip) }
        val n = notifications.getNotification(7003)!!
        // Plain again: no buttons, the dumbbell, and the time since the skip counted into minus.
        assertTrue(n.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN))
        assertEquals(R.drawable.ic_stat_lift, n.smallIcon.resId)
        assertEquals(0, n.actions?.size ?: 0)
        assertNull(runBlocking { CleanDb.open(context).dao().get("draft:rest:$id") })
        assertNull(notifications.getNotification(7001))
    }

    @Test fun `adding time with the app gone keeps the rest in the workout notification`() {
        val id = seed(draft = Draft(name = "Push", startMillis = 1_000L))
        val end = System.currentTimeMillis() + 60_000
        runBlocking { CleanDb.open(context).dao().put(Kv("draft:rest:$id", "$end|60")) }
        val add = Intent(context, RestAlertReceiver::class.java).setAction(RestAlert.ADD).putExtra("end", end).putExtra("key", "draft:rest:$id").putExtra("total", 60)
        runBlocking { RestAlertReceiver().handle(context, add) }
        val n = notifications.getNotification(7003)!!
        assertEquals(listOf("+15 s", "Skip"), n.actions.map { it.title.toString() })
        assertNull(notifications.getNotification(7001))
        assertEquals("${end + 15_000}|75", runBlocking { CleanDb.open(context).dao().get("draft:rest:$id") })
    }

    private val defaultAccent get() = TodayColours.of(null).accent

    @Test fun `the rest timer is the accent, amber in the last 15 s and red in the last 5 s, and never colorized`() {
        seed(extra = mapOf("widget.colors" to "1,2,3,4,${0xFF336699.toInt()},6"))
        val accent = 0xFF336699.toInt()
        for ((left, colour) in listOf(60_000L to accent, 14_000L to 0xFFFFB300.toInt(), 4_000L to 0xFFE53935.toInt())) {
            RestAlert.schedule(context, System.currentTimeMillis() + left, null, 60, "Next: Squat · set 1")
            val n = notifications.getNotification(7001)!!
            assertEquals("at $left ms", colour, n.color)

            assertFalse(n.extras.getBoolean(Notification.EXTRA_COLORIZED))
            // Inside the workout notification it is the same.
            WorkoutNotice.post(context, "Push", 1_000L, null, rest = NoticeRest(System.currentTimeMillis() + left, null, 60, null))
            assertEquals("in the workout notice at $left ms", colour, notifications.getNotification(7003)!!.color)
        }
    }

    @Test fun `without stored look colours the accent is the default`() {
        seed()
        RestAlert.schedule(context, System.currentTimeMillis() + 60_000, null, 60, null)
        assertEquals(defaultAccent, notifications.getNotification(7001)!!.color)
    }

    @Test fun `the alarms for amber and red come with the rest and there is no warning alarm`() {
        seed()
        val end = System.currentTimeMillis() + 90_000
        RestAlert.schedule(context, end, "draft:rest:1", 90, "Next: Squat · set 1")
        val actions = shadowOf(context.getSystemService(android.app.AlarmManager::class.java)).scheduledAlarms.map { shadowOf(it.operation).savedIntent.action }
        assertTrue(actions.containsAll(listOf(RestAlert.COUNTDOWN, RestAlert.AMBER, RestAlert.END)))
        assertFalse(actions.contains("clean.app.REST_WARN"))
        // A rest under 15 s has no amber alarm.
        RestAlert.cancel(context)
        RestAlert.schedule(context, System.currentTimeMillis() + 10_000, null, 10, null)
        val short = shadowOf(context.getSystemService(android.app.AlarmManager::class.java)).scheduledAlarms.map { shadowOf(it.operation).savedIntent.action }
        assertFalse(short.contains(RestAlert.AMBER))
    }

    @Test fun `the amber alarm posts the rest notification again in amber, alone or inside the workout notification`() {
        val id = seed(draft = Draft(name = "Push", startMillis = 1_000L))
        val end = System.currentTimeMillis() + 10_000
        val alone = Intent(context, RestAlertReceiver::class.java).setAction(RestAlert.AMBER).putExtra("end", end).putExtra("key", "draft:rest:$id").putExtra("total", 60).putExtra("next", "Next: Squat · set 1").putExtra("notice", false)
        runBlocking { RestAlertReceiver().handle(context, alone) }
        val n = notifications.getNotification(7001)!!
        assertEquals(0xFFFFB300.toInt(), n.color)
        assertEquals(listOf("+15 s", "Skip"), n.actions.map { it.title.toString() })
        assertNull(notifications.getNotification(7003))
        val red = Intent(context, RestAlertReceiver::class.java).setAction(RestAlert.COUNTDOWN).putExtra("end", System.currentTimeMillis() + 3_000).putExtra("key", "draft:rest:$id").putExtra("total", 60).putExtra("notice", true)
        runBlocking { RestAlertReceiver().handle(context, red) }
        val inNotice = notifications.getNotification(7003)!!
        assertEquals(0xFFE53935.toInt(), inNotice.color)
        assertEquals("the bell in the last 5 s", R.drawable.ic_stat_rest_now, inNotice.smallIcon.resId)
        assertEquals(listOf("+15 s", "Skip"), inNotice.actions.map { it.title.toString() })
    }

    @Test fun `the workout notification counts from the workout start, grey, and after a rest from the end of the last rest`() {
        val id = seed(draft = Draft(name = "Push", startMillis = 1_000L))
        WorkoutNotice.post(context, "Push", 1_000L, "Next: Squat · set 1")
        val plain = notifications.getNotification(7003)!!
        assertEquals(1_000L, plain.`when`)
        assertEquals(0xFF9AA0A6.toInt(), plain.color)
        // The rest runs out with the app gone: the clock counts from its end.
        val end = System.currentTimeMillis() - 2_000
        runBlocking { RestAlertReceiver().handle(context, Intent(context, RestAlertReceiver::class.java).setAction(RestAlert.END).putExtra("end", end)) }
        assertEquals("$end", runBlocking { CleanDb.open(context).dao().get("draft:restover:$id") })
        val after = notifications.getNotification(7003)!!
        assertEquals(end, after.`when`)
        // Past the rest it counts into minus (a countdown to a time gone), with the dumbbell; before any rest it counted up.
        assertTrue("after a rest the clock goes into minus", after.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN))
        assertFalse(plain.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN))
        assertEquals(R.drawable.ic_stat_lift, after.smallIcon.resId)
        // A rest skipped: from now.
        val before = System.currentTimeMillis()
        val skip = Intent(context, RestAlertReceiver::class.java).setAction(RestAlert.SKIP).putExtra("end", before + 30_000).putExtra("key", "draft:rest:$id").putExtra("total", 60)
        runBlocking { RestAlertReceiver().handle(context, skip) }
        assertTrue(notifications.getNotification(7003)!!.`when` >= before)
        assertTrue(runBlocking { CleanDb.open(context).dao().get("draft:restover:$id") }!!.toLong() >= before)
    }

    @Test fun `the midnight alarm is for the next midnight and a minute`() {
        val now = java.time.ZonedDateTime.of(2026, 11, 20, 23, 50, 0, 0, java.time.ZoneId.of("Europe/Amsterdam"))
        val at = java.time.Instant.ofEpochMilli(WidgetMidnight.nextMillis(now)).atZone(now.zone)
        assertEquals(java.time.LocalDateTime.of(2026, 11, 21, 0, 1), at.toLocalDateTime())
    }

    @Test fun `the icon switch says whether it changed anything and names the enabled alias`() {
        assertTrue(AppIcon.applyIcon(context, "Plum"))
        assertFalse(AppIcon.applyIcon(context, "Plum"))
        assertEquals(ComponentName(context.packageName, "clean.app.IconPlum"), AppIcon.enabledComponent(context))
    }

    private fun todayNameColour(): Int {
        val data = WidgetData(emptyList(), emptyList(), false, colours = "-1,-1,-65536,-1,-1,-1", coloursNight = "-1,-1,-16711936,-1,-1,-1")
        val view = TodayWidget().build(context, data).apply(context, android.widget.FrameLayout(context))
        return view.findViewById<TextView>(R.id.today_name).currentTextColor
    }

    @Test fun `the Today widget uses the day colours by day`() {
        assertEquals(-65536, todayNameColour())
    }

    @Test @Config(sdk = [35], qualifiers = "night") fun `the Today widget uses the night colours by night`() {
        assertEquals(-16711936, todayNameColour())
    }
}
