package clean.app

import androidx.compose.runtime.saveable.rememberSaveable
import clean.core.Workout
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import clean.core.TAG_MAX
import clean.core.cleanTag
import clean.core.time.*
import clean.app.platform.LocalPlatform

/*
 * Gyms (Round 55, the user's ask: "Gym location as a property of a workout to change or filter out certain gym workouts in the comparison of
 * 1RM", with "keep a default (which may change, and there may be one off workouts in other places)"). Built as tags are: a workout's gym is
 * kv `gym:<profileId>:<start>`, never in the Strong CSV; the main gym (kv `gym.main:<profileId>`) is the one a new workout is at unless changed
 * on it; a gym can be left out of the stats (kv `gym.out:<profileId>:<gym>`), which takes its workouts out of every record, chart and
 * comparison (`AppModel.workouts`) while they stay in History. History marks a workout away from the main gym and can filter by gym.
 */

/**
 * The words at the end of a workout's note line, after the tag, that show or set its gym (at most [GYM_LINE_MAX] wide, so a long name
 * never squeezes the note out). [gym] is what the workout has; in the workout being logged ([live]) an empty one is the main gym, unless
 * new workouts ask each time ([AppModel.gymAsk]); on a finished workout it is none ("no gym means no gym", the user, 2026-12-06). With none,
 * Add gym is in the accent, plain to see (the user: "plenty of indication and visibility ... during and after the workout"). A tap opens
 * [GymSheet]; [onChange] is given the new gym, empty for the main one (live) or none. Nothing is shown while gyms are switched off ([GYMS_KEY]).
 */
private val GYM_LINE_MAX = 140.dp
/** R-5: a gym left out of stats has room for its status words too; the name gives way, the status stays. */
private val GYM_LINE_MAX_OUT = 300.dp

/** Round 57 (the user: "users don't have to interact with the location system if they don't want to"): kv `gyms` = `off` hides every gym line,
 * chip, dot and filter and stops gyms changing the stats; what was set stays, for when it is switched on again. */
const val GYMS_KEY = "gyms"

@Composable
fun GymLine(model: AppModel, gym: String, live: Boolean, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    if (!model.flag(GYMS_KEY)) return
    var open by remember { mutableStateOf(false) }
    val main by model.mainGym.collectAsState()
    val ask by model.gymAsk.collectAsState()
    val out by model.leftOutGyms.collectAsState()
    val shown = gym.ifEmpty { if (live && !ask) main.orEmpty() else "" }
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier.widthIn(max = if (shown in out) GYM_LINE_MAX_OUT else GYM_LINE_MAX).clickable(onClickLabel = if (shown.isEmpty()) "Add the gym" else "Change the gym") { open = true }.minTouch().wrapContentHeight(Alignment.CenterVertically),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        val accent = MaterialTheme.colorScheme.primary
        Icon(CleanIcons.Place, null, Modifier.size(16.dp), tint = if (shown.isEmpty()) accent else if (shown != main) MaterialTheme.colorScheme.tertiary else quiet)
        Text(
            shown.ifEmpty { "Add gym" },
            Modifier.weight(1f, fill = false),
            style = MaterialTheme.typography.bodyMedium, color = if (shown.isEmpty()) accent else quiet,
            fontWeight = if (shown.isEmpty()) androidx.compose.ui.text.font.FontWeight.Bold else null,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        if (shown.isNotEmpty() && shown in out) Text("·  left out of stats", style = MaterialTheme.typography.bodyMedium, color = quiet, maxLines = 1, softWrap = false)
    }
    if (open) GymSheet(model, shown, live && !ask, { open = false }, onChange)
}

/**
 * Chooses a workout's gym: typed, or one already used (the main one first). The first gym ever named becomes the main one. With a gym chosen it can be
 * made the main gym and left out of the stats; on a finished workout it can be taken off, in the workout being logged it can go back to the main gym.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GymSheet(model: AppModel, current: String, live: Boolean, onDismiss: () -> Unit, onChange: (String) -> Unit) {
    val used by model.gymsInUse.collectAsState()
    val main by model.mainGym.collectAsState()
    val out by model.leftOutGyms.collectAsState()
    var typed by remember { mutableStateOf("") }
    fun pick(text: String) {
        val gym = cleanTag(text)
        if (gym.isEmpty()) return
        if (main == null) model.setMainGym(gym)
        // In the workout being logged the main gym is kept as "the main one", so it follows if the main gym changes before Finish.
        // ([live] is false here for a workout that asks for its gym: its gym is only what is picked.)
        onChange(if (live && gym == main) "" else gym)
        onDismiss()
    }
    Sheet(onDismiss, "Gym") {
        OutlinedTextField(
            typed, { typed = it.take(TAG_MAX) }, Modifier.fillMaxWidth().padding(horizontal = Space.xl), singleLine = true,
            placeholder = { Text("New gym") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { pick(typed) }),
        )
        if (used.isNotEmpty()) FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = Space.xl, vertical = Space.s), horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            for (gym in used) CleanChip(selected = gym == current, onClick = { pick(gym) }, label = { Text(if (gym == main) "$gym · main" else gym) })
        }
        if (current.isNotEmpty()) {
            if (current != main) SheetRow("Make $current my main gym", CleanIcons.Place) { model.setMainGym(current); onChange(if (live) "" else current); onDismiss() }
            LeaveOutRow(model, current, current in out)
            if (live && current != main && main != null) SheetRow("Back to $main", CleanIcons.Close) { onChange(""); onDismiss() }
            if (!live) SheetRow("Remove gym", CleanIcons.Close) { onChange(""); onDismiss() }
        }
    }
}

/** History's row of gym chips: only there when workouts were done at more than one gym. [selected] is the gym filtered by, null for all. */
@Composable
fun GymFilter(gyms: List<String>, selected: String?, onSelect: (String?) -> Unit) {
    if (gyms.size < 2) return
    LazyRow(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Space.l), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        items(gyms, key = { "gym:$it" }) { gym ->
            CleanChip(
                selected = gym == selected, onClick = { onSelect(if (gym == selected) null else gym) },
                label = { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xxs)) { Icon(CleanIcons.Place, null, Modifier.size(14.dp)); Text(gym) } },
            )
        }
    }
}

/** A statistics page's own gym choice: the chips' gyms (not those left out of the stats), the chosen one and the workouts it leaves. */
class GymPick(val gyms: List<String>, val gym: String?, val workouts: List<Workout>, val select: (String?) -> Unit)

@Composable
fun rememberGymPick(model: AppModel, workouts: List<Workout>): GymPick {
    val inUse by model.gymsInUse.collectAsState()
    val out by model.leftOutGyms.collectAsState()
    val at by model.workoutGyms.collectAsState()
    val main by model.mainGym.collectAsState()
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    val gyms = remember(inUse, out) { inUse.filter { it !in out } }
    val gym = chosen?.takeIf { it in gyms && gyms.size > 1 }
    val list = remember(workouts, gym, at, main) { model.workoutsAt(workouts, gym, at, main) }
    return GymPick(gyms, gym, list) { chosen = it }
}

/** A finished workout's gym, under its date in History, in the accent's quiet sister colour: only for one away from the main gym. */
@Composable
fun AwayGym(gym: String?, main: String?) {
    if (gym.isNullOrEmpty() || gym == main) return
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xxs)) {
        Icon(CleanIcons.Place, null, Modifier.size(12.dp), tint = MaterialTheme.colorScheme.tertiary)
        Text(gym, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A gym's "Leave out of stats" switch, in the gym sheet and Settings' Gyms. */
@Composable
private fun LeaveOutRow(model: AppModel, gym: String, on: Boolean) {
    Row(
        Modifier.fillMaxWidth().toggleable(on, role = Role.Switch) { model.setGymLeftOut(gym, it) }.padding(horizontal = Space.xl).minTouch(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = Space.m)) {
            Text("Leave out of stats")
            Text(
                "Workouts at $gym drop out of the stats, records and 1RM comparisons, all but their dumbbell, kettlebell, band and body weight exercises, which are the same anywhere; they stay in History.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(on, null)
    }
}

/**
 * Round 56 (the user: "it would be nice to have the option in settings"): Settings' Gyms. The main gym, whether a new workout starts at it or asks
 * (Round 57), each gym in use with its workouts and the workouts at none; a gym tapped can be made the main one or left out of the stats. Under them, the gym of past workouts
 * set many at once: every workout from one day to another (one day by default, the newest workout's) is put at a gym chosen or typed, with Undo.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GymSettingsSheet(model: AppModel, onDismiss: () -> Unit) {
    val used by model.gymsInUse.collectAsState()
    val main by model.mainGym.collectAsState()
    val out by model.leftOutGyms.collectAsState()
    val gyms by model.workoutGyms.collectAsState()
    val all by model.allWorkouts.collectAsState()
    val platform = LocalPlatform.current
    val ask by model.gymAsk.collectAsState()
    val counts = remember(all, gyms) { all.groupingBy { gyms[it.date].orEmpty() }.eachCount() }
    var open by remember { mutableStateOf<String?>(null) }
    var naming by remember { mutableStateOf("") }
    val newest = remember(all) { all.lastOrNull()?.let { kotlinx.datetime.LocalDate.parse(it.day) } ?: kotlinx.datetime.LocalDate.now() }
    var from by remember { mutableStateOf<kotlinx.datetime.LocalDate?>(null) }
    var to by remember { mutableStateOf<kotlinx.datetime.LocalDate?>(null) }
    val start = from ?: newest
    val end = (to ?: newest).let { if (it < start) start else it }
    var target by remember { mutableStateOf("") }
    val inRange = remember(all, start, end) { all.filter { it.day >= start.toString() && it.day <= end.toString() }.map { it.date } }
    Sheet(onDismiss, "Gyms") {
        if (main == null) {
            Text(
                "Name your main gym: the one a new workout starts at, unless you choose to be asked each time.",
                Modifier.padding(horizontal = Space.xl), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                naming, { naming = it.take(TAG_MAX) }, Modifier.fillMaxWidth().padding(horizontal = Space.xl, vertical = Space.s), singleLine = true,
                placeholder = { Text("Main gym") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { cleanTag(naming).takeIf { it.isNotEmpty() }?.let { model.setMainGym(it); naming = "" } }),
            )
        }
        if (main != null) {
            Caption("A new workout", Modifier.padding(start = Space.xl, end = Space.xl, top = Space.s))
            Column(Modifier.padding(horizontal = Space.xl)) { Choice(listOf(false, true), ask, { if (it) "Ask me every time" else "Use $main" }) { model.setGymAsk(it) } }
        }
        for (gym in used) {
            val label = listOfNotNull(gym, "main".takeIf { gym == main }, "left out of stats".takeIf { gym in out }).joinToString("  ·  ")
            SheetRow(label, CleanIcons.Place, value = plural(counts[gym] ?: 0, "workout")) { open = if (open == gym) null else gym }
            if (open == gym) {
                if (gym != main) SheetRow("Make $gym my main gym", null) { model.setMainGym(gym); open = null }
                LeaveOutRow(model, gym, gym in out)
            }
        }
        // The workouts at no gym: none is guessed for them; the dates below put them at one.
        (counts[""] ?: 0).takeIf { it > 0 }?.let { n ->
            Text("${plural(n, "workout")} at no gym", Modifier.padding(horizontal = Space.xl, vertical = Space.s), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (main != null) {
            Caption("Set the gym of past workouts", Modifier.padding(start = Space.xl, end = Space.xl, top = Space.l))
            SheetRow("From", value = prettyDay(start)) { platform.pickDate(start) { from = it; if (to != null && to!! < it) to = it } }
            SheetRow("To", value = prettyDay(end)) { platform.pickDate(end) { to = it; if (it < start) from = it } }
            FlowRow(Modifier.fillMaxWidth().padding(horizontal = Space.xl, vertical = Space.s), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                for (gym in used) CleanChip(selected = cleanTag(target) == gym, onClick = { target = gym }, label = { Text(gym) })
            }
            OutlinedTextField(
                target, { target = it.take(TAG_MAX) }, Modifier.fillMaxWidth().padding(horizontal = Space.xl), singleLine = true,
                placeholder = { Text("Another gym") }, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            )
            val gym = cleanTag(target)
            MainButton(
                if (gym.isEmpty()) "Choose a gym" else "Put ${plural(inRange.size, "workout")} at $gym",
                { model.setGymOf(inRange, gym); target = "" },
                Modifier.fillMaxWidth().padding(horizontal = Space.xl, vertical = Space.s), enabled = gym.isNotEmpty() && inRange.isNotEmpty(),
            )
        }
    }
}
