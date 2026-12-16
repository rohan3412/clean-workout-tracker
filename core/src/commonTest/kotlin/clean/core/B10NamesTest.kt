package clean.core

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** B10 stage 3 (Rohan's Q15, IP-17): names of the profile folders and zips. Names are hand-written, awkward ones included. */
class B10NamesTest {
    private val at = LocalDateTime(2026, 12, 16, 9, 30)

    @Test fun profileAndWholeZipsAreNamedAndRecognised() {
        assertEquals("Clean Rohan 2026-12-16 0930.zip", profileBackupName("Rohan", at))
        assertEquals("Clean all 2026-12-16 0930.zip", wholeBackupName(at))
        assertTrue(isProfileBackupName("Clean Rohan 2026-12-16 0930.zip"))
        assertTrue(isWholeBackupName("Clean all 2026-12-16 0930.zip"))
        assertFalse(isWholeBackupName("Clean Rohan 2026-12-16 0930.zip"))
        assertFalse(isProfileBackupName("holiday.zip"))
        assertFalse(isProfileBackupName("Clean Rohan 2026-12-16 0930.tmp"))
    }

    @Test fun aNameWithForbiddenCharactersIsMadeSafe() {
        assertEquals("Anna_ Sam_ _ _", safeBackupName("Anna/ Sam\\ : *"))
        assertEquals("a_b_c_d_e_f_g_h_i_j", safeBackupName("a/b\\c:d*e?f\"g<h>i|j"))
        assertEquals("Profile", safeBackupName("   "))
        assertEquals("Profile", safeBackupName("..."))
        assertEquals(40, safeBackupName("x".repeat(80)).length)
        assertEquals("x".repeat(39), safeBackupName("x".repeat(39) + "💪"))
        assertEquals("tab_here", safeBackupName("tab\there"))
        assertEquals("Zoë 💪", safeBackupName(" Zoë 💪 "))
    }

    @Test fun twoProfilesWithOneNameGetDistinctFolders() {
        assertEquals("Rohan", backupFolderName("Rohan", emptyList()))
        assertEquals("Rohan (2)", backupFolderName("Rohan", listOf("Rohan")))
        assertEquals("Rohan (3)", backupFolderName("Rohan", listOf("Rohan", "rohan (2)")))
        assertEquals("All profiles (2)", backupFolderName("All profiles", emptyList()))
    }

    @Test fun aProfilesZipsAreKeptTenAtATimeAndNothingElseIsNamed() {
        val zips = (1..12).map { profileBackupName("Rohan", LocalDateTime(2026, 11, it, 8, 0)) }
        val others = listOf("profile.json", "notes.txt", "Clean Rohan 2026-11-01 0800.tmp")
        assertEquals(zips.take(2), autoBackupsToDelete(zips + others, matches = ::isProfileBackupName).sorted())
    }

    @Test fun aCutOffFileOfAnyKindIsALeftoverAndNeverACountedBackup() {
        for (n in listOf("Clean Rohan 2026-11-01 0800.tmp", "Clean all 2026-11-01 0800.tmp", "Clean auto backup 2026-11-01 0800.tmp", "Clean Rohan 2026-11-01 0800.tmp.zip")) {
            assertTrue(isAutoBackupLeftover(n), n)
            assertFalse(isProfileBackupName(n) || isWholeBackupName(n) || isAutoBackupName(n), n)
        }
        assertFalse(isAutoBackupLeftover("Clean Rohan 2026-11-01 0800.zip"))
        assertFalse(isAutoBackupLeftover("profile.json"))
    }
}
