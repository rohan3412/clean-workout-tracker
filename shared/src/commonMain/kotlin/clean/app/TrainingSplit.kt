package clean.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import clean.core.SplitGroup
import clean.core.percentText
import clean.core.shortNumber
import clean.core.splitSets
import clean.core.time.*
import clean.app.ui.theme.SmallShape
import kotlinx.datetime.LocalDate

/** Which muscles make each group, said on the page. */
private fun musclesOf(group: SplitGroup) = when (group) {
    SplitGroup.PUSH -> "chest, shoulders, triceps"
    SplitGroup.PULL -> "back, biceps, forearms, lower back"
    SplitGroup.LEGS -> "glutes, quads, hamstrings, adductors, calves"
}

/**
 * Push, pull, legs (Rohan, 2026-12-15: "What exactly is this? What is this calculation based on?"): the Profile chip's figures and what they
 * are. The last four weeks' working sets by what the exercise's main muscles do, each group's share with its sets; the same share month by
 * month; and the exercises that made each group, each opening its page. Nothing is stored for it.
 */
@Composable
fun TrainingSplitScreen(model: AppModel) {
    val workouts by model.workouts.collectAsState()
    val settings by model.settings.collectAsState()
    val today = model.today
    val recent = remember(workouts, settings, today) { splitSets(workouts, today.minusWeeks(4).toString()) { model.musclesOf(it).primary } }
    val months = remember(workouts, settings, today) {
        (5 downTo 0).map { back ->
            val first = today.withDayOfMonth(1).minusMonths(back.toLong())
            first to splitSets(workouts, first.toString(), first.plusMonths(1).toString()) { model.musclesOf(it).primary }
        }
    }
    val accent = MaterialTheme.colorScheme.primary
    val tones = listOf(accent, accent.copy(alpha = 0.6f), accent.copy(alpha = 0.3f))
    Scaffold(containerColor = pageContainer(), topBar = { BackBar("Push, pull, legs", model::back) }) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            item {
                Section("Last 4 weeks", Modifier.settleIn(0)) {
                    Text(
                        "Your working sets of the last four weeks, by what each exercise's main muscles do. A set of an exercise that works two groups counts half to each; abs, neck and the rotator cuff count to none.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val shares = recent.shares()
                    if (shares == null) Text("No working sets in the last four weeks.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else for (g in SplitGroup.entries.sortedByDescending { recent.of(it) }) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(g.label, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                            Text("${shortNumber(recent.of(g))} sets", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(percentText(shares.of(g)), Modifier.padding(start = Space.m), fontWeight = FontWeight.SemiBold)
                        }
                        Text(musclesOf(g), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        ThinBar(shares.of(g) / 100f, tones[g.ordinal], 6.dp)
                    }
                }
            }
            item {
                Section("By month", Modifier.settleIn(1)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                        for (g in SplitGroup.entries) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                            Box(Modifier.width(10.dp).height(10.dp).clip(SmallShape).background(tones[g.ordinal]))
                            Text(g.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    for ((first, sets) in months) {
                        val shares = sets.shares()
                        val name = first.format(MONTH_SHORT)
                        Row(
                            Modifier.fillMaxWidth().semantics { contentDescription = if (shares == null) "$name: no sets" else "$name: " + SplitGroup.entries.joinToString(", ") { "${it.label} ${shares.of(it)} percent" } },
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m),
                        ) {
                            Text(name, Modifier.width(40.dp), style = MaterialTheme.typography.bodySmall)
                            Row(Modifier.weight(1f).height(12.dp).clip(SmallShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
                                if (shares != null) for (g in SplitGroup.entries) if (shares.of(g) > 0) Box(Modifier.weight(shares.of(g).toFloat()).fillMaxHeight().background(tones[g.ordinal]))
                            }
                            Text(shares?.let { s -> SplitGroup.entries.joinToString(" · ") { "${s.of(it)}" } } ?: "–", Modifier.width(72.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
            }
            for (g in SplitGroup.entries.sortedByDescending { recent.of(it) }) {
                val rows = recent.exercises[g].orEmpty()
                if (rows.isEmpty()) continue
                item {
                    Section("What counted as ${g.label.lowercase()}") {
                        for ((exercise, sets) in rows) Row(
                            Modifier.fillMaxWidth().clickable { model.open(Screen.ExerciseDetail(exercise)) }.minTouch(), verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(exercise, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${shortNumber(sets)} sets", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item { BarSpace() }
        }
    }
}
