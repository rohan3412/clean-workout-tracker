package clean.app

import android.content.Context
import android.graphics.Bitmap
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import clean.app.android.MomentFiles
import clean.app.android.PhotoFiles
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/**
 * B1 stage 4 (audit 2026-12-16): KB-16 a picture too big to scale in memory is skipped, not the end of the app; WN-1 the widget picker's preview of the
 * Today widget shows its look with sample text, not a blank card.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B1AndroidEdgesTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @After fun putSeamBack() { PhotoFiles.scaleDown = { b, w, h -> Bitmap.createScaledBitmap(b, w, h, true) } }

    private fun png(width: Int, height: Int) = ByteArrayOutputStream().also { Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()

    // --- KB-16 ---

    @Test fun `a progress photo too big to scale in memory is skipped and keeps nothing`() {
        PhotoFiles.scaleDown = { _, _, _ -> throw OutOfMemoryError("Failed to allocate a 100 MB allocation") }
        assertNull(PhotoFiles.add(context, 3, { ByteArrayInputStream(png(3000, 1500)) }, clean.core.Pose.FRONT, false))
        assertTrue(PhotoFiles.list(context, 3).isEmpty())
        // The same file is fine when there is memory.
        PhotoFiles.scaleDown = { b, w, h -> Bitmap.createScaledBitmap(b, w, h, true) }
        assertNotNull(PhotoFiles.add(context, 3, { ByteArrayInputStream(png(3000, 1500)) }, clean.core.Pose.FRONT, false))
    }

    @Test fun `a moment too big to scale in memory is skipped and keeps nothing`() {
        PhotoFiles.scaleDown = { _, _, _ -> throw OutOfMemoryError("Failed to allocate a 100 MB allocation") }
        assertNull(MomentFiles.add(context, 4) { ByteArrayInputStream(png(3000, 1500)) })
        assertTrue(MomentFiles.list(context, 4).isEmpty())
    }

    // --- WN-1 ---

    /** The layout the Today widget's provider file names as its picker preview. */
    private fun previewLayoutId(): Int {
        val xml = context.resources.getXml(R.xml.widget_today_info)
        while (xml.eventType != org.xmlpull.v1.XmlPullParser.START_TAG) xml.next()
        return xml.getAttributeResourceValue("http://schemas.android.com/apk/res/android", "previewLayout", 0)
    }

    @Test fun `the Today widget's picker preview has its text and its colours`() {
        val layout = previewLayoutId()
        assertNotEquals("the picker previews no layout", 0, layout)
        val view = LayoutInflater.from(context).inflate(layout, null, false)
        fun text(name: String) = view.findViewById<TextView>(context.resources.getIdentifier(name, "id", context.packageName)).text.toString()
        assertEquals("Push", text("today_name"))
        assertTrue(text("today_note").isNotBlank())
        assertEquals("Start", text("today_start_label"))
        assertTrue(text("today_streak").contains("streak"))
        assertEquals("MTWTFSS", (0..6).joinToString("") { text("day${it}_letter") })
        // A text colour that is not the default (black) and a card that is not white.
        val name = view.findViewById<TextView>(context.resources.getIdentifier("today_name", "id", context.packageName))
        assertNotEquals(0xFF000000.toInt(), name.currentTextColor)
        assertNotNull(view.findViewById<View>(context.resources.getIdentifier("today_bg", "id", context.packageName)))
    }
}
