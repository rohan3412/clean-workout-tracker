package clean.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clean.app.data.ImportStep
import clean.app.platform.LocalPlatform
import clean.app.ui.theme.LocalCleanColors
import clean.core.IMPORT_ERROR_TITLE
import clean.core.PlainImportError
import clean.core.parseStrongDate

/*
 * B5 stage 3 (audit IP-9, IP-6; mockup 02 a, b, c): the three sheets of an import. [AppModel.importSheet] holds the one that shows: the progress while a file is
 * read and while it is saved (Cancel only before saving starts), then the result with Undo, or the plain error with its Details.
 */

sealed interface ImportSheet {
    /** A running import. [cancel] is null once saving has begun: from there it is written whole, never half. */
    class Progress(val title: String, step: ImportStep, cancel: (() -> Unit)?) : ImportSheet {
        /** How many workouts are being added, for "Saving N workouts"; 0 when not known. */
        var workouts = 0
        var step by mutableStateOf(step)
        /** The step line: "Saving 1,240 workouts" when the count is known. */
        val stepLabel: String get() = if (step == ImportStep.SAVING && workouts > 0) "Saving ${plural(workouts, "workout")}" else step.label
        var fraction by mutableStateOf(0f)
        var cancel by mutableStateOf(cancel)
    }

    /** What an import added to [profileName] ([profile]), for the card that offers See them and Undo. */
    class Result(val profile: Long, val profileName: String, val workouts: Int, val sets: Int, val weighIns: Int, val alreadyHere: Int, val from: String?, val to: String?) : ImportSheet

    /** A file Clean could not read; [again] picks another. */
    class Failed(val error: PlainImportError, val again: (() -> Unit)?) : ImportSheet
}

/**
 * Shows Reading file, Checking, Saving N workouts over at least [minMs] (UI only: [work] starts at once and is never slowed). The real step reports
 * (the argument of [work]) are held back until the first two steps have had their turn, and "Saving" shows once whatever the save has reached; a save that takes longer than [minMs] adds no wait.
 */
suspend fun ImportSheet.Progress.paced(minMs: Long, work: suspend (report: (ImportStep, Float) -> Unit) -> Unit) = kotlinx.coroutines.coroutineScope {
    var open = false
    var real = ImportStep.SAVING
    var fraction = 0f
    fun show() { step = real; this@paced.fraction = fraction }
    val floor = this.launch {
        step = ImportStep.READING
        kotlinx.coroutines.delay(minMs / 3)
        step = ImportStep.CHECKING
        kotlinx.coroutines.delay(minMs / 3)
        open = true
        step = ImportStep.SAVING
        this@paced.fraction = fraction
        kotlinx.coroutines.delay(minMs - 2 * (minMs / 3))
    }
    work { s, f -> real = s; fraction = f; if (open) show() }
    floor.join()
    show()
}

/** The sheet [AppModel.importSheet] holds, over everything. */
@Composable
fun ImportSheets(model: AppModel) {
    when (val sheet = model.importSheet) {
        null -> {}
        is ImportSheet.Progress -> ProgressSheet(sheet)
        is ImportSheet.Result -> ResultSheet(model, sheet)
        is ImportSheet.Failed -> FailedSheet(model, sheet)
    }
}

@Composable
private fun ProgressSheet(run: ImportSheet.Progress) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    // It cannot be swiped or tapped away: it is the only sign that something is being written.
    Sheet({}, null) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Space.xl).padding(bottom = Space.l).testTag("import progress"), verticalArrangement = Arrangement.spacedBy(Space.m)) {
            Text(run.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = Space.s))
            LinearProgressIndicator(
                progress = { run.fraction.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(4.dp).testTag("import progress bar"),
                color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.surfaceVariant, drawStopIndicator = {},
            )
            Text(run.stepLabel, Modifier.testTag("import step"), style = MaterialTheme.typography.bodySmall, color = quiet)
            run.cancel?.let { QuietButton("Cancel", it, Modifier.fillMaxWidth().testTag("import cancel")) }
        }
    }
}

@Composable
private fun ResultSheet(model: AppModel, r: ImportSheet.Result) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Sheet({ model.importSheet = null }, null) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Space.xl).padding(bottom = Space.l).testTag("import result"), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(CleanIcons.Check, null, Modifier.size(24.dp), tint = LocalCleanColors.current.done)
            }
            Text("Added ${plural(r.workouts, "workout")} to ${r.profileName}", Modifier.padding(top = Space.s).testTag("import result title"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            val span = parseStrongDate(r.from ?: "")?.date?.let { f -> parseStrongDate(r.to ?: "")?.date?.let { t -> "${dayText(f)} to ${dayText(t)}" } }
            val parts = listOfNotNull(plural(r.sets, "set"), if (r.weighIns > 0) plural(r.weighIns, "weigh-in") else null, span)
            Text(
                parts.joinToString(", ") + if (r.alreadyHere > 0) " · ${thousands(r.alreadyHere.toLong())} already here" else "",
                Modifier.testTag("import result counts"), style = MaterialTheme.typography.bodyMedium, color = quiet,
            )
            Row(Modifier.fillMaxWidth().padding(top = Space.m), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                MainButton("See them", { model.importSheet = null; model.openHistory() }, Modifier.weight(1f).testTag("import see"))
                QuietButton("Undo", { model.undoImport(r.profile) }, Modifier.weight(1f).testTag("import undo"))
            }
        }
    }
}

@Composable
private fun FailedSheet(model: AppModel, f: ImportSheet.Failed) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    val platform = LocalPlatform.current
    var details by remember { mutableStateOf(false) }
    Sheet({ model.importSheet = null }, null) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Space.xl).padding(bottom = Space.l).testTag("import error"), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(CleanIcons.Warning, null, Modifier.size(24.dp), tint = LocalCleanColors.current.danger)
            }
            Text(IMPORT_ERROR_TITLE, Modifier.padding(top = Space.s).testTag("import error title"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(f.error.cause, Modifier.testTag("import error cause"), style = MaterialTheme.typography.bodyMedium, color = quiet)
            Text("What you can do", Modifier.padding(top = Space.s), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            for (step in f.error.steps) Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                Text("•", color = quiet)
                Text(step, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            }
            Column(Modifier.padding(top = Space.m), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                f.again?.let { again -> MainButton("Pick another file", { model.importSheet = null; again() }, Modifier.fillMaxWidth().testTag("import pick another")) }
                QuietButton("Close", { model.importSheet = null }, Modifier.fillMaxWidth().testTag("import close"))
            }
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { details = !details }.padding(vertical = Space.m).testTag("import details toggle"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Details", Modifier.weight(1f), color = quiet)
                androidx.compose.material3.Icon(if (details) CleanIcons.ChevronUp else CleanIcons.ChevronDown, null, Modifier.size(20.dp), tint = quiet)
            }
            if (details) {
                Text(f.error.details, Modifier.testTag("import details"), style = MaterialTheme.typography.bodySmall, color = quiet)
                SmallButton("Copy", { platform.copyToClipboard("Import error", f.error.details) }, Modifier.testTag("import copy"))
            }
        }
    }
}
