package clean.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/**
 * 2026-12-15 (Rohan, video of the Preacher Curl card): the line travelling from a graph card to its page changed shape on its last
 * frame. The card draws its last 24 sessions evenly spaced, the page all of them by date; with 24 or fewer in all the two had as many
 * points, the travelling line was built on the card's, and the page's curve, read only at those evenly spread places, lost the detail of
 * its clusters and gaps until its own line took over. The travelling line at each
 * end must be that chart's own curve, on every realistic history ([RealisticHistories]), not just an evenly spaced one.
 */
@Category(Regression::class)
class ChartTravelTest {
    private val today = LocalDate.of(2026, 12, 15)

    /** A chart's line in px: [xs] across, values from the lowest at [height] to the highest at 0, at [origin]. */
    private fun line(xs: FloatArray, values: List<Double>, height: Float, origin: Offset): ChartLine {
        val lo = values.minOrNull()!!; val hi = values.maxOrNull()!!
        val ys = FloatArray(values.size) { (height - (values[it] - lo) / (hi - lo).coerceAtLeast(1e-9) * height).toFloat() }
        return ChartLine(xs.map { it + origin.x }.toFloatArray(), ys.map { it + origin.y }.toFloatArray(), resampleLine(xs, ys, origin, (xs.size * 16).coerceIn(CHART_SAMPLES, 8000)), Color.Blue, 2f, null, 0f)
    }

    /** The page's chart: sessions placed by their dates across [width]. */
    private fun page(points: List<Pair<LocalDate, Double>>, width: Float, height: Float, origin: Offset): ChartLine {
        val first = points.first().first
        val days = ChronoUnit.DAYS.between(first, points.last().first).coerceAtLeast(1).toFloat()
        return line(FloatArray(points.size) { ChronoUnit.DAYS.between(first, points[it].first) / days * width }, points.map { it.second }, height, origin)
    }

    /** A Home card's sparkline: the last 24 sessions evenly spaced across [width], whatever their dates (Home.kt, Sparkline). */
    private fun card(points: List<Pair<LocalDate, Double>>, width: Float, height: Float, origin: Offset): ChartLine {
        val last = points.takeLast(24)
        return line(FloatArray(last.size) { it.toFloat() / (last.size - 1) * width }, last.map { it.second }, height, origin)
    }

    /** The curve drawn through [xs], [ys] with slopes [m] (as [curveThrough] draws it), at [n] evenly spaced x. */
    private fun sample(xs: FloatArray, ys: FloatArray, m: DoubleArray, n: Int): FloatArray {
        var k = 0
        return FloatArray(n) { i ->
            val x = xs.first() + (xs.last() - xs.first()) * i / (n - 1)
            while (k < xs.size - 2 && xs[k + 1] < x) k++
            val dx = xs[k + 1] - xs[k]
            if (dx <= 0f) ys[k + 1] else {
                val t = ((x - xs[k]) / dx).coerceIn(0f, 1f); val t2 = t * t; val t3 = t2 * t
                (2 * t3 - 3 * t2 + 1) * ys[k] + (t3 - 2 * t2 + t) * dx * m[k].toFloat() + (-2 * t3 + 3 * t2) * ys[k + 1] + (t3 - t2) * dx * m[k + 1].toFloat()
            }
        }
    }

    /** How far apart, at most, in px up and down, the travelling line [a] and the chart [b]'s own curve are along their common width. */
    private fun gap(a: TravellingLine, b: ChartLine): Float {
        val n = 3000
        assertTrue("the ends differ: ${a.xs.first()}..${a.xs.last()} against ${b.rawX.first()}..${b.rawX.last()}", abs(a.xs.first() - b.rawX.first()) < 0.5f && abs(a.xs.last() - b.rawX.last()) < 0.5f)
        val ra = sample(a.xs, a.ys, a.slopes, n)
        val rb = sample(b.rawX, b.rawY, b.slopes, n)
        return (0 until n).maxOf { abs(ra[it] - rb[it]) }
    }

    /** The first of [b]'s own points, in order, that [a] does not pass through within half a px; null when it passes through all. */
    private fun missing(a: TravellingLine, b: ChartLine): String? {
        var k = 0
        for (i in b.rawX.indices) {
            while (k < a.xs.size && !(abs(a.xs[k] - b.rawX[i]) < 0.5f && abs(a.ys[k] - b.rawY[i]) < 0.5f)) k++
            if (k == a.xs.size) return "point $i of ${b.rawX.size} (${b.rawX[i]}, ${b.rawY[i]}) is not on the travelling line"
            k++
        }
        return null
    }

    @Test fun theTravellingLineEndsAsEachChartsOwnLineOnEveryRealisticHistory() {
        val wrong = mutableListOf<String>()
        for ((name, history) in RealisticHistories.all(today)) {
            // The card: small, on Home. The page: all of it by date, wide, lower down.
            val card = card(history, 150f, 60f, Offset(220f, 900f))
            val page = page(history, 330f, 220f, Offset(30f, 640f))
            val atPage = gap(travellingLine(card, page, 1f), page)
            val atCard = gap(travellingLine(card, page, 0f), card)
            println("$name: ${history.size} points; at the page ${"%.2f".format(atPage)} px, at the card ${"%.2f".format(atCard)} px")
            if (atPage > 1f) wrong += "$name: at the page's end the travelling line is ${"%.1f".format(atPage)} px off the page's line"
            // Every one of each chart's own points is on the travelling line at that chart's end, in order, same-day readings too: sampling
            // across the width cannot see a step straight up and down (Rohan's weigh-ins, 2026-12-15).
            missing(travellingLine(card, page, 1f), page)?.let { wrong += "$name: at the page's end $it" }
            missing(travellingLine(card, page, 0f), card)?.let { wrong += "$name: at the card's end $it" }
            if (atCard > 1f) wrong += "$name: at the card's end the travelling line is ${"%.1f".format(atCard)} px off the card's line"
        }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }
}
