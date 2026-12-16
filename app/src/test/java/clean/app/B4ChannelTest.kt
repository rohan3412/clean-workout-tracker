package clean.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import clean.app.android.*
import clean.app.data.CleanDb
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** B4, WN-9 and WN-21: one bell channel (the chosen tone's), at the ordinary importance so the bell does not cover the app; the older channels are taken away. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class B4ChannelTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val manager: NotificationManager get() = context.getSystemService(NotificationManager::class.java)
    private fun end(tone: String) = runBlocking {
        CleanDb.close()
        RestAlertReceiver().handle(context, Intent(context, RestAlertReceiver::class.java).setAction(RestAlert.END).putExtra("end", System.currentTimeMillis()).putExtra("buzz", true).putExtra("tone", tone))
    }

    @Test fun `only the chosen tone has a bell channel, at default importance`() {
        end("glass-ping")
        val ids = manager.notificationChannels.map { it.id }.toSet()
        assertEquals(setOf("rest_bell_glass-ping", "rest_running"), ids)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, manager.getNotificationChannel("rest_bell_glass-ping").importance)
        assertEquals("rest_bell_glass-ping", shadowOf(manager).getNotification(7002)!!.channelId)
    }

    @Test fun `choosing another tone takes the old channels away`() {
        manager.createNotificationChannel(NotificationChannel("rest_over", "old", NotificationManager.IMPORTANCE_HIGH))
        manager.createNotificationChannel(NotificationChannel("rest_over_marimba", "old", NotificationManager.IMPORTANCE_HIGH))
        end("gong")
        end("wood")
        assertEquals(setOf("rest_bell_wood", "rest_running"), manager.notificationChannels.map { it.id }.toSet())
        assertNull(manager.getNotificationChannel("rest_over_marimba"))
    }

    @Test fun `a silent end still posts quietly with no bell channel`() {
        end("")
        assertEquals("rest_running", shadowOf(manager).getNotification(7002)!!.channelId)
        assertEquals(setOf("rest_running"), manager.notificationChannels.map { it.id }.toSet())
    }
}
