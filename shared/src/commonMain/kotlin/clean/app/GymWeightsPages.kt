package clean.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import clean.core.Gear
import clean.core.LADDER_MAX_STEPS
import clean.core.encodeLadder
import clean.core.encodeWeightList
import clean.core.gymPreview
import clean.core.ladderSteps
import clean.core.parseGymWeights
import clean.core.parseWeightList
import clean.core.shortNumber
import clean.core.warmupSets

/**
 * B12 (MF-2): "Weights at your gym". The dumbbells that exist (numbers and ranges: `2.5-20:2.5, 22.5, 25`), the step of a machine's pin stack, and whether
 * a barbell's suggested weights follow the bar and plates. One set for all gyms and exercises of the unit: gyms are only a tag on a workout, so a set per gym is not kept.
 * Nothing set changes nothing. Suggestions (auto-fill, "Try", warm-ups) and the pad's steps use it; weights already logged are never changed.
 */
@Composable
fun GymWeightsSheet(model: AppModel, unit: String, onDismiss: () -> Unit) {
    val stored by model.options.collectAsState()
    var dumbbells by remember { mutableStateOf(stored["gym.db.$unit"]?.replace(",", ", ").orEmpty()) }
    var stack by remember { mutableStateOf(stored["gym.stack.$unit"].orEmpty()) }
    var bar by remember { mutableStateOf(stored["gym.bar.$unit"] == "on") }
    val weights = parseWeightList(dumbbells)
    val pin = parseNumber(stack)?.takeIf { it > 0 }
    val now = parseGymWeights(encodeWeightList(weights), pin?.let { shortNumber(it) }, bar, model.plateKit(unit))
    val sampleDb = weights.takeIf { it.size > 1 }?.let { (it.first() + it[1]) / 2 + (it[1] - it.first()) / 8 } ?: 31.25
    Sheet(onDismiss, "Weights at your gym") {
        Text(
            "Where Clean suggests a weight, it goes to one you can load. Weights you logged are never changed. Leave a box empty to keep things as they are.",
            Modifier.padding(horizontal = Space.xl), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Caption("Dumbbells ($unit)", Modifier.padding(start = Space.xl, end = Space.xl, top = Space.m))
        CleanTextField(
            dumbbells, { dumbbells = it }, Modifier.fillMaxWidth().padding(horizontal = Space.xl).testTag("gym dumbbells"), placeholder = { Text("2.5-20:2.5, 22.5, 25, 30") },
            supportingText = { Text(if (weights.isEmpty()) "Every weight you have, or a range as from-to:step." else "${weights.size} weights, ${shortNumber(weights.first())} to ${shortNumber(weights.last())}.") },
        )
        Caption("Machine pin stack, one step ($unit)", Modifier.padding(start = Space.xl, end = Space.xl, top = Space.s))
        CleanTextField(
            stack, { stack = it }, Modifier.fillMaxWidth().padding(horizontal = Space.xl).testTag("gym stack"), placeholder = { Text(if (unit == "lb") "10" else "5") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        Caption("Barbells", Modifier.padding(start = Space.xl, end = Space.xl, top = Space.s))
        Column(Modifier.padding(horizontal = Space.xl)) { Choice(listOf(false, true), bar, { if (it) "Follow my bar and plates" else "Any weight" }) { bar = it } }
        if (!now.isNone) {
            val lines = buildList {
                if (weights.isNotEmpty()) add(gymPreview(sampleDb, Gear.DUMBBELL, now))
                if (pin != null) add(gymPreview(pin * 3 + pin / 2.5, Gear.MACHINE, now))
                if (bar) add(gymPreview(61.0, Gear.BARBELL, now))
            }
            for (line in lines) Text(line, Modifier.padding(horizontal = Space.xl, vertical = Space.xxs).testTag("gym preview"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = Space.xl, vertical = Space.s), horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = {
                model.setOption("gym.db.$unit", null); model.setOption("gym.stack.$unit", null); model.setOption("gym.bar.$unit", null); onDismiss()
            }) { Text("Clear") }
            MainButton("Save", {
                model.setOption("gym.db.$unit", encodeWeightList(weights))
                model.setOption("gym.stack.$unit", pin?.let { shortNumber(it) })
                model.setOption("gym.bar.$unit", if (bar) "on" else null)
                onDismiss()
            }, Modifier.weight(1f))
        }
    }
}

/**
 * B12 (MF-5): the warm-up ladder, editable. Each step is a percent of the working weight and its reps; saved, it is offered as "Mine" in the warm-up
 * dialog and leads there. "Reset to default" puts back the built-in 40 / 60 / 80 %. The line under it shows the ladder on a 100 working weight.
 */
@Composable
fun WarmupLadderSheet(model: AppModel, unit: String, onDismiss: () -> Unit) {
    val stored by model.options.collectAsState()
    val rows = remember { mutableStateListOf<Pair<String, String>>().apply { addAll(ladderSteps(stored["warmup.ladder"]).map { (p, r) -> p.toString() to r.toString() }) } }
    val steps = rows.mapNotNull { (p, r) -> p.toIntOrNull()?.takeIf { it in 1..99 }?.let { pc -> r.toIntOrNull()?.takeIf { it in 1..50 }?.let { pc to it } } }
    val valid = steps.size == rows.size && rows.isNotEmpty()
    Sheet(onDismiss, "Warm-up ladder") {
        Text(
            "Each step is a share of the working weight, with its reps, lightest first. The warm-up button in a workout offers it as “Mine”.",
            Modifier.padding(horizontal = Space.xl), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        rows.forEachIndexed { i, (pct, reps) ->
            Row(Modifier.fillMaxWidth().padding(horizontal = Space.xl, vertical = Space.xxs), horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically) {
                CleanTextField(
                    pct, { rows[i] = it.filter(Char::isDigit).take(2) to reps }, Modifier.weight(1f).testTag("ladder percent $i"), label = { Text("Percent") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), keyboardActions = clearFocusOnDone(),
                )
                CleanTextField(
                    reps, { rows[i] = pct to it.filter(Char::isDigit).take(2) }, Modifier.weight(1f).testTag("ladder reps $i"), label = { Text("Reps") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), keyboardActions = clearFocusOnDone(),
                )
                IconButton(onClick = { rows.removeAt(i) }, enabled = rows.size > 1) { Icon(CleanIcons.Delete, "Remove step ${i + 1}") }
            }
        }
        if (rows.size < LADDER_MAX_STEPS) TextButton(onClick = { rows += (rows.lastOrNull()?.first?.toIntOrNull()?.let { (it + 10).coerceAtMost(99) } ?: 50).toString() to "3" }, Modifier.padding(horizontal = Space.m)) { Text("Add step") }
        val preview = if (valid) warmupSets(100.0, if (unit == "lb") 5.0 else 2.5, steps.sortedBy { it.first }.map { it.first / 100.0 to it.second }) else emptyList()
        Text(
            if (valid) "On a 100 $unit working weight: " + preview.joinToString(", ") { "${shortNumber(it.weight)} × ${it.reps}" } else "Percent 1 to 99, reps 1 to 50.",
            Modifier.padding(horizontal = Space.xl, vertical = Space.xxs).testTag("ladder preview"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = Space.xl, vertical = Space.s), horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = {
                model.setOption("warmup.ladder", null)
                rows.clear(); rows.addAll(ladderSteps(null).map { (p, r) -> p.toString() to r.toString() })
            }) { Text("Reset to default") }
            MainButton("Save", { model.setOption("warmup.ladder", encodeLadder(steps)); onDismiss() }, Modifier.weight(1f), enabled = valid)
        }
    }
}
