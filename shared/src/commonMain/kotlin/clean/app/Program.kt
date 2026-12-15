package clean.app

import kotlinx.datetime.isoDayNumber
import clean.core.time.*
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clean.core.Muscle
import clean.core.PickKind
import clean.core.Pick
import clean.core.ProgramDay
import clean.core.SuggestTemplate
import clean.core.TemplateRef
import clean.core.Workout
import clean.core.fatigueWord
import clean.core.firstFittingWeek
import clean.core.nextTemplate
import clean.core.upNextTemplate
import clean.core.suggestedWeek
import clean.core.versionFor
import clean.core.weekStart
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

fun weekdayName(index: Int): String = DayOfWeek(index % 7 + 1).localName(true)

fun Template.ref() = TemplateRef(id, name, folder)

/** "Chest and triceps ready", or "Quads still recovering": the main muscles of [template] against the fatigue figures; null when there are none to say. */
@Composable
private fun readiness(model: AppModel, template: Template): String? {
    val figures by model.muscleFigures.collectAsState()
    val fatigue = figures?.fatigue ?: return null
    val mains = template.blocks.flatMap { model.musclesOf(it.exercise).primary }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }.take(3)
    if (mains.isEmpty()) return null
    val tired = mains.filter { fatigueWord(fatigue[it] ?: 0.0) != "ready" }
    fun names(list: List<Muscle>) = list.mapIndexed { i, m -> if (i == 0) m.label else m.label.lowercase() }.let { if (it.size < 2) it.joinToString() else it.dropLast(1).joinToString(", ") + " and " + it.last() }
    return if (tired.isEmpty()) "${names(mains)} ready" else "${names(tired)} still recovering"
}

/**
 * Today on the Home tab, its hero card: with a program, its template for today (or the next one, on a rest day); without,
 * the template that comes next in the rotation, else a quick start. The card opens the template's page; only its one main
 * button (Start workout; a workout in progress takes the card over with Resume workout) and "Not this one" take their own taps.
 */
@Composable
fun TodayCard(model: AppModel, templates: List<Template>, workouts: List<Workout>) {
    // Fatigue depends on the time now, which nothing stored changes.
    LaunchedEffect(Unit) { model.refreshMuscles() }
    val skipped = model.skippedTemplates
    val today = model.today
    // "Up next" once a workout is logged today; before that the card is about today.
    val upHead = if (workouts.any { it.day == today.toString() }) "Up next" else "Today"

    // A workout in progress is what today is about, whatever was planned: Up next becomes In progress.
    model.draft?.let { draft ->
        Section("", Modifier.onPressStart { model.warmWorkout() }, onClick = { model.resumeWorkout() }) {
            Caption("In progress")
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                MorphText(androidx.compose.ui.text.AnnotatedString(draft.name), "name", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                MorphText(androidx.compose.ui.text.AnnotatedString(clock((nowMillis() - draft.startMillis) / 1000)), "clock", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val sets = draft.blocks.flatMap { b -> b.items.filterIsInstance<DraftSet>() }
            val next = nextBlock(draft)?.let { draft.blocks[it].exercise }
            Text(
                listOfNotNull("${sets.count { it.done }} of ${plural(sets.size, "set")}", next?.let { "Next: $it" }).joinToString(" · "),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MainButton("Resume", cardTap { model.resumeWorkout() }, Modifier.fillMaxWidth().heightIn(min = 52.dp))
        }
        return
    }

    val all = model.templates.collectAsState().value
    val plain = templates.filter { it.programId == 0L }
    val next = upNextTemplate(plain.map { it.ref() }, workouts, model.rotation.collectAsState().value, today, skipped)
    val template = next?.let { n -> all.firstOrNull { it.id == n.template.id } }
    if (next == null || template == null) TodayRest(model, "Quick start", "An empty workout; add exercises as you go.", null)
    else TodayBody(model, upHead, template, null, plain.size > 1) { start ->
        if (start) model.start(template) else model.skippedTemplates = skipped + template.id
    }
}

@Composable
private fun TodayBody(model: AppModel, caption: String, template: Template, reason: String?, canSkip: Boolean, onTap: (start: Boolean) -> Unit) {
    // Up next, the one raised card on Home: what is next, when it was last done, and one main button.
    // Holding the card lists the current program's templates, so another can be started today; Up next then moves on after it (the rotation's own rule).
    val current by model.currentProgram.collectAsState()
    val everything by model.templates.collectAsState()
    val order = remember(current, everything) { current?.let { programOrder(everything, it.id) }.orEmpty() }
    Section("", Modifier.testTag("up next card"), onClick = { model.open(Screen.TemplateStats(template.id)) }, hold = {
        if (order.size > 1) buildList {
            add(HoldAction("Open", CleanIcons.Forward) { model.open(Screen.TemplateStats(template.id)) })
            for (t in order) add(HoldAction("Start ${t.name}" + if (t.id == template.id) " (up next)" else "", CleanIcons.Play) { model.start(t) })
            add(HoldAction("Edit", CleanIcons.Edit) { model.requestEdit(template.id) })
        } else listOf(
            HoldAction("Open", CleanIcons.Forward) { model.open(Screen.TemplateStats(template.id)) },
            HoldAction("Start", CleanIcons.Play) { model.start(template) },
            HoldAction("Edit", CleanIcons.Edit) { model.requestEdit(template.id) },
        )
    }) {
        Caption(caption)
        val workouts by model.workouts.collectAsState()
        val slide = rememberUpNextSlide(model, template.name, workouts.size)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            Box {
                MorphText(
                    androidx.compose.ui.text.AnnotatedString(slide.shown), "title", Modifier.graphicsLayer { alpha = if (slide.from != null) 0f else 1f },
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                )
                slide.from?.let { UpNextSlide(it, template.name, slide.progress) }
            }
        }
        val estimate = remember(workouts, template.name) { clean.core.templateDurations(workouts)[template.name] }
        val lastDone = remember(workouts, template.name) { workouts.lastOrNull { it.name == template.name }?.let { parseDate(it.date)?.toLocalDate() } }
        val line = listOfNotNull(
            lastDone?.let { "Last done ${shortDay(it)}" }, plural(template.blocks.size, "exercise"), estimate?.let { clean.core.estimateText(it).replace("~", "about ") },
        ).joinToString(" · ")
        if (reason != null) Text(reason, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        DeloadHint(model)
        readiness(model, template)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
            MainButton("Start ${template.name}", { onTap(true) }, Modifier.weight(1f).heightIn(min = 52.dp))
            if (canSkip) PickAnother { onTap(false) }
        }
    }
}

/** Up next's name as it is drawn: [shown] is the name the user last saw until Home is on screen; while it slides, [from] is the name leaving and [progress] how far along (0 to 1). */
class UpNextSlide(val shown: String, val from: String?, val progress: () -> Float)

/**
 * Round 15 (1): when the template Up next names changes because a workout was logged since the name was last on screen, the old name stays
 * until Home is shown again, then slides up out while the new one comes up from below, once ([Motion.UP_NEXT]). A cold start (nothing seen yet),
 * a template picked by hand (no workout logged since) and animations off just show the name. What was last seen is kept for the session
 * in [LocalSeen]: the name and the number of workouts it was shown at.
 */
@Composable
private fun rememberUpNextSlide(model: AppModel, name: String, count: Int): UpNextSlide {
    val store = LocalSeen.current
    val motion = LocalMotion.current
    val onHome = model.tab == Tab.Home && model.stack.isEmpty()
    // The name this card showed when it was last composed on Home, and with how many workouts.
    val before = remember { store["upnext:name"] as? String }
    val beforeCount = remember { store["upnext:count"] as? Int }
    var held by remember { mutableStateOf(if (motion && before != null && before != name && beforeCount != null && beforeCount != count) before else name) }
    var from by remember { mutableStateOf<String?>(null) }
    val progress = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(name, count, onHome, motion) {
        if (held == name) {
            if (onHome || store["upnext:name"] == null) { store["upnext:name"] = name; store["upnext:count"] = count }
            return@LaunchedEffect
        }
        val logged = store["upnext:count"] != count
        if (!motion || !logged) { held = name; store["upnext:name"] = name; store["upnext:count"] = count; return@LaunchedEffect }
        // Not while a page covers Home: the name waits, unchanged, until it is shown.
        if (!onHome) return@LaunchedEffect
        kotlinx.coroutines.delay(Motion.RING_AFTER.toLong())
        from = held
        progress.snapTo(0f)
        store["upnext:name"] = name; store["upnext:count"] = count
        try {
            progress.animateTo(1f, Motion.upNext())
            held = name
        } finally {
            from = null
        }
    }
    return UpNextSlide(held, from) { progress.value }
}

/** The two names of the slide, drawn over the one that holds the place: the old up and out, the new up from below; nothing else moves. They wrap as the resting name does (R-12), so the slide moves the lines that will rest there. */
@Composable
private fun UpNextSlide(old: String, new: String, progress: () -> Float) {
    val style = MaterialTheme.typography.headlineSmall
    Box(Modifier.drawWithContent { clipRect(-10000f, 0f, 10000f, size.height) { this@drawWithContent.drawContent() } }) {
        Text(old, Modifier.fillMaxWidth().graphicsLayer { val p = progress(); alpha = 1f - p; translationY = -size.height * p }, style = style, fontWeight = FontWeight.Bold)
        Text(new, Modifier.fillMaxWidth().graphicsLayer { val p = progress(); alpha = p; translationY = size.height * (1f - p) }, style = style, fontWeight = FontWeight.Bold)
    }
}

/**
 * The small round button at the right of Start: a 44 dp disc in a 48 dp touch area, two arrows; a tap passes this template over. In Dark the disc is the tile
 * (its fill and lit edge); in Light the tile is the card's own white, so the disc takes the fill of the Weight tile's add disc (audit L-12).
 */
@Composable
private fun PickAnother(onClick: () -> Unit) {
    val dark = clean.app.ui.theme.LocalLook.current.dark
    Box(
        Modifier.minTouch().clip(CircleShape).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick).semantics { contentDescription = "Pick another" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).then(if (dark) Modifier.tile(CircleShape) else Modifier.background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)),
            contentAlignment = Alignment.Center,
        ) { Icon(CleanIcons.Cycle, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

/**
 * A rest day, a day already done, or no template at all: what comes next, and the same main button, which starts the
 * next template anyway or an empty workout. The card opens the Workout sheet.
 */
@Composable
private fun TodayRest(model: AppModel, head: String, next: String?, template: Template?) {
    Section("", onClick = { model.openWorkoutSheet() }) {
        Caption(if (template == null && next == null) "Quick start" else "Today")
        Text(head, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        if (next != null) Text(next, color = MaterialTheme.colorScheme.onSurfaceVariant)
        DeloadHint(model)
        MainButton(
            "Start workout", { if (template != null) model.start(template) else model.startWorkout() },
            Modifier.fillMaxWidth().heightIn(min = 52.dp),
        )
    }
}
