package clean.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.Kv
import clean.app.data.Repo
import clean.app.data.RowEntity
import clean.app.data.open
import clean.core.WorkoutRow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * B10 stage 6 (Rohan's Q16, KB-8, KB-12): a deleted workout waits 30 days in "Recently deleted", rows exactly as stored and its tag and gym with it,
 * and can be restored; after 30 days it is gone. Its tag and gym keys leave with it, so a later workout at the same start never inherits them.
 * Data is written by hand.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class B10RecentlyDeletedTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val day = 86_400_000L
    private val t0 = 1_800_000_000_000L
    private var p = 0L
    private var other = 0L

    @Before fun startFresh() { CleanDb.close(); runBlocking { repo().let { p = it.createProfile("Rohan"); other = it.createProfile("Sam") } } }
    private fun repo() = Repo(CleanDb.open(context))
    private fun kv(key: String) = runBlocking { repo().dao.get(key) }

    private fun row(profile: Long, date: String, exercise: String, set: Int, kg: String, reps: String, n: String = "1") =
        RowEntity.of(profile, WorkoutRow(n, date, "Push", "3600", exercise, set.toString(), kg, reps, "", "", "", "", ""))

    private val push = "2026-12-08 18:00:00"
    private val pull = "2026-12-10 18:00:00"

    private fun seed() = runBlocking {
        val r = repo()
        r.dao.insertRows(listOf(
            row(p, push, "Bench Press (Barbell)", 1, "60.0", "8", "1"), row(p, push, "Bench Press (Barbell)", 2, "62.5", "6", "1"),
            row(p, pull, "Barbell Row", 1, "70.0", "8", "2"),
            row(other, push, "Squat (Barbell)", 1, "100.0", "5", "1"),
        ))
        r.dao.put(Kv("tag:$p:$push", "heavy")); r.dao.put(Kv("gym:$p:$push", "Home"))
    }

    @Test fun `a deleted workout is listed with its rows exactly as stored and nothing of it is left in the history`() {
        seed()
        val before = runBlocking { repo().dao.rowsOn(p, push) }
        runBlocking { repo().deleteWorkout(p, push, t0) }
        assertTrue(runBlocking { repo().dao.rowsOn(p, push) }.isEmpty())
        val listed = runBlocking { repo().recentlyDeleted(p, t0 + day) }
        assertEquals(1, listed.size)
        assertEquals(before, listed.single().rows)
        assertEquals(t0, listed.single().at)
        assertEquals(30 - 1, listed.single().daysLeft(t0 + day))
    }

    @Test fun `it survives a restart because it is stored, and belongs to its own profile only`() {
        seed()
        runBlocking { repo().deleteWorkout(p, push, t0) }
        CleanDb.close()
        assertEquals(1, runBlocking { repo().recentlyDeleted(p, t0) }.size)
        assertEquals(0, runBlocking { repo().recentlyDeleted(other, t0) }.size)
    }

    @Test fun `its tag and gym keys leave the history with it and come back with it`() {
        seed()
        runBlocking { repo().deleteWorkout(p, push, t0) }
        assertNull("a later workout at the same start would inherit this tag", kv("tag:$p:$push"))
        assertNull(kv("gym:$p:$push"))
        assertTrue(runBlocking { repo().restoreDeleted(p, push, t0 + day) })
        assertEquals("heavy", kv("tag:$p:$push"))
        assertEquals("Home", kv("gym:$p:$push"))
        assertEquals(2, runBlocking { repo().dao.rowsOn(p, push) }.size)
        assertEquals(0, runBlocking { repo().recentlyDeleted(p, t0 + day) }.size)
    }

    @Test fun `a restored workout is the same rows with the same ids and the workouts are numbered again`() {
        seed()
        val before = runBlocking { repo().dao.rowsNow(p) }
        runBlocking { repo().deleteWorkout(p, push, t0) }
        runBlocking { repo().restoreDeleted(p, push, t0) }
        assertEquals(before, runBlocking { repo().dao.rowsNow(p) })
    }

    @Test fun `after thirty days it is gone, a day before it is not`() {
        seed()
        runBlocking { repo().deleteWorkout(p, push, t0) }
        assertEquals(1, runBlocking { repo().recentlyDeleted(p, t0 + 30 * day - 1) }.size)
        assertEquals(0, runBlocking { repo().recentlyDeleted(p, t0 + 30 * day) }.size)
        assertFalse(runBlocking { repo().restoreDeleted(p, push, t0 + 31 * day) })
        assertNull("the record itself is purged", kv("draft:deleted:$p")?.takeIf { it.contains(push) })
    }

    @Test fun `restoring is refused, and the record kept, when a workout now starts at that time`() {
        seed()
        runBlocking { repo().deleteWorkout(p, push, t0) }
        runBlocking { repo().dao.insertRows(listOf(row(p, push, "Deadlift (Barbell)", 1, "120.0", "3", "9"))) }
        assertFalse(runBlocking { repo().restoreDeleted(p, push, t0 + day) })
        assertEquals(1, runBlocking { repo().recentlyDeleted(p, t0 + day) }.size)
        assertEquals("the newer workout is untouched", "Deadlift (Barbell)", runBlocking { repo().dao.rowsOn(p, push) }.single().exerciseName)
    }

    @Test fun `deleting a second workout keeps the first and restoring one leaves the other`() {
        seed()
        runBlocking { repo().deleteWorkout(p, push, t0); repo().deleteWorkout(p, pull, t0 + day) }
        assertEquals(listOf(pull, push), runBlocking { repo().recentlyDeleted(p, t0 + day) }.map { it.rows.first().date })
        runBlocking { repo().restoreDeleted(p, push, t0 + day) }
        assertEquals(listOf(pull), runBlocking { repo().recentlyDeleted(p, t0 + day) }.map { it.rows.first().date })
    }

    @Test fun `deleting the profile deletes its recently deleted too`() {
        seed()
        runBlocking { repo().deleteWorkout(p, push, t0); repo().deleteProfile(p) }
        assertNull(kv("draft:deleted:$p"))
    }
}
