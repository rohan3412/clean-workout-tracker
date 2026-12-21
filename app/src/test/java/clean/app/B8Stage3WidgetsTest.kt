package clean.app

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import clean.core.Block
import clean.core.ProgramDay
import clean.core.ProgramVersion
import clean.core.SetItem
import clean.core.SetType
import clean.core.Workout
import clean.core.WorkoutRow
import clean.core.encodeProgram
import clean.core.time.*
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * B8 stage 3 (audit 2026-12-16, WN-11, WN-13, WN-14b/AI-12, WN-16, WN-17, WN-18b, and B4's note that the widget read the hidden legacy weekly
 * program): words from strings, the four widgets alone in the picker, a tap on each day, a glyph-free day count, first-run words, a contrast
 * that holds on a light card. All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class B8Stage3WidgetsTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val colours = "-1,-1,-65536,-1,-1,-1"
    private fun inflate(views: android.widget.RemoteViews): View = views.apply(context, FrameLayout(context))

    private fun workout(day: String, name: String): Workout {
        val date = "$day 10:00:00"
        return Workout("1", date, name, 3240, listOf(Block("Bench press", listOf(SetItem(WorkoutRow("1", date, name, "3240", "Bench press", "1", "60.0", "8", "", "0.0", "0.0", "", ""), SetType.NORMAL)))))
    }

    private fun infoFlags(xmlRes: Int): Int {
        val xml = context.resources.getXml(xmlRes)
        while (xml.eventType != org.xmlpull.v1.XmlPullParser.START_TAG) xml.next()
        return xml.getAttributeIntValue("http://schemas.android.com/apk/res/android", "widgetFeatures", 0)
    }

    // --- WN-11 ---

    @Test fun `every widget's picker label is a string resource`() {
        for (name in listOf("WeekWidget", "StartWidget", "LastWidget", "NextWidget", "DaysWidget", "RestDaysWidget", "TodayWidget")) {
            val info = context.packageManager.getReceiverInfo(ComponentName(context.packageName, "clean.app.$name"), PackageManager.GET_META_DATA)
            assertNotEquals("$name label", 0, info.labelRes)
        }
    }

    @Test fun `the picker lists four widgets and hides the three old ones, which stay on the home screens that have them`() {
        val hide = 2 // AppWidgetProviderInfo.WIDGET_FEATURE_HIDE_FROM_PICKER
        for (info in listOf(R.xml.widget_info_next, R.xml.widget_info_days, R.xml.widget_info_restdays)) assertEquals(hide, infoFlags(info) and hide)
        for (info in listOf(R.xml.widget_today_info, R.xml.widget_info_week, R.xml.widget_info_start, R.xml.widget_info_last)) assertEquals(0, infoFlags(info) and hide)
    }

    // --- WN-18b, WN-14b ---

    @Test fun `a last workout dated in the future never reads minus days ago`() {
        val future = LocalDate.now().plusDays(1).toString()
        val line = LastWidget().content(WidgetData(listOf(workout(future, "Pull")), emptyList(), false))[2]
        assertFalse(line, line.contains("-"))
    }

    @Test fun `the Last 7 days count is words, not circles`() {
        val lines = DaysWidget().content(WidgetData(listOf(workout(LocalDate.now().toString(), "Pull")), emptyList(), false))
        assertFalse(lines.joinToString(" "), lines.joinToString("").any { it == '\u25CF' || it == '\u25CB' })
        assertTrue(lines[1].contains("1 of 7"))
    }

    // --- WN-16 ---

    @Test fun `a new user is asked to start a first workout`() {
        val view = inflate(TodayWidget().buildFor(context, WidgetData(emptyList(), emptyList(), false, colours = colours), 320, 150))
        assertEquals("Start your first workout", view.findViewById<TextView>(R.id.today_name).text.toString())
    }

    // --- WN-17 ---

    @Test fun `a tap on a day opens the calendar`() {
        val view = inflate(TodayWidget().buildFor(context, WidgetData(emptyList(), emptyList(), false, colours = colours), 320, 150))
        view.findViewById<View>(R.id.day2_dot).performClick()
        val started = shadowOf(ApplicationProvider.getApplicationContext<Application>()).nextStartedActivity
        assertNotNull("the day does not start anything", started)
        assertEquals("calendar", started.getStringExtra("widget"))
    }

    // --- WN-13 ---

    @Test fun `dim dots and letters get stronger on a light card and stay as they are on a dark one`() {
        val dark = dimFor(0xFF121316.toInt(), 0xFFA0A4AE.toInt(), 0x70)
        val light = dimFor(0xFFF4F1EA.toInt(), 0xFF5A5A5A.toInt(), 0x70)
        assertEquals(0x70, dark ushr 24)
        assertTrue("light alpha ${light ushr 24}", (light ushr 24) >= 0x90)
    }

    // --- B4's follow-up ---

    @Test fun `Up next ignores the hidden legacy weekly program`() {
        ensureFormats(context)
        val monday = LocalDate.now().minusDays((LocalDate.now().dayOfWeek.value - 1).toLong()).minusDays(7)
        val every = ProgramDay("Legacy day", 1L, emptyList())
        val program = encodeProgram(listOf(ProgramVersion(monday, List(7) { every })))
        val data = WidgetData(emptyList(), listOf(Triple(1L, "Push", "")), false, program = program)
        assertEquals("Push", upNext(data)[1])
    }

    // --- WN-8 ---

    @Test fun `the picker previews the four widgets as drawn now`() {
        val manager = android.appwidget.AppWidgetManager.getInstance(context)
        setPickerPreviews(context, manager, WidgetData(emptyList(), listOf(Triple(1L, "Push", "")), false, colours = colours))
        for (w in listOf(TodayWidget(), WeekWidget(), StartWidget(), LastWidget())) {
            assertNotNull(w.javaClass.simpleName, manager.getWidgetPreview(ComponentName(context, w.javaClass), null, android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN))
        }
    }
}
