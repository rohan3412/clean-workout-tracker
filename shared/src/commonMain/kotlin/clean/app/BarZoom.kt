package clean.app

import clean.core.StatsPeriod
import clean.core.VolumeBucket
import kotlinx.datetime.LocalDate

/**
 * One bar of the volume chart as it is drawn at one moment: its place from the left, its width and height in pixels, and how much of it shows (0 to 1).
 * [index] is its place in the list it comes from ([VolumeBucket] lists are in date order), which the all-time-high cap uses at rest.
 */
class BarFrame(val bucket: VolumeBucket, val index: Int, val x: Float, val w: Float, val h: Float, val alpha: Float)

/** The height of bar [i] of [list]: its share of the tallest, at least a stub; the days to come and the empty ones are only a stub. */
fun barHeight(list: List<VolumeBucket>, i: Int, height: Float, stub: Float): Float {
    val b = list.getOrNull(i) ?: return 0f
    val max = list.maxOf { it.volume }
    return if (b.future || b.volume <= 0.0 || max <= 0.0) stub else maxOf(stub, (b.volume / max).toFloat() * height)
}

/** The width of the gap between two bars when the chart has [count] of them and a slot is [slot] wide. */
fun barGap(count: Int, slot: Float): Float = slot * if (count > 14) 0.25f else 0.3f

/** The bars of [list] at rest, filling [width]. */
fun restFrames(list: List<VolumeBucket>, width: Float, height: Float, stub: Float): List<BarFrame> {
    if (list.isEmpty()) return emptyList()
    val slot = width / list.size
    val gap = barGap(list.size, slot)
    return list.mapIndexed { i, b -> BarFrame(b, i, i * slot + gap / 2, (slot - gap).coerceAtLeast(0f), barHeight(list, i, height, stub), 1f) }
}

/**
 * Between two charts of the same period, bar by bar: each slides from its slot in [old] into its slot in [new] and grows or shrinks to its new height
 * ([t] from 0 to 1). A bar with no place on one side starts from, or goes down to, nothing, at the slot it would have.
 */
fun slideFrames(old: List<VolumeBucket>, new: List<VolumeBucket>, t: Float, width: Float, height: Float, stub: Float): List<BarFrame> {
    fun mix(a: Float, b: Float) = a + (b - a) * t
    val oldSlot = if (old.isEmpty()) 0f else width / old.size
    val newSlot = if (new.isEmpty()) 0f else width / new.size
    val out = ArrayList<BarFrame>()
    for (i in 0 until maxOf(old.size, new.size)) {
        val b = new.getOrNull(i) ?: old[i]
        val h = mix(barHeight(old, i, height, stub), barHeight(new, i, height, stub))
        val s = mix(oldSlot, newSlot)
        val g = mix(barGap(old.size, oldSlot), barGap(new.size, newSlot))
        out += BarFrame(b, i, i * s + g / 2, (s - g).coerceAtLeast(0f), h, 1f)
    }
    return out
}

/** Whether going from [from] to [to] zooms out (to a longer period) or in (a shorter one); the same period neither. */
fun zoomsOut(from: StatsPeriod, to: StatsPeriod): Boolean? = when {
    to.ordinal > from.ordinal -> true
    to.ordinal < from.ordinal -> false
    else -> null
}

/** The day the zoom is about: the start of the bar holding today, or failing that the last bar that is not still to come, or the first. */
fun zoomAnchor(list: List<VolumeBucket>): LocalDate? =
    (list.firstOrNull { it.current } ?: list.lastOrNull { !it.future } ?: list.firstOrNull())?.start

/** The place in [list] of the bar covering [day]; the last bar when none does. Found by date, never by position. */
fun containingIndex(list: List<VolumeBucket>, day: LocalDate): Int =
    list.indexOfFirst { day >= it.start && day <= it.end }.takeIf { it >= 0 } ?: list.lastIndex

/**
 * Another period whose bars cover the same lengths of time as the old one's (Week and Month are both days; Year and All, up to 24 months, both months):
 * a bar for the same day or month in both charts is the same bar, which moves and grows thinner or wider from its old slot to its new one, its height
 * going from the old to the new ([t] from 0 to 1). The bars only one chart has go with them, at the slots they would have on the other side, so they
 * come in from, or go out past, the edges, growing from or shrinking to the baseline. Null when no bar of [old] covers the same time as one of [new].
 */
fun sameTimeFrames(old: List<VolumeBucket>, new: List<VolumeBucket>, t: Float, width: Float, height: Float, stub: Float): List<BarFrame>? {
    val io = old.indices.firstOrNull { i -> new.any { it.start == old[i].start && it.end == old[i].end } } ?: return null
    val inew = new.indexOfFirst { it.start == old[io].start && it.end == old[io].end }
    fun mix(a: Float, b: Float) = a + (b - a) * t
    val oldSlot = width / old.size
    val newSlot = width / new.size
    val oldGap = barGap(old.size, oldSlot)
    val newGap = barGap(new.size, newSlot)
    val out = ArrayList<BarFrame>()
    // k is a bar's place counted from the shared one, the same in both charts since a chart's bars follow each other with no gaps.
    for (k in minOf(-io, -inew)..maxOf(old.lastIndex - io, new.lastIndex - inew)) {
        val oi = io + k
        val ni = inew + k
        val inOld = oi in old.indices
        val inNew = ni in new.indices
        val h = when {
            inOld && inNew -> mix(barHeight(old, oi, height, stub), barHeight(new, ni, height, stub))
            inNew -> barHeight(new, ni, height, stub) * t
            else -> barHeight(old, oi, height, stub) * (1f - t)
        }
        out += BarFrame(if (inNew) new[ni] else old[oi], if (inNew) ni else -1, mix(oi * oldSlot + oldGap / 2, ni * newSlot + newGap / 2),
            mix(oldSlot - oldGap, newSlot - newGap).coerceAtLeast(0f), h, 1f)
    }
    return out
}

/**
 * Another period as a zoom into or out of the bar that holds today. The longer chart is [old] or [new] by the direction: [zoomOut] means [new] is the
 * longer one. At [t] = 0 the [old] bars are as they stood; at [t] = 1 the [new] bars are as they will rest. When both charts have bars for the same lengths
 * of time, [sameTimeFrames] carries each bar across. Otherwise the shorter chart's bars are the time inside one bar of the longer chart (the one holding
 * the shorter range, found by date): going longer, they thin and slide together into that bar's slot, their heights scaled into its height, and hand over to it at the end;
 * the longer chart's other bars stand in their own slots and grow from the baseline. Going shorter is the same run backwards. Nothing is ever drawn wider
 * than its own slot (2026-12-11, Rohan: the old camera pull-back blew the other bars up into wide blocks). Either list empty: the [new] bars just stand.
 */
fun zoomFrames(old: List<VolumeBucket>, new: List<VolumeBucket>, zoomOut: Boolean, t: Float, width: Float, height: Float, stub: Float): List<BarFrame> {
    if (old.isEmpty() || new.isEmpty()) return restFrames(new, width, height, stub)
    sameTimeFrames(old, new, t, width, height, stub)?.let { return it }
    val long = if (zoomOut) new else old
    val short = if (zoomOut) old else new
    // 1 shows the longer chart, 0 the shorter.
    val s = if (zoomOut) t else 1f - t
    val c = containingIndex(long, zoomAnchor(short) ?: return restFrames(new, width, height, stub))
    fun mix(a: Float, b: Float) = a + (b - a) * s
    val restL = restFrames(long, width, height, stub)
    val restS = restFrames(short, width, height, stub)
    val box = restL[c]
    // Over the last stretch the merged bars hand over to the container bar itself (it may be the accent one, they may not all be).
    val handover = ((s - 0.75f) / 0.25f).coerceIn(0f, 1f)
    val out = ArrayList<BarFrame>()
    // The longer chart's other bars, in their own slots, growing from the baseline; its container bar shows only once the short bars have become it.
    for (j in long.indices) {
        val r = restL[j]
        if (j == c) out += BarFrame(long[j], if (zoomOut) j else -1, r.x, r.w, r.h, handover)
        else out += BarFrame(long[j], if (zoomOut) j else -1, r.x, r.w, r.h * s, 1f)
    }
    // The shorter chart's bars, each going to its share of the container's slot (side by side, no gaps), their heights scaled into the container's, so the
    // period keeps its shape inside the bar it becomes.
    val share = box.w / short.size
    for (i in short.indices) {
        val r = restS[i]
        out += BarFrame(short[i], if (zoomOut) -1 else i, mix(r.x, box.x + i * share), mix(r.w, share), mix(r.h, r.h * box.h / height), 1f - handover)
    }
    return out
}
