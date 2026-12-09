package clean.core

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * A rubber band (Home's pull past either end of its list, E17 and round 58): [raw] pulled either way is drawn the same way, shorter and shorter,
 * never further than 1.5 x [limit]; 0 is 0, and the two ways mirror each other.
 */
fun rubberBand(raw: Float, limit: Float): Float {
    val reach = limit * 1.5f
    val out = reach * (1f - exp(-abs(raw) / reach))
    return if (raw < 0f) -out else out
}

/**
 * The radius of the box that, run [passes] times, blurs as a Gaussian of [sigma] pixels does (the box's variance is ((2r + 1)^2 - 1) / 12 a pass);
 * at least 1. Round 58: the frosted cards' blur, made once.
 */
fun boxRadiusFor(sigma: Float, passes: Int = 3): Int {
    val width = sqrt(12f * sigma * sigma / passes + 1f)
    return ((width - 1f) / 2f).roundToInt().coerceAtLeast(1)
}
