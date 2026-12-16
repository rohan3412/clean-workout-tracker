package clean.core

/*
 * B5 stage 3 (audit IP-6, mockup 02 c): an import that fails says so in plain words. [plainImportError] maps what the readers throw
 * (their messages are programmers' text, kept for "Details") to one sentence for the cause and a few things to do.
 */

/** The headline of every import failure. */
const val IMPORT_ERROR_TITLE = "Clean could not read this file"

/** [cause] is one plain sentence; [steps] are the bullets under "What you can do"; [details] is the technical text, for bug reports. */
class PlainImportError(val cause: String, val steps: List<String>, val details: String)

private const val PICK_ANOTHER = "Pick another file"
private val CHANGED_AFTER_EXPORT = "The file was changed after it was exported (saved again by another app or an editor), so Clean cannot read its rows exactly."

fun plainImportError(e: Throwable): PlainImportError {
    val text = e.message ?: ""
    val details = if (e is CsvFormatException) text else "${e::class.simpleName ?: "Error"}: $text".trimEnd(' ', ':')
    fun of(cause: String, vararg steps: String) = PlainImportError(cause, steps.toList(), details)
    if (e::class.simpleName == "OutOfMemoryError") return of(
        "This file is too big for this phone to read in one go.",
        "Export a shorter span (one year at a time) and import the pieces one after the other", PICK_ANOTHER,
    )
    Regex("""Row (\d+): expected (\d+) fields, found (\d+)""").matchEntire(text)?.let { m ->
        val (row, want, found) = m.destructured
        return of("Row $row has $found values where $want are expected, so its columns do not line up.", "Export again from the app and pick the new file", "Do not open and save the file in a spreadsheet first", PICK_ANOTHER)
    }
    return when {
        text == "The file is empty" -> of(
            "There is nothing in this file, not even a row of column names.", "Check that the export finished", "Export again and pick the new file", PICK_ANOTHER,
        )
        text.startsWith("Record ") && (text.endsWith("unterminated field") || text.endsWith("file ends after a separator")) -> of(
            "The file stops in the middle of a row, so part of it is missing.", "Export again from the app and wait until it has finished", PICK_ANOTHER,
        )
        text.startsWith("Record ") -> of(CHANGED_AFTER_EXPORT, "Export again and pick the file the app wrote, not a copy saved from another app", PICK_ANOTHER)
        text.startsWith("Not a Strong workout file") -> of(
            "The first line is not the one Strong writes, so Clean cannot tell what its columns are.",
            "Export again from Strong with Settings, Export Data", "Do not rename the columns", PICK_ANOTHER,
        )
        text.startsWith("This Strong file has its weights in pounds") -> of(
            "Strong wrote this file with its weights in pounds and Clean stores kilograms, so it will not guess.",
            "Export it from Strong again with the weight unit set to kilograms", PICK_ANOTHER,
        )
        text.startsWith("This Strong file has no Date") -> of(
            "Some of the columns Clean needs (the date, the exercise and the set number) are missing.", "Export again from Strong with Settings, Export Data", PICK_ANOTHER,
        )
        text.startsWith("Clean does not know this file") -> of(
            "This does not look like a workout file: Clean needs a date, an exercise and reps in columns.",
            "Export your workouts as a CSV from Strong, Hevy, Lyfta, Fitbod, FitNotes, GymMane or openGym", PICK_ANOTHER,
        )
        text.startsWith("That zip holds no file") -> of(
            "There is no workout file in this zip that Clean knows how to read.", "Unzip it and pick the workout CSV inside", PICK_ANOTHER,
        )
        text.startsWith("That zip holds ") -> {
            val n = Regex("""holds (\d+) files""").find(text)?.groupValues?.get(1) ?: "several"
            of("This zip holds $n files Clean could read, and it cannot tell which one you want.", "Unzip it and pick the one you want", PICK_ANOTHER)
        }
        text.startsWith("Not valid JSON") -> of("This file is not complete JSON, so part of it is missing or damaged.", "Export again and pick the new file", PICK_ANOTHER)
        text == "File is not valid UTF-8" -> of("The text of this file is not in a form Clean can read.", "Export again, or save it as CSV UTF-8 from the program you opened it in", PICK_ANOTHER)
        else -> of("Something unexpected went wrong while reading this file.", "Try the file again", "Export again from the app and pick the new file", PICK_ANOTHER)
    }
}
