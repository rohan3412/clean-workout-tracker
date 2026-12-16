package clean.app

import android.content.Context
import android.content.pm.ShortcutManager
import androidx.test.core.app.ApplicationProvider
import clean.app.android.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** B4, WN-10 and WN-26: the three launcher shortcuts have a glyph each, and Start reads "Start Pull" when that fits. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class B4ShortcutTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private fun shortcuts(name: String, running: Boolean) = run {
        applyShortcuts(context, WidgetData(emptyList(), listOf(Triple(1L, name, "")), running))
        context.getSystemService(ShortcutManager::class.java).dynamicShortcuts.associateBy { it.id }
    }

    /** The icon's resource id; the launcher reads it, the app's compile-time view of ShortcutInfo hides it. */
    private fun android.content.pm.ShortcutInfo.iconRes(): Int =
        (android.content.pm.ShortcutInfo::class.java.getMethod("getIcon").invoke(this) as android.graphics.drawable.Icon).resId

    @Test fun `each shortcut has its own icon`() {
        val shown = shortcuts("Pull", running = true).values
        assertTrue("three shortcuts", shown.size == 3)
        assertEquals("three different icons", 3, shown.map { it.iconRes() }.toSet().size)
        assertTrue("not the app's own icon", shown.none { it.iconRes() == R.mipmap.ic_launcher })
    }

    @Test fun `the short label says Start Pull when it fits in 24 characters`() {
        val start = shortcuts("Pull", running = false).values.first { it.shortLabel.toString().contains("Pull") }
        assertEquals("Start Pull", start.shortLabel.toString())
        assertEquals("Start Pull", start.longLabel.toString())
    }

    @Test fun `a long name keeps only the name in 24 characters`() {
        val name = "Upper body strength day"
        val start = shortcuts(name + " two", running = false).values.first { it.shortLabel.toString().startsWith("Upper") }
        assertEquals(24, start.shortLabel!!.length)
    }
}
