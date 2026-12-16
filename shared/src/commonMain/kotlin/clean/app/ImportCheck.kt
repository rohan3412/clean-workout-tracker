package clean.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import clean.app.data.Profile
import clean.app.data.Repo
import clean.app.data.WorkoutImport
import clean.app.platform.LocalPlatform
import clean.app.ui.theme.CardCorner
import clean.app.ui.theme.LocalCleanColors
import clean.app.ui.theme.cardShape
import clean.core.DateOrder
import clean.core.ImportFile
import clean.core.ImportFrom
import clean.core.ImportSource
import clean.core.NamePair
import clean.core.needsUnit
import clean.core.plainImportError
import clean.core.parseStrongDate
import clean.core.time.*
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/*
 * B5 stage 2 (audit 2026-12-16, mockup 01): "Check before importing", the full page that replaces the import dialog and the name review. It is drawn over
 * everything (Settings and the first-run welcome both import), Back closes it and imports nothing. The choices are an [ImportPlan]; what the page counts and
 * what the button writes are both `base.select(plan)`, so they cannot differ. A choice that changes how the file is read (the profile, the weights' unit, the
 * order of a date) reads it again.
 */

/** A workout file waiting to be checked: the file, where it goes, how it was read and what the user has chosen so far. */
class ImportCheck(
    val file: ImportFile, val size: Int, profile: Long, lbs: Boolean, base: WorkoutImport, pairs: List<NamePair>,
    /** Whether the file has no unit for its weights, so the page asks. */
    val unitAsked: Boolean, val onImported: () -> Unit = {},
    /** The name the file has on the phone, when the platform could give it. */
    val fileName: String? = null,
) {
    var profile by mutableStateOf(profile)
    var lbs by mutableStateOf(lbs)
    var dateOrder by mutableStateOf<DateOrder?>(null)
    var base by mutableStateOf(base)
    var pairs by mutableStateOf(pairs)
    var plan by mutableStateOf(ImportPlan())
    /** Set while the file is being read again, so the button waits. */
    var reading by mutableStateOf(false)

    /** Reads the file again with the current profile, unit and date order; the choices made stay, except names that are no longer suggested. */
    suspend fun reread(repo: Repo) {
        reading = true
        try {
            val read = repo.previewImport(profile, file, lbs, dateOrder)
            val suggested = repo.similarNamesIn(profile, read)
            base = read
            pairs = suggested
            plan = plan.copy(renames = plan.renames.filter { (from, to) -> suggested.any { it.incoming == from && it.suggested == to } })
        } finally {
            reading = false
        }
    }

    companion object {
        /** A page for [file] picked for [profile], or the text of why not. */
        suspend fun open(repo: Repo, file: ImportFile, profile: Profile, onImported: () -> Unit, fileName: String? = null): ImportCheck {
            val asked = file.source != ImportSource.STRONG && needsUnit(file.text)
            val lbs = profile.unit == "lb"
            val base = repo.previewImport(profile.id, file, lbs)
            return ImportCheck(file, file.bytes.size, profile.id, lbs, base, repo.similarNamesIn(profile.id, base), asked, onImported, fileName)
        }
    }
}

private val SHORT_MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private fun monthText(key: String) = "${SHORT_MONTHS[key.substring(5, 7).toInt() - 1]} ${key.take(4)}"
/** A day with its year, as the mockup has it: "6 Jan 2021". */
internal fun dayText(d: LocalDate) = "${d.dayOfMonth} ${SHORT_MONTHS[d.monthNumber - 1]} ${d.year}"
internal fun sizeText(bytes: Int) = if (bytes >= 1_000_000) "${"%.1f".format(bytes / 1_000_000.0)} MB".replace(',', '.') else "${maxOf(1, bytes / 1000)} KB"
private fun dayOf(date: String?): LocalDate? = date?.let { parseStrongDate(it)?.date }

private val WINDOWS = listOf(ImportFrom.ALL, ImportFrom.LAST_YEAR, ImportFrom.SINCE_LAST, ImportFrom.PICK)
private fun windowLabel(w: ImportFrom) = when (w) { ImportFrom.ALL -> "Everything"; ImportFrom.LAST_YEAR -> "Last year"; ImportFrom.SINCE_LAST -> "Since my last"; else -> "Pick" }

/** The page, over whatever is showing, while [AppModel.importCheck] is set. */
@Composable
fun ImportCheckOverlay(model: AppModel) {
    val check = model.importCheck ?: return
    val motion = LocalMotion.current
    // It rises a little and fades in; with animations off it is simply there.
    val arrive = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(Unit) { if (motion) arrive.animateTo(1f, Motion.arrive<Float>()) }
    BackHandler(true) { model.importCheck = null }
    Box(
        Modifier.fillMaxSize().testTag("import check")
            .graphicsLayer { alpha = arrive.value; translationY = (1f - arrive.value) * 24.dp.toPx() }
            .background(pageGround())
            // The page under it takes no touch.
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(); } },
    ) { ImportCheckPage(model, check) }
}

@Composable
private fun ImportCheckPage(model: AppModel, check: ImportCheck) {
    val scope = rememberCoroutineScope()
    val platform = LocalPlatform.current
    val profiles by model.profiles.collectAsState()
    val today = remember { LocalDate.now() }
    val base = check.base
    val plan = check.plan
    val chosen = remember(base, plan) { base.select(plan, today) }
    var query by remember { mutableStateOf("") }
    var choosing by remember { mutableStateOf(false) }
    val into = profiles.firstOrNull { it.id == check.profile }
    val colour = MaterialTheme.colorScheme
    // The exercises of the file with their sets, as the file spells them.
    val exercises = remember(base.rows) {
        val sets = LinkedHashMap<String, Int>()
        for (r in base.rows) if (r.isSet()) sets[r.exerciseName] = (sets[r.exerciseName] ?: 0) + 1
        sets.entries.sortedBy { it.key.lowercase() }.map { it.key to it.value }
    }
    val shown = remember(exercises, query) { if (query.isBlank()) exercises else exercises.filter { it.first.contains(query.trim(), ignoreCase = true) } }
    val warmups = remember(base.rows) { base.rows.count { it.setOrder == "W" } }
    val nothingNew = base.rows.isEmpty() && base.weights.isEmpty()
    fun change(next: ImportPlan) { check.plan = next }
    fun reread() { scope.launch { try { check.reread(model.repo) } catch (e: kotlin.coroutines.cancellation.CancellationException) { throw e } catch (e: Exception) { model.importSheet = ImportSheet.Failed(plainImportError(e), null) } } }

    Column(Modifier.fillMaxSize()) {
        BackBar("Check before importing", { model.importCheck = null })
        Box(Modifier.weight(1f)) {
            LazyColumn(Modifier.fillMaxSize().testTag("import check list"), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 120.dp)) {
                item("source") {
                    Text(
                        listOfNotNull(base.label, check.fileName, sizeText(check.size)).joinToString(" · "), Modifier.padding(horizontal = Space.l, vertical = Space.s).testTag("import source"),
                        style = MaterialTheme.typography.bodySmall, color = colour.onSurfaceVariant,
                    )
                }
                item("into") {
                    CheckCard("Into") {
                        Row(Modifier.fillMaxWidth().minTouch().clickable(role = Role.Button) { choosing = true }.padding(horizontal = Space.l).testTag("import into"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                            Box(Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(colour.primary), contentAlignment = Alignment.Center) {
                                Text((into?.name ?: "?").take(1).uppercase(), color = colour.onPrimary, fontWeight = FontWeight.Bold)
                            }
                            Text(into?.name ?: "", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Change", color = colour.primary, fontWeight = FontWeight.SemiBold)
                        }
                        if (check.unitAsked) Row(Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                            Text("Weights in", Modifier.weight(1f), color = colour.onSurfaceVariant)
                            Segmented(listOf(false, true), check.lbs, { if (it) "lb" else "kg" }, Modifier.testTag("import unit")) { check.lbs = it; reread() }
                        } else Text("Weights as the file gives them", Modifier.padding(horizontal = Space.l, vertical = Space.s), style = MaterialTheme.typography.bodySmall, color = colour.onSurfaceVariant)
                    }
                }
                item("file") {
                    CheckCard("What is in the file") {
                        val total = base.workouts + base.alreadyThere
                        Column(Modifier.padding(horizontal = Space.l), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                            Text(plural(base.workouts + base.alreadyThere, "workout"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            val span = dayOf(base.from)?.let { f -> dayOf(base.to)?.let { t -> " · ${dayText(f)} to ${dayText(t)}" } } ?: ""
                            Text("${plural(setCount(base.rows), "set")}$span", Modifier.testTag("import span"), style = MaterialTheme.typography.bodySmall, color = colour.onSurfaceVariant)
                            Text("${thousands(base.workouts.toLong())} ${if (base.workouts == 1) "is" else "are"} new here", Modifier.testTag("import new"), color = LocalCleanColors.current.done, fontWeight = FontWeight.SemiBold)
                            if (base.alreadyThere > 0) Text(
                                (if (base.alreadyThere == 1) "1 is already here and stays as it is" else "${thousands(base.alreadyThere.toLong())} are already here and stay as they are") +
                                    if (base.sameDay > 0) " (${thousands(base.sameDay.toLong())} on a day you already have a workout, at another time)" else "",
                                Modifier.testTag("import already"), style = MaterialTheme.typography.bodySmall, color = colour.onSurfaceVariant,
                            )
                            if (total == 0) Text("There are no workouts in this file.", color = colour.onSurfaceVariant)
                        }
                        Box(Modifier.height(Space.m))
                    }
                }
                if (nothingNew) item("nothing") {
                    CheckCard("Nothing new") {
                        Text("Everything in this file is already here", Modifier.padding(horizontal = Space.l).padding(bottom = Space.m).testTag("import nothing new"), fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    item("dates") {
                        CheckCard("Dates") {
                            Column(Modifier.padding(horizontal = Space.l), verticalArrangement = Arrangement.spacedBy(Space.m)) {
                                Segmented(
                                    WINDOWS.filter { it != ImportFrom.SINCE_LAST || base.newestStored != null }, plan.window, ::windowLabel, Modifier.testTag("import window"),
                                ) { w ->
                                    change(if (w == ImportFrom.PICK) plan.copy(window = w, from = plan.from ?: dayOf(base.from), to = plan.to ?: dayOf(base.to)) else plan.copy(window = w))
                                }
                                MonthChart(monthBars(base, chosen))
                                if (plan.window == ImportFrom.PICK) Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                                    DateField("From", plan.from, Modifier.weight(1f).testTag("import from field")) { d -> change(plan.copy(from = d, to = plan.to?.takeIf { it >= d } ?: d)) }
                                    DateField("To", plan.to, Modifier.weight(1f).testTag("import to field")) { d -> change(plan.copy(to = d, from = plan.from?.takeIf { it <= d } ?: d)) }
                                }
                            }
                            Box(Modifier.height(Space.m))
                        }
                    }
                    item("exercises head") {
                        CardPart(top = true, bottom = false) {
                            Row(Modifier.fillMaxWidth().padding(start = Space.l, end = Space.s, top = Space.m), verticalAlignment = Alignment.CenterVertically) {
                                SectionTitle("Exercises", Modifier.weight(1f))
                                SectionLink("All on") { change(plan.copy(off = emptySet())) }
                                SectionLink("All off") { change(plan.copy(off = exercises.map { it.first }.toSet())) }
                            }
                            Box(Modifier.padding(horizontal = Space.l, vertical = Space.s)) {
                                CleanTextField(query, { query = it }, Modifier.fillMaxWidth().testTag("import search"), placeholder = { Text("Search exercises") }, singleLine = true)
                            }
                        }
                    }
                    items(shown, key = { "ex:" + it.first }) { (name, sets) ->
                        val pair = check.pairs.firstOrNull { it.incoming == name }
                        val renamed = plan.renames[name]
                        CardPart(top = false, bottom = false) {
                            ExerciseRow(
                                name, sets, name !in plan.off, name in base.newNames, pair, renamed,
                                onSwitch = { on -> change(plan.copy(off = if (on) plan.off - name else plan.off + name)) },
                                onRename = { use -> change(plan.copy(renames = if (use && pair != null) plan.renames + (name to pair.suggested) else plan.renames - name)) },
                            )
                        }
                    }
                    item("exercises foot") {
                        CardPart(top = false, bottom = true) {
                            if (shown.isEmpty()) Text("No exercise has that in its name.", Modifier.padding(Space.l), color = colour.onSurfaceVariant)
                            Box(Modifier.height(Space.s))
                        }
                    }
                    if (warmups > 0 || base.weights.isNotEmpty()) item("also") {
                        CheckCard("Also") {
                            if (warmups > 0) SettingsSwitch("Warm-up sets (${thousands(warmups.toLong())})", plan.warmups, { change(plan.copy(warmups = it)) }, Modifier.testTag("import warmups"))
                            if (base.weights.isNotEmpty()) SettingsSwitch("Weigh-ins (${thousands(base.weights.size.toLong())})", plan.weighIns, { change(plan.copy(weighIns = it)) }, Modifier.testTag("import weigh-ins"))
                        }
                    }
                }
                val leftOut = base.skipped.values.sum()
                val ambiguity = base.dateAmbiguity
                if (leftOut > 0 || base.impossible.isNotEmpty() || base.readAs != null || ambiguity != null) item("left out") {
                    CheckCard(if (leftOut > 0) "Left out (${thousands(leftOut.toLong())})" else "Check these") {
                        Column(Modifier.padding(horizontal = Space.l).padding(bottom = Space.m).testTag("import left out"), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                            for ((why, n) in base.skipped) Text(
                                "${thousands(n.toLong())} left out: $why" + (base.skippedExamples[why]?.let { " (first one: \"$it\")" } ?: ""),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            impossibleLine(base.impossible)?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                            base.readAs?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                            if (ambiguity != null) {
                                val order = check.dateOrder ?: ambiguity.assumed
                                Text("Dates like ${ambiguity.sample} read two ways. Which comes first?", Modifier.testTag("import date question"), style = MaterialTheme.typography.bodyMedium)
                                Segmented(listOf(DateOrder.MONTH_FIRST, DateOrder.DAY_FIRST), order, { if (it == DateOrder.MONTH_FIRST) "Month first" else "Day first" }, Modifier.testTag("import date order")) { check.dateOrder = it; reread() }
                                Text(
                                    "Month first: ${dayText(ambiguity.monthFirst)} · Day first: ${dayText(ambiguity.dayFirst)}",
                                    Modifier.testTag("import date sample"), style = MaterialTheme.typography.bodySmall, color = colour.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            // The count and the button stay at the bottom while the list scrolls.
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().glass(RoundedCornerShape(topStart = CardCorner, topEnd = CardCorner), haze = null, lift = 8.dp)
                    .navigationBarsPadding().padding(horizontal = Space.l, vertical = Space.m),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m),
            ) {
                Column(Modifier.weight(1f)) {
                    Text("${plural(chosen.workouts, "workout")} · ${plural(setCount(chosen.rows), "set")}", Modifier.testTag("import count"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (chosen.weights.isEmpty()) "changes as you choose" else "and ${plural(chosen.weights.size, "weigh-in")}", style = MaterialTheme.typography.bodySmall, color = colour.onSurfaceVariant)
                }
                MainButton(
                    "Import", { model.importWorkouts(check.profile, chosen, check.onImported); model.importCheck = null },
                    Modifier.testTag("import button"), enabled = !check.reading && (chosen.rows.isNotEmpty() || chosen.weights.isNotEmpty()),
                )
            }
        }
    }
    if (choosing) Sheet({ choosing = false }, "Import into") {
        for (p in profiles) SheetRow(p.name, value = if (p.id == check.profile) "Here" else "") {
            choosing = false
            if (p.id != check.profile) { check.profile = p.id; check.lbs = p.unit == "lb"; reread() }
        }
        SheetGap()
    }
}

/** A card of the page: its heading, then [content] (rows with their own padding). */
@Composable
private fun CheckCard(title: String, content: @Composable () -> Unit) {
    CardPart(top = true, bottom = true) {
        Column(Modifier.padding(top = Space.m), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            SectionTitle(title, Modifier.padding(horizontal = Space.l, vertical = Space.xs))
            content()
        }
    }
}

/** A stretch of a card that goes on over several rows of the list: the corners are only rounded at the card's top and bottom. */
@Composable
private fun CardPart(top: Boolean, bottom: Boolean, content: @Composable () -> Unit) {
    val corner = CardCorner
    val shape = RoundedCornerShape(topStart = if (top) corner else 0.dp, topEnd = if (top) corner else 0.dp, bottomStart = if (bottom) corner else 0.dp, bottomEnd = if (bottom) corner else 0.dp)
    Box(Modifier.fillMaxWidth().padding(horizontal = Space.l).padding(top = if (top) Space.m else 0.dp).clip(shape).background(cardFill())) { Column { content() } }
}

@Composable
private fun ExerciseRow(name: String, sets: Int, on: Boolean, new: Boolean, pair: NamePair?, renamed: String?, onSwitch: (Boolean) -> Unit, onRename: (Boolean) -> Unit) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Column {
        Row(
            Modifier.fillMaxWidth().minTouch().testTag("exercise $name").toggleable(on, role = Role.Switch, onValueChange = onSwitch).padding(horizontal = Space.l, vertical = Space.xs),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            CleanSwitch(on, null)
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                    Text(name, Modifier.weight(1f, fill = false), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (new && renamed == null) Badge("New", color = MaterialTheme.colorScheme.primary, compact = true)
                }
            }
            Text("${thousands(sets.toLong())} ${if (sets == 1) "set" else "sets"}", style = MaterialTheme.typography.bodySmall, color = quiet)
        }
        if (pair != null && on) Row(
            Modifier.fillMaxWidth().padding(start = Space.l + 51.dp + Space.m, end = Space.l, bottom = Space.s), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            Text(if (renamed == null) "${pair.why.words} ${pair.suggested}" else "Logged as ${pair.suggested}", Modifier.weight(1f).testTag("suggestion $name"), style = MaterialTheme.typography.bodySmall, color = quiet)
            SmallButton(if (renamed == null) "Use that name" else "Keep mine", { onRename(renamed == null) }, Modifier.testTag("use name $name"))
        }
    }
}

/** A day to be changed by the phone's date picker: its [label] over the day, in a tile. */
@Composable
private fun DateField(label: String, day: LocalDate?, modifier: Modifier, onPick: (LocalDate) -> Unit) {
    val platform = LocalPlatform.current
    Column(
        modifier.clip(cardShape()).background(MaterialTheme.colorScheme.surfaceContainerHigh).minTouch().clickable(role = Role.Button) { platform.pickDate(day ?: LocalDate.now(), onPick) }.padding(Space.m),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(day?.let { dayText(it) } ?: "Any day", fontWeight = FontWeight.SemiBold)
    }
}

/** Workouts per month of the file; the months the chosen dates keep are drawn in the accent, the rest of each bar quiet. */
@Composable
private fun MonthChart(bars: List<MonthBar>) {
    if (bars.isEmpty()) return
    val accent = MaterialTheme.colorScheme.primary
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    val top = bars.maxOf { it.all }.coerceAtLeast(1)
    val spoken = "Workouts per month, ${monthText(bars.first().month)} to ${monthText(bars.last().month)}, ${bars.sumOf { it.kept }} of ${bars.sumOf { it.all }} chosen"
    Column(Modifier.semantics { contentDescription = spoken }.testTag("import chart")) {
        Canvas(Modifier.fillMaxWidth().height(64.dp)) {
            val slot = size.width / bars.size
            val width = (slot * 0.62f).coerceAtLeast(1f)
            val round = CornerRadius(width.coerceAtMost(3.dp.toPx()) / 2)
            for ((i, b) in bars.withIndex()) {
                if (b.all == 0) continue
                val x = i * slot + (slot - width) / 2
                val full = size.height * b.all / top
                drawRoundRect(quiet, Offset(x, size.height - full), Size(width, full), round)
                if (b.kept > 0) {
                    val part = size.height * b.kept / top
                    drawRoundRect(accent, Offset(x, size.height - part), Size(width, part), round)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = Space.xs), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(monthText(bars.first().month), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(monthText(bars.last().month), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
