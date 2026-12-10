package clean.app

import androidx.compose.ui.test.junit4.createEmptyComposeRule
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Audit round 1, stability (2026-12-09): one Platform per process, so the model's Platform keeps a live Activity after the Activity is
 * re-created (a turn to the full-screen chart, a font-size change); the rest notification's colour needs no database read when the app passes the accent.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round60StabilityTest {
    @get:Rule val compose = createEmptyComposeRule()
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private fun launch(): ActivityScenario<MainActivity> {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            val id = repo.createProfile("Test")
            repo.dao.put(Kv("active", id.toString()))
            repo.dao.put(Kv("welcome:$id", "done"))
            repo.dao.put(Kv("ui.motion", "off"))
        }
        return ActivityScenario.launch(MainActivity::class.java).also { launched = it }
    }

    @Test fun theModelsPlatformStillHasALiveActivityAfterTheActivityIsRecreated() {
        val scenario = launch()
        var model: AppModel? = null
        var first: android.app.Activity? = null
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java]; first = it }
        val phone = model!!.platform as AndroidPlatform
        assertSame("one platform for the process", (ApplicationProvider.getApplicationContext<CleanApplication>()).platform, phone)
        assertSame(first, phone.activity)

        scenario.recreate()
        var second: android.app.Activity? = null
        scenario.onActivity { second = it; assertSame("the model survives", model, ViewModelProvider(it)[AppModel::class.java]) }
        assertNotSame(first, second)
        assertSame("the model's platform is attached to the new Activity", second, phone.activity)
        assertNotNull(phone.activity?.window?.decorView)
        // The haptic goes through the new Activity's window and does not throw.
        phone.haptic(clean.app.Haptic.entries.first())
    }

    @Test fun theRestColourTakesTheAccentItIsGivenAndReadsNoDatabase() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val far = System.currentTimeMillis() + 120_000
        assertEquals(0xFF123456.toInt(), RestAlert.colourNow(context, far, 0xFF123456.toInt()))
        assertEquals(0xFFE53935.toInt(), RestAlert.colourNow(context, System.currentTimeMillis() + 1_000, 0xFF123456.toInt()))
    }
}
