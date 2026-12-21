package clean.app

import android.app.NotificationManager
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.os.Vibrator
import androidx.test.core.app.ApplicationProvider
import clean.app.android.*
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.open
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** B4, WN-7: the rest alarms carry the buzz, the bell tone and the accent, so the receiver buzzes and rings before it opens the database. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class B4AlarmTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val notifications get() = shadowOf(context.getSystemService(NotificationManager::class.java))

    /** The phone's database, seeded with the rest feedback set to "off". */
    private fun seed(restEnd: String) {
        CleanDb.close()
        runBlocking {
            val db = CleanDb.open(context)
            val id = Repo(db).createProfile("Sam")
            db.dao().put(Kv("active", id.toString()))
            db.dao().put(Kv("feedback.restEnd", restEnd))
        }
    }

    /** The database unreadable, as when the phone is busy or the file is damaged. */
    private fun breakDatabase() {
        CleanDb.close()
        context.getDatabasePath("clean.db").apply { writeText("not a database"); parentFile?.listFiles()?.filter { it.name.startsWith("clean.db-") }?.forEach { it.delete() } }
    }

    @Test fun `the bell rings from what the alarm carries even when the database cannot be read`() {
        seed("off")
        breakDatabase()
        val end = System.currentTimeMillis()
        val alarm = Intent(context, RestAlertReceiver::class.java).setAction(RestAlert.END).putExtra("end", end).putExtra("buzz", true).putExtra("tone", "glass-ping")
        runCatching { runBlocking { RestAlertReceiver().handle(context, alarm) } }
        val bell = notifications.getNotification(7002)
        assertNotNull("the bell was not rung before the database was opened", bell)
        assertTrue(bell!!.channelId!!.endsWith("glass-ping"))
    }

    @Test fun `the buzz comes from what the alarm carries, not from the database`() {
        seed("sound")
        val alarm = Intent(context, RestAlertReceiver::class.java).setAction(RestAlert.COUNTDOWN).putExtra("end", System.currentTimeMillis() + 3_000).putExtra("buzz", true).putExtra("tone", "")
        assertFalse("already vibrating before the alarm", shadowOf(context.getSystemService(Vibrator::class.java)).isVibrating)
        runBlocking { RestAlertReceiver().handle(context, alarm) }
        assertTrue("no buzz although the alarm asked for one", shadowOf(context.getSystemService(Vibrator::class.java)).isVibrating)
    }

    @Test fun `an alarm from an older version, with nothing carried, still reads the database`() {
        seed("sound")
        val alarm = Intent(context, RestAlertReceiver::class.java).setAction(RestAlert.END).putExtra("end", System.currentTimeMillis())
        runBlocking { RestAlertReceiver().handle(context, alarm) }
        assertNotNull(notifications.getNotification(7002))
    }

    @Test fun `a silent alarm rings no bell although the database says sound`() {
        seed("sound")
        val alarm = Intent(context, RestAlertReceiver::class.java).setAction(RestAlert.END).putExtra("end", System.currentTimeMillis()).putExtra("buzz", true).putExtra("tone", "")
        runBlocking { RestAlertReceiver().handle(context, alarm) }
        assertEquals("quiet notification, not a bell channel", false, notifications.getNotification(7002)!!.channelId!!.contains("-") )
    }
}
