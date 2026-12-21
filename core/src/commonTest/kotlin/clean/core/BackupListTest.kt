package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The list of backups inside the app (B10 gap, 2026-12-21): grouping, order and words. Names and sizes are invented, awkward cases included. */
class BackupListTest {
    private fun f(name: String, kind: FoundKind, owner: String = "", size: Long = 1_000_000, modified: Long = 0) = FoundBackup("h/$name", name, kind, owner, size, modified)

    private val found = listOf(
        f("Clean Rohan 2026-12-10 0800.zip", FoundKind.PROFILE, "Rohan"),
        f("Clean Rohan 2026-12-17 0800.zip", FoundKind.PROFILE, "Rohan"),
        f("Clean Anna 2026-12-18 2005.zip", FoundKind.PROFILE, "Anna"),
        f("Clean all 2026-12-17 0800.zip", FoundKind.WHOLE),
        f("Clean all 2026-12-18 2005.zip", FoundKind.WHOLE),
        f("Clean auto backup 2026-11-01 0900.zip", FoundKind.OLDER),
        f("Clean auto backup 2026-11-08 0900.zip", FoundKind.OLDER),
        f("Clean auto backup 2026-11-08 0900 (2).zip", FoundKind.OLDER),
    )

    @Test fun groupsAreWholeFirstThenProfilesByNewestThenOlder() {
        val groups = groupBackups(found.shuffled(kotlin.random.Random(3)))
        assertEquals(listOf("All profiles", "Anna", "Rohan", OLDER_BACKUPS_TITLE), groups.map { it.title })
    }

    @Test fun eachGroupIsNewestFirst() {
        val groups = groupBackups(found.reversed())
        assertEquals(listOf("Clean Rohan 2026-12-17 0800.zip", "Clean Rohan 2026-12-10 0800.zip"), groups.first { it.title == "Rohan" }.items.map { it.name })
        assertEquals(listOf("Clean all 2026-12-18 2005.zip", "Clean all 2026-12-17 0800.zip"), groups.first { it.kind == FoundKind.WHOLE }.items.map { it.name })
    }

    @Test fun twoBackupsInTheSameMinuteKeepAStableOrder() {
        val older = groupBackups(found).last().items.map { it.name }
        assertEquals(setOf("Clean auto backup 2026-11-08 0900.zip", "Clean auto backup 2026-11-08 0900 (2).zip"), older.take(2).toSet())
        assertEquals("Clean auto backup 2026-11-01 0900.zip", older.last())
    }

    @Test fun aNameWithoutAStampFallsBackToTheFilesOwnTime() {
        val a = f("Clean all x.zip", FoundKind.WHOLE, modified = 5)
        val b = f("Clean all y.zip", FoundKind.WHOLE, modified = 9)
        assertEquals(listOf("Clean all y.zip", "Clean all x.zip"), groupBackups(listOf(a, b)).single().items.map { it.name })
    }

    @Test fun twoProfilesWithTheSameNameAreOneGroupAndNoBackupsIsNoGroups() {
        assertEquals(1, groupBackups(listOf(f("Clean Sam 2026-12-01 0800.zip", FoundKind.PROFILE, "Sam"), f("Clean Sam 2026-12-02 0800.zip", FoundKind.PROFILE, "Sam"))).size)
        assertTrue(groupBackups(emptyList()).isEmpty())
    }

    @Test fun onlyBackupNamesAreListed() {
        assertTrue(isBackupZipName("Clean Rohan 2026-12-17 0800.zip"))
        assertTrue(isBackupZipName("Clean all 2026-12-17 0800.zip"))
        assertTrue(isBackupZipName("Clean auto backup 2026-11-08 0900 (2).zip"))
        assertFalse(isBackupZipName("holiday.zip"))
        assertFalse(isBackupZipName("Clean Rohan 2026-12-17 0800.tmp"))
        assertFalse(isBackupZipName("profile.json"))
    }

    @Test fun theDateInANameIsReadAndAbsentWhenThereIsNone() {
        assertEquals("2026-12-17 08:00:00", backupNameDate("Clean Rohan 2026-12-17 0800.zip"))
        assertEquals("2026-11-08 09:00:00", backupNameDate("Clean auto backup 2026-11-08 0900 (2).zip"))
        assertNull(backupNameDate("holiday.zip"))
    }

    @Test fun sizesAreSaidInWords() {
        assertEquals("0 B", backupSizeText(0))
        assertEquals("999 B", backupSizeText(999))
        assertEquals("812 KB", backupSizeText(812_300))
        assertEquals("1.0 MB", backupSizeText(999_600))
        assertEquals("4.2 MB", backupSizeText(4_230_000))
        assertEquals("48 MB", backupSizeText(48_400_000))
        assertEquals("2300 MB", backupSizeText(2_300_000_000))
    }
}

/** What a backup leaves out: the stored text of the profiles left out. */
class BackupLeftOutTest {
    @Test fun leavingOutAndPuttingBackRoundTrips() {
        var text: String? = null
        text = backupLeftOutText(text, 7, true)
        text = backupLeftOutText(text, 3, true)
        assertEquals("3,7", text)
        assertEquals(setOf(3L, 7L), backupLeftOut(text))
        assertEquals("7", backupLeftOutText(text, 3, false))
        assertNull(backupLeftOutText("7", 7, false))
    }

    @Test fun nothingStoredAndDamagedTextMeanNothingLeftOut() {
        assertEquals(emptySet(), backupLeftOut(null))
        assertEquals(emptySet(), backupLeftOut(""))
        assertEquals(setOf(2L), backupLeftOut("x, 2,,y"))
        assertEquals("2,5", backupLeftOutText("5,2,5", 2, true))
    }
}
