package clean.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import clean.core.EraSummary
import clean.core.SCOPE_PROGRAM
import clean.core.slotKey
import clean.core.shortNumber
import kotlinx.datetime.LocalDate

/** "Push A" for a template, the era's own label for a program: how an era is named on the page and the tile ("Current split, since 3 Nov"). */
internal fun eraLine(label: String, start: String?, end: String?, current: Boolean): String {
    val from = start?.let { runCatching { dayMonth(LocalDate.parse(it)) }.getOrNull() }
    val to = end?.let { runCatching { dayMonth(LocalDate.parse(it)) }.getOrNull() }
    return when {
        from == null -> label
        current || to == null -> "$label, since $from"
        else -> "$label, $from to $to"
    }
}

/**
 * Program PRs, stage B (2026-12-10; docs/design.md "Program page"): the program followed now first, then the past ones, newest first. Each era says its dates, its
 * workouts, how many of them followed their template and its program PRs, then the best set of each slot of each template. Everything is worked out from the
 * stored workouts and era starts (`PageWork.kt`, off the main thread from the touch on the Progress tile); nothing here is stored.
 */
@Composable
fun ProgramErasScreen(model: AppModel) {
    val workouts by model.workouts.collectAsState()
    val entries by model.eraEntries.collectAsState()
    val live by model.programLive.collectAsState()
    val templates by model.templates.collectAsState()
    val rule by model.oneRm.collectAsState()
    val weights by model.bodyweights.collectAsState()
    val settings by model.settings.collectAsState()
    val on by model.programPrsOn.collectAsState()
    var figures by remember { mutableStateOf(model.programErasReady(workouts, entries, live, templates, rule, weights, settings, model.today.toString())) }
    LaunchedEffect(workouts, entries, live, templates, rule, weights, settings) { figures = model.programErasLater(workouts, entries, live, templates, rule, weights, settings, model.today.toString()) }
    Scaffold(containerColor = pageContainer(), topBar = { BackBar("Program PRs", model::back) }) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(bottom = Space.xxxl)) {
            val shown = figures ?: return@LazyColumn
            if (!on || shown.eras.isEmpty()) {
                item(key = "none") {
                    Text(
                        if (on) "No workout has been done from a template of your split or Program yet." else "Program PRs are off (Settings, Workout, Training).",
                        Modifier.padding(Space.l), color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                return@LazyColumn
            }
            items(shown.eras.asReversed(), key = { "${it.era.label}:${it.era.start}" }) { EraSection(model, it) }
        }
    }
}

@Composable
private fun EraSection(model: AppModel, e: EraSummary) {
    val era = e.era
    PageSection(eraLine(era.label, era.start, era.end, era.current)) {
        val off = e.offProgram
        Text(
            "${shortNumber(e.prCount)} program PR${if (e.prCount == 1.0) "" else "s"}" + if (off > 0) " · ${plural(off, "off-program workout")}" else "",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LabelValue("Program PRs", shortNumber(e.prCount))
        LabelValue("Workouts", e.workouts.toString())
        LabelValue("Followed", "${e.following} of ${e.workouts}", spoken = "Followed the template in ${e.following} of ${e.workouts} workouts")
        for ((template, slots) in e.slots.groupBy { it.template }) {
            Column(Modifier.padding(top = Space.s), verticalArrangement = Arrangement.spacedBy(Space.xxs)) {
                Text(template, Modifier.semantics { contentDescription = "$template, best set of each exercise" }, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                for (s in slots) LabelValue(
                    "${s.slot + 1}. ${s.exercise}", setValues(s.best, model.unitOf(s.exercise), model.effortRir),
                    spoken = "$template, slot ${s.slot + 1}, ${s.exercise}, best ${setValues(s.best, model.unitOf(s.exercise), model.effortRir)}",
                    onPress = { model.warm(Screen.ExerciseDetail(s.exercise)) }, onClick = { model.open(Screen.ExerciseDetail(s.exercise)) },
                )
            }
        }
    }
}

/**
 * Program PRs, stage B: the chips over an exercise's History and Charts tabs. [slots] are the places the exercise has in the templates of the running program
 * ((template, slot), in template order); [scope] is the chosen one ("" for All, [SCOPE_PROGRAM], or a [slotKey]). One slot reads "This slot"; several read "Slot 2 of Push A".
 * Tapping the chosen chip goes back to All.
 */
@Composable
fun ProgramScopeChips(slots: List<Pair<String, Int>>, scope: String, onSelect: (String) -> Unit) {
    val choices = buildList {
        add("" to "All")
        add(SCOPE_PROGRAM to "This program")
        for ((template, slot) in slots) add(slotKey(template, slot) to if (slots.size == 1) "This slot" else "Slot ${slot + 1} of $template")
    }
    LazyRow(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = Space.l), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        items(choices, key = { "scope:${it.first}" }) { (key, label) ->
            CleanChip(selected = key == scope, onClick = { onSelect(if (key == scope) "" else key) }, label = { Text(label) })
        }
    }
}
