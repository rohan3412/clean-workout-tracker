package clean.core

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * B5 stage 1 (audit 2026-12-16): KB-1 a date that is not a date must never crash a screen, KB-5/IP-3 Windows and UTF-16 text files read,
 * KB-6 a quote inside a cell is text, IP-5 the date orders other apps write. Every file here is written by hand.
 */
class B5Stage1Test {
    private fun row(date: String, name: String = "Bench Press (Barbell)", n: String = "1") =
        WorkoutRow(n, date, "Push", "3600", name, "1", "60.0", "8", "", "", "", "", "")

    // --- KB-1 ---

    @Test fun aStoredDateThatIsNotADayNeverBreaksTheDayCallers() {
        val dates = listOf("2025-04-31 18:00:00", "2023-02-29 07:30:00", "0000-00-00 00:00:00", "x", "31/03/2025 18:00", "", "2025-13-01 10:00:00")
        val workouts = buildWorkouts(dates.mapIndexed { i, d -> row(d, n = "${i + 1}") })
        assertEquals(dates.size, workouts.size)
        for (w in workouts) assertNotNull(runCatching { LocalDate.parse(w.day) }.getOrNull(), "day of '${w.date}' is '${w.day}'")
        val today = LocalDate(2026, 12, 16)
        weeklyTotals(workouts)
        consistency(workouts, emptyList(), today)
        trainingDays(workouts, DayRange(LocalDate(2020, 1, 1), today))
    }

    @Test fun anImpossibleDayIsShownOnTheMonthsLastDay() {
        val days = buildWorkouts(listOf(row("2025-04-31 18:00:00", n = "1"), row("2023-02-29 18:00:00", n = "2"), row("2024-02-30 18:00:00", n = "3"))).map { it.day }
        assertEquals(listOf("2025-04-30", "2023-02-28", "2024-02-29"), days)
    }

    @Test fun anOrdinaryWorkoutKeepsItsDay() {
        assertEquals("2025-04-30", buildWorkouts(listOf(row("2025-04-30 23:59:59"))).single().day)
    }

    @Test fun rowsWithAnUnreadableDateAreSetApartWithTheirCount() {
        val good = row("2025-04-30 18:00:00", n = "1")
        val impossibleButWritten = row("2025-04-31 18:00:00", n = "2")
        val rows = listOf(good, row("31/03/2025 18:00", n = "3"), impossibleButWritten, row("x", n = "4"), row("0000-00-00 00:00:00", n = "5"))
        val (kept, unreadable) = splitUnreadableDates(rows)
        assertEquals(listOf(good, impossibleButWritten), kept)
        assertEquals(3, unreadable)
    }

    // --- KB-5 / IP-3 ---

    private val csvText = "Date,Exercise,Reps,Weight (kg)\n2025-03-02 18:04:11,Übung Kniebeuge,8,60\n2025-03-02 18:04:11,Press á la Mesa,6,40\n"

    private fun windows1252(s: String) = ByteArray(s.length) { i ->
        when (val c = s[i]) {
            'Ü' -> 0xDC; 'á' -> 0xE1; 'é' -> 0xE9; 'ö' -> 0xF6; '€' -> 0x80; '–' -> 0x96
            else -> { check(c.code < 128); c.code }
        }.toByte()
    }

    private fun utf16(s: String, littleEndian: Boolean): ByteArray {
        val out = mutableListOf<Byte>()
        fun unit(u: Int) { if (littleEndian) { out += u.toByte(); out += (u shr 8).toByte() } else { out += (u shr 8).toByte(); out += u.toByte() } }
        unit(0xFEFF)
        for (c in s) unit(c.code)
        return out.toByteArray()
    }

    @Test fun aWindowsTextFileIsReadAndSaysSo() {
        val file = readImportFile(windows1252(csvText))
        assertEquals(ImportSource.GENERIC, file.source)
        assertEquals(csvText, file.text)
        assertEquals(TextEncoding.WINDOWS_1252, file.encoding)
        val workout = parseForeign(file.text, lbs = false).workouts.single()
        assertEquals(listOf("Übung Kniebeuge", "Press á la Mesa"), workout.blocks.map { it.exercise })
    }

    @Test fun windowsTextKeepsItsEuroAndDash() {
        val decoded = decodeImportText(windows1252("Price €5 – ok"))
        assertEquals("Price €5 – ok", decoded.text)
        assertEquals(TextEncoding.WINDOWS_1252, decoded.encoding)
    }

    @Test fun utf16WithAByteOrderMarkIsRead() {
        for (le in listOf(true, false)) {
            val file = readImportFile(utf16(csvText, le))
            assertEquals(TextEncoding.UTF_16, file.encoding)
            assertEquals(csvText, file.text)
            assertEquals(ImportSource.GENERIC, file.source)
        }
    }

    @Test fun utf8StaysUtf8WithOrWithoutAByteOrderMark() {
        val plain = decodeImportText(csvText.encodeToByteArray())
        assertEquals(TextEncoding.UTF_8, plain.encoding)
        assertEquals(csvText, plain.text)
        val bom = decodeImportText(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + csvText.encodeToByteArray())
        assertEquals(TextEncoding.UTF_8, bom.encoding)
        assertEquals(csvText, bom.text.removePrefix("\uFEFF"))
    }

    @Test fun aStrongFileAsStrongWroteItStillRoundTripsAndIsUtf8() {
        val bytes = WorkoutCsv.serialise(listOf(row("2025-03-02 18:04:11", "Übung Äpfel é")))
        assertEquals(TextEncoding.UTF_8, readImportFile(bytes).encoding)
        assertEquals(bytes.toList(), WorkoutCsv.serialise(WorkoutCsv.parse(bytes)).toList())
    }

    @Test fun aStrongFileSavedAsWindowsTextIsReadLoosely() {
        val strong = "\"Workout #\";\"Date\";\"Workout Name\";\"Duration (sec)\";\"Exercise Name\";\"Set Order\";\"Weight (kg)\";\"Reps\";\"RPE\";\"Distance (meters)\";\"Seconds\";\"Notes\";\"Workout Notes\"\n" +
            "\"1\";\"2025-03-02 18:04:11\";\"Push\";\"3912\";\"Press á\";\"1\";\"72.5\";\"6\";\"\";\"\";\"\";\"\";\"\"\n"
        val file = readImportFile(windows1252(strong))
        assertEquals(ImportSource.STRONG, file.source)
        assertEquals("Press á", readStrongLoosely(file.text).single().exerciseName)
    }

    // --- KB-6 ---

    @Test fun aQuoteInTheMiddleOfACellIsText() {
        val records = readCsv("Date,Exercise,Reps\n2025-03-02,Box Jump 5\" box,10\n2025-03-02,Cable fly 12\" handles,12\n")
        assertEquals(
            listOf(listOf("Date", "Exercise", "Reps"), listOf("2025-03-02", "Box Jump 5\" box", "10"), listOf("2025-03-02", "Cable fly 12\" handles", "12")),
            records,
        )
    }

    @Test fun aQuoteAtTheStartOfACellStillQuotes() {
        val records = readCsv("a;b\n\"x;y\";\"he said \"\"hi\"\"\"\n\"line\nbreak\";z\n")
        assertEquals(listOf(listOf("a", "b"), listOf("x;y", "he said \"hi\""), listOf("line\nbreak", "z")), records)
    }

    @Test fun aQuoteInTheHeaderDoesNotChangeTheSeparator() {
        val records = readCsv("Exercise 5\" box;Reps;Note\nBox;8;a,b,c,d\n")
        assertEquals(listOf(listOf("Exercise 5\" box", "Reps", "Note"), listOf("Box", "8", "a,b,c,d")), records)
    }

    @Test fun aGenericFileWithAnInchMarkKeepsEverySet() {
        val text = "Date,Exercise,Reps,Weight (kg)\n2025-03-02 18:00:00,Box Jump 5\" box,10,0\n2025-03-02 18:00:00,Box Jump 5\" box,9,0\n2025-03-04 18:00:00,Squat,5,100\n"
        val import = parseForeign(text, lbs = false)
        assertEquals(2, import.workouts.size)
        assertEquals(listOf("Box Jump 5\" box"), import.workouts[0].blocks.map { it.exercise })
        assertEquals(2, import.workouts[0].blocks[0].sets.size)
        assertTrue(import.skipped.isEmpty())
    }

    // --- IP-5 ---

    private fun file(vararg dates: String) = "Date,Exercise,Reps\n" + dates.joinToString("") { "$it,Squat,5\n" }
    private fun starts(import: ForeignImport) = import.workouts.map { it.start.toString() }

    @Test fun aDayOverTwelveSaysDayFirst() {
        val import = parseForeign(file("21/03/2026 18:30", "03/04/2026 07:00"), lbs = false)
        assertEquals(listOf("2026-03-21T18:30", "2026-04-03T07:00"), starts(import))
        assertNull(import.dateAmbiguity)
    }

    @Test fun aSecondNumberOverTwelveSaysMonthFirst() {
        val import = parseForeign(file("03/21/2026", "04/03/2026"), lbs = false)
        assertEquals(listOf("2026-03-21T00:00", "2026-04-03T00:00"), starts(import))
        assertNull(import.dateAmbiguity)
    }

    @Test fun dottedDatesAreDayFirstAndYearFirstSlashesAreRead() {
        assertEquals(listOf("2026-03-04T19:41:08"), starts(parseForeign(file("04.03.2026 19:41:08"), lbs = false)))
        assertEquals(listOf("2026-03-21T18:00"), starts(parseForeign(file("2026/03/21 18:00"), lbs = false)))
        assertNull(parseForeign(file("04.03.2026"), lbs = false).dateAmbiguity)
    }

    @Test fun usTimesWithAmAndPmAreRead() {
        assertEquals(listOf("2026-03-21T19:05", "2026-03-22T00:10"), starts(parseForeign(file("3/21/2026 7:05 PM", "3/22/2026 12:10 AM"), lbs = false)))
    }

    @Test fun aTrulyAmbiguousFileIsNotGuessedAndTheQuestionHasBothReadings() {
        val import = parseForeign(file("03/04/2026", "05/06/2026"), lbs = false)
        val ask = assertNotNull(import.dateAmbiguity)
        assertEquals("03/04/2026", ask.sample)
        assertEquals(LocalDate(2026, 4, 3), ask.dayFirst)
        assertEquals(LocalDate(2026, 3, 4), ask.monthFirst)
        assertEquals(DateOrder.DAY_FIRST, ask.assumed)
        assertEquals(listOf("2026-04-03T00:00", "2026-06-05T00:00"), starts(import))
    }

    @Test fun theAnsweredOrderIsUsed() {
        val import = parseForeign(file("03/04/2026", "05/06/2026"), lbs = false, dateOrder = DateOrder.MONTH_FIRST)
        assertEquals(listOf("2026-03-04T00:00", "2026-05-06T00:00"), starts(import))
        assertEquals(DateOrder.MONTH_FIRST, import.dateAmbiguity?.assumed)
    }

    @Test fun aFileWithOnlyEqualNumbersIsNotAmbiguous() {
        assertNull(parseForeign(file("05/05/2026", "11/11/2026"), lbs = false).dateAmbiguity)
    }

    @Test fun anImpossibleSlashDateIsLeftOutWithTheReason() {
        val import = parseForeign(file("31/04/2026", "21/03/2026"), lbs = false)
        assertEquals(1, import.workouts.size)
        assertEquals(mapOf("the date could not be read" to 1), import.skipped)
    }

    @Test fun existingDateFormatsStillRead() {
        assertEquals(listOf("2026-10-12T18:00"), starts(parseForeign(file("2026-10-12T18:00"), lbs = false)))
        assertEquals(listOf("2026-10-12T18:00"), starts(parseForeign(file("\"12 Oct 2026, 18:00\""), lbs = false)))
    }
}
