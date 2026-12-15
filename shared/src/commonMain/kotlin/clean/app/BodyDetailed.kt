package clean.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import clean.app.ui.theme.CleanColors
import clean.core.Head
import clean.core.Muscle
import clean.core.RangeState
import clean.core.STRENGTH_FLOOR
import clean.core.SetRange
import clean.core.Side
import clean.core.SideCredit
import clean.core.detailedParts
import clean.core.fatigueWord
import clean.core.percentText
import clean.core.phrase
import clean.core.shortNumber
import clean.core.shortfall
import clean.core.spoken
import clean.core.time.*
import clean.core.weeklySetState
import kotlinx.datetime.LocalDateTime

/*
 * The Body page's Detailed view (Simple / Detailed, kept as kv `ui.bodyDetail`): every group is shown by its parts. A group with parts
 * is a small heading (its name and its total) over one row per part, in the style of an opened row's heads; a group with a single part
 * is one row, as on the Simple page. The figure draws every part at once.
 *
 * A part that has no outline of its own on the figure (see [SHAPED]) is not lost: the group's own outline wears the mean of the colours
 * of the group's parts that have none, until the figure is redrawn with all of them.
 */

/** One group in the Detailed list: a heading over [parts], or, with no parts, a single row of its own. */
internal class DetailBlock(
    val group: Muscle,
    /** The heading's value, or the single row's. */
    val value: String,
    val parts: List<HeadLine> = emptyList(),
    val fraction: Float = 0f,
    val colour: Color = Color.Transparent,
    val bars: SideBars? = null,
    val note: String? = null,
    val spoken: String? = null,
    val mark: RangeState? = null,
)

/** What the Detailed page draws and lists in one view; the figure's maps hold only what has a colour, the rest is the neutral of an untrained muscle. */
internal class DetailView(
    val blocks: List<DetailBlock>,
    val colours: Map<Muscle, Color>,
    val limbs: Map<Pair<Muscle, Side>, Color>,
    val headColours: Map<Head, Color>,
    val headLimbs: Map<Pair<Head, Side>, Color>,
    val headTip: (Head) -> String,
    val headSideTip: ((Head, Side) -> String)? = null,
)

/** What a view of the Detailed page is worked out from; everything the Simple page already collects, plus the per-head levels. */
internal class DetailInput(
    val palette: List<Color>,
    val meaning: CleanColors,
    val sets: Map<Muscle, Double>,
    val heads: AppModel.HeadFigures,
    val sides: AppModel.SideFigures,
    val figures: AppModel.MuscleFigures?,
    val levels: AppModel.HeadLevels?,
    val ranges: Map<Muscle, SetRange?>,
    val days: Long,
)

/** The parts that have an outline of their own on the figure; the others are drawn as their group's outline. */
internal val SHAPED: Set<Head> by lazy { (BODY_FRONT + BODY_BACK + BODY_FRONT_FEMALE + BODY_BACK_FEMALE).mapNotNull { it.head }.toSet() }

internal fun detailView(view: String, i: DetailInput): DetailView = when (view) {
    "Fatigue" -> fatigueView(i)
    "Strength" -> strengthView(i)
    "Sides" -> sidesView(i)
    else -> balanceView(i)
}

private fun mean(colours: List<Color>): Color {
    val n = colours.size.toFloat()
    return Color(colours.sumOf { it.red.toDouble() }.toFloat() / n, colours.sumOf { it.green.toDouble() }.toFloat() / n, colours.sumOf { it.blue.toDouble() }.toFloat() / n, colours.sumOf { it.alpha.toDouble() }.toFloat() / n)
}

/**
 * The colour a group's own outline wears: the mean of its parts that have no outline of their own (all of them when each has one),
 * or [own] when no part has data at all (work that named no part), else none.
 */
private fun base(group: Muscle, own: Color?, colourOf: (Head) -> Color?): Color? {
    val parts = detailedParts(group)
    val covering = parts.filter { it !in SHAPED }.ifEmpty { parts }
    covering.mapNotNull(colourOf).takeIf { it.isNotEmpty() }?.let { return mean(it) }
    return if (parts.none { colourOf(it) != null }) own else null
}

/** The figure's side of a [DetailView]: group outlines (wearing their parts' colours where a part has none), limbs and parts. */
private fun figureOf(
    blocks: List<DetailBlock>,
    group: (Muscle) -> Color?, groupSide: ((Muscle, Side) -> Color?)?,
    part: (Head) -> Color?, partSide: ((Head, Side) -> Color?)?,
    headTip: (Head) -> String, headSideTip: ((Head, Side) -> String)? = null,
): DetailView {
    val colours = HashMap<Muscle, Color>()
    val limbs = HashMap<Pair<Muscle, Side>, Color>()
    val headColours = HashMap<Head, Color>()
    val headLimbs = HashMap<Pair<Head, Side>, Color>()
    for (m in Muscle.entries) {
        val parts = detailedParts(m)
        if (parts.isEmpty()) {
            group(m)?.let { colours[m] = it }
            if (groupSide != null) for (s in Side.entries) groupSide(m, s)?.let { limbs[m to s] = it }
        } else {
            base(m, group(m)) { part(it) }?.let { colours[m] = it }
            if (groupSide != null && partSide != null) for (s in Side.entries) base(m, groupSide(m, s)) { partSide(it, s) }?.let { limbs[m to s] = it }
            for (h in parts) {
                part(h)?.let { headColours[h] = it }
                if (partSide != null) for (s in Side.entries) partSide(h, s)?.let { headLimbs[h to s] = it }
            }
        }
    }
    return DetailView(blocks, colours, limbs, headColours, headLimbs, headTip, headSideTip)
}

private fun setsOf(v: Double) = setsText(shortNumber(roundHalfUp(v * 10) / 10.0))

private fun balanceView(i: DetailInput): DetailView {
    val hs = i.heads.sets
    // One scale for the whole page: the most any part (or a group with no parts) has, so a colour means the same thing everywhere on the figure.
    val top = Muscle.entries.maxOfOrNull { g -> detailedParts(g).let { p -> if (p.isEmpty()) i.sets[g] ?: 0.0 else p.maxOf { hs[it] ?: 0.0 } } } ?: 0.0
    fun colourOf(v: Double): Color? = if (v > 0 && top > 0) shade(i.palette, v / top) else null
    fun fraction(v: Double) = if (top > 0) (v / top).coerceIn(0.0, 1.0).toFloat() else 0f
    val blocks = Muscle.entries.sortedByDescending { i.sets[it] ?: 0.0 }.map { g ->
        val v = i.sets[g] ?: 0.0
        val text = if (v > 0) setsOf(v) else "not trained"
        val parts = detailedParts(g)
        if (parts.isEmpty()) DetailBlock(g, text, fraction = fraction(v), colour = colourOf(v) ?: i.palette.first(), mark = if (i.days == 7L) i.ranges[g]?.let { weeklySetState(v, it) } else null)
        else {
            val lines = parts.sortedByDescending { hs[it] ?: 0.0 }.map { h ->
                val x = hs[h] ?: 0.0
                HeadLine(h, x, fraction(x), colourOf(x) ?: Color.Transparent, text = if (x > 0) setsOf(x) else "not trained")
            }
            val other = i.heads.other[g] ?: 0.0
            DetailBlock(g, text, lines + if (other > 0) listOf(HeadLine(null, other, fraction(other), Color.Transparent)) else emptyList())
        }
    }
    return figureOf(blocks, { colourOf(i.sets[it] ?: 0.0) }, null, { colourOf(hs[it] ?: 0.0) }, null, { h -> hs[h]?.let { setsOf(it) } ?: "not trained" })
}

private fun fatigueView(i: DetailInput): DetailView {
    val levels = i.figures?.fatigue ?: emptyMap()
    val bySide = i.figures?.fatigueSides ?: emptyMap()
    val hl = i.levels?.fatigue ?: emptyMap()
    val hSides = i.levels?.fatigueSides ?: emptyMap()
    fun colour(v: Double) = fatigueColour(v, i.meaning)
    fun levelOf(m: Muscle, side: Side) = bySide[m]?.of(side) ?: levels[m] ?: 0.0
    fun headLevel(h: Head) = hl[h] ?: 0.0
    fun headSide(h: Head, side: Side) = hSides[h]?.of(side) ?: headLevel(h)
    val worst = { m: Muscle -> maxOf(levels[m] ?: 0.0, levelOf(m, Side.LEFT), levelOf(m, Side.RIGHT)) }
    val partWorst = { h: Head -> maxOf(headLevel(h), headSide(h, Side.LEFT), headSide(h, Side.RIGHT)) }
    val blocks = Muscle.entries.filter { worst(it) >= 0.05 }.sortedByDescending(worst).map { g ->
        val v = levels[g] ?: 0.0
        val parts = detailedParts(g)
        if (parts.isEmpty()) {
            val l = fatigueWord(levelOf(g, Side.LEFT))
            val r = fatigueWord(levelOf(g, Side.RIGHT))
            DetailBlock(
                g, fatigueWord(v), fraction = v.toFloat(), colour = colour(v), note = if (l != r) "L $l · R $r" else null,
                spoken = if (l != r) "${g.label}, ${fatigueWord(v)}, left $l, right $r" else null,
            )
        } else DetailBlock(g, fatigueWord(v), parts.sortedByDescending(partWorst).map { h ->
            val x = headLevel(h)
            val l = fatigueWord(headSide(h, Side.LEFT))
            val r = fatigueWord(headSide(h, Side.RIGHT))
            HeadLine(h, 0.0, x.toFloat(), colour(x), text = fatigueWord(x), note = if (l != r) "L $l · R $r" else null, spoken = if (l != r) "${h.label}, ${fatigueWord(x)}, left $l, right $r" else null)
        })
    }
    return figureOf(
        blocks, { colour(levels[it] ?: 0.0) }, { m, s -> colour(levelOf(m, s)) }, { colour(headLevel(it)) }, { h, s -> colour(headSide(h, s)) },
        { h -> fatigueWord(headLevel(h)) }, { h, s -> fatigueWord(headSide(h, s)) },
    )
}

private fun strengthView(i: DetailInput): DetailView {
    val strength = i.figures?.strength ?: emptyMap()
    val bySide = i.figures?.strengthSides ?: emptyMap()
    val last = i.figures?.lastTrained ?: emptyMap()
    val now = i.figures?.at ?: i.levels?.at ?: LocalDateTime.now()
    val hs = i.levels?.strength ?: emptyMap()
    val hSides = i.levels?.strengthSides ?: emptyMap()
    val hLast = i.levels?.lastTrained ?: emptyMap()
    fun colour(v: Double) = strengthColour(v, i.meaning, i.palette)
    fun levelOf(m: Muscle, side: Side) = bySide[m]?.of(side) ?: strength[m] ?: STRENGTH_FLOOR
    fun headLevel(h: Head) = hs[h] ?: STRENGTH_FLOOR
    fun headSide(h: Head, side: Side) = hSides[h]?.of(side) ?: headLevel(h)
    val faded = { m: Muscle -> minOf(strength[m] ?: 0.0, levelOf(m, Side.LEFT), levelOf(m, Side.RIGHT)) }
    val partFaded = { h: Head -> minOf(headLevel(h), headSide(h, Side.LEFT), headSide(h, Side.RIGHT)) }
    fun since(at: LocalDateTime?) = at?.let { "${Duration.between(it, now).toDays() / 7} weeks since training" } ?: "never trained"
    val blocks = Muscle.entries.sortedBy(faded).filter { faded(it) < 1.0 }.map { g ->
        val v = strength[g] ?: STRENGTH_FLOOR
        val parts = detailedParts(g)
        if (parts.isEmpty()) {
            val l = roundHalfUp(levelOf(g, Side.LEFT) * 100)
            val r = roundHalfUp(levelOf(g, Side.RIGHT) * 100)
            val weeks = last[g]?.let { Duration.between(it, now).toDays() / 7 }
            DetailBlock(
                g, since(last[g]), fraction = v.toFloat(), colour = colour(v),
                note = if (g in last && l != r) "L ${percentText(l)} · R ${percentText(r)}" else null,
                spoken = if (g in last && l != r) "${g.label}, ${weeks ?: 0} weeks since training, left $l percent, right $r percent" else null,
            )
        } else DetailBlock(g, since(last[g]), parts.sortedBy(partFaded).map { h ->
            val x = headLevel(h)
            val l = roundHalfUp(headSide(h, Side.LEFT) * 100)
            val r = roundHalfUp(headSide(h, Side.RIGHT) * 100)
            val sided = h in hLast && l != r
            HeadLine(h, 0.0, x.toFloat(), colour(x), text = since(hLast[h]), note = if (sided) "L ${percentText(l)} · R ${percentText(r)}" else null,
                spoken = if (sided) "${h.label}, ${since(hLast[h])}, left $l percent, right $r percent" else null)
        })
    }
    fun percent(v: Double) = "${percentText(roundHalfUp(v * 100))} retained"
    return figureOf(
        blocks, { if (it in last) colour(strength[it] ?: STRENGTH_FLOOR) else null }, { m, s -> if (m in last) colour(levelOf(m, s)) else null },
        { if (it in hLast) colour(headLevel(it)) else null }, { h, s -> if (h in hLast) colour(headSide(h, s)) else null },
        { h -> percent(headLevel(h)) }, { h, s -> percent(headSide(h, s)) },
    )
}

private fun sidesView(i: DetailInput): DetailView {
    val credits = i.sides.sets.filterValues { it.left + it.right > 0 }
    val hb = i.heads.bySide.filterValues { it.left + it.right > 0 }
    fun biggest(c: SideCredit) = maxOf(c.left, c.right)
    // One scale across both sides of every part (and group with no parts), so a difference between the limbs shows.
    val top = credits.entries.maxOfOrNull { (g, c) -> detailedParts(g).let { p -> if (p.isEmpty()) biggest(c) else p.maxOfOrNull { h -> hb[h]?.let(::biggest) ?: 0.0 } ?: 0.0 } } ?: 0.0
    fun shadeOf(v: Double) = if (top > 0) shade(i.palette, v / top) else i.palette.first()
    val ranked = credits.entries.sortedWith(compareByDescending<Map.Entry<Muscle, SideCredit>> { gapShare(it.value) }.thenByDescending { it.value.left + it.value.right })
    val blocks = ranked.map { (g, c) ->
        val parts = detailedParts(g)
        val short = c.shortfall()
        if (parts.isEmpty() || (parts.none { it in hb } && (i.heads.other[g] ?: 0.0) <= 0)) DetailBlock(
            g, "L ${oneDecimal(c.left)} · R ${oneDecimal(c.right)}", fraction = 0f, colour = shadeOf(biggest(c)),
            bars = SideBars((c.left / top).toFloat(), (c.right / top).toFloat(), shadeOf(c.left), shadeOf(c.right)),
            note = "(${short.phrase()})", spoken = "${g.label}, left ${setsText(oneDecimal(c.left))}, right ${setsText(oneDecimal(c.right))}, ${short.spoken()}",
        ) else {
            val lines = parts.filter { it in hb }.sortedWith(compareByDescending<Head> { gapShare(hb.getValue(it)) }.thenByDescending { hb.getValue(it).let { c -> c.left + c.right } }).map { h ->
                val cr = hb.getValue(h)
                val l = cr.left / top
                val r = cr.right / top
                HeadLine(h, cr.left + cr.right, maxOf(l, r).toFloat(), shadeOf((cr.left + cr.right) / 2), SidedLine(cr, l.toFloat(), r.toFloat(), shadeOf(cr.left), shadeOf(cr.right)))
            }
            val other = i.heads.other[g] ?: 0.0
            DetailBlock(g, "L ${oneDecimal(c.left)} · R ${oneDecimal(c.right)}", lines + if (other > 0) listOf(HeadLine(null, other, (other / top).coerceAtMost(1.0).toFloat(), Color.Transparent)) else emptyList())
        }
    }
    return figureOf(
        blocks, { credits[it]?.let { c -> shadeOf((c.left + c.right) / 2) } }, { m, s -> credits[m]?.let { c -> shadeOf(c.of(s)) } },
        { hb[it]?.let { c -> shadeOf((c.left + c.right) / 2) } }, { h, s -> hb[h]?.let { c -> shadeOf(c.of(s)) } },
        { h -> i.heads.bySide[h]?.let { setsText(oneDecimal(it.left + it.right)) } ?: "not trained" }, { h, s -> i.heads.bySide[h]?.let { setsText(oneDecimal(it.of(s))) } ?: "not trained" },
    )
}

/** The figure on the Detailed page: every part at once, a tap on one opening what a tap on a head opens on the Simple page. */
@Composable
internal fun DetailedFigure(
    d: DetailView, model: AppModel, open: (Muscle) -> Unit, swipe: Modifier, peekMore: (Muscle) -> String?, description: String,
    sideTip: ((Muscle, Side) -> String)?, tip: (Muscle) -> String,
) {
    Box(swipe) {
        BodyFigure(
            d.colours, open, headColours = d.headColours, allHeads = true, onHead = { model.open(Screen.HeadDetail(it)) }, headTip = d.headTip,
            sideColours = d.limbs, headSideColours = d.headLimbs, sideTip = sideTip, headSideTip = d.headSideTip,
            zoomable = true, peekMore = peekMore, description = description, tip = tip,
        )
    }
}

/** The Detailed list: a group with parts is a heading over its parts' rows, one without is a single row. */
@Composable
internal fun DetailedRows(blocks: List<DetailBlock>, model: AppModel) {
    for (b in blocks) {
        val open = { model.open(Screen.MuscleDetail(b.group)) }
        val warm = { model.warm(Screen.MuscleDetail(b.group)) }
        if (b.parts.isEmpty()) MuscleRow(b.group.label, b.fraction, b.value, b.colour, bars = b.bars, mark = b.mark, note = b.note, spoken = b.spoken, onPress = warm, onClick = open)
        else {
            GroupHeading(b.group.label, b.value, warm, open)
            for (line in b.parts) PartRow(line, { model.warm(if (line.head != null) Screen.HeadDetail(line.head) else Screen.MuscleDetail(b.group)) }) {
                model.open(if (line.head != null) Screen.HeadDetail(line.head) else Screen.MuscleDetail(b.group))
            }
        }
    }
}

/** A group's name in small capitals with its total at the right, over its parts; it opens the group's page. */
@Composable
private fun GroupHeading(label: String, value: String, onPress: () -> Unit, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().onPressStart(onPress).clickable(onClick = onClick).padding(top = Space.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Caption(label, Modifier.weight(1f).padding(vertical = Space.xs))
        Text(value, Modifier.width(100.dp).padding(start = Space.s), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.width(48.dp))
    }
}
