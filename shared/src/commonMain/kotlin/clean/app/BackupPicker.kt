package clean.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clean.core.BackupGroup
import clean.core.FoundBackup
import clean.core.backupNameDate
import clean.core.backupSizeText

/**
 * "Restore a backup" when a backup folder is chosen (B10 gap, 2026-12-21): the backups found in it, All profiles first and then each profile, newest first, each
 * with its date and size. A tap picks one for the usual restore question; "Choose a file instead" is the old picker, for a zip kept somewhere else.
 */
@Composable
fun BackupPickerDialog(groups: List<BackupGroup>, onPick: (FoundBackup) -> Unit, onFile: () -> Unit, onDismiss: () -> Unit) {
    CleanDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restore a backup") },
        text = {
            Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()).testTag("backup list")) {
                for (g in groups) {
                    Text(g.title, Modifier.padding(top = Space.m, bottom = Space.xs).semantics { heading() }, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    for (b in g.items) BackupItem(b, onPick)
                }
            }
        },
        confirmButton = { TextButton(onClick = onFile, modifier = Modifier.testTag("backup list file")) { Text("Choose a file instead") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun BackupItem(b: FoundBackup, onPick: (FoundBackup) -> Unit) {
    val whenText = backupNameDate(b.name)?.let(::prettyDate) ?: b.name
    val size = backupSizeText(b.size)
    Row(
        Modifier.fillMaxWidth().clickable { onPick(b) }.minTouch().testTag("backup item ${b.name}").semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(whenText, fontWeight = FontWeight.Medium)
        Text(size, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
