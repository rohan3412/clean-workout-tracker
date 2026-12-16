package clean.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import clean.app.platform.LocalPlatform
import clean.core.Muscle
import clean.core.filteredStats
import clean.core.time.*
import kotlinx.datetime.LocalDate

private val RANGES = listOf("All time", "30 days", "3 months", "This year", "Custom")

/**
 * The history narrowed by gym, dates and an exercise or a muscle (the user's ask: "how many workouts I had done in a particular location"):
 * what it comes to, how it splits between gyms, and the workouts themselves.
 */
@Composable
fun ExploreScreen(model: AppModel) {
    val all by model.allWorkouts.collectAsState()
    val counted by model.workouts.collectAsState()
    val gymsInUse by model.gymsInUse.collectAsState()
    val workoutGyms by model.workoutGyms.collectAsState()
    val settings by model.settings.collectAsState()
    var gym by rememberSaveable { mutableStateOf("") }
    var range by rememberSaveable { mutableStateOf(RANGES[0]) }
    var customFrom by rememberSaveable { mutableStateOf(LocalDate.now().minusDays(30).toString()) }
    var customTo by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var exercise by rememberSaveable { mutableStateOf("") }
    var muscle by rememberSaveable { mutableStateOf("") }
    var picking by remember { mutableStateOf(false) }
    val platform = LocalPlatform.current
    val today = LocalDate.now()
    val from = when (range) {
        "30 days" -> today.minusDays(29).toString()
        "3 months" -> today.minusDays(90).toString()
        "This year" -> "${today.year}-01-01"
        "Custom" -> customFrom
        else -> null
    }
    val to = if (range == "Custom") customTo else null
    // A gym asked about by name is shown whole, even one that is left out of the other stats.
    val source = if (gym.isEmpty()) counted else all
    val stats = remember(source, workoutGyms, settings, gym, from, to, exercise, muscle) {
        val wanted: ((String) -> Boolean)? = when {
            exercise.isNotEmpty() -> { name -> name == exercise }
            muscle.isNotEmpty() -> { name -> model.musclesOf(name).primary.any { it.name == muscle } }
            else -> null
        }
        filteredStats(source, from, to, { gym.isEmpty() || workoutGyms[it.date] == gym }, wanted, model::loadOf)
    }
    val byGym = remember(stats, workoutGyms) { stats.workouts.groupingBy { workoutGyms[it.date].orEmpty() }.eachCount().entries.sortedByDescending { it.value } }
    Scaffold(containerColor = pageContainer(), topBar = { BackBar("Explore", model::back) }) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize().testTag("explore")) {
            item { GymFilter(gymsInUse, gym.ifEmpty { null }) { gym = it.orEmpty() } }
            item { Chips(RANGES, range) { range = it } }
            if (range == "Custom") item {
                Row(Modifier.padding(horizontal = Space.l), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                    QuietButton("From ${prettyDay(LocalDate.parse(customFrom))}", { platform.pickDate(LocalDate.parse(customFrom)) { customFrom = it.toString() } })
                    QuietButton("To ${prettyDay(LocalDate.parse(customTo))}", { platform.pickDate(LocalDate.parse(customTo)) { customTo = it.toString() } })
                }
            }
            item {
                Row(Modifier.padding(horizontal = Space.l, vertical = Space.xs), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                    CleanChip(exercise.isNotEmpty(), { if (exercise.isEmpty()) picking = true else exercise = "" }, { Text(exercise.ifEmpty { "Any exercise" }) })
                }
            }
            if (exercise.isEmpty()) item { Chips(Muscle.entries.map { it.label }, Muscle.entries.firstOrNull { it.name == muscle }?.label.orEmpty()) { label ->
                val picked = Muscle.entries.first { it.label == label }.name
                muscle = if (picked == muscle) "" else picked
            } }
            item {
                Section("") {
                    Figure("Workouts", thousands(stats.workouts.size.toLong()))
                    Figure("Sets", thousands(stats.sets.toLong()))
                    Figure("Volume", volumeText(stats.volume, model.profile.value?.unit ?: "kg"))
                    Figure("Time in those workouts", duration(stats.seconds))
                }
            }
            if (gym.isEmpty() && byGym.any { it.key.isNotEmpty() }) item {
                Section("Workouts by gym") { for ((name, count) in byGym) Figure(name.ifEmpty { "No gym" }, thousands(count.toLong())) }
            }
            if (stats.workouts.isNotEmpty()) item { Section(exploreHeading(stats.workouts.size)) { } }
            items(stats.workouts.asReversed(), key = { it.date }) { w ->
                Row(Modifier.fillMaxWidth().clickable { model.open(Screen.WorkoutDetail(w.date)) }.padding(horizontal = Space.xl).minTouch(), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                    Text(w.name, Modifier.weight(1f))
                    Text(prettyDay(w.date), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    if (picking) ExercisePicker(model, all, onPick = { exercise = it; muscle = ""; picking = false }, onDismiss = { picking = false }, title = "Filter by exercise")
}

@Composable
private fun Chips(labels: List<String>, selected: String, onSelect: (String) -> Unit) {
    LazyRow(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = Space.l), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        items(labels) { label -> CleanChip(label == selected, { onSelect(label) }, { Text(label) }) }
    }
}

@Composable
private fun Figure(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Bold)
    }
}
