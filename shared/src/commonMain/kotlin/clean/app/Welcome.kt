package clean.app

import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import clean.app.data.Profile
import clean.app.platform.LocalPlatform
import clean.app.ui.theme.cardShape
import clean.app.ui.theme.SmallShape
import androidx.compose.ui.platform.testTag
import clean.core.AutoBackupFrequency
import androidx.compose.foundation.layout.width
import clean.core.Muscle
import clean.core.cmToInches
import clean.core.feetAndInches
import clean.core.inchesToCm
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Nine steps, one to a page (Round 43, the decisions page's full intro). Name, units, height and weight write an answer, then the body figure (asked, never assumed),
 * the days a week, a starter routine, the history, and a last page for the few things that need a permission.
 */
private const val NAME = 0
private const val UNITS = 1
private const val HEIGHT = 2
private const val WEIGHT = 3
private const val FIGURE = 4
private const val DAYS = 5
private const val ROUTINE = 6
private const val HISTORY = 7
private const val READY = 8
private const val STEPS = 9
private const val LAST = READY

/** Where a ruler starts when nothing is known: 170 cm (67 inches), 70 kg (155 lb). */
private const val START_CM = 170.0
private const val START_INCHES = 67

private fun heightRuler(unit: String) =
    if (unit == "lb") RulerSpec(48, 96, 1, 12, { "${it / 12}′" }, "Height", { v -> feetAndInches(v.roundToInt()).let { (feet, inches) -> "$feet feet $inches inches" } }, "1 inch")
    else RulerSpec(100, 230, 1, 10, { it.toString() }, "Height", { "${it.roundToInt()} centimetres" }, "1 centimetre")

/**
 * The welcome (rules in docs/design.md): one step to a page, shown once to a profile that has no data
 * (`AppModel.welcoming`). An answer is written, through the function that already writes that thing, when its page is left
 * with Next; a page passed with Skip or Back writes nothing. Skip at the top ends all of it and keeps what was written.
 */
@Composable
fun WelcomeScreen(model: AppModel) {
    val profile by model.profile.collectAsState()
    val first = profile ?: return
    val motion = LocalMotion.current
    val scope = rememberCoroutineScope()
    // A profile named when it was made (Switch profile) is not asked its name again.
    val firstStep = remember(first.id) { if (model.namedAtCreation(first.id)) NAME + 1 else NAME }
    var step by rememberSaveable { mutableIntStateOf(firstStep) }
    var name by rememberSaveable { mutableStateOf(first.name) }
    var unit by rememberSaveable { mutableStateOf(first.unit) }
    // Height in centimetres, and weight in [unit]; null until the ruler has been moved, which is how a page passed unanswered is told.
    var height by rememberSaveable { mutableStateOf(first.heightCm) }
    var weight by rememberSaveable { mutableStateOf<Double?>(null) }
    var weighed by rememberSaveable { mutableStateOf(false) }
    // The body figure: "male" or "female", null until one is picked (nothing is assumed).
    var figure by rememberSaveable { mutableStateOf<String?>(null) }
    var days by rememberSaveable { mutableIntStateOf(3) }
    var target by rememberSaveable { mutableStateOf<Int?>(null) }
    // The starter routine picked (a key of STARTER_PACKS) and the one already added, so going back and forward again adds nothing twice.
    var routine by rememberSaveable { mutableStateOf<String?>(null) }
    var routineAdded by rememberSaveable { mutableStateOf<String?>(null) }
    var imported by rememberSaveable { mutableStateOf(false) }
    // The profile as written so far, so that two answers in a row never write over each other.
    var saved by remember { mutableStateOf(first) }

    fun update(change: (Profile) -> Profile) { saved = change(saved); model.update(saved) }
    fun write(page: Int) {
        when (page) {
            NAME -> name.trim().takeIf { it.isNotEmpty() && it != saved.name }?.let { n -> update { it.copy(name = n) } }
            UNITS -> if (unit != saved.unit) update { it.copy(unit = unit) }
            HEIGHT -> height?.takeIf { it != saved.heightCm }?.let { cm -> update { it.copy(heightCm = cm) } }
            // Logged once: going back and changing it afterwards is done on the weight page.
            WEIGHT -> weight?.takeIf { !weighed }?.let { w -> weighed = true; scope.launch { model.addMeasurement("weight.csv", toKg(w, unit)) } }
            FIGURE -> figure?.let { model.setFigure(it) }
            DAYS -> { model.setWeeklyTarget(days); target = days }
            ROUTINE -> routine?.takeIf { it != routineAdded }?.let { key ->
                // Said on the next page, under its heading, not by the app's notice (which landed over that heading).
                clean.core.STARTER_PACKS.firstOrNull { it.key == key }?.let { model.addStarterPack(it, announce = false); routineAdded = key }
            }
        }
    }
    // Ends the welcome on Home. History brought in during it keeps the imported weeks at the user's own pace, and the weekly target answered applies from this week.
    fun finish() = model.finishWelcome(if (imported) target else null)
    fun next() {
        write(step)
        if (step == LAST) finish() else step++
    }
    // History brought in does not end the welcome: the last page is still to come (the permissions are asked there).
    val history = rememberHistoryIn(model) { imported = true; step = READY }
    // A history file handed over by another app while the welcome is up is read here, as one picked on its history page.
    androidx.compose.runtime.LaunchedEffect(model.sharedImport) { model.sharedImport?.let { model.sharedImport = null; history.importFrom(it) } }

    BackHandler(enabled = step > firstStep) { step-- }
    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding().padding(horizontal = Space.l)) {
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
            val quiet = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
            if (step > firstStep) TextButton({ step-- }, Modifier.align(Alignment.CenterStart).minTouch(), colors = quiet) { Text("Back") }
            Row(Modifier.clearAndSetSemantics { contentDescription = "Step ${step + 1} of $STEPS" }, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                repeat(STEPS) { i ->
                    Box(Modifier.size(width = 16.dp, height = 4.dp).background(if (i <= step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), SmallShape))
                }
            }
            TextButton({ finish() }, Modifier.align(Alignment.CenterEnd).minTouch(), colors = quiet) { Text("Skip") }
        }
        AnimatedContent(
            step, Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = {
                Motion.blinkIn(motion) togetherWith Motion.blinkOut(motion)
            },
            label = "question",
        ) { page ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Space.l)) {
                when (page) {
                    0 -> Question("What should we call you?", "The name of your profile. You can change it any time in Settings.") {
                        CleanTextField(
                            name, { name = it }, singleLine = true, label = { Text("Name") }, modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { next() }),
                        )
                        // Coming from another phone: the backup holds the profile and its answers, so a restore skips the rest (the app restarts into it).
                        Text("Moving from another phone?", Modifier.padding(top = Space.s), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        QuietButton("Restore a backup", { history.pickRestore() }, Modifier.fillMaxWidth())
                    }
                    1 -> Question("Kilograms or pounds?", "Weights are shown in this unit. You can switch any time.") {
                        Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                            for (choice in listOf("kg", "lb")) BigChoice(choice, unit == choice, Modifier.weight(1f)) {
                                if (unit != choice) {
                                    unit = choice
                                    // A weight picked in the other unit means nothing now.
                                    if (!weighed) weight = null
                                }
                            }
                        }
                    }
                    2 -> Question("How tall are you?", "Used for BMI only.") {
                        val inches = unit == "lb"
                        val shown = height?.let { if (inches) cmToInches(it).toDouble() else it.roundToInt().toDouble() } ?: (if (inches) START_INCHES.toDouble() else START_CM)
                        val text = if (inches) feetAndInches(shown.roundToInt()).let { (feet, inch) -> "$feet′ $inch″" } else "${shown.roundToInt()} cm"
                        Reading(text, height != null)
                        Ruler(shown, { v -> height = if (inches) inchesToCm(v.roundToInt()) else v.roundToInt().toDouble() }, heightRuler(unit))
                        QuietButton("I'd rather not say", { height = first.heightCm; step++ }, Modifier.fillMaxWidth())
                    }
                    3 -> Question("What do you weigh?", "Bodyweight exercises and the weight chart use it.") {
                        val shown = weight ?: if (unit == "lb") 155.0 else 70.0
                        Reading("${weightText(shown)} $unit", weight != null)
                        Ruler(shown, { weight = it }, weightRuler(unit))
                        QuietButton("Skip this", { weight = null; step++ }, Modifier.fillMaxWidth())
                    }
                    FIGURE -> Question("Which body figure?", "Drawn on the muscle map. You can change it any time in Settings, Look.") {
                        for (choice in listOf("male", "female")) FigureChoice(choice, figure == choice, Modifier.fillMaxWidth().testTag("figure $choice")) { figure = if (figure == choice) null else choice }
                        QuietButton("Not now", { figure = null; step++ }, Modifier.fillMaxWidth())
                    }
                    DAYS -> Question("How many days a week do you want to train?", "Your week ring and streak count against it.") {
                        for (row in listOf(1..4, 5..7)) Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                            for (d in row) BigChoice("$d", days == d, Modifier.weight(1f)) { days = d }
                            repeat(4 - row.count()) { Spacer(Modifier.weight(1f)) }
                        }
                        Text("${plural(days, "day")} a week", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    ROUTINE -> Question("Start from a routine?", "Three common splits. They become ordinary templates you can rename, change or delete.") {
                        for (pack in clean.core.STARTER_PACKS) BigChoice(pack.name, routine == pack.key, Modifier.fillMaxWidth().testTag("pack ${pack.key}"), line = pack.blurb) {
                            routine = if (routine == pack.key) null else pack.key
                        }
                        QuietButton("I'll make my own", { routine = null; step++ }, Modifier.fillMaxWidth())
                    }
                    // Where you train (places) is asked here, before the history, once places are built.
                    HISTORY -> Question(
                        "Bring your history?", "Workouts from another app, or a backup made by Clean.",
                        note = routineAdded?.let { key -> clean.core.STARTER_PACKS.firstOrNull { it.key == key }?.let { "Added ${it.name} to your templates." } },
                    ) {
                        QuietButton("Import from another app", { history.pickImport() }, Modifier.fillMaxWidth())
                        QuietButton("Restore a Clean backup", { history.pickRestore() }, Modifier.fillMaxWidth())
                        QuietButton("Start fresh", { step++ }, Modifier.fillMaxWidth())
                    }
                    else -> Question("Ready when you are", "All of these are optional. Each one asks only when you switch it on.") {
                        ReadyOptions(model)
                        Text("You can change any of them later in Settings.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        // What the app has to say (a permission refused, an import that failed) sits here in the flow, over the button: never over a page's heading.
        NoticeToast(model, Modifier.fillMaxWidth().testTag("welcome notice"))
        MainButton(if (step == LAST) "Start training" else "Next", { next() }, Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = Space.s))
    }
}

/** A question's big title, one short line of why ([note], what the page before did, under it), and its control. */
@Composable
private fun Question(title: String, why: String, note: String? = null, control: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(top = Space.l), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Text(title, Modifier.semantics { heading() }.testTag("welcome heading"), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text(why, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (note != null) Text(note, Modifier.testTag("welcome note"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
    }
    Column(Modifier.padding(top = Space.s), verticalArrangement = Arrangement.spacedBy(Space.l), content = control)
}

/** The value a ruler shows as a big number, muted until the ruler has been moved (until then it answers nothing). */
@Composable
private fun ColumnScope.Reading(text: String, answered: Boolean) {
    Text(
        text, Modifier.align(Alignment.CenterHorizontally), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold,
        color = if (answered) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** One of a few big choices, exclusive: outlined, and in the accent when chosen. A [line] under the name says what it is. */
@Composable
private fun BigChoice(text: String, selected: Boolean, modifier: Modifier, line: String? = null, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier.heightIn(min = 72.dp).clip(cardShape())
            .background(if (selected) accent.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceContainer, cardShape())
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant, cardShape())
            .selectable(selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.padding(horizontal = Space.l, vertical = Space.m), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = if (selected) accent else MaterialTheme.colorScheme.onSurface)
            if (line != null) Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** One body figure to pick: the figure itself, a few muscles lit in the accent, and its name; outlined, and in the accent when chosen. */
@Composable
private fun FigureChoice(choice: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier.clip(cardShape())
            .background(if (selected) accent.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceContainer, cardShape())
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant, cardShape())
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(Space.l),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        val lit = mapOf(Muscle.CHEST to accent, Muscle.SHOULDERS to accent, Muscle.BICEPS to accent, Muscle.QUADS to accent)
        androidx.compose.runtime.CompositionLocalProvider(LocalFemaleFigure provides (choice == "female")) {
            Box(Modifier.width(220.dp)) { BodyFigure(lit, interactive = false, description = "${choice.replaceFirstChar { it.uppercase() }} body figure") }
        }
        Text(choice.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = if (selected) accent else MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * The last page's three switches: the rest alert outside the app, the automatic backup and today's steps from Health Connect. Each one asks Android for
 * what it needs only when it is switched on, and stays off if that is refused; the same keys and calls as Settings use, so nothing here is its own.
 */
@Composable
private fun ReadyOptions(model: AppModel) {
    val platform = LocalPlatform.current
    val options by model.options.collectAsState()
    val alerts = model.flag("rest.background", false)
    val steps = model.flag("health.steps", false)
    val folder = options[AutoBackupKeys.FOLDER].orEmpty()
    val backingUp = folder.isNotEmpty() && AutoBackupFrequency.of(options[AutoBackupKeys.FREQ]) != null
    val askAlerts = platform.rememberNotificationPermissionRequest { granted ->
        if (granted) model.setOption("rest.background", "on")
        model.notificationsAnswered(granted, "Notifications are not allowed, so nothing will alert you in the background")
    }
    val askSteps = platform.rememberHealthPermissionRequest(true) { granted ->
        if (granted) model.setOption("health.steps", "on") else model.message = "Health Connect did not allow it, so Home shows no steps"
    }
    val pickFolder = platform.rememberFolderPicker { picked ->
        if (picked != null) {
            model.setOption(AutoBackupKeys.FOLDER, picked)
            model.setOption(AutoBackupKeys.ERROR, null)
            model.setOption(AutoBackupKeys.FREQ, AutoBackupFrequency.WEEKLY.key)
            platform.scheduleAutoBackup(AutoBackupFrequency.WEEKLY)
        }
    }
    Column(Modifier.fillMaxWidth().clip(cardShape()).background(MaterialTheme.colorScheme.surfaceContainer, cardShape())) {
        SettingsSwitch(
            "Rest timer alerts", alerts,
            { on -> if (!on) model.setOption("rest.background", "off") else if (!platform.notificationsPermitted) askAlerts() else model.setOption("rest.background", "on") },
            Modifier.testTag("ready alerts"), summary = "Rings when a rest ends, even if the screen is off.",
        )
        SettingsSwitch(
            "Automatic backup", backingUp,
            { on ->
                if (on) pickFolder() else {
                    model.setOption(AutoBackupKeys.FREQ, null)
                    platform.scheduleAutoBackup(null)
                }
            },
            Modifier.testTag("ready backup"), summary = "Pick a folder; Clean saves a copy every week.",
        )
        if (platform.healthAvailable()) SettingsSwitch(
            "Steps from Health Connect", steps,
            { on -> if (on) askSteps() else model.setOption("health.steps", "off") },
            Modifier.testTag("ready steps"), summary = "Shown on Home. Off unless you turn it on.",
        )
    }
}
