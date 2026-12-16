package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * B5 stage 3 (audit IP-6, mockup 02 c): every import failure is said in one plain sentence with things to do, and the technical text kept for "Details".
 * Each message the readers can throw has its own mapping here; the old dialog printed `e.message ?: e.toString()`, e.g. "Row 4818: expected 13 fields, found 11".
 */
class B5Stage3Test {
    private fun plain(message: String) = plainImportError(CsvFormatException(message))

    @Test fun theHeadlineIsAlwaysTheSame() {
        assertEquals("Clean could not read this file", IMPORT_ERROR_TITLE)
    }

    @Test fun aRowCutShortAndOneWithTheWrongNumberOfValuesAreTold() {
        assertEquals("The file stops in the middle of a row, so part of it is missing.", plain("Record 3: unterminated field").cause)
        assertEquals("The file stops in the middle of a row, so part of it is missing.", plain("Record 9: file ends after a separator").cause)
        assertEquals("Row 4818 has 11 values where 13 are expected, so its columns do not line up.", plain("Row 4818: expected 13 fields, found 11").cause)
        assertEquals("The file was changed after it was exported (saved again by another app or an editor), so Clean cannot read its rows exactly.", plain("Record 1: field does not start with a quote").cause)
        assertEquals("The file was changed after it was exported (saved again by another app or an editor), so Clean cannot read its rows exactly.", plain("Record 2: expected ';' or a line feed after a field").cause)
    }

    @Test fun notAStrongFileAndNotAWorkoutFileAreTold() {
        assertEquals("The first line is not the one Strong writes, so Clean cannot tell what its columns are.", plain("Not a Strong workout file: unexpected header").cause)
        assertEquals("This does not look like a workout file: Clean needs a date, an exercise and reps in columns.", plain("Clean does not know this file. It needs a date, an exercise and reps in columns, or to be an export from Strong, Hevy, Lyfta, Fitbod, FitNotes, GymMane or openGym.").cause)
        assertEquals("Some of the columns Clean needs (the date, the exercise and the set number) are missing.", plain("This Strong file has no Date, Exercise Name or Set Order column").cause)
    }

    @Test fun anEmptyFileAndAPoundsOnlyStrongFileAreTold() {
        assertEquals("There is nothing in this file, not even a row of column names.", plain("The file is empty").cause)
        assertEquals("Strong wrote this file with its weights in pounds and Clean stores kilograms, so it will not guess.", plain("This Strong file has its weights in pounds; export it from Strong in kilograms").cause)
        assertTrue(plain("This Strong file has its weights in pounds; export it from Strong in kilograms").steps.any { "kilograms" in it })
    }

    @Test fun zipsJsonAndUtf8AreTold() {
        assertEquals("There is no workout file in this zip that Clean knows how to read.", plain("That zip holds no file Clean knows how to read").cause)
        assertEquals("This zip holds 3 files Clean could read, and it cannot tell which one you want.", plain("That zip holds 3 files Clean could read; pick the one you want out of it").cause)
        assertEquals("This file is not complete JSON, so part of it is missing or damaged.", plain("Not valid JSON: unexpected text after the end").cause)
        assertEquals("This file is not complete JSON, so part of it is missing or damaged.", plain("Not valid JSON: bad number at character 12").cause)
        assertEquals("The text of this file is not in a form Clean can read.", plain("File is not valid UTF-8").cause)
    }

    @Test fun anythingElseGetsAPlainSentenceAndKeepsItsTextForDetails() {
        val e = plainImportError(IllegalStateException("boom at 0x4"))
        assertEquals("Something unexpected went wrong while reading this file.", e.cause)
        assertTrue("boom at 0x4" in e.details)
        assertTrue(e.steps.isNotEmpty())
    }

    @Test fun everyErrorKeepsTheTechnicalTextAndOffersSteps() {
        for (m in listOf("Record 3: unterminated field", "The file is empty", "Not valid JSON: x", "File is not valid UTF-8")) {
            val e = plain(m)
            assertTrue(m in e.details)
            assertTrue(e.steps.isNotEmpty())
            assertTrue(e.cause.endsWith("."))
        }
    }

    @Test fun anEmptyFileIsRefusedAsEmptyNotAsUnknown() {
        for (bytes in listOf(ByteArray(0), "\uFEFF".encodeToByteArray(), "  \r\n \n".encodeToByteArray())) {
            val e = assertFailsWith<CsvFormatException> { readImportFile(bytes) }
            assertEquals("The file is empty", e.message)
        }
    }
}
