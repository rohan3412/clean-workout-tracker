package clean.app

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import clean.app.data.CleanDb
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * B2: database version 11 adds exercise_setting.barbell (the "Uses a barbell" switch). A version 10 file, built from the exported schema with invented
 * rows, is migrated by the app's own migrations: Room accepts the result, every row is kept, and the switch starts as today's name match
 * (1 for a "(Barbell)" exercise, -1, "follow the name", for the rest) so nothing on screen changes until a switch is flipped.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class B2MigrationTest {
    @Test fun aVersion10FileMigratesToTheSwitchWithNothingLost() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val name = "b2-migration-test.db"
        context.deleteDatabase(name)
        val schema = JSONObject(File("../shared/schemas/clean.app.data.CleanDb/10.json").readText()).getJSONObject("database")
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name).apply { parentFile?.mkdirs() }, null).use { db ->
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val e = entities.getJSONObject(i)
                db.execSQL(e.getString("createSql").replace("\${TABLE_NAME}", e.getString("tableName")))
                val indices = e.optJSONArray("indices")
                for (k in 0 until (indices?.length() ?: 0)) db.execSQL(indices!!.getJSONObject(k).getString("createSql").replace("\${TABLE_NAME}", e.getString("tableName")))
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
            db.execSQL("INSERT INTO profile (id, name, unit, heightCm) VALUES (1, 'Sam', 'kg', 176.0)")
            db.execSQL("INSERT INTO workout_row (profileId, workoutNumber, date, workoutName, durationSeconds, exerciseName, setOrder, weightKg, reps, rpe, distanceMeters, seconds, notes, workoutNotes) VALUES (1, '1', '2026-03-02 18:00:00', 'Push', '3300', 'Bench Press (Barbell)', '1', '82.5', '5', '', '', '', '', '')")
            db.execSQL("INSERT INTO exercise_setting (profileId, name, loadType, unit, goal) VALUES (1, 'Bench Press (Barbell)', 'NORMAL', 'kg', '100.0x5')")
            db.execSQL("INSERT INTO exercise_setting (profileId, name, loadType, unit, favourite, note) VALUES (1, 'Back Squat', 'NORMAL', NULL, 1, 'Belt on')")
            db.execSQL("INSERT INTO exercise_setting (profileId, name, loadType, unit) VALUES (1, 'Deadlift (Barbell) (Sumo)', 'NORMAL', 'lb')")
            db.execSQL("INSERT INTO kv (`key`, value) VALUES ('active', '1')")
            db.version = 10
        }
        val room = Room.databaseBuilder(context, CleanDb::class.java, name).addMigrations(*CleanDb.MIGRATIONS).build()
        try {
            runBlocking {
                val settings = room.dao().settingsNow(1).associateBy { it.name }
                assertEquals(3, settings.size)
                assertEquals("a barbell name starts switched on", 1, settings.getValue("Bench Press (Barbell)").barbell)
                assertEquals(1, settings.getValue("Deadlift (Barbell) (Sumo)").barbell)
                assertEquals("any other name keeps following its name", -1, settings.getValue("Back Squat").barbell)
                assertEquals("what was there is kept", "100.0x5", settings.getValue("Bench Press (Barbell)").goal)
                assertEquals("Belt on", settings.getValue("Back Squat").note)
                assertEquals("lb", settings.getValue("Deadlift (Barbell) (Sumo)").unit)
                assertEquals(1, room.openHelper.readableDatabase.query("SELECT * FROM workout_row").use { it.count })
                assertEquals("1", room.dao().get("active"))
            }
        } finally {
            room.close()
            context.deleteDatabase(name)
        }
    }
}
