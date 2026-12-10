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
 * Another period as a zoom into or out of the bar that holds today. The longer chart is [old] or [new] by the direction: [zoomOut] means [new] is the
 * longer one. At [t] = 0 the [old] bars are as they stood; at [t] = 1 the [new] bars are as they will rest. Between, one camera moves: the window it looks
 * through goes from that one bar of the longer chart (which the shorter chart's bars are squeezed inside, their heights scaled into its height) to the whole width. So going
 * longer, the old bars squeeze together into the slot of the one new bar that contains them, while the other new bars slide in from the sides and grow from
 * the baseline; going shorter, the new bars start squeezed inside the old bar that contains the new range and spread out to fill the width, while the other
 * old bars slide out past the edges and shrink. The container bar is drawn faded in as the squeezed bars fade out, and the longer chart's other bars grow with
 * the camera. Either list empty has nothing to zoom between: the [new] bars just stand.
 */
fun zoomFrames(old: List<VolumeBucket>, new: List<VolumeBucket>, zoomOut: Boolean, t: Float, width: Float, height: Float, stub: Float): List<BarFrame> {
    if (old.isEmpty() || new.isEmpty()) return restFrames(new, width, height, stub)
    val long = if (zoomOut) new else old
    val short = if (zoomOut) old else new
    // 1 shows the longer chart, 0 the shorter.
    val s = if (zoomOut) t else 1f - t
    val c = containingIndex(long, zoomAnchor(short) ?: return restFrames(new, width, height, stub))
    val slotL = width / long.size
    val gapL = barGap(long.size, slotL)
    val cx = c * slotL + gapL / 2
    val cw = (slotL - gapL).coerceAtLeast(1f)
    val hc = barHeight(long, c, height, stub)
    val left = cx * (1f - s)
    val right = cx + cw + (width - cx - cw) * s
    val k = width / (right - left)
    val out = ArrayList<BarFrame>()
    // The longer chart in the world where its container bar is [cx, cx + cw], seen through the window.
    for (j in long.indices) {
        val inside = j == c
        val h = barHeight(long, j, height, stub) * if (inside) 1f else s
        out += BarFrame(long[j], if (zoomOut) j else -1, (j * slotL + gapL / 2 - left) * k, cw * k, h, if (inside) s else 1f)
    }
    // The shorter chart squeezed into that container bar, its heights scaled into the container's.
    val slotS = width / short.size
    val gapS = barGap(short.size, slotS)
    val scale = 1f + (hc / height - 1f) * s
    for (i in short.indices) {
        val u = cx + (i * slotS + gapS / 2) / width * cw
        val w = (slotS - gapS).coerceAtLeast(0f) / width * cw
        out += BarFrame(short[i], if (zoomOut) -1 else i, (u - left) * k, w * k, barHeight(short, i, height, stub) * scale, 1f - s)
    }
    return out
}
