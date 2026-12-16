package clean.app

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * B8 stage 1 (audit 2026-12-16, WN-2, WN-3, WN-4 old receivers kept): every widget is drawn in the look's colours, by day and by night;
 * Today picks its layout from its size (2x1, 4x1, 4x2) and nothing is cut; every provider declares real sizes; the seven old receivers stay.
 * All data invented.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class B8Stage1WidgetsTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    // Day set: text red; night set: text green (page, raised, text, muted, accent, on accent).
    private val data = WidgetData(emptyList(), listOf(Triple(1L, "Push", "")), false, colours = "-1,-1,-65536,-1,-1,-1", coloursNight = "-1,-1,-16711936,-1,-1,-1")

    private fun inflate(views: android.widget.RemoteViews): View = views.apply(context, FrameLayout(context))

    // --- WN-3: the layout follows the size ---

    @Test fun `Today picks its layout from its size in dp`() {
        assertEquals(R.layout.widget_today_2x1, todayLayoutFor(150, 73))
        assertEquals(R.layout.widget_today_2x1, todayLayoutFor(150, 150))
        assertEquals(R.layout.widget_today_4x1, todayLayoutFor(320, 73))
        assertEquals(R.layout.widget_today, todayLayoutFor(320, 150))
        assertEquals(R.layout.widget_today, todayLayoutFor(250, 110))
    }

    @Test fun `Today at 2 by 1 has the name and the button and no day row, at 4 by 1 the day row too, at 4 by 2 the week line`() {
        val small = inflate(TodayWidget().buildFor(context, data, 150, 73))
        assertEquals("Push", small.findViewById<TextView>(R.id.today_name).text.toString())
        assertNotNull(small.findViewById<View>(R.id.today_start))
        assertEquals(null, small.findViewById<View>(R.id.today_days))
        val wide = inflate(TodayWidget().buildFor(context, data, 320, 73))
        assertNotNull(wide.findViewById<View>(R.id.today_days))
        assertEquals(null, wide.findViewById<View>(R.id.today_week_line))
        val big = inflate(TodayWidget().buildFor(context, data, 320, 150))
        assertNotNull(big.findViewById<View>(R.id.today_days))
        assertNotNull(big.findViewById<View>(R.id.today_week_line))
    }

    @Test fun `every widget declares its size in cells and the most it can be stretched to`() {
        for (info in listOf(R.xml.widget_today_info, R.xml.widget_info_week, R.xml.widget_info_start, R.xml.widget_info_last)) {
            val xml = context.resources.getXml(info)
            while (xml.eventType != org.xmlpull.v1.XmlPullParser.START_TAG) xml.next()
            fun attr(name: String) = xml.getAttributeValue("http://schemas.android.com/apk/res/android", name)
            assertNotNull("$info targetCellWidth", attr("targetCellWidth"))
            assertNotNull("$info targetCellHeight", attr("targetCellHeight"))
            assertNotNull("$info maxResizeWidth", attr("maxResizeWidth"))
            assertNotNull("$info maxResizeHeight", attr("maxResizeHeight"))
        }
    }

    // --- WN-2: the look, by day and by night ---

    private val all: List<CleanWidget> = listOf(WeekWidget(), StartWidget(), LastWidget(), NextWidget(), DaysWidget(), RestDaysWidget())

    private fun mainColour(widget: CleanWidget) = inflate(widget.build(context, data)).findViewById<TextView>(R.id.widget_main).currentTextColor

    @Test fun `the small widgets use the look's day colours by day`() {
        for (w in all) assertEquals(w.javaClass.simpleName, -65536, mainColour(w))
    }

    @Test @Config(sdk = [35], qualifiers = "night") fun `the small widgets use the look's night colours by night`() {
        for (w in all) assertEquals(w.javaClass.simpleName, -16711936, mainColour(w))
    }

    @Test fun `the small widgets' tile is drawn from the card colour, not a fixed dark slab`() {
        for (w in all) {
            val view = inflate(w.build(context, data))
            assertNotNull(w.javaClass.simpleName, view.findViewById<View>(R.id.widget_bg))
            assertEquals("no fixed background on the root", null, view.findViewById<View>(R.id.widget_root).background)
        }
    }

    @Test fun `with no look stored the small widgets are the Graphite dark tile`() {
        val plain = WidgetData(emptyList(), emptyList(), false)
        assertNotEquals(0xFF000000.toInt(), inflate(WeekWidget().build(context, plain)).findViewById<TextView>(R.id.widget_main).currentTextColor)
    }

    // --- WN-4: the old widgets on a home screen keep working ---

    @Test fun `the seven old receivers are still in the manifest`() {
        for (name in listOf("WeekWidget", "StartWidget", "LastWidget", "NextWidget", "DaysWidget", "RestDaysWidget", "TodayWidget")) {
            val info = context.packageManager.getReceiverInfo(ComponentName(context.packageName, "clean.app.$name"), PackageManager.GET_META_DATA)
            assertTrue(name, info.metaData?.containsKey("android.appwidget.provider") == true)
        }
    }
}
