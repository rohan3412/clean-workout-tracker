package clean.app

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.android.AndroidPlatform
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.open
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** B4, WN-25: on Android 12 and 12L a row offers the system page for exact alarms while they are not allowed. */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [32], qualifiers = "w400dp-h860dp-xhdpi")
class B4ExactAlarmTest {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private fun waitReal(until: () -> Boolean) {
        val end = System.currentTimeMillis() + 15_000
        while (!until()) {
            if (System.currentTimeMillis() > end) throw AssertionError("timed out")
            compose.waitForIdle(); Thread.sleep(50)
        }
    }

    private fun launch(vararg options: Pair<String, String>) {
        CleanDb.close()
        runBlocking {
            val repo = Repo(CleanDb.open(app))
            val id = repo.createProfile("Sam")
            for ((k, v) in listOf("active" to id.toString(), "welcome:$id" to "done", "glass.reduce" to "on", "whatsnew.seen" to "1.1.0", "ui.motion" to "off", TOUR_SEEN to "yes") + options) repo.dao.put(Kv(k, v))
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        waitReal { model.loaded }
        scenario.onActivity { model.settingsPage = PAGE_WORKOUT; model.open(Screen.Settings) }
        compose.waitForIdle()
    }

    private fun scrollTo(text: String) {
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText(text))
        compose.waitForIdle()
    }

    @Test fun `exact alarms count as blocked on Android 12 until allowed`() {
        val platform = AndroidPlatform(app)
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(false)
        assertTrue(platform.exactAlarmsBlocked)
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(true)
        assertFalse(platform.exactAlarmsBlocked)
    }

    @Test fun `a row offers the exact alarm page while the rest alert is on and exact alarms are not allowed`() {
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(false)
        launch("rest.background" to "on")
        scrollTo("Allow exact rest alarms")
        compose.onNodeWithText("Allow exact rest alarms").performClick()
        compose.waitForIdle()
        assertEquals(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, shadowOf(app).nextStartedActivity.action)
    }

    @Test fun `no row once exact alarms are allowed`() {
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(true)
        launch("rest.background" to "on")
        scrollTo("Alert outside the app")
        compose.onAllNodesWithText("Allow exact rest alarms").assertCountEquals(0)
    }
}

