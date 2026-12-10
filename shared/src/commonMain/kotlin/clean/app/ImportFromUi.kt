package clean.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import clean.app.data.MeasurementImport
import clean.app.data.WorkoutImport
import clean.app.platform.LocalPlatform
import clean.core.ImportFrom
import clean.core.time.*
import kotlinx.datetime.LocalDate

/*
 * Import from a date (docs/program-prs-plan.md section 1): the one choice row and the one sentence of the import sheets. The cutting itself is
 * `clean.core.cutByDate`; the sheets hold the choice and import what `WorkoutImport.cutTo` / `MeasurementImport.cutTo` leave.
 */

/** The sentence under the choice: what is kept and what is older and left out, as the preview now stands. Null for "All", which changes nothing. */
fun workoutsFromSentence(all: WorkoutImport, cut: WorkoutImport): String? {
    if (cut === all) return null
    val skipped = thousands((all.workouts - cut.workouts).toLong())
    val from = cut.from ?: return "No workouts kept, $skipped older skipped"
    val day = parseDate(from)?.toLocalDate()?.let { dayMonth(it) }
    return plural(cut.workouts, "workout") + (if (day != null) " from $day" else "") + " kept, $skipped older skipped"
}

/** "N entries kept, M older skipped". Null for "All". */
fun measurementsFromSentence(all: MeasurementImport, cut: MeasurementImport): String? {
    if (cut === all) return null
    return "${entries(cut.newEntries.size)} kept, ${thousands((all.newEntries.size - cut.newEntries.size).toLong())} older skipped"
}

private fun entries(n: Int) = if (n == 1) "1 entry" else "${thousands(n.toLong())} entries"

/**
 * The row "Earliest date" with the current choice at its right; a tap opens the quick choices and "Pick a date" (the phone's date picker).
 * [canSince] is whether "since my last" makes sense here (something of the kind is already stored); [sinceLabel] says it for the kind of file.
 */
@Composable
internal fun FromChoiceRow(choice: ImportFrom, picked: LocalDate?, canSince: Boolean, sinceLabel: String, onChoose: (ImportFrom, LocalDate?) -> Unit) {
    val platform = LocalPlatform.current
    var open by remember { mutableStateOf(false) }
    val shown = when {
        choice == ImportFrom.PICK && picked != null -> "From ${dayMonth(picked)}"
        choice == ImportFrom.SINCE_LAST -> sinceLabel
        else -> choice.label
    }
    Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().minTouch().testTag("import from").clickable(role = Role.Button) { open = true },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Text("Earliest date", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text(shown, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        }
        CleanMenu(open, { open = false }) {
            for (option in ImportFrom.entries) {
                if (option == ImportFrom.SINCE_LAST && !canSince) continue
                val label = if (option == ImportFrom.SINCE_LAST) sinceLabel else option.label
                DropdownMenuItem(
                    text = { Text(label, fontWeight = if (option == choice) FontWeight.SemiBold else null) },
                    modifier = Modifier.testTag("import from ${option.name}"),
                    onClick = {
                        open = false
                        if (option == ImportFrom.PICK) platform.pickDate(picked ?: LocalDate.now()) { onChoose(ImportFrom.PICK, it) }
                        else onChoose(option, picked)
                    },
                )
            }
        }
    }
}
