package clean.core

import kotlin.math.pow

/**
 * An exponentially weighted moving average of [values] read on [days] (day numbers, not decreasing), the usual way to read body weight through the
 * day-to-day water noise (Round 42). Each reading pulls the average toward itself by the days since the last one, so someone who weighs in daily and
 * someone who weighs in weekly get the same smoothing; [halfLifeDays] is the time in which an older reading's pull halves (7 is about 0.1 a day). Two
 * readings on one day count as one day apart. The first value is its own average. Returns one smoothed value per reading.
 */
fun smoothedSeries(days: DoubleArray, values: DoubleArray, halfLifeDays: Double = 7.0): DoubleArray {
    val out = DoubleArray(values.size)
    if (values.isEmpty()) return out
    out[0] = values[0]
    for (i in 1 until values.size) {
        val gap = (days[i] - days[i - 1]).coerceAtLeast(1.0)
        val pull = 1.0 - 0.5.pow(gap / halfLifeDays)
        out[i] = out[i - 1] + pull * (values[i] - out[i - 1])
    }
    return out
}

/**
 * The slope at each point of a monotone cubic curve through ([x], [y]) (Fritsch and Carlson's idea, with Dougherty's weighted
 * harmonic mean for the inner points): a flat stretch or a turning point gets slope 0 and every other point a slope no steeper than
 * three times either neighbouring secant, so the curve through them never leaves the range of the two points it joins and
 * never overshoots. [x] must not decrease; a repeated x is a step, and its secant counts as 0.
 */
fun monotoneSlopes(x: DoubleArray, y: DoubleArray): DoubleArray {
    val n = x.size
    if (n < 2) return DoubleArray(n)
    val h = DoubleArray(n - 1) { x[it + 1] - x[it] }
    val d = DoubleArray(n - 1) { if (h[it] > 0) (y[it + 1] - y[it]) / h[it] else 0.0 }
    val m = DoubleArray(n)
    m[0] = d[0]
    m[n - 1] = d[n - 2]
    for (k in 1 until n - 1) {
        if (d[k - 1] * d[k] <= 0.0) continue
        val w1 = 2 * h[k] + h[k - 1]
        val w2 = h[k] + 2 * h[k - 1]
        m[k] = (w1 + w2) / (w1 / d[k - 1] + w2 / d[k])
    }
    return m
}

/**
 * The bottom and height of a small line's scale for [values] (and a [goal] to keep in view): at least [minSpan] tall, centred on the values when they
 * span less, so a 1 kg wobble on a 100 kg lift is not drawn as a cliff (Round 47, the user's pick: "flat stays flat"). The height is null when
 * everything is level and no [minSpan] is asked for (the line then runs along the middle).
 */
fun sparkRange(values: List<Double>, goal: Double? = null, minSpan: Double = 0.0): Pair<Double, Double?> {
    if (values.isEmpty()) return 0.0 to null
    var low = values.min()
    var high = values.max()
    if (goal != null) { low = minOf(low, goal); high = maxOf(high, goal) }
    val span = high - low
    if (span >= minSpan) return low to span.takeIf { it > 0 }
    return (low + high) / 2 - minSpan / 2 to minSpan
}

/** The smallest span of a lift's small 1RM line: 5 % of its heaviest value. */
fun liftSparkSpan(values: List<Double>): Double = (values.maxOrNull() ?: 0.0) * 0.05

/**
 * A long series cut down to at most [n] points for a small line: each point the mean of an even share of the values, oldest first, and the last
 * point the latest value itself, so the line ends where the number beside it is. A series of [n] or fewer is returned as it is. A small line
 * of every session (some 300 on a three-year log) drew as a solid zigzag a few pixels apart (2026-12-03, Personal bests).
 */
fun sparkPoints(values: List<Double>, n: Int = 24): List<Double> {
    if (values.size <= n || n < 2) return values
    return List(n) { i ->
        if (i == n - 1) values.last()
        else {
            val from = i * values.size / n
            val to = (i + 1) * values.size / n
            var sum = 0.0
            for (k in from until to) sum += values[k]
            sum / (to - from)
        }
    }
}
