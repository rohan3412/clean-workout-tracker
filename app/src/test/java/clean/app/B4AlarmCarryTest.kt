package clean.app

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import clean.app.android.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** B4, WN-7: scheduling a rest puts the buzz, the bell tone and the accent on the alarms. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class B4AlarmCarryTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun `the alarms carry the buzz, the tone and the accent`() {
        RestAlert.schedule(context, System.currentTimeMillis() + 60_000, null, 60, null, accent = 0xFF112233.toInt(), buzz = true, tone = RestTone.GlassPing)
        val sent = shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms.map { shadowOf(it.operation).savedIntent }.associateBy { it.action }
        assertEquals("glass-ping", sent.getValue(RestAlert.END).getStringExtra("tone"))
        assertTrue(sent.getValue(RestAlert.END).getBooleanExtra("buzz", false))
        assertEquals("glass-ping", sent.getValue(RestAlert.COUNTDOWN).getStringExtra("tone"))
        assertEquals(0xFF112233.toInt(), sent.getValue(RestAlert.COUNTDOWN).getIntExtra("accent", 0))
        assertEquals(0xFF112233.toInt(), sent.getValue(RestAlert.AMBER).getIntExtra("accent", 0))
    }

    @Test fun `a silent rest carries no tone`() {
        RestAlert.schedule(context, System.currentTimeMillis() + 60_000, null, 60, null, buzz = false, tone = null)
        val end = shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms.map { shadowOf(it.operation).savedIntent }.first { it.action == RestAlert.END }
        assertEquals("", end.getStringExtra("tone"))
        assertFalse(end.getBooleanExtra("buzz", true))
    }
}
