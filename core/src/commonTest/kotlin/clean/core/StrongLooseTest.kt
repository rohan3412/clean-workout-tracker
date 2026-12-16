package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Rohan (2026-12-15): Strong's export, saved from the share sheet through a file manager, failed to import with "Record 1: field does not
 * start with a quote". Every way a save can change the file is read to the same rows as Strong's own file. The rows are written by hand.
 */
class StrongLooseTest {
    private val strong = listOf(
        "\"Workout #\";\"Date\";\"Workout Name\";\"Duration (sec)\";\"Exercise Name\";\"Set Order\";\"Weight (kg)\";\"Reps\";\"RPE\";\"Distance (meters)\";\"Seconds\";\"Notes\";\"Workout Notes\"",
        "\"1\";\"2025-03-02 18:04:11\";\"Push A\";\"3912\";\"Bench Press (Barbell)\";\"W\";\"40.0\";\"10\";\"\";\"\";\"\";\"\";\"\"",
        "\"1\";\"2025-03-02 18:04:11\";\"Push A\";\"3912\";\"Bench Press (Barbell)\";\"1\";\"72.5\";\"6\";\"8.5\";\"\";\"\";\"slow down \";\"\"",
        "\"1\";\"2025-03-02 18:04:11\";\"Push A\";\"3912\";\"Triceps Dip (Assisted)\";\"1\";\"25.0\";\"10\";\"\";\"\";\"\";\"\";\"\"",
        "\"2\";\"2025-03-05 07:41:56\";\"Pull B\";\"2875\";\"Lat Pulldown (Machine)\";\"1\";\"63.0\";\"8\";\"\";\"\";\"\";\"\";\"felt good\"",
        "\"2\";\"2025-03-05 07:41:56\";\"Pull B\";\"2875\";\"Plank\";\"1\";\"0.0\";\"0\";\"\";\"\";\"60\";\"\";\"felt good\"",
    )
    private val expected = WorkoutCsv.parse((strong.joinToString("\n") + "\n").encodeToByteArray())

    private fun loose(lines: List<String>, end: String = "\n", bom: Boolean = false) = readStrongLoosely((if (bom) "﻿" else "") + lines.joinToString(end) + end)

    @Test fun aByteOrderMarkAndWindowsLineEndingsReadTheSame() {
        assertEquals(expected, loose(strong, "\r\n", bom = true))
    }

    @Test fun quotesDroppedReadTheSameAndKeepEachCellAsItIs() {
        val rows = loose(strong.map { it.replace("\"", "") })
        assertEquals(expected, rows)
        assertEquals("slow down ", rows[1].notes)
    }

    @Test fun commasInsteadOfSemicolonsQuotedOrNotReadTheSame() {
        assertEquals(expected, loose(strong.map { it.replace("\";\"", "\",\"") }))
        assertEquals(expected, loose(strong.map { it.replace("\";\"", ",").removePrefix("\"").removeSuffix("\"") }))
    }

    @Test fun aFileWithoutTheWorkoutNumberIsNumberedByDate() {
        val rows = loose(strong.map { it.substringAfter(";") })
        assertEquals(listOf("1", "1", "1", "2", "2"), rows.map { it.workoutNumber })
        assertEquals(expected.map { it.copy(workoutNumber = "") }, rows.map { it.copy(workoutNumber = "") })
    }

    @Test fun theStrictReaderStillRefusesThemAndAFileWithoutItsColumnsIsRefused() {
        assertFailsWith<CsvFormatException> { WorkoutCsv.parse(("﻿" + strong.joinToString("\n") + "\n").encodeToByteArray()) }
        assertFailsWith<CsvFormatException> { readStrongLoosely("Date;Reps\n2025-03-02;5\n") }
    }
}
