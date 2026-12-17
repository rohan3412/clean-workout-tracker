package clean.app

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import clean.app.android.*
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Profile
import clean.app.data.ProgramEntity
import clean.app.data.Repo
import clean.app.data.TemplateEntity
import clean.app.data.open
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * B1 stage 2 (audit 2026-12-16): KB-9 a program is imported, deleted, reordered and copied in one transaction, KB-11 the profile edit writes the one
 * column that changed, SP-24 after a profile switch the old profile's list is gone before the new one arrives.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B1ProgramsProfilesTest {
    @get:Rule val compose = createEmptyComposeRule()

    private fun repo() = Repo(CleanDb.open(ApplicationProvider.getApplicationContext()))

    private fun template(profile: Long, name: String, position: Int = 0, id: Long = 0) = TemplateEntity(id, profile, name, "[]", position = position)

    private fun awaitTrue(seen: () -> Any? = { null }, condition: () -> Boolean) {
        val until = System.currentTimeMillis() + 30_000
        while (!condition()) {
            check(System.currentTimeMillis() < until) { "Condition still not satisfied after 30 s; saw ${seen()}" }
            Thread.sleep(50)
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        }
    }

    private fun open(setup: suspend (Repo, Long) -> Unit): Triple<ActivityScenario<MainActivity>, AppModel, Long> {
        val id = runBlocking {
            val repo = repo()
            val id = repo.createProfile("Test")
            repo.dao.put(Kv("active", id.toString()))
            repo.dao.put(Kv("welcome:$id", "done"))
            setup(repo, id)
            id
        }
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        lateinit var model: AppModel
        scenario.onActivity { model = ViewModelProvider(it)[AppModel::class.java] }
        compose.waitUntil(30_000) { model.loaded }
        return Triple(scenario, model, id)
    }

    // --- KB-9 ---

    @Test fun `a program whose third template cannot be written is not left half made`() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("Programs")
        // The second and third template carry one id, so the third insert fails after the program and the first two were written.
        val templates = listOf(template(id, "Push", 0), template(id, "Pull", 1, id = 900), template(id, "Legs", 2, id = 900))
        try {
            repo.importProgram(id, ProgramEntity(profileId = id, name = "PPL"), templates)
            fail("the third template should not have been written")
        } catch (e: Exception) { /* the insert is refused */ }
        assertEquals(emptyList<String>(), repo.dao.programsNow(id).map { it.name })
        assertEquals(emptyList<String>(), repo.dao.templatesNow(id).map { it.name })
    }

    @Test fun `deleting a program takes its copies and its place as the current program together`() = runBlocking {
        val repo = repo()
        val id = repo.createProfile("Programs")
        val program = repo.importProgram(id, ProgramEntity(profileId = id, name = "PPL"), listOf(template(id, "Push", 0), template(id, "Pull", 1)))
        repo.dao.insert(template(id, "Push"))
        repo.dao.put(Kv(repo.currentProgramKey(id), program.toString()))
        repo.deleteProgram(id, program)
        assertEquals(emptyList<String>(), repo.dao.programsNow(id).map { it.name })
        assertEquals(listOf("Push"), repo.dao.templatesNow(id).map { it.name })
        assertNull(repo.dao.get(repo.currentProgramKey(id)))
    }

    @Test fun `two moves in a row each read the order the first one left`() {
        var program = 0L
        val (scenario, model, id) = open { repo, p ->
            program = repo.importProgram(p, ProgramEntity(profileId = p, name = "PPL"), listOf(template(p, "A", 0), template(p, "B", 1), template(p, "C", 2)))
        }
        awaitTrue { model.templates.value.size == 3 }
        val ids = model.templates.value.sortedBy { it.position }.map { it.id }
        // Both are asked before the model has heard the first one's result.
        compose.runOnIdle {
            model.moveInProgram(program, ids[2], 0)
            model.moveInProgram(program, ids[1], 0)
        }
        awaitTrue({ model.templates.value.sortedBy { it.position }.map { it.name to it.position } }) { model.templates.value.sortedBy { it.position }.map { it.name } == listOf("B", "C", "A") }
        assertEquals(listOf(0, 1, 2), model.templates.value.map { it.position }.sorted())
        scenario.close()
    }

    // --- KB-11 ---

    @Test fun `editing the name, the unit and the height one after another keeps all three`() {
        val (scenario, model, id) = open { _, _ -> }
        awaitTrue { model.profile.value != null }
        // All three are asked from the same screen state, before the profile flow has heard any of them.
        compose.runOnIdle {
            model.setProfileName(id, "Anna")
            model.setProfileUnit(id, "lb")
            model.setProfileHeight(id, 172.5)
        }
        awaitTrue { model.profile.value == Profile(id, "Anna", "lb", 172.5) }
        compose.runOnIdle { model.setProfileHeight(id, null) }
        awaitTrue { model.profile.value?.heightCm == null }
        assertEquals(Profile(id, "Anna", "lb", null), model.profile.value)
        scenario.close()
    }

    // --- SP-24 ---

    @Test fun `after a switch the old profile's list is gone before the new one arrives`() = runBlocking {
        val ids = MutableStateFlow<Long?>(1L)
        val newOne = CompletableDeferred<Unit>()
        val seen = mutableListOf<List<String>>()
        val job = launch {
            ids.perId(emptyList<String>()) { id -> if (id == 1L) flowOf(listOf("Mon", "Tue")) else flow { newOne.await(); emit(listOf("Wed")) } }.collect { seen += it }
        }
        delay(200)
        assertEquals(listOf(listOf("Mon", "Tue")), seen.filter { it.isNotEmpty() })
        ids.value = 2L
        delay(200)
        // The new profile's rows have not come yet: nothing of the old one may be on show.
        assertEquals(emptyList<String>(), seen.last())
        newOne.complete(Unit)
        delay(200)
        assertEquals(listOf("Wed"), seen.last())
        job.cancel()
    }
}
