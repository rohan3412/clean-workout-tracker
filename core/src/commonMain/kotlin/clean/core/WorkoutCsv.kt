package clean.core


/**
 * One line of a Strong workout export. Every field holds the text exactly as it stood in the
 * file: nothing is trimmed, and numbers are not parsed, so `10.0`, `0.0` and empty stay distinct.
 */
data class WorkoutRow(
    val workoutNumber: String,
    val date: String,
    val workoutName: String,
    val durationSeconds: String,
    val exerciseName: String,
    val setOrder: String,
    val weightKg: String,
    val reps: String,
    val rpe: String,
    val distanceMeters: String,
    val seconds: String,
    val notes: String,
    val workoutNotes: String,
)

class CsvFormatException(message: String) : Exception(message)

/**
 * Reads and writes the Strong workout file (see docs/data-format.md).
 *
 * Parsing is strict: UTF-8 without BOM, LF line endings, a newline after the last row, `;`
 * between fields and every field quoted. Anything else is rejected, so a file that parses is
 * a file that [serialise] reproduces byte for byte.
 */
object WorkoutCsv {
    private val COLUMNS = listOf(
        "Workout #", "Date", "Workout Name", "Duration (sec)", "Exercise Name", "Set Order",
        "Weight (kg)", "Reps", "RPE", "Distance (meters)", "Seconds", "Notes", "Workout Notes",
    )

    fun parse(bytes: ByteArray): List<WorkoutRow> {
        val records = parseRecords(decodeUtf8(bytes))
        if (records.firstOrNull() != COLUMNS) throw CsvFormatException("Not a Strong workout file: unexpected header")
        return records.drop(1).mapIndexed { index, f ->
            if (f.size != COLUMNS.size) {
                throw CsvFormatException("Row ${index + 1}: expected ${COLUMNS.size} fields, found ${f.size}")
            }
            WorkoutRow(f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7], f[8], f[9], f[10], f[11], f[12])
        }
    }

    fun serialise(rows: List<WorkoutRow>): ByteArray {
        val out = StringBuilder()
        appendRecord(out, COLUMNS)
        for (r in rows) {
            appendRecord(
                out,
                listOf(
                    r.workoutNumber, r.date, r.workoutName, r.durationSeconds, r.exerciseName, r.setOrder,
                    r.weightKg, r.reps, r.rpe, r.distanceMeters, r.seconds, r.notes, r.workoutNotes,
                ),
            )
        }
        return out.toString().encodeToByteArray()
    }

    // Strong's own escaping is unverified (the real export has no quote, semicolon or newline
    // inside a field), so this is standard CSV: a quote inside a field is doubled.
    private fun appendRecord(out: StringBuilder, fields: List<String>) {
        fields.joinTo(out, separator = ";", postfix = "\n") { "\"" + it.replace("\"", "\"\"") + "\"" }
    }

    private fun parseRecords(text: String): List<List<String>> {
        val records = mutableListOf<List<String>>()
        var i = 0
        while (i < text.length) {
            val fields = mutableListOf<String>()
            while (true) {
                if (text[i] != '"') throw CsvFormatException("Record ${records.size + 1}: field does not start with a quote")
                i++
                val field = StringBuilder()
                while (true) {
                    if (i >= text.length) throw CsvFormatException("Record ${records.size + 1}: unterminated field")
                    val c = text[i++]
                    if (c != '"') {
                        field.append(c)
                    } else if (text.getOrNull(i) == '"') {
                        field.append('"')
                        i++
                    } else {
                        break
                    }
                }
                fields += field.toString()
                val next = text.getOrNull(i)
                i++
                if (next == '\n') break
                if (next != ';') throw CsvFormatException("Record ${records.size + 1}: expected ';' or a line feed after a field")
                if (i >= text.length) throw CsvFormatException("Record ${records.size + 1}: file ends after a separator")
            }
            records += fields
        }
        return records
    }
}

internal fun decodeUtf8(bytes: ByteArray): String =
    try {
        bytes.decodeToString(throwOnInvalidSequence = true)
    } catch (e: Exception) {
        throw CsvFormatException("File is not valid UTF-8")
    }

/** How an imported file's bytes were read ([decodeImportText]). */
enum class TextEncoding { UTF_8, UTF_16, WINDOWS_1252 }

class DecodedText(val text: String, val encoding: TextEncoding)

/** What Windows-1252 puts at bytes 0x80 to 0x9F; every other byte is the Latin-1 letter of the same number. */
private const val WINDOWS_1252_HIGH = "€\u0081‚ƒ„…†‡ˆ‰Š‹Œ\u008DŽ\u008F\u0090‘’“”•–—˜™š›œ\u009DžŸ"

/**
 * The text of a file the user picked (KB-5, IP-3): UTF-8 (a byte-order mark kept in the text for the readers that drop it), else UTF-16 when it
 * starts with a byte-order mark, else Windows-1252, which decodes any bytes (what Excel's plain "CSV" writes). Strong's own file is UTF-8, so it
 * is read as before; [WorkoutCsv.parse] and the measurement files keep their strict [decodeUtf8].
 */
fun decodeImportText(bytes: ByteArray): DecodedText {
    val b0 = bytes.getOrNull(0)?.toInt()?.and(0xFF)
    val b1 = bytes.getOrNull(1)?.toInt()?.and(0xFF)
    if ((b0 == 0xFF && b1 == 0xFE) || (b0 == 0xFE && b1 == 0xFF)) {
        val little = b0 == 0xFF
        val units = CharArray((bytes.size - 2) / 2) { i ->
            val hi = bytes[2 + i * 2 + (if (little) 1 else 0)].toInt() and 0xFF
            val lo = bytes[2 + i * 2 + (if (little) 0 else 1)].toInt() and 0xFF
            ((hi shl 8) or lo).toChar()
        }
        return DecodedText(units.concatToString(), TextEncoding.UTF_16)
    }
    return try {
        DecodedText(bytes.decodeToString(throwOnInvalidSequence = true), TextEncoding.UTF_8)
    } catch (e: Exception) {
        DecodedText(CharArray(bytes.size) { i -> val v = bytes[i].toInt() and 0xFF; if (v in 0x80..0x9F) WINDOWS_1252_HIGH[v - 0x80] else v.toChar() }.concatToString(), TextEncoding.WINDOWS_1252)
    }
}
