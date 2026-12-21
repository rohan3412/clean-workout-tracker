package clean.app

import androidx.compose.foundation.layout.size
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import clean.app.ui.theme.LocalLook
import clean.app.ui.theme.SmallShape
import clean.core.PrKind
import clean.core.SetRange
import clean.core.Side
import clean.core.time.*
import clean.core.shortNumber
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlin.math.pow

/*
 * Round 23: the pieces the rarely visited pages share (Month, Week, Measurements, BMI, an exercise's PRs and History), so they read like the main tabs:
 * one hero, small-caps labels, accent for meaning only. Nothing here is stored; every figure is worked out from the log when it is drawn.
 */

/** [value] with the app's own signs ("+3", "−2", "0"): a minus is U+2212 everywhere, never a hyphen. [places] decimals at most, none trailing. */
fun signed(value: Double, places: Int = 0): String {
    val scale = 10.0.pow(places)
    val rounded = roundHalfUp(value * scale) / scale
    if (rounded == 0.0) return "0"
    return (if (rounded > 0) "+" else "−") + shortNumber(kotlin.math.abs(rounded))
}

/**
 * 2026-12-10 (audit D-17): a change with its unit, one style: U+2212 for a minus (never a hyphen), "+" for a plus, "same" when it rounds to nothing,
 * the unit after a no-break space ("+0.4 kg", "−2.5 kg"). [places] decimals at most. A page that wants a sentence for zero ("no change since") checks for "same".
 */
fun signed(value: Double, unit: String, places: Int = 2): String {
    val scale = 10.0.pow(places)
    val rounded = roundHalfUp(value * scale) / scale
    if (rounded == 0.0) return "same"
    return (if (rounded > 0) "+" else "−") + shortNumber(kotlin.math.abs(rounded)) + (if (unit.isEmpty()) "" else clean.core.NBSP + unit)
}

/** How far [now] is from [before], in percent ("+12 %", "−8 %"), or null when there is nothing to compare with. */
fun percentDelta(now: Double, before: Double): String? =
    if (before <= 0.0) null else signed((now - before) / before * 100.0).let { if (it == "0") clean.core.percentText(0) else it + clean.core.NARROW_NBSP + "%" }

/** A height as the profile's unit shows it: centimetres, or feet and inches for a profile in pounds ("5 ft 10 in"). Storage stays in centimetres. */
fun heightText(cm: Double, unit: String): String {
    if (unit != "lb") return "${shortNumber(cm)} cm"
    val inches = roundHalfUp(cm / 2.54)
    return "${inches / 12} ft ${inches % 12} in"
}

/** "‹ Month before" and "Month after ›": one component for the Week and Month pages. The way forward is off past today. */
@Composable
fun PeriodNav(before: String, after: String, afterEnabled: Boolean, onBefore: () -> Unit, onAfter: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = Space.s), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = onBefore) { Text("‹ $before") }
        TextButton(onClick = onAfter, enabled = afterEnabled) { Text("$after ›") }
    }
}

/** A small figure's change against what came before: the accent when it rose (the thing being aimed at), quiet grey when it fell or held. */
@Composable
fun DeltaChip(text: String, rose: Boolean, spoken: String? = null, modifier: Modifier = Modifier) {
    val color = if (rose) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val tint = if (rose) prTint(LocalLook.current.dark) else 0.10f
    Text(
        text, modifier.background(color.copy(alpha = tint), SmallShape).padding(horizontal = Space.s, vertical = Space.xxs)
            .then(if (spoken != null) Modifier.semantics { contentDescription = spoken } else Modifier),
        color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1,
    )
}

/** One of the three smaller figures under a page's hero: [delta] against what came before, when there is something to compare with. */
class HeroStat(val label: String, val value: String, val delta: String?, val rose: Boolean, val spoken: String? = null, val note: String? = null)

/** B3 (UX-2): a workouts change as a chip says it; under half a workout it is noise and not shown. */
fun workoutsDelta(diff: Double): String? = signed(diff).takeIf { it != "0" }

/** B3 (UX-2): a PR change, whole; none when it rounds to nothing. */
fun prsDelta(diff: Double): String? = signed(diff).takeIf { it != "0" }

/** B3 (UX-2): a chip with the words for what it is against: "+2 % vs usual". */
fun heroChipText(delta: String, versus: String) = "$delta vs $versus"

/** B3 (UX-2): the one caption under the hero's figures. */
fun heroCaption(versus: String) = "Change against $versus"

/**
 * The top of a Month or Week page: the volume large with its change against [versus] in the accent, then the workouts, time and PRs smaller beside each other.
 * The strings come counted up by the page (countUpOnce) and the deltas worked out from the log.
 */
@Composable
fun PeriodHero(volume: String, volumeDelta: String?, volumeRose: Boolean, versus: String, stats: List<HeroStat>, statVersus: String = "usual", caption: String = heroCaption(versus)) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s), verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Caption("Volume")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                Text(volume, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                if (volumeDelta != null && volumeDelta != clean.core.percentText(0)) DeltaChip("$volumeDelta vs $versus", volumeRose, spoken = "$volumeDelta against $versus")
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            for (s in stats) Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Caption(s.label)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                    Text(s.value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    if (s.note != null) Text(s.note, Modifier.padding(bottom = Space.xxs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                if (s.delta != null && s.delta != "0" && s.delta != clean.core.percentText(0)) DeltaChip(heroChipText(s.delta, statVersus), s.rose, spoken = s.spoken)
            }
        }
        Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * A muscle's sets as a bar. Against the weekly target (the soft band, [range]) it is amber under it, the accent within it and quiet over it, as the Week page
 * has always said; the thin tick is what is usual ([usual]). [scaleMax] is where the bar's end is, the same for every muscle on the page.
 */
@Composable
fun SetsBar(value: Double, scaleMax: Double, color: Color, modifier: Modifier = Modifier, usual: Double? = null, range: SetRange? = null) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val tick = MaterialTheme.colorScheme.onSurface
    val band = goalColor()
    Canvas(modifier.fillMaxWidth().height(16.dp).clearAndSetSemantics { }) {
        val top = 4.dp.toPx()
        val h = 8.dp.toPx()
        val r = CornerRadius(h / 2)
        fun x(v: Double) = (v / scaleMax).toFloat().coerceIn(0f, 1f) * size.width
        drawRoundRect(track, Offset(0f, top), Size(size.width, h), r)
        if (range != null) drawRect(band.copy(alpha = 0.28f), Offset(x(range.min.toDouble()), top), Size((x(range.max.toDouble()) - x(range.min.toDouble())).coerceAtLeast(2.dp.toPx()), h))
        if (value > 0) drawRoundRect(color, Offset(0f, top), Size(x(value).coerceAtLeast(h), h), r)
        if (usual != null && usual > 0) drawRoundRect(tick, Offset(x(usual) - 1.dp.toPx(), 1.dp.toPx()), Size(2.dp.toPx(), size.height - 2.dp.toPx()), CornerRadius(1.dp.toPx()))
    }
}

/**
 * A month's days as a small calendar, Monday first: a day trained is shaded by the time spent that day (the Calendar's own scale, [palette], faintest to
 * strongest), a rest day is the quiet fill. Days still to come are not drawn, and today sits on a disc, as on the Calendar. Tapping a day is [onDay];
 * the day says what it holds to a screen reader.
 */
@Composable
fun MonthGrid(month: YearMonth, seconds: Map<LocalDate, Long>, counts: Map<LocalDate, Int>, today: LocalDate, palette: List<Color>, onDay: (LocalDate) -> Unit) {
    val top = seconds.values.maxOrNull()?.takeIf { it > 0 } ?: 1L
    val empty = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val cells: List<LocalDate?> = List(month.atDay(1).dayOfWeek.isoDayNumber - 1) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }.filter { it <= today }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.xxs)) {
        Row {
            for (d in "MTWTFSS") Text(d.toString(), Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        for (week in cells.chunked(7)) Row(horizontalArrangement = Arrangement.spacedBy(Space.xxs)) {
            for (day in week) {
                if (day == null) { Spacer(Modifier.weight(1f)); continue }
                val s = seconds[day] ?: 0L
                val n = counts[day] ?: 0
                val fill = if (s <= 0L) empty else shade(palette, s.toDouble() / top)
                Box(
                    Modifier.weight(1f).height(32.dp).background(fill, SmallShape)
                        .clickable { onDay(day) }
                        .semantics(mergeDescendants = true) { contentDescription = "${prettyDay(day)}, " + (if (n == 0) "no workout" else plural(n, "workout")) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (day == today) Box(
                        Modifier.size(24.dp).background(MaterialTheme.colorScheme.onSurface, clean.app.ui.theme.PillShape).testTag("today"),
                        contentAlignment = Alignment.Center,
                    ) { Text(day.dayOfMonth.toString(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.surface) }
                    else Text(
                        day.dayOfMonth.toString(), style = MaterialTheme.typography.labelSmall,
                        color = if (s <= 0L) MaterialTheme.colorScheme.onSurfaceVariant else fill.readableOn(),
                    )
                }
            }
            repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** A PR of a Month or Week page: the exercise and its set, and a [PrChip] for each record it broke instead of the grey words. */
@Composable
fun PrChipRow(model: AppModel, row: PrRow, onClick: () -> Unit) {
    val unit = model.unitOf(row.exercise)
    val set = setValues(row.set, unit, model.effortRir)
    val kinds = PrKind.entries.filter { it in row.kinds }
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = Space.xs)
            .semantics(mergeDescendants = true) { contentDescription = "${row.exercise}, ${prettyDay(row.date)}, ${row.sideWord}set $set, ${kinds.joinToString(", ") { it.label }}" },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Column(Modifier.weight(1f)) {
            Text(row.exercise, fontWeight = FontWeight.Medium)
            Text("${prettyDay(row.date)}, ${row.sidePrefix}$set", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Space.xxs)) {
            for (k in kinds) PrChip(k.label)
        }
    }
}

/** One muscle's line on the Month and Week pages: its name (opens the muscle), a bar drawn by [bar] and the figure, with a quieter [sub] under it. */
@Composable
fun SetsRow(label: String, value: String, spoken: String, sub: String? = null, onPress: (() -> Unit)? = null, onClick: () -> Unit, bar: @Composable (Modifier) -> Unit) {
    Row(
        Modifier.fillMaxWidth().then(if (onPress != null) Modifier.onPressStart(onPress) else Modifier).clickable(onClick = onClick).padding(vertical = Space.xxs).semantics(mergeDescendants = true) { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.width(96.dp), maxLines = 1)
        bar(Modifier.weight(1f))
        Column(Modifier.width(64.dp).padding(start = Space.s), horizontalAlignment = Alignment.End) {
            Text(value)
            if (sub != null) Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

/**
 * The y range of a measurement's chart: the values with at least 5 % of their span of air above and below, and never narrower than 3 % of their middle
 * (at least 0.5), so a change of 0.4 kg on 82 kg is a small step and not a cliff. Rounded out to a tenth.
 */
fun paddedRange(values: List<Double>): ClosedFloatingPointRange<Double> {
    if (values.isEmpty()) return 0.0..1.0
    val low = values.min()
    val high = values.max()
    val mid = (low + high) / 2
    val span = maxOf((high - low) * 1.1, kotlin.math.abs(mid) * 0.03, 0.5)
    return (kotlin.math.floor((mid - span / 2) * 10) / 10)..(kotlin.math.ceil((mid + span / 2) * 10) / 10)
}

/** The role a measurement's line travels under from a card to its page, one per file: body weight keeps the key Home's and Profile's cards give it, every other file has its own, so a line can never travel to another measurement's card. */
fun measurementMorphKey(fileName: String): String = if (fileName == "weight.csv") "chart:weight" else "chart:m:$fileName"

/** A measurement entry's day in the short form with its time after it, grey ("3 Nov  08:00"). */
@Composable
fun entryDay(date: String, use24Hour: Boolean): androidx.compose.ui.text.AnnotatedString {
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    val parsed = parseDate(date) ?: return androidx.compose.ui.text.AnnotatedString(date)
    return androidx.compose.ui.text.buildAnnotatedString {
        append(prettyDay(parsed.toLocalDate()))
        withStyle(androidx.compose.ui.text.SpanStyle(color = dim)) { append("  " + parsed.format(LocalePattern(if (use24Hour) "HH:mm" else "h:mm a"))) }
    }
}

/** One record of an exercise as a tile: its figure large with the unit beside it, the set it came from, the day, and each side's own where it was done left and right. A hold peeks at the workout. */
@Composable
fun RecordTile(
    label: String, number: String, unit: String?, detail: String?, date: String, sides: String?, modifier: Modifier = Modifier,
    peek: (@Composable ColumnScope.() -> Unit)?, onClick: () -> Unit,
) {
    Tile(label, modifier, onClick = onClick, peekTag = "record peek", peek = peek) {
        TileNumber(number, unit)
        if (detail != null) TileLine(detail)
        TileLine(date)
        if (sides != null) TileLine(sides)
    }
}

/** How faint a ladder bar is that cannot bring a weight PR (the primary colour at this alpha). */
internal const val LADDER_DIM = 0.4f

/** One rung of the PRs tab's ladder: a weight, a bar of the most reps done at it (against the best of the ladder, [top]), the reps and the day. */
@Composable
fun LadderRow(weight: String, reps: Int, top: Int, date: String, toBeat: Int? = null, onClick: () -> Unit) {
    val dim = toBeat != null
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = Space.xs).semantics(mergeDescendants = true) { contentDescription = "$weight, ${plural(reps, "rep")}, $date" + (if (dim) ", a better weight has ${toBeat} reps" else "") },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(weight, Modifier.width(76.dp), maxLines = 1)
        val accent = MaterialTheme.colorScheme.primary
        val track = MaterialTheme.colorScheme.surfaceVariant
        // The bar is the reps done; where a better weight already has more, the gap up to its reps is the accent dimmed (reps that would not yet make a PR).
        Box(Modifier.weight(1f).height(6.dp).drawBehind {
            val r = CornerRadius(size.height / 2f)
            drawRoundRect(track, Offset.Zero, size, r)
            if (toBeat != null) drawRoundRect(accent.copy(alpha = LADDER_DIM), Offset.Zero, Size(size.width * (toBeat.toFloat() / top).coerceIn(0f, 1f), size.height), r)
            drawRoundRect(accent, Offset.Zero, Size(size.width * (reps.toFloat() / top).coerceIn(0f, 1f), size.height), r)
        })
        Text("$reps", Modifier.width(32.dp).padding(start = Space.s), textAlign = TextAlign.End, fontWeight = FontWeight.SemiBold)
        Text(date, Modifier.width(60.dp).padding(start = Space.s), textAlign = TextAlign.End, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}


// ---- Round 24: the PR timeline, the year's bars and ranked rows ----

/**
 * For each PR of one exercise (oldest first): how far each record kind it set rose over the previous record of that kind on the same side. [valueOf] is
 * the figure a set stands for under a kind (kg, reps or seconds); a kind with no earlier record, or no figure, has null (it was the first).
 */
fun prImprovements(rows: List<PrRow>, valueOf: (PrRow, PrKind) -> Double?): List<Map<PrKind, Double?>> =
    prDeltas(rows, valueOf).map { m -> m.mapValues { (_, d) -> d?.takeIf { it > 0.0 } } }

/** The change from the last record of each kind (null for the first of its kind); unlike [prImprovements] it can be zero or negative. */
private fun prDeltas(rows: List<PrRow>, valueOf: (PrRow, PrKind) -> Double?): List<Map<PrKind, Double?>> {
    val last = HashMap<Pair<PrKind, Side?>, Double>()
    return rows.map { row ->
        PrKind.entries.filter { it in row.kinds }.associateWith { kind ->
            val v = valueOf(row, kind)
            val key = kind to row.side
            val before = last[key]
            if (v != null) last[key] = v
            if (v != null && before != null) v - before else null
        }
    }
}

/**
 * B9 (UX-24): the second line of each PR on the history page. A rise reads as one ("1RM +3.4 kg"); a record that did not rise over the last of its kind
 * (a Weight record won by more reps than any heavier set, so the weight itself is lower) says what happened instead of "Weight -5 kg" under a gold PR;
 * the first of its kind says nothing, and a PR with nothing else to say reads "First record".
 */
fun prLines(rows: List<PrRow>, unit: String, valueOf: (PrRow, PrKind) -> Double?): List<String> =
    prDeltas(rows, valueOf).mapIndexed { i, m ->
        val parts = PrKind.entries.filter { it in rows[i].kinds }.mapNotNull { kind ->
            val d = m[kind] ?: return@mapNotNull null
            when {
                d > 0.0 -> gainText(kind, d, unit)
                kind == PrKind.WEIGHT -> "Weight: more reps than any heavier set"
                else -> kind.label + " (new best)"
            }
        }
        if (parts.isEmpty()) "First record" else parts.joinToString(", ")
    }

/** A PR's gain in words ("1RM +3.4 kg", "Reps +1", "Duration +5 s"), the app's own signs. Weights are kilograms given in [unit]. */
fun gainText(kind: PrKind, delta: Double, unit: String): String {
    val sign = if (delta < 0) "−" else "+"
    val size = kotlin.math.abs(delta)
    return kind.label + " " + sign + when (kind) {
        PrKind.REPS -> shortNumber(size) + if (size == 1.0) " rep" else " reps"
        PrKind.DURATION -> shortNumber(roundHalfUp(size * 10) / 10.0) + " s"
        else -> showEstimate(size, unit) + " " + unit
    }
}

/** The thin rail of a timeline: a line down the item's whole height, and, with [dot], a PR's dot where its first line is. [top] and [bottom] say whether the line goes on above and below. */
@Composable
fun TimelineRail(dot: Boolean, top: Boolean, bottom: Boolean, modifier: Modifier = Modifier) {
    val line = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val color = prColor()
    val page = MaterialTheme.colorScheme.background
    Canvas(modifier.width(24.dp).fillMaxHeight().clearAndSetSemantics { }) {
        val x = size.width / 2
        val y = if (dot) 20.dp.toPx() else size.height / 2
        val w = 2.dp.toPx()
        if (top) drawLine(line, Offset(x, 0f), Offset(x, y), w, StrokeCap.Butt)
        if (bottom) drawLine(line, Offset(x, y), Offset(x, size.height), w, StrokeCap.Butt)
        if (dot) {
            drawCircle(color, 6.dp.toPx(), Offset(x, y))
            drawCircle(page, 2.5.dp.toPx(), Offset(x, y))
        }
    }
}

/** A month's heading on the timeline, with the rail passing through it and the month's PR count at the right. */
@Composable
fun TimelineMonth(title: String, count: String, first: Boolean) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = Space.l), verticalAlignment = Alignment.CenterVertically) {
        TimelineRail(dot = false, top = !first, bottom = true)
        Row(Modifier.weight(1f).padding(start = Space.s, top = Space.l, bottom = Space.xs), verticalAlignment = Alignment.CenterVertically) {
            Caption(title, Modifier.weight(1f))
            Text(count, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * One PR on the timeline: the set and its day, a [PrChip] for each record it broke, what each rose by ([gains]) and the rail with its dot. A tap opens the workout; a hold peeks
 * at it ([peek]).
 */
@Composable
fun TimelineRow(set: String, day: String, kinds: List<String>, gains: String, spoken: String, last: Boolean, peek: (@Composable ColumnScope.() -> Unit)?, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = Space.l)) {
        TimelineRail(dot = true, top = true, bottom = !last)
        HoldPeekBox("workout peek", peek, Modifier.weight(1f)) {
            Column(
                Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = Space.s, top = Space.s, bottom = Space.m).semantics(mergeDescendants = true) { contentDescription = spoken },
                verticalArrangement = Arrangement.spacedBy(Space.xs),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(set, Modifier.weight(1f), maxLines = 1)
                    Text(day, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) { for (k in kinds) PrChip(k) }
                Text(gains, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * The year's volume, a bar for each month (January first) with its initial under it; the best month is the full accent and the others half of it. A bar opens that
 * month's page ([onMonth] is given 1 to 12); a month with no workout is a hairline and does nothing.
 */
@Composable
fun MonthBars(volumes: List<Double>, names: List<String>, onMonth: (Int) -> Unit) {
    val top = volumes.maxOrNull()?.takeIf { it > 0 } ?: 1.0
    val accent = MaterialTheme.colorScheme.primary
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
        for ((i, v) in volumes.withIndex()) {
            val has = v > 0
            Column(
                Modifier.weight(1f).then(if (has) Modifier.clickable { onMonth(i + 1) } else Modifier)
                    .semantics(mergeDescendants = true) { contentDescription = names[i] + if (has) ", ${shortNumber(roundHalfUp(v).toDouble())}" else ", no workout" },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xs),
            ) {
                Box(Modifier.height(96.dp).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                    Box(Modifier.fillMaxWidth().height((96.dp * (v / top).toFloat()).coerceAtLeast(2.dp)).background(if (v == top) accent else accent.copy(alpha = if (has) 0.5f else 0.2f), SmallShape))
                }
                Text(names[i].take(1), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** A ranked line: its place, a name with a [ThinBar] of [fraction] under it, and the figure at the right. The first place is the full accent, the rest quieter. */
@Composable
fun RankedRow(rank: Int, name: String, figure: String, fraction: Float, spoken: String, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = Space.xs).semantics(mergeDescendants = true) { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Text(rank.toString(), Modifier.width(20.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = if (rank == 1) accent else MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Text(name, fontWeight = if (rank == 1) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
            ThinBar(fraction, if (rank == 1) accent else accent.copy(alpha = 0.5f), 6.dp)
        }
        Text(figure, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

/** B3 (UX-20): the PRs figure on a hero: the whole count (the half a side counts is [prsSideNote]), never "3.5". */
fun prsFigure(count: Double): String = shortNumber(kotlin.math.floor(count))

/**
 * B3 (UX-7): a change since something, with the baseline written as what it is: "−0.9 kg vs a month ago (16 Nov)" or, when it is the entry before,
 * "−1.55 kg vs last weigh-in (14 Dec)". [moved] is null for no change. The date has its year when it is not this one. Home, the weight page, the
 * measurements and Profile all use it, so one weight is never two unexplained changes.
 */
fun weightChangeLine(moved: String?, base: LocalDate, today: LocalDate, previousEntry: Boolean, noun: String = "weigh-in"): String {
    val date = base.format(LocalePattern(if (base.year == today.year) "d MMM" else "d MMM yyyy"))
    return "${moved ?: "no change"} ${if (previousEntry) "vs last $noun" else "vs a month ago"} ($date)"
}

/** B3 (UX-30): the weight page's smoothed value; "Trend" is the slope's word no longer. */
fun smoothedWeightLine(figure: String, unit: String) = "Smoothed weight $figure $unit".trim()

/** B3 (UX-30): which line of the weight chart is which. */
const val WEIGHT_LEGEND = "Dashed: each weigh-in. Solid: the trend."

/** B3 (UX-28): the Body page's notice about exercises with no muscles, agreeing with its count. */
fun unsetExercisesLine(n: Int) =
    if (n == 1) "1 of your exercises is not in the library and its name gave no clue, so it is missing from the figure."
    else "$n of your exercises are not in the library and their names gave no clue, so they are missing from the figure."

/** B3 (UX-29): the ends and the middle of the Sides scale (the colours are unchanged). */
val SIDES_LEGEND = listOf("left stronger", "even", "right stronger")

/** B3 (UX-32): fewer than four readings are not a trend; two would draw a straight line. */
fun showsMeasurementSparkline(readings: Int) = readings >= 4

/** B3 (UX-27): what a muscle page says of a muscle with no sets, in place of fatigue and retained-strength rows that would read as broken. */
fun neverTrainedLine(label: String) = "You have not trained the ${label.lowercase()} yet."

/** B3 (UX-20): the small note beside the hero's PRs count when one side of a round counted a half; the count itself stays whole so it fits at 360 dp. */
fun prsSideNote(count: Double): String? = if (count - kotlin.math.floor(count) >= 0.5) "+ 1 side" else null

/** B3 (UX-21): what the letters on a set row mean, once per page that shows them (the workout page, the template editor). */
const val SET_LETTER_LEGEND = "W warm-up · F failure · D drop · a dot is a normal set"

/** B3 gaps (UX-21): the same legend for the pages that number their normal sets (the workout page, an exercise's History). */
const val SET_NUMBER_LEGEND = "W warm-up · F failure · D drop · a number is a normal set"

/** B3 gaps (UX-21): the legend a set page writes once, or null while none of its sets carries a letter to explain. */
fun setLegendFor(types: List<clean.core.SetType>): String? = if (types.any { it != clean.core.SetType.NORMAL }) SET_NUMBER_LEGEND else null

/** B3 (UX-35): the template editor counts every set and says how many are warm-ups: "5 sets (3 warm-up)". */
fun templateSetsText(sets: List<clean.core.SetType>): String {
    val warm = sets.count { it == clean.core.SetType.WARMUP }
    return plural(sets.size, "set") + if (warm > 0) " ($warm warm-up)" else ""
}

/** B3 (UX-35): the template's stats count only working sets, and say so. */
fun workingSetsText(n: Int) = plural(n, "working set")

/** B3 (UX-45): the heading over Explore's list of workouts, with how many there are. */
fun exploreHeading(n: Int) = plural(n, "workout")

/** B3 (UX-38): under the program rings: why a ring may be a dash, or how to read one. */
fun scoreHint(known: Boolean) = if (known) "Tap a ring for the reasons." else "A dash needs 4 weeks of workouts from this program."

/** B3 (UX-39): the empty Program PRs page says what to do, or where the switch is. */
fun programPrsEmptyLine(on: Boolean) =
    if (on) "No workout has been done from a template of your split or Program yet. Start one and its PRs appear here."
    else "Program PRs are off. Turn them on in Settings, Workout, Training."

/** B3 (UX-54): the main Settings line for Health Connect: a failed sync is said in three words (the message itself is inside the page), never cut mid-error. */
fun healthSummary(on: Boolean, last: String?): String {
    if (!on) return "Health Connect off"
    val text = last.orEmpty()
    return when {
        text.isEmpty() -> "Health Connect on"
        text.contains("fail", ignoreCase = true) -> "Health Connect: sync failed"
        else -> "Health Connect on, last sync $text"
    }
}

/** B3 (UX-56): the two backup buttons on Settings, Backup. */
const val BACK_UP_NOW = "Back up now"
const val SAVE_BACKUP_FILE = "Save a backup file"

/** B3 (UX-49): a month's push, pull and legs shares in order, with their percent signs; a dash for a month with no sets. */
fun splitMonthLine(parts: List<Int>?): String = parts?.joinToString(", ") { clean.core.percentText(it) } ?: "–"

/** B3 (UX-51): Profile's "Your 2026" line with what is in it. */
fun yearLineText(year: Int, workouts: Int) = "Your $year, ${plural(workouts, "workout")}"
