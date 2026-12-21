package clean.app

import androidx.compose.ui.zIndex
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import clean.app.platform.LocalPlatform

import clean.core.time.*
import clean.app.ui.theme.cardShape
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import clean.core.upNextTemplate
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import clean.core.SetType
import clean.core.TemplateBlock
import clean.core.sameShape
import clean.core.shapeChange
import clean.core.valueIncreases
import clean.core.withStructureUpdated
import clean.core.withValuesUpdated
import clean.core.Workout
import clean.core.estimateText
import clean.core.templateDurations
import clean.core.canonicalName
import kotlinx.datetime.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun ago(date: String?, today: LocalDate): String {
    val day = date?.let(::parseDate)?.toLocalDate() ?: return "Not done yet"
    return when (val days = ChronoUnit.DAYS.between(day, today)) {
        0L -> "Today"
        1L -> "Yesterday"
        in 2..30 -> "$days days ago"
        else -> prettyDay(day)
    }
}

/** The Program page's line under a template: "Up next, last done ..." for the one that is next, else how long ago it was done (UX-8). */
fun rotationLine(isNext: Boolean, lastDone: String?, today: LocalDate): String =
    if (!isNext) ago(lastDone, today) else "Up next, " + (if (lastDone == null) "not done yet" else "last done " + midSentence(ago(lastDone, today)))

/** [ago]'s words in the middle of a sentence: "Today" and "Yesterday" lose their capital, a date ("Tue 13 Oct") keeps its own. */
private fun midSentence(ago: String) = if (ago == "Today" || ago == "Yesterday") ago.lowercase() else ago

/** The line under a template's name on its stats page (UX-36). */
fun lastDoneLine(lastDone: String?, today: LocalDate): String = "Last done ${midSentence(ago(lastDone, today))}"

/**
 * What the Workout sheet holds (F6): "Start a workout" with New template and the sheet's menu, a search over the templates, Quick start,
 * then every template under its folder, the one Up next would pick marked. A tap on a template opens its page (which has Start); a hold,
 * or its ⋮, opens what a template's card used to offer. [header] carries the drag that closes the sheet.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun WorkoutSheetContent(model: AppModel, header: Modifier = Modifier) {
    val platform = LocalPlatform.current
    val scope = rememberCoroutineScope()
    val templates by model.plainTemplates.collectAsState()
    val allTemplates by model.templates.collectAsState()
    val rotation by model.rotation.collectAsState()
    val programs by model.programs.collectAsState()
    var showAll by rememberSaveable { mutableStateOf(false) }
    val workouts by model.workouts.collectAsState()
    val skipped = model.skippedTemplates
    // The last time a workout of each name was done, which is when its template was last used.
    val lastDone = remember(workouts) { workouts.associate { it.name to it.date } }
    var menu by remember { mutableStateOf(false) }
    var incoming by remember { mutableStateOf<List<Template>?>(null) }
    // Round 37: the same pill as every other search (Search.kt), kept out as the exercise pickers keep theirs (Round 28), since the sheet is not a page that can be pulled.
    val search = rememberSearchOpener().also { it.pinned = true; it.open = true }
    val query = search.query
    var picking by remember { mutableStateOf(false) }
    var proposing by remember { mutableStateOf(false) }
    // Up next goes round the current program (see [upNextTemplate]).
    val upNextId = remember(templates, workouts, rotation, skipped) {
        upNextTemplate(templates.map { it.ref() }, workouts, rotation, LocalDate.now(), skipped)?.template?.id
    }

    // The rotation holds the program's copies; the list shows the plain templates, so the copy's original carries the mark.
    val upNextShown = upNextId?.let { id -> if (templates.any { it.id == id }) id else allTemplates.firstOrNull { it.id == id }?.let { c -> templates.firstOrNull { it.name == c.name }?.id } }

    /** A program file (Share on a program's page) is told from a templates file by its version key; either may arrive from the picker or another app. */
    suspend fun readIncoming(uri: String) {
        val text = try { platform.readFile(uri).decodeToString() } catch (e: Exception) { model.message = "That file could not be read"; return }
        if ("\"clean_program\"" in text) model.importProgramText(text)?.let { model.openFromSheet(Screen.ProgramPage(it)) }
        else try { incoming = model.readTemplatesFile(text) } catch (e: Exception) { model.message = "That is not a Clean templates file" }
    }
    val open = platform.rememberFilePicker { uri -> if (uri != null) scope.launch { readIncoming(uri) } }
    // "Import a program" refuses anything that is not a program file, and says why.
    val openProgram = platform.rememberFilePicker { uri ->
        if (uri != null) scope.launch {
            val text = try { platform.readFile(uri).decodeToString() } catch (e: Exception) { model.message = "That file could not be read"; return@launch }
            model.importProgramText(text)?.let { model.openFromSheet(Screen.ProgramPage(it)) }
        }
    }
    val save = platform.rememberFileSaver("application/json") { uri ->
        if (uri != null) scope.launch {
            platform.writeFile(uri, model.templatesFile().encodeToByteArray())
            model.message = "Templates exported"
        }
    }

    // A file handed over by another app is read like one picked here.
    LaunchedEffect(model.sharedFile) {
        model.sharedFile?.let { uri ->
            model.sharedFile = null
            readIncoming(uri)
        }
    }
    // Settings can send the user here to pick a templates file.
    LaunchedEffect(model.importTemplatesNow) {
        if (model.importTemplatesNow) {
            model.importTemplatesNow = false
            open()
        }
    }

    Column(Modifier.fillMaxSize()) {
        Column(header.fillMaxWidth()) {
            androidx.compose.material3.BottomSheetDefaults.DragHandle(Modifier.align(Alignment.CenterHorizontally).semantics { contentDescription = "Workout sheet handle. Drag down to close"; onClick("Close the workout sheet") { model.workoutSheet = false; true } })
            Row(Modifier.fillMaxWidth().padding(start = Space.xl, end = Space.xs), verticalAlignment = Alignment.CenterVertically) {
                Text("Start a workout", Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                TextButton(onClick = { model.open(Screen.TemplateEdit(null)) }) { Text("New template") }
                IconButton(onClick = { menu = true }) { Icon(CleanIcons.More, "Template options") }
            }
        }
        if (menu) Sheet({ menu = false }, "Templates") {
            SheetRow("Make from past workouts", CleanIcons.History) { menu = false; proposing = true }
            SheetRow("Import templates", CleanIcons.Down) { menu = false; open() }
            SheetRow("Import a program", CleanIcons.Down) { menu = false; openProgram() }
            SheetRow("Export templates", CleanIcons.Up) { menu = false; save("clean_templates_${LocalDate.now()}.json") }
        }
        LazyColumn(Modifier.fillMaxSize().testTag("sheet list"), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = Space.xxl)) {
            // Round 63 (WO-17): with a program, the template Up next is the first thing on the sheet, with its own Start.
            val upNextCardTemplate = if (rotation.isNotEmpty()) upNextId?.let { id -> allTemplates.firstOrNull { it.id == id } } else null
            if (upNextCardTemplate != null) item(key = "up next card") { UpNextCard(model, upNextCardTemplate, lastDone[upNextCardTemplate.name], workouts) }
            item {
                // Round 28: two ways to begin, side by side: nothing planned, or the exercises chosen first.
                // The two are as tall as each other whatever their lines come to (2026-12-10, L-17: with Inter's own spacing one line fits where the other wraps): the row is as tall as the taller and each fills it.
                Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Max).padding(horizontal = Space.l, vertical = Space.s), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                    StartCard("Empty workout", "Start now, add exercises as you go", CleanIcons.Play, Modifier.weight(1f).fillMaxHeight().testTag("start empty")) { model.startWorkout() }
                    StartCard("Pick exercises", "Choose them first, then start", CleanIcons.Add, Modifier.weight(1f).fillMaxHeight().testTag("start pick")) { picking = true }
                }
            }
            // Layout 1B (stage 3a): the programs, then Recent, then the list with its chip; Search narrows the list.
            item { ProgramCards(model, lastDone) }
            item { RecentCards(model, lastDone) }
            item { SearchBox(search, "Search templates", Modifier.padding(horizontal = Space.l, vertical = Space.s)) }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = Space.l), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                    CleanChip(!showAll, { showAll = false }, { Text("Not in a program") }, Modifier.testTag("chip not in a program"))
                    CleanChip(showAll, { showAll = true }, { Text("All") }, Modifier.testTag("chip all"))
                }
            }
            if (allTemplates.isEmpty()) {
                item {
                    Column(Modifier.padding(horizontal = Space.xl, vertical = Space.m), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                        SectionTitle("No templates yet")
                        Text("A template is a workout you repeat: its exercises and sets, ready to fill in.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        // Starter packs (the user's pick, 2026-11-30): ordinary templates to rename or delete.
                        SectionTitle("Start from a pack", Modifier.padding(top = Space.m))
                        for (pack in clean.core.STARTER_PACKS) StartCard(pack.name, pack.blurb, CleanIcons.Add, Modifier.fillMaxWidth().testTag("pack ${pack.key}")) { model.addStarterPack(pack) }
                        if (workouts.isNotEmpty()) {
                            Text("Strong's export does not carry your templates, but your history does: pick the workout names you want, and each template takes the exercises of the latest workout of that name.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            QuietButton("Make from past workouts", { proposing = true })
                        }
                    }
                }
            }
            // Not in a program (the default) lists the plain templates; All lists every template, a program's copies with their tag. A to Z.
            val shown = (if (showAll) allTemplates else templates).filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }.sortedBy { it.name.lowercase() }
            if (allTemplates.isNotEmpty() && shown.isEmpty()) item { Text(if (query.isBlank()) "Every template is in a program." else "Nothing matches “${query.trim()}”", Modifier.padding(horizontal = Space.xl, vertical = Space.m), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (shown.isNotEmpty()) item(key = "list title") { SectionTitle(if (showAll) "All templates (${shown.size})" else "Templates (${shown.size})", Modifier.padding(start = Space.xl, end = Space.xl, top = Space.l)) }
            items(shown, key = { it.id }) { template -> TemplateRow(model, template, lastDone[template.name], template.id == upNextShown, programs.firstOrNull { it.id == template.programId }) }
        }
    }

    incoming?.let { list -> ImportTemplates(model, list, workouts) { incoming = null } }
    if (proposing) ProposeTemplates(model) { proposing = false }
    if (picking) ExercisePicker(
        model, workouts, onPick = {}, onDismiss = { picking = false }, onPickMany = { names -> picking = false; model.startWithExercises(names) },
        title = "Pick exercises", multiOnly = true, confirm = "Start",
    )
}

/** One template in the Workout sheet: its name, when it was last done and, quietly, whether it is Up next. A tap opens its page; a hold or the ⋮ opens its menu. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun TemplateRow(model: AppModel, template: Template, lastDone: String?, upNext: Boolean, program: clean.core.TrainingProgram? = null) {
    val platform = LocalPlatform.current
    var menu by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth()
            .clickable { model.openFromSheet(Screen.TemplateStats(template.id)) }
            .holdMenu(cardShape(), {
                listOf(
                    HoldAction("Open", CleanIcons.Forward) { model.openFromSheet(Screen.TemplateStats(template.id)) },
                    HoldAction("Start", CleanIcons.Play) { model.start(template) },
                    HoldAction("Edit", CleanIcons.Edit) { model.requestEdit(template.id) },
                    HoldAction("Delete", CleanIcons.Delete, danger = true) { deleting = true },
                )
            }, peek = { templatePeek(template, lastDone) })
            .padding(start = Space.xl, end = Space.xs).heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(vertical = Space.s)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                Text(template.name, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                ProgramTag(program)
            }
            Text(ago(lastDone, model.today), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (upNext) Text("Up next", Modifier.padding(horizontal = Space.s), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        PlayButton(template.name) { model.start(template) }
        // Drawn 32 dp wide; its hit area is 48 dp, laid over the neighbours without moving them.
        Box(Modifier.size(32.dp).reach().clip(CircleShape).clickable { menu = true }, contentAlignment = Alignment.Center) {
            Icon(CleanIcons.More, "Options for ${template.name}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (menu) Sheet({ menu = false }, template.name) {
        SheetRow("Start", CleanIcons.Play) { menu = false; model.start(template) }
        SheetRow("Edit", CleanIcons.Edit) { menu = false; model.requestEdit(template.id) }
        SheetRow("Share as a file", CleanIcons.Share) { menu = false; platform.shareFile("${template.name}.clean.json", model.templatesFile(listOf(template)).encodeToByteArray(), "application/json") }
        SheetGap()
        SheetRow("Delete", CleanIcons.Delete, danger = true) { menu = false; deleting = true }
    }
    if (deleting) Confirm("Delete ${template.name}?", "Only the template goes; workouts already logged from it stay.", "Delete", { model.deleteTemplate(template.id) }, danger = true) { deleting = false }
}

@Composable
fun TemplateEditScreen(model: AppModel, id: Long?) {
    val templates by model.templates.collectAsState()
    val workouts by model.workouts.collectAsState()
    val original = remember(id) { templates.firstOrNull { it.id == id } }
    // Kept across a turn of the phone and the app being put away, so nothing typed or added is lost.
    var name by rememberSaveable { mutableStateOf(original?.name ?: "") }
    var blocks by rememberSaveable(stateSaver = TemplateBlocksSaver) { mutableStateOf(original?.blocks ?: emptyList()) }
    var picking by rememberSaveable { mutableStateOf(false) }
    // Leaving with changes that are not saved asks first.
    val changed = if (original == null) name.isNotBlank() || blocks.isNotEmpty() else name != original.name || blocks != original.blocks
    var discarding by rememberSaveable { mutableStateOf(false) }
    val leave = { if (changed) discarding = true else model.back() }
    FrontBackHandler(enabled = changed) { discarding = true }

    Scaffold(containerColor = pageContainer(), topBar = {
        BackBar(if (original == null) "New template" else "Edit template", leave) {
            // A template with no name is called Workout.
            TextButton(enabled = blocks.isNotEmpty(), onClick = {
                model.save(original?.copy(name = name.trim().ifEmpty { "Workout" }, blocks = blocks) ?: Template(0, name.trim().ifEmpty { "Workout" }, blocks))
                model.back()
            }) { Text("Save") }
        }
    }) { padding ->
        // Holding an exercise's name and dragging moves it, as on the workout page.
        val list = rememberLazyListState()
        val cards = rememberCardDrag(list, blocks.size, { 0f }) { i, by -> blocks = blocks.toMutableList().also { it.add(i + by, it.removeAt(i)) } }
        val density = LocalDensity.current
        val room = remember(density) {
            object : PaddingValues {
                override fun calculateLeftPadding(layoutDirection: LayoutDirection) = 0.dp
                override fun calculateRightPadding(layoutDirection: LayoutDirection) = 0.dp
                override fun calculateTopPadding() = with(density) { cards.roomTop().toDp() }
                override fun calculateBottomPadding() = with(density) { cards.roomBottom().toDp() }
            }
        }
        // An exercise can be in a template twice, so a row is known by its name and which of that name it is.
        val keys = blocks.mapIndexed { i, b -> "${b.exercise}#${blocks.take(i).count { it.exercise == b.exercise }}" }
        val motion = LocalMotion.current
        LazyColumn(Modifier.padding(padding).fillMaxSize(), state = list, contentPadding = room) {
            item { CleanTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(Space.l)) }
            item { Text(SET_LETTER_LEGEND, Modifier.padding(horizontal = Space.l), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            itemsIndexed(blocks, key = { i, _ -> keys[i] }) { index, block ->
                val at by rememberUpdatedState(index)
                fun change(sets: List<SetType>?) {
                    // The planned values stay with the sets that stay.
                    blocks = blocks.toMutableList().also { if (sets == null) it.removeAt(at) else it[at] = it[at].copy(sets = sets, targets = it[at].targets.take(sets.size)) }
                }
                val held = cards.held() == index
                val place = if (held) Modifier.zIndex(1f).graphicsLayer { translationY = cards.offset() }.background(MaterialTheme.colorScheme.surfaceVariant)
                else if (motion) Modifier.animateItem(placementSpec = Motion.part()) else Modifier
                Box(place) {
                SwipeToRemove(onRemove = { change(null) }) {
                Row(Modifier.fillMaxWidth().padding(start = Space.l), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).pointerInput(Unit) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { touch -> cards.start(at, touch.y) }, onDragEnd = { cards.end() }, onDragCancel = { cards.end() },
                        ) { change, amount -> change.consume(); cards.drag(amount.y) }
                    }) {
                        Text(block.exercise)
                        Text(block.sets.joinToString(" ") { it.letter.ifEmpty { "•" } }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(enabled = block.sets.size > 1, onClick = { change(block.sets.dropLast(1)) }) { Text("−") }
                    Text(templateSetsText(block.sets))
                    TextButton(onClick = { change(block.sets + SetType.NORMAL) }) { Text("+") }
                    IconButton(onClick = { change(null) }) { Icon(CleanIcons.Close, "Remove exercise", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                }
                }
            }
            item {
                QuietButton("Add exercise", { picking = true }, Modifier.fillMaxWidth().padding(Space.l))
            }
        }
    }
    if (picking) {
        ExercisePicker(
            model, workouts, onPick = { blocks = blocks + TemplateBlock(it, List(3) { SetType.NORMAL }); picking = false }, onDismiss = { picking = false },
            onPickMany = { names -> blocks = blocks + names.map { TemplateBlock(it, List(3) { SetType.NORMAL }) }; picking = false },
            title = "Add exercise",
        )
    }
    if (discarding) Confirm("Discard changes?", "What you changed in this template is not saved.", "Discard", model::back, danger = true) { discarding = false }
}

/**
 * Importing templates: every exercise name in the file is settled before anything is saved. A name
 * that already exists here is used as it is; for any other the user chooses to create it or to
 * use one of their own exercises instead, since two people often have two names for one exercise.
 */
@Composable
private fun ImportTemplates(model: AppModel, incoming: List<Template>, workouts: List<Workout>, onDismiss: () -> Unit) {
    val templates by model.templates.collectAsState()
    val known = remember(workouts, templates) {
        workouts.flatMapTo(HashSet()) { w -> w.blocks.map { it.exercise } } + templates.flatMap { t -> t.blocks.map { it.exercise } }
    }
    val unknown = remember(incoming, known) { incoming.flatMap { t -> t.blocks.map { it.exercise } }.distinct().filter { it !in known } }
    // Unknown name -> the existing exercise to use instead; absent means create it under its own name.
    // A name the library knows under another name starts out assigned to it; the user can still change that.
    val assigned = remember { mutableStateMapOf<String, String>().apply { for (n in unknown) canonicalName(n)?.let { put(n, it) } } }
    var choosing by remember { mutableStateOf<String?>(null) }

    CleanDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import ${incoming.size} templates") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                item {
                    Text(if (unknown.isEmpty()) "Every exercise in the file is one you already have." else "${unknown.size} exercises in the file are new here. Keep each as a new exercise, or tap it to use one of yours instead.")
                }
                items(unknown) { name ->
                    Column(Modifier.fillMaxWidth().clickable { choosing = name }) {
                        Text(name, fontWeight = FontWeight.Medium)
                        Text(assigned[name]?.let { "Use: $it" } ?: "Create as new", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                for (t in incoming) model.save(t.copy(id = 0, blocks = t.blocks.map { it.copy(exercise = assigned[it.exercise] ?: it.exercise) }))
                model.message = "${incoming.size} templates imported"
                onDismiss()
            }) { Text("Import") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
    choosing?.let { name ->
        ExercisePicker(model, workouts, onPick = { picked -> if (picked == name) assigned.remove(name) else assigned[name] = picked; choosing = null }, onDismiss = { choosing = null }, title = "Use another exercise")
    }
}

/**
 * Shown after a workout that was started from a template and finished in a different shape, or with more than it
 * planned. The first option shown is the one this workout most likely wants; the last leads to naming a new template.
 */
@Composable
fun TemplateOfferDialog(model: AppModel) {
    val offer = model.templateOffer ?: return
    val templates by model.templates.collectAsState()
    val before = offer.template.blocks
    val values = remember(offer) { valueIncreases(before, offer.blocks).size }
    val change = remember(offer) { shapeChange(before, offer.blocks) }
    val structure = remember(offer) { !sameShape(before, offer.blocks) }
    // The second page: a name no template has yet, for the "new template" choice.
    var naming by remember(offer) { mutableStateOf(false) }
    var name by remember(offer) {
        val taken = templates.mapTo(HashSet()) { it.name }
        mutableStateOf(generateSequence(2) { it + 1 }.map { "${offer.template.name} $it" }.first { it !in taken })
    }
    val close = { model.templateOffer = null }
    val valuesPart = "Updates values for ${plural(values, "set")}."
    val shapePart = listOfNotNull(
        change.addedExercises.takeIf { it > 0 }?.let { "Adds ${plural(it, "exercise")}." },
        change.removedExercises.takeIf { it > 0 }?.let { "Removes ${plural(it, "exercise")}." },
        change.addedSets.takeIf { it > 0 }?.let { "Adds ${plural(it, "set")}." },
        change.removedSets.takeIf { it > 0 }?.let { "Removes ${plural(it, "set")}." },
    ).joinToString(" ").ifEmpty { "Changes the order or the kinds of sets." }
    // One of the four choices has to be made: a tap outside or Back does not close it (2026-10-16, the user's word).
    CleanDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = { Text(if (naming) "Create new template" else "Update template?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                if (naming) {
                    CleanTextField(name, { name = it }, label = { Text("Template name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    MainButton("Create", { model.save(Template(0, name.trim(), offer.blocks, offer.template.folder)); model.message = "New template saved"; close() }, Modifier.fillMaxWidth(), enabled = name.isNotBlank())
                    QuietButton("Back", { naming = false }, Modifier.fillMaxWidth())
                } else {
                    Text("You've made changes to your original template. Would you like to update it?")
                    // The first update on offer is the highlighted one.
                    var main = true
                    if (values > 0) {
                        MainButton("Update values only", { model.save(offer.template.copy(blocks = withValuesUpdated(before, offer.blocks))); model.message = "Template values updated"; close() }, Modifier.fillMaxWidth(), summary = valuesPart)
                        main = false
                    }
                    if (structure) {
                        val title = if (values > 0) "Update template and values" else "Update template"
                        val summary = if (values > 0) "$valuesPart $shapePart" else shapePart
                        val action = { model.save(offer.template.copy(blocks = withStructureUpdated(before, offer.blocks))); model.message = "Template updated"; close() }
                        if (main) MainButton(title, action, Modifier.fillMaxWidth(), summary = summary) else QuietButton(title, action, Modifier.fillMaxWidth(), summary = summary)
                    }
                    QuietButton("Keep original template", close, Modifier.fillMaxWidth(), summary = "Changes nothing.")
                    QuietButton("Create new template", { naming = true }, Modifier.fillMaxWidth(), summary = "Saves this workout as another template.")
                }
            }
        },
        confirmButton = {},
    )
}

/** A template's blocks as the JSON they are stored as, for keeping the editor's list in the saved state. */
private val TemplateBlocksSaver = Saver<List<TemplateBlock>, String>(
    save = { Template(0, "", it).blocksJson().toString() },
    restore = { Template.blocksOf(clean.app.data.JSONArray(it)) },
)

/** Round 63 (WO-17): a small round Start for a template's card or row; the card around it still opens the template's page. */
@Composable
internal fun PlayButton(templateName: String, modifier: Modifier = Modifier, onStart: () -> Unit) {
    Box(
        modifier.size(32.dp).reach().clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)).clickable(onClickLabel = "Start", role = Role.Button, onClick = onStart)
            .testTag("play $templateName").semantics { contentDescription = "Start $templateName" },
        contentAlignment = Alignment.Center,
    ) { Icon(CleanIcons.Play, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurface) }
}

/** What the Up next card says under the name: when it was last done, its working sets and the time it usually takes. */
internal fun upNextLine(lastDone: String?, today: LocalDate, sets: Int, usualSeconds: Long?): String =
    listOfNotNull(ago(lastDone, today), "$sets sets", usualSeconds?.let { "about " + estimateText(it).removePrefix("~") }).joinToString(", ")

/** The first card of the Workout sheet when a program is current: "Up next", the template's name (two lines at most), what it holds and a big Start. A tap elsewhere on the card opens the template's page. */
@Composable
private fun UpNextCard(model: AppModel, template: Template, lastDone: String?, workouts: List<Workout>) {
    val usual = remember(workouts) { templateDurations(workouts) }
    Tile("", Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s).testTag("up next card"), minHeight = 0.dp, onClick = { model.openFromSheet(Screen.TemplateStats(template.id)) }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Up next", Modifier.testTag("up next caption"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                Text(template.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(upNextLine(lastDone, model.today, workingSets(template), usual[template.name]), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            MainButton("Start", { model.start(template) }, Modifier.testTag("up next start").semantics { contentDescription = "Start ${template.name}" })
        }
        Text(template.blocks.joinToString(", ") { it.exercise }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** One of the two ways to begin a workout at the top of the Workout sheet (round 28): a tile with a picture, what it does and one line on how. */
@Composable
private fun StartCard(title: String, line: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Tile("", modifier, onClick = onClick, minHeight = 104.dp) {
        Icon(icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
        Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Which templates to make from the history: nothing is ticked to begin with, newest first. */
@Composable
private fun ProposeTemplates(model: AppModel, onDismiss: () -> Unit) {
    val proposals = remember { model.proposedTemplates() }
    val chosen = remember { mutableStateMapOf<String, Boolean>() }
    val count = proposals.count { chosen[it.latest.name] == true }
    CleanDialog(
        onDismissRequest = onDismiss,
        title = { Text("Make templates") },
        text = {
            if (proposals.isEmpty()) Text("Every workout name already has a template.")
            else LazyColumn(Modifier.testTag("template proposals")) {
                items(proposals, key = { it.latest.name }) { p ->
                    val name = p.latest.name
                    Row(
                        Modifier.fillMaxWidth().toggleable(chosen[name] == true, role = Role.Checkbox) { chosen[name] = it }.padding(vertical = Space.s),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m),
                    ) {
                        Checkbox(chosen[name] == true, null)
                        Column(Modifier.weight(1f)) {
                            Text(name, fontWeight = FontWeight.Medium)
                            Text("${prettyDay(p.latest.date)}, done ${p.times}×", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(p.latest.blocks.joinToString(", ") { it.exercise }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { model.makeTemplates(proposals.filter { chosen[it.latest.name] == true }.map { it.latest }); onDismiss() }, enabled = count > 0) { Text(if (count > 0) "Make $count" else "Make") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
