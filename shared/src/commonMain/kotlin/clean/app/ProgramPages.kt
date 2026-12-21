package clean.app

import clean.app.platform.LocalPlatform
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clean.app.ui.theme.LocalLook
import clean.app.ui.theme.SmallShape
import clean.app.ui.theme.cardShape
import clean.core.SetType
import clean.core.TrainingProgram
import clean.core.estimateText
import clean.core.membersOf
import clean.core.nextInProgram
import clean.core.templateDurations
import clean.core.Workout
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/*
 * Stage 3a of the program revamp (2026-12-15): the program cards and the recent cards of the Workout sheet, the program page, and the small pieces they
 * share (the program's colour and its tag on a copy, the warning before a copy is edited). Mocks: artifacts/program-revamp/1-plus-sheet.png (1B),
 * 2-program-page-expanded-card.png (the program page only) and 3-copy-tag-warning.png.
 */

/** The colour of [program]: its stored choice (an index into the theme's chart colours), else one by its id, so every program has one. */
@Composable
fun programColour(program: TrainingProgram?): Color {
    val series = LocalLook.current.series
    if (program == null || series.isEmpty()) return MaterialTheme.colorScheme.primary
    return series[(program.colour.toIntOrNull() ?: program.id.toInt()).mod(series.size)]
}

/** The small tag a program's copy carries wherever it is listed: the program's name in the program's colour. */
@Composable
fun ProgramTag(program: TrainingProgram?, modifier: Modifier = Modifier) {
    if (program == null) return
    Badge(program.name, modifier.testTag("program tag"), color = programColour(program), compact = true)
}

/** The program a template is a copy in, null for a plain one. */
@Composable
fun programOf(model: AppModel, template: Template): TrainingProgram? {
    if (template.programId == 0L) return null
    val programs by model.programs.collectAsState()
    return programs.firstOrNull { it.id == template.programId }
}

/** The warning raised by [AppModel.requestEdit]: Continue goes on to the editor, Cancel leaves everything as it was. Hosted once, in the app. */
@Composable
fun EditWarning(model: AppModel) {
    val id = model.editAsk ?: return
    val templates by model.templates.collectAsState()
    val programs by model.programs.collectAsState()
    val template = templates.firstOrNull { it.id == id }
    val program = programs.firstOrNull { it.id == template?.programId }
    if (template == null || program == null) { model.editAsk = null; return }
    CleanDialog(
        onDismissRequest = { model.editAsk = null },
        title = { Text("This is ${program.name}’s ${template.name}") },
        text = { Text("Changes apply to this program only.") },
        confirmButton = { TextButton(onClick = { model.editAsk = null; model.open(Screen.TemplateEdit(id)) }) { Text("Continue") } },
        dismissButton = { TextButton(onClick = { model.editAsk = null }) { Text("Cancel") } },
    )
}

/** The templates of a program in its order. */
internal fun programOrder(templates: List<Template>, id: Long): List<Template> =
    membersOf(templates.map { it.row() }, id).mapNotNull { r -> templates.firstOrNull { it.id == r.id } }

/** The template Up next would pick in the program, and its place (from 0) in the order; null for a program with none. */
internal fun nextOf(order: List<Template>, workouts: List<Workout>, today: LocalDate): Pair<Template, Int>? {
    val next = nextInProgram(order.map { it.ref() }, workouts, today)?.template ?: return null
    val at = order.indexOfFirst { it.id == next.id }
    return if (at < 0) null else order[at] to at
}

internal fun workingSets(t: Template) = t.blocks.sumOf { b -> b.sets.count { it != SetType.WARMUP } }

/** The most recently done templates, newest first: the current program's copy of a name if it has one, else the plain template, else any copy. */
internal fun recentTemplates(templates: List<Template>, workouts: List<Workout>, current: TrainingProgram?, limit: Int): List<Template> {
    val latest = workouts.groupBy { it.name }.mapValues { (_, l) -> l.maxOf { it.date } }
    return latest.entries.sortedByDescending { it.value }.mapNotNull { (name, _) ->
        val named = templates.filter { it.name == name }
        named.firstOrNull { current != null && it.programId == current.id } ?: named.firstOrNull { it.programId == 0L } ?: named.firstOrNull()
    }.take(limit)
}

/** The programs as cards in a row, the current one first and outlined in the accent (layout 1B): its templates, Next and its place in the rotation. */
@Composable
internal fun ProgramCards(model: AppModel, lastDone: Map<String, String>) {
    val programs by model.programs.collectAsState()
    val current by model.currentProgram.collectAsState()
    val templates by model.templates.collectAsState()
    val workouts by model.workouts.collectAsState()
    var naming by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Row(Modifier.fillMaxWidth().padding(start = Space.xl, end = Space.xs, top = Space.m), verticalAlignment = Alignment.CenterVertically) {
        Caption("Programs", Modifier.weight(1f))
        TextButton(onClick = { naming = true }) { Text("New") }
    }
    if (programs.isEmpty()) {
        Text("A program is a set of templates you go round in order.", Modifier.padding(horizontal = Space.xl, vertical = Space.s), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Max).horizontalScroll(rememberScrollState()).padding(horizontal = Space.l), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        for (p in programs.sortedByDescending { it.id == current?.id }) {
            val isCurrent = p.id == current?.id
            val order = programOrder(templates, p.id)
            val next = nextOf(order, workouts, model.today)
            val last = order.mapNotNull { lastDone[it.name] }.maxOrNull()
            val outline = if (isCurrent) Modifier.border(BorderStroke(2.dp, MaterialTheme.colorScheme.primary), cardShape()) else Modifier
            Tile("", Modifier.width(212.dp).fillMaxHeight().then(outline).testTag("program card ${p.name}"), minHeight = 0.dp, onClick = { model.openFromSheet(Screen.ProgramPage(p.id)) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                    Text(p.name, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    if (isCurrent) Badge("Current", color = MaterialTheme.colorScheme.primary, compact = true)
                }
                Text(if (order.size == 1) "1 template" else "${order.size} templates", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    if (isCurrent && next != null) "Next: ${next.first.name}, ${next.second + 1} of ${order.size}" else "Last: ${last?.let { ago(it, model.today) } ?: "not done yet"}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                if (order.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = Space.xs).testTag("rotation bars ${p.name}").semantics { contentDescription = if (isCurrent && next != null) "Rotation: next is ${next.second + 1} of ${order.size}" else "Rotation: ${order.size} templates" }, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                    for (i in order.indices) Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(if (isCurrent && i == next?.second) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)))
                }
            }
        }
    }
    if (naming) {
        var name by remember { mutableStateOf("") }
        CleanDialog(
            onDismissRequest = { naming = false },
            title = { Text("New program") },
            text = { CleanTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = { scope.launch { model.createProgram(name.trim())?.let { model.openFromSheet(Screen.ProgramPage(it)) } }; naming = false }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { naming = false }) { Text("Cancel") } },
        )
    }
}

/** The six latest templates as two-column cards, name, last done, usual time and sets, with "Show more" below. */
@Composable
internal fun RecentCards(model: AppModel, lastDone: Map<String, String>) {
    val templates by model.templates.collectAsState()
    val workouts by model.workouts.collectAsState()
    val current by model.currentProgram.collectAsState()
    val programs by model.programs.collectAsState()
    var more by remember { mutableStateOf(false) }
    val all = remember(templates, workouts, current) { recentTemplates(templates, workouts, current, 30) }
    if (all.isEmpty()) return
    val usual = remember(workouts) { templateDurations(workouts) }
    Caption("Recent", Modifier.padding(start = Space.xl, end = Space.xl, top = Space.l, bottom = Space.s))
    Column(Modifier.padding(horizontal = Space.l).testTag("recent cards"), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        for (pair in all.take(if (more) 30 else 6).chunked(2)) Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            for (t in pair) Tile("", Modifier.weight(1f).fillMaxHeight().testTag("recent ${t.name}"), minHeight = 0.dp, onClick = { model.openFromSheet(Screen.TemplateStats(t.id)) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                    Text(t.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    ProgramTag(programs.firstOrNull { it.id == t.programId })
                    PlayButton(t.name) { model.start(t) }
                }
                Text(ago(lastDone[t.name], model.today), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(listOfNotNull(usual[t.name]?.let { estimateText(it).removePrefix("~") }, "${workingSets(t)} sets").joinToString(", "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    if (all.size > 6 && !more) TextButton(onClick = { more = true }, Modifier.fillMaxWidth()) { Text("Show more") }
}

/** A program's own page: its name, author and description, and its templates in rotation order with the next one ringed; Start for the next one is pinned. */
@Composable
fun ProgramPageScreen(model: AppModel, id: Long) {
    val programs by model.programs.collectAsState()
    val current by model.currentProgram.collectAsState()
    val templates by model.templates.collectAsState()
    val workouts by model.workouts.collectAsState()
    val program = programs.firstOrNull { it.id == id }
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    var reorder by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var colouring by remember { mutableStateOf(false) }
    var detailing by remember { mutableStateOf(false) }
    val platform = LocalPlatform.current
    // Deleting the program from its own page closes it, once, and only while it is still the page on top.
    if (program == null) return
    val order = programOrder(templates, id)
    val next = nextOf(order, workouts, model.today)
    val lastDone = remember(workouts) { workouts.associate { it.name to it.date } }
    val isCurrent = current?.id == id
    val eras by model.allEras.collectAsState()
    val rule by model.oneRm.collectAsState()
    val bodyweights by model.bodyweights.collectAsState()
    val report = remember(program, templates, workouts, eras, programs, rule, bodyweights) { programReport(model, program, templates, workouts, eras, programs, rule, bodyweights, model.today) }
    Scaffold(containerColor = pageContainer(), topBar = {
        BackBar(program.name, model::back) { IconButton(onClick = { menu = true }) { Icon(CleanIcons.More, "Program options") } }
    }, bottomBar = {
        if (next != null) MainButton(
            if (model.draft == null) "Start ${next.first.name}" else "Resume the workout in progress", { if (model.draft == null) model.start(next.first) else model.resumeWorkout() },
            Modifier.fillMaxWidth().navigationBarsPadding().padding(Space.l).heightIn(min = 52.dp).testTag("program start"),
        )
    }) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            item {
                Column(Modifier.padding(horizontal = Space.xl, vertical = Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(programColour(program)))
                        if (isCurrent) Badge("Current", color = MaterialTheme.colorScheme.primary, compact = true)
                    }
                    if (program.author.isNotEmpty()) Text("by ${program.author}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (program.source.isNotEmpty()) Text("Source: ${program.source}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (program.description.isNotEmpty()) Text(program.description, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item { ScoreRings(report) }
            item {
                Row(Modifier.fillMaxWidth().padding(start = Space.xl, end = Space.xs, top = Space.m), verticalAlignment = Alignment.CenterVertically) {
                    Caption("Rotation", Modifier.weight(1f))
                    TextButton(onClick = { adding = true }) { Text("Add template") }
                    TextButton(onClick = { reorder = !reorder }) { Text(if (reorder) "Done" else "Reorder") }
                }
            }
            if (order.isEmpty()) item { Text("No templates yet. Use Add template.", Modifier.padding(horizontal = Space.xl, vertical = Space.s), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            itemsIndexed2(order) { i, t ->
                val isNext = next?.first?.id == t.id
                Row(
                    Modifier.fillMaxWidth().testTag("rotation ${i + 1}").clickable { model.open(Screen.TemplateStats(t.id)) }.padding(start = Space.xl, end = Space.xs).heightIn(min = 60.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m),
                ) {
                    val ring = if (isNext) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier.background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f), CircleShape)
                    Box(Modifier.size(32.dp).then(ring), contentAlignment = Alignment.Center) { Text("${i + 1}", style = MaterialTheme.typography.labelLarge) }
                    Column(Modifier.weight(1f).padding(vertical = Space.s)) {
                        Text(t.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                        Text(
                            rotationLine(isNext, lastDone[t.name], model.today), style = MaterialTheme.typography.bodySmall,
                            color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (reorder) {
                        IconButton(enabled = i > 0, onClick = { model.moveInProgram(id, t.id, i - 1) }) { Icon(CleanIcons.Up, "Move ${t.name} up") }
                        IconButton(enabled = i < order.size - 1, onClick = { model.moveInProgram(id, t.id, i + 1) }) { Icon(CleanIcons.Down, "Move ${t.name} down") }
                        IconButton(onClick = { model.removeFromProgram(t.id) }) { Icon(CleanIcons.Close, "Take ${t.name} out of ${program.name}") }
                    } else Text(if (t.blocks.size == 1) "1 exercise" else "${t.blocks.size} exercises", Modifier.padding(end = Space.l), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item { Column { ProgramStatsSections(model, report, program) } }
            item { Spacer(Modifier.height(96.dp)) }
        }
    }
    if (menu) Sheet({ menu = false }, program.name) {
        if (!isCurrent) SheetRow("Set as current", CleanIcons.Check) { menu = false; model.setCurrentProgram(id) }
        SheetRow("Edit templates", CleanIcons.Edit) { menu = false; reorder = true }
        SheetRow("Rename", CleanIcons.Edit) { menu = false; renaming = true }
        SheetRow("Edit details", CleanIcons.Edit) { menu = false; detailing = true }
        SheetRow("Colour", CleanIcons.Eye) { menu = false; colouring = true }
        SheetRow("Share", CleanIcons.Share) { menu = false; model.programFile(id)?.let { platform.shareFile("${program.name}.clean-program.json", it.encodeToByteArray(), "application/json") } }
        SheetRow("Duplicate", CleanIcons.Copy) { menu = false; scope.launch { model.duplicateProgram(id)?.let { model.open(Screen.ProgramPage(it)) } } }
        SheetGap()
        SheetRow("Delete", CleanIcons.Delete, danger = true) { menu = false; deleting = true }
    }
    if (renaming) {
        var name by remember { mutableStateOf(program.name) }
        CleanDialog(
            onDismissRequest = { renaming = false },
            title = { Text("Rename program") },
            text = { CleanTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { model.updateProgram(program.copy(name = name.trim())); renaming = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { renaming = false }) { Text("Cancel") } },
        )
    }
    if (detailing) {
        var author by remember { mutableStateOf(program.author) }
        var source by remember { mutableStateOf(program.source) }
        var description by remember { mutableStateOf(program.description) }
        CleanDialog(
            onDismissRequest = { detailing = false },
            title = { Text("Edit details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    CleanTextField(author, { author = it }, label = { Text("Author") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    CleanTextField(source, { source = it }, label = { Text("Source") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    CleanTextField(description, { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { TextButton(onClick = { model.updateProgram(program.copy(author = author, source = source, description = description)); detailing = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { detailing = false }) { Text("Cancel") } },
        )
    }
    if (colouring) Sheet({ colouring = false }, "Colour") {
        Row(Modifier.fillMaxWidth().padding(Space.l), horizontalArrangement = Arrangement.spacedBy(Space.l)) {
            for ((i, c) in LocalLook.current.series.withIndex()) Box(
                Modifier.size(40.dp).clip(CircleShape).background(c).clickable { model.updateProgram(program.copy(colour = i.toString())); colouring = false }
                    .semantics { contentDescription = "Colour ${i + 1}" },
            )
        }
    }
    if (adding) Sheet({ adding = false }, "Add a template") {
        // Every template: the plain ones, then another program's copies with that program named. A program holds one of a name, so those it already has are left out.
        val programs by model.programs.collectAsState()
        val offer = templates.filter { order.none { m -> m.name == it.name } }.sortedWith(compareBy({ it.programId != 0L }, { programs.firstOrNull { p -> p.id == it.programId }?.name?.lowercase().orEmpty() }, { it.name.lowercase() }))
        if (offer.isEmpty()) Text("Every template is already in this program.", Modifier.padding(Space.l), color = MaterialTheme.colorScheme.onSurfaceVariant)
        for (t in offer) SheetRow(t.name, CleanIcons.Add, value = programs.firstOrNull { it.id == t.programId }?.name.orEmpty()) { scope.launch { model.addToProgram(id, t.id) } }
    }
    if (deleting) Confirm("Delete ${program.name}?", "The program and its copies of the templates go. Your plain templates and the workouts you logged stay.", "Delete", {
        // The page closes first, while it is on top, then the program goes.
        model.back(); model.deleteProgram(id)
    }, danger = true) { deleting = false }
}

/** [items] with the index, as a LazyColumn's own `itemsIndexed` would give, for a list that is not keyed. */
private fun androidx.compose.foundation.lazy.LazyListScope.itemsIndexed2(list: List<Template>, row: @Composable (Int, Template) -> Unit) {
    items(list.size, key = { list[it].id }) { row(it, list[it]) }
}

/** The author's note a workout started from [templateId] shows: the template's own, else the note of the current program's copy of that name; empty for none. */
fun programNoteOf(templateId: Long?, templates: List<Template>, current: TrainingProgram?): String {
    val started = templates.firstOrNull { it.id == templateId } ?: return ""
    if (started.programNote.isNotEmpty() || started.programId != 0L || current == null) return started.programNote
    return templates.firstOrNull { it.programId == current.id && it.name == started.name }?.programNote.orEmpty()
}
