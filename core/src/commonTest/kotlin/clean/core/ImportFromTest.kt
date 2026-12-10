package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

/** Import from a date: what each quick choice keeps, and that the kept rows are the parsed rows themselves, in order. */
class ImportFromTest {
    private val today = LocalDate(2026, 12, 10)

    private fun row(number: Int, date: String, exercise: String = "Bench Press (Barbell) ") = WorkoutRow(
        number.toString(), date, " Push ", "3600", exercise, "1", "60.0", "8", "", "", "", " a note ", "",
    )

    // Three workouts a year apart, the middle one (a night session) starting before midnight and running past it; two sets each.
    private val rows = listOf(
        row(1, "2024-01-03 18:00:00"), row(1, "2024-01-03 18:00:00", "Row "),
        row(2, "2025-12-09 23:50:00"), row(2, "2025-12-09 23:50:00", "Row "),
        row(3, "2026-12-10 07:00:00"), row(3, "2026-12-10 07:00:00", "Row "),
    )

    @Test fun `all keeps the very same list`() {
        assertSame(rows, cutByDate(rows, importCutoff(ImportFrom.ALL, today, null, "2026-12-10 07:00:00")) { it.date })
    }

    @Test fun `kept rows are the parsed rows themselves in order with the text untouched`() {
        val kept = cutByDate(rows, importCutoff(ImportFrom.LAST_YEAR, today, null, null)) { it.date }
        assertEquals(rows.drop(4), kept)
        for ((a, b) in kept.zip(rows.drop(4))) assertSame(a, b)
        assertEquals(" Push ", kept.first().workoutName)
        assertEquals("Bench Press (Barbell) ", kept.first().exerciseName)
        assertEquals(" a note ", kept.first().notes)
    }

    @Test fun `last year starts at the start of the day a year ago`() {
        val cut = importCutoff(ImportFrom.LAST_YEAR, today, null, null)!!
        assertTrue(cut.keeps("2025-12-10 00:00:00"))
        assertTrue(!cut.keeps("2025-12-09 23:59:59"))
    }

    @Test fun `last six months starts at the start of the day six months ago`() {
        val cut = importCutoff(ImportFrom.LAST_6_MONTHS, today, null, null)!!
        assertTrue(cut.keeps("2026-06-10 00:00:00"))
        assertTrue(!cut.keeps("2026-06-09 23:59:59"))
        // Months with fewer days give the month's last day, never a later one.
        val end = importCutoff(ImportFrom.LAST_6_MONTHS, LocalDate(2026, 8, 31), null, null)!!
        assertTrue(end.keeps("2026-02-28 00:00:00")); assertTrue(!end.keeps("2026-02-27 23:59:59"))
    }

    @Test fun `a picked date keeps that whole day`() {
        val cut = importCutoff(ImportFrom.PICK, today, LocalDate(2025, 12, 9), null)!!
        assertEquals(rows.drop(2), cutByDate(rows, cut) { it.date })
        assertEquals(rows.drop(4), cutByDate(rows, importCutoff(ImportFrom.PICK, today, LocalDate(2025, 12, 10), null)) { it.date })
        assertNull(importCutoff(ImportFrom.PICK, today, null, null))
    }

    @Test fun `a workout spanning midnight is decided by its start`() {
        // Started 9 December 23:50, ran into the 10th: kept from the 9th, skipped from the 10th.
        assertEquals(4, cutByDate(rows, importCutoff(ImportFrom.PICK, today, LocalDate(2025, 12, 9), null)) { it.date }.size)
        assertEquals(2, cutByDate(rows, importCutoff(ImportFrom.PICK, today, LocalDate(2025, 12, 10), null)) { it.date }.size)
    }

    @Test fun `since my last keeps only what is newer than the newest stored`() {
        val cut = importCutoff(ImportFrom.SINCE_LAST, today, null, "2025-12-09 23:50:00")
        assertEquals(rows.drop(4), cutByDate(rows, cut) { it.date })
        // The one stored is not brought in again.
        assertTrue(!cut!!.keeps("2025-12-09 23:50:00")); assertTrue(cut.keeps("2025-12-09 23:50:01"))
    }

    @Test fun `since my last with nothing stored keeps everything`() {
        assertNull(importCutoff(ImportFrom.SINCE_LAST, today, null, null))
        assertSame(rows, cutByDate(rows, importCutoff(ImportFrom.SINCE_LAST, today, null, null)) { it.date })
    }

    @Test fun `the newest stored is found by time`() {
        assertEquals("2026-01-02 10:00:00", newestDate(listOf("2025-12-31 23:00:00", "2026-01-02 10:00:00", "nonsense", "2026-01-02 09:59:59")))
        assertNull(newestDate(listOf("nonsense")))
    }

    @Test fun `measurements are cut by their own date`() {
        val entries = listOf(MeasurementEntry("2026-12-01 08:00:00", "73.30000305175781"), MeasurementEntry("2026-05-01 08:00:00", "74.0"), MeasurementEntry("2024-05-01 08:00:00", "33.0"))
        val kept = cutByDate(entries, importCutoff(ImportFrom.LAST_6_MONTHS, today, null, null)) { it.date }
        assertEquals(entries.take(1), kept)
        assertSame(entries[0], kept[0])
        assertEquals(entries.take(2), cutByDate(entries, importCutoff(ImportFrom.SINCE_LAST, today, null, "2024-05-01 08:00:00")) { it.date })
    }

    @Test fun `a date that cannot be read is kept`() {
        assertTrue(importCutoff(ImportFrom.LAST_YEAR, today, null, null)!!.keeps("not a date"))
    }
}
