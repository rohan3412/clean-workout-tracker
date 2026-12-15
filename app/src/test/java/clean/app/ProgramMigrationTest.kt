package clean.app

import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import clean.app.data.DB_FILE
import clean.app.data.open
import clean.core.ProgramDay
import clean.core.ProgramVersion
import clean.core.decodeEras
import clean.core.encodeProgram
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The version 9 to 10 migration on a real SQLite file (Robolectric): Room accepts the migrated tables, and the data step turns folders into programs
 * (copies, the plain originals stay), makes the Current split's folder the current program, turns a weekly Program into a program, and keeps the
 * era list, `split.on` and the weekly Program as they were. All data invented.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class ProgramMigrationTest {
    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()

    @After fun close() { CleanDb.close(); context.deleteDatabase(DB_FILE) }

    private fun version9(db: SQLiteDatabase, splitOn: Boolean) {
        db.execSQL("CREATE TABLE `profile` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `unit` TEXT NOT NULL, `heightCm` REAL)")
        db.execSQL("CREATE TABLE `workout_row` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `profileId` INTEGER NOT NULL, `workoutNumber` TEXT NOT NULL, `date` TEXT NOT NULL, `workoutName` TEXT NOT NULL, `durationSeconds` TEXT NOT NULL, `exerciseName` TEXT NOT NULL, `setOrder` TEXT NOT NULL, `weightKg` TEXT NOT NULL, `reps` TEXT NOT NULL, `rpe` TEXT NOT NULL, `distanceMeters` TEXT NOT NULL, `seconds` TEXT NOT NULL, `notes` TEXT NOT NULL, `workoutNotes` TEXT NOT NULL)")
        db.execSQL("CREATE INDEX `index_workout_row_profileId_date` ON `workout_row` (`profileId`, `date`)")
        db.execSQL("CREATE TABLE `measurement_file` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `profileId` INTEGER NOT NULL, `name` TEXT NOT NULL, `header` TEXT NOT NULL)")
        db.execSQL("CREATE INDEX `index_measurement_file_profileId` ON `measurement_file` (`profileId`)")
        db.execSQL("CREATE TABLE `measurement` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `profileId` INTEGER NOT NULL, `file` TEXT NOT NULL, `date` TEXT NOT NULL, `value` TEXT NOT NULL)")
        db.execSQL("CREATE INDEX `index_measurement_profileId` ON `measurement` (`profileId`)")
        db.execSQL("CREATE TABLE `exercise_setting` (`profileId` INTEGER NOT NULL, `name` TEXT NOT NULL, `loadType` TEXT NOT NULL, `unit` TEXT, `muscles` TEXT NOT NULL DEFAULT '', `note` TEXT NOT NULL DEFAULT '', `overall` TEXT NOT NULL DEFAULT '', `noteColor` TEXT NOT NULL DEFAULT '', `favourite` INTEGER NOT NULL DEFAULT 0, `rest` INTEGER NOT NULL DEFAULT -1, `goal` TEXT NOT NULL DEFAULT '', PRIMARY KEY(`profileId`, `name`))")
        db.execSQL("CREATE TABLE `kv` (`key` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`key`))")
        db.execSQL("CREATE TABLE `template` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `profileId` INTEGER NOT NULL, `name` TEXT NOT NULL, `blocks` TEXT NOT NULL, `folder` TEXT NOT NULL DEFAULT '')")
        db.execSQL("CREATE INDEX `index_template_profileId` ON `template` (`profileId`)")
        db.execSQL("INSERT INTO profile (id, name, unit, heightCm) VALUES (1, 'Me', 'kg', 180.0)")
        db.execSQL("INSERT INTO template (profileId, name, blocks, folder) VALUES (1, 'Push A ', '[{\"exercise\":\"Bench\",\"sets\":[\"\",\"\"]}]', 'Current split')")
        db.execSQL("INSERT INTO template (profileId, name, blocks, folder) VALUES (1, 'Loose', '[]', '')")
        db.execSQL("INSERT INTO template (profileId, name, blocks, folder) VALUES (1, 'Pull A', '[{\"exercise\":\"Row\",\"sets\":[\"\"]}]', 'Current split')")
        db.execSQL("INSERT INTO template (profileId, name, blocks, folder) VALUES (1, 'Upper', '[]', 'Old')")
        db.execSQL("INSERT INTO template (profileId, name, blocks, folder) VALUES (1, 'Lower', '[]', 'Old')")
        db.execSQL("INSERT INTO kv (`key`, value) VALUES ('active', '1')")
        if (splitOn) db.execSQL("INSERT INTO kv (`key`, value) VALUES ('split.on', 'on')")
        db.execSQL("INSERT INTO kv (`key`, value) VALUES ('program.eras:1', '0000-01-01|Current split|Push A ,Pull A')")
        val weekly = encodeProgram(listOf(ProgramVersion(LocalDate.parse("2026-11-02"), listOf(ProgramDay("Lower", 5, emptyList()), null, ProgramDay("Loose", 2, emptyList()), null, null, null, null))))
        db.execSQL("INSERT INTO kv (`key`, value) VALUES ('program:1', '${weekly.replace("'", "''")}')")
        db.version = 9
    }

    private fun migrate(splitOn: Boolean) {
        context.deleteDatabase(DB_FILE)
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(DB_FILE).apply { parentFile?.mkdirs() }, null).use { version9(it, splitOn) }
    }

    @Test fun foldersBecomeProgramsAndTheSplitIsCurrent() = runBlocking {
        migrate(splitOn = true)
        val dao = CleanDb.open(context).dao()
        val programs = dao.programsNow(1)
        assertEquals(listOf("Current split", "Old", "Weekly program"), programs.map { it.name })
        val templates = dao.templatesNow(1)
        // The five plain originals are untouched, folder included.
        val plain = templates.filter { it.programId == 0L }
        assertEquals(listOf("Push A ", "Loose", "Pull A", "Upper", "Lower"), plain.map { it.name })
        assertEquals(listOf("Current split", "", "Current split", "Old", "Old"), plain.map { it.folder })
        // The copies, in order, with the same name (text kept as it was, trailing space and all), the same blocks and a link back.
        fun copies(p: Long) = templates.filter { it.programId == p }.sortedBy { it.position }
        val split = copies(programs[0].id)
        assertEquals(listOf("Push A ", "Pull A"), split.map { it.name })
        assertEquals(listOf(plain[0].id, plain[2].id), split.map { it.copyOf })
        assertEquals(listOf(0, 1), split.map { it.position })
        assertEquals(plain[0].blocks, split[0].blocks)
        assertEquals(listOf("Upper", "Lower"), copies(programs[1].id).map { it.name })
        // The weekly program, in weekday order.
        assertEquals(listOf("Lower", "Loose"), copies(programs[2].id).map { it.name })
        // The current program, and what stays as it was.
        assertEquals(programs[0].id.toString(), dao.get("programs.current:1"))
        assertEquals("on", dao.get("split.on"))
        assertTrue(dao.get("program:1")!!.startsWith("2026-11-02|"))
        // The era list keeps its entry; only the program's id is put on it.
        val eras = decodeEras(dao.get("program.eras:1"))
        assertEquals(1, eras.size)
        assertEquals("Current split", eras[0].label)
        assertEquals(listOf("Push A ", "Pull A"), eras[0].templates)
        assertEquals(programs[0].id, eras[0].programId)
    }

    @Test fun withTheSwitchOffNoProgramIsCurrent() = runBlocking {
        migrate(splitOn = false)
        val dao = CleanDb.open(context).dao()
        assertEquals(3, dao.programsNow(1).size)
        assertEquals(null, dao.get("programs.current:1"))
        assertEquals(0, decodeEras(dao.get("program.eras:1")).single().programId)
    }
}
