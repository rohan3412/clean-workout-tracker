package clean.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SmoothedSeriesTest {
    @Test
    fun `a level series stays level and the first reading is its own average`() {
        val out = smoothedSeries(doubleArrayOf(0.0, 1.0, 2.0, 9.0), doubleArrayOf(80.0, 80.0, 80.0, 80.0))
        assertEquals(listOf(80.0, 80.0, 80.0, 80.0), out.toList())
        assertEquals(0, smoothedSeries(DoubleArray(0), DoubleArray(0)).size)
    }

    @Test
    fun `a reading one half-life later pulls the average half way`() {
        val out = smoothedSeries(doubleArrayOf(0.0, 7.0), doubleArrayOf(80.0, 90.0))
        assertEquals(85.0, out[1], 1e-9)
    }

    @Test
    fun `a spike in a daily series barely moves the average and it follows a real change`() {
        val days = DoubleArray(30) { it.toDouble() }
        val spiked = DoubleArray(30) { if (it == 15) 83.0 else 80.0 }
        assertTrue(smoothedSeries(days, spiked)[15] < 80.3)
        val stepped = DoubleArray(30) { if (it < 10) 80.0 else 78.0 }
        val out = smoothedSeries(days, stepped)
        assertTrue(out[29] < 78.3 && out[29] > 78.0)
    }

    @Test
    fun `two readings on one day count as one day apart`() {
        val out = smoothedSeries(doubleArrayOf(0.0, 0.0), doubleArrayOf(80.0, 90.0))
        assertTrue(out[1] > 80.0 && out[1] < 81.0)
    }
}
