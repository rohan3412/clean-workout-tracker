package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * B10 stage 1 (audit 2026-12-16, Rohan's Q15): a folder keeps the newest 10 scheduled backups, and a scheduled backup is not made when the data
 * has not changed since the last one (so an old backup is never rotated out for an identical copy). Data here is written by hand.
 */
class B10Stage1Test {
    private fun names(days: Int) = (1..days).map { autoBackupName(kotlinx.datetime.LocalDateTime(2026, 11, it, 8, 0)) }

    // --- keep 10 ---

    @Test fun aFolderKeepsTheNewestTen() {
        assertEquals(10, AUTO_BACKUP_KEEP)
        val all = names(12)
        assertEquals(all.take(2), autoBackupsToDelete(all).sorted())
        assertEquals(emptyList(), autoBackupsToDelete(names(10)))
    }

    @Test fun onlyScheduledBackupsAreEverCounted() {
        val mine = names(11)
        val others = listOf("holiday.zip", "Clean backup 2026-11-01.zip", "notes.txt")
        assertEquals(listOf(mine.first()), autoBackupsToDelete(mine + others))
    }

    // --- unchanged data ---

    private val workouts = BackupTable("workout_row", listOf(
        listOf("1", "1", "2026-11-02 18:00:00", "Push", "Bench Press (Barbell)", "60.0", "8"),
        listOf("2", "1", "2026-11-02 18:00:00", "Push", "Bench Press (Barbell)", "62.5", "6"),
    ))
    private val kv = BackupTable("kv", listOf(listOf("theme", "crimson"), listOf("active", "1")))
    private val files = listOf("photos/1/a.jpg" to 1200L, "places/p.json" to 80L)

    @Test fun theSameDataGivesTheSameFingerprint() {
        assertEquals(backupFingerprint(listOf(workouts, kv), files), backupFingerprint(listOf(workouts, kv), files))
    }

    @Test fun oneChangedNumberOrNameChangesTheFingerprint() {
        val base = backupFingerprint(listOf(workouts, kv), files)
        val heavier = BackupTable("workout_row", workouts.rows.map { if (it[0] == "2") it.toMutableList().also { r -> r[5] = "65.0" } else it })
        val renamed = BackupTable("workout_row", workouts.rows.map { it.toMutableList().also { r -> r[3] = "Pull" } })
        assertNotEquals(base, backupFingerprint(listOf(heavier, kv), files))
        assertNotEquals(base, backupFingerprint(listOf(renamed, kv), files))
        assertNotEquals(base, backupFingerprint(listOf(workouts, kv), files + ("moments/m.jpg" to 5L)))
        assertNotEquals(base, backupFingerprint(listOf(workouts, kv), listOf("photos/1/a.jpg" to 1201L, "places/p.json" to 80L)))
        assertNotEquals(base, backupFingerprint(listOf(workouts), files))
    }

    @Test fun cellsThatLookAlikeButAreSplitDifferentlyAreNotTheSame() {
        val a = BackupTable("t", listOf(listOf("ab", "c")))
        val b = BackupTable("t", listOf(listOf("a", "bc")))
        val nul = BackupTable("t", listOf(listOf(null, "c")))
        val empty = BackupTable("t", listOf(listOf("", "c")))
        assertNotEquals(backupFingerprint(listOf(a), emptyList()), backupFingerprint(listOf(b), emptyList()))
        assertNotEquals(backupFingerprint(listOf(nul), emptyList()), backupFingerprint(listOf(empty), emptyList()))
    }

    @Test fun theBackupsOwnBookkeepingDoesNotCountAsAChange() {
        // Recording "last backup" writes kv rows, which must not make the data look changed.
        val noted = BackupTable("kv", kv.rows + listOf(listOf("autobackup.last", "2026-11-02 08:00:00"), listOf("autobackup.fp", "abc|x.zip"), listOf("autobackup.error", "x")))
        assertEquals(backupFingerprint(listOf(workouts, kv), files), backupFingerprint(listOf(workouts, noted), files))
        // But an option the user changed is a change.
        val dark = BackupTable("kv", listOf(listOf("theme", "graphite"), listOf("active", "1")))
        assertNotEquals(backupFingerprint(listOf(workouts, kv), files), backupFingerprint(listOf(workouts, dark), files))
    }

    @Test fun aBackupIsSkippedOnlyWhenTheDataIsTheSameAndTheLastFileIsStillThere() {
        val fp = backupFingerprint(listOf(workouts, kv), files)
        val last = autoBackupNote(fp, "Clean auto backup 2026-11-02 0800.zip")
        val here = listOf("Clean auto backup 2026-11-02 0800.zip", "Clean auto backup 2026-11-01 0800.zip")
        assertTrue(autoBackupUnchanged(fp, last, here))
        // Changed data, nothing recorded, a garbled record, or the last file deleted by hand: a backup is made.
        assertFalse(autoBackupUnchanged(fp + "0", last, here))
        assertFalse(autoBackupUnchanged(fp, null, here))
        assertFalse(autoBackupUnchanged(fp, "garbage", here))
        assertFalse(autoBackupUnchanged(fp, last, here.drop(1)))
    }
}
