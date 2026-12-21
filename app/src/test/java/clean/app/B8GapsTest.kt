package clean.app

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import kotlinx.datetime.LocalDate
import clean.core.time.minusDays
import clean.core.time.now
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * B8's leftovers (2026-12-21): a Week ring with no goal asks for one; the picker's still preview image exists for the four widgets; the redraw on a
 * new date is also asked for by the system's date, clock, time zone and boot broadcasts. Hand-written data.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class B8GapsTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val colours = "-1,-1,-65536,-1,-1,-1"
    private fun inflate(views: android.widget.RemoteViews): View = views.apply(context, FrameLayout(context))
    private fun View.text(id: Int) = findViewById<TextView>(id).text.toString()

    @Test fun `a Week ring with no weekly goal says Set a weekly goal, in every size`() {
        val data = WidgetData(emptyList(), emptyList(), false, colours = colours)
        assertEquals("Set a weekly goal", inflate(WeekWidget().buildFor(context, data, 150, 150)).text(R.id.week_label))
        assertEquals("Set a weekly goal", inflate(WeekWidget().buildFor(context, data, 320, 73)).text(R.id.week_line))
    }

    @Test fun `a Week ring with a goal keeps its own words, and setting the goal redraws it`() {
        val monday = LocalDate.now().minusDays(30)
        val none = WidgetData(emptyList(), emptyList(), false, colours = colours)
        val set = WidgetData(emptyList(), emptyList(), false, goal = "$monday:3", colours = colours)
        assertEquals("this week", inflate(WeekWidget().buildFor(context, set, 150, 150)).text(R.id.week_label))
        assertNotEquals(WeekWidget().signature(none), WeekWidget().signature(set))
    }

    @Test fun `each picker widget has a still preview image`() {
        for (info in listOf(R.xml.widget_today_info, R.xml.widget_info_week, R.xml.widget_info_start, R.xml.widget_info_last)) {
            val xml = context.resources.getXml(info)
            while (xml.eventType != org.xmlpull.v1.XmlPullParser.START_TAG) xml.next()
            val image = xml.getAttributeResourceValue("http://schemas.android.com/apk/res/android", "previewImage", 0)
            assertNotEquals("previewImage in $info", 0, image)
            assertTrue(context.resources.getDrawable(image, null) != null)
        }
    }

    @Test fun `the midnight receiver also listens for a changed date, clock, time zone and a restart`() {
        val filters = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext.packageManager
            .queryBroadcastReceivers(android.content.Intent("android.intent.action.DATE_CHANGED").setPackage(context.packageName), 0)
        assertTrue("WidgetMidnightReceiver is not registered for DATE_CHANGED", filters.any { it.activityInfo.name == "clean.app.WidgetMidnightReceiver" })
        for (action in listOf("android.intent.action.TIME_SET", "android.intent.action.TIMEZONE_CHANGED", "android.intent.action.BOOT_COMPLETED")) {
            val found = context.packageManager.queryBroadcastReceivers(android.content.Intent(action).setPackage(context.packageName), 0)
            assertTrue(action, found.any { it.activityInfo.name == "clean.app.WidgetMidnightReceiver" })
        }
    }
}
