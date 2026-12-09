package clean.app

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.android.*
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.open
import clean.core.SetType
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Round 42 (2026-12-01, the outside review): a warm-up set no longer starts a rest unless Settings, Rest by set type, gives warm-ups one.
 * Working sets, failure and drop sets keep what they had.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class Round42Test {
    @get:Rule val compose = createEmptyComposeRule()
    private lateinit var model: AppModel
    private var launched: ActivityScenario<MainActivity>? = null

    @After fun closeTheApp() { runCatching { launched?.close() }; launched = null }

    private fun launch() {
        runBlocking {
            val repo = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))
            // The database outlives a test: what an earlier one set is taken off.
            for (key in listOf("rest.seconds", "rest.warmup", "rest.failure", "rest.drop", "rest.hard")) repo.dao.remove(key)
            val id = repo.createProfile("Test")
            repo.dao.put(Kv("active", id.toString()))
            repo.dao.put(Kv("welcome:$id", "done"))
            repo.dao.put(Kv("glass.reduce", "on")) // Haze cannot blur in Robolectric: solid glass
            repo.dao.put(Kv("whatsnew.seen", "1.1.0"))
            repo.dao.put(Kv("ui.motion", "off"))
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        launched = scenario
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(10_000) { model.loaded }
    }

    private fun setOption(key: String, value: String?) {
        compose.runOnIdle { model.setOption(key, value) }
        compose.waitUntil(5_000) { model.options.value[key] == value }
    }

    @Test fun aWarmUpHasNoRestByDefaultAndWorkingSetsKeepTheUsualOne() {
        launch()
        val lift = "Bench Press (Barbell)"
        assertEquals(0, model.restFor(lift, SetType.WARMUP))
        assertEquals(120, model.restFor(lift, SetType.NORMAL))
        assertEquals(120, model.restFor(lift, SetType.FAILURE))
        assertEquals(120, model.restFor(lift, SetType.DROP))
    }

    @Test fun settingsCanGiveWarmUpsARestBackAndAStoredZeroStillMeansNone() {
        launch()
        val lift = "Bench Press (Barbell)"
        setOption("rest.warmup", "60")
        assertEquals(60, model.restFor(lift, SetType.WARMUP))
        setOption("rest.warmup", "0")
        assertEquals(0, model.restFor(lift, SetType.WARMUP))
    }
}
