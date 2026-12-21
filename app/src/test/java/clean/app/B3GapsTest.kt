package clean.app

import androidx.test.core.app.ApplicationProvider
import clean.core.SetType
import clean.core.shortNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * B3 gaps (2026-12-21, audit UX-7, UX-30, UX-21): a chart's axis and end label say a weight the way the cards under it do (one decimal), and the pages
 * that show set letters carry the legend. Robolectric only for the phone's number writing (the platform); the figures are RealisticHistories' weigh-ins, spread over a body-weight range.
 * Red on the old code is the compile error `unresolved reference: axisNumber` / `setLegendFor`.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class B3GapsTest {
    @Before fun formats() { if (!Formats.ready) Formats.platform = clean.app.android.AndroidPlatform(ApplicationProvider.getApplicationContext()) }

    private val today = LocalDate.of(2026, 12, 16)

    /** Weigh-in sets with two-decimal values (the kind that gave "73.25" on the axis): several shapes, each shifted to a body weight. */
    private fun weightSets(): Map<String, List<Double>> = mapOf(
        "weigh-ins" to RealisticHistories.weighIns(today).map { it.second + 0.0137 },
        "sporadic weigh-ins" to RealisticHistories.sporadicWeighIns(today.atTime(21, 0)).map { it.second },
        "comeback as weight" to RealisticHistories.comeback(today).map { 60.0 + it.second * 0.1853 },
        "steady year as weight" to RealisticHistories.steadyYear(today).map { 55.0 + it.second * 0.2171 },
    )

    private fun cardWords(value: Double) = shortNumber(roundHalfUp(value * 10) / 10.0)

    @Test fun `the axis writes the lowest and highest weight as the cards under the chart do`() {
        for ((name, values) in weightSets()) {
            for (v in listOf(values.min(), values.max(), values.last())) {
                assertEquals("$name: $v", cardWords(v), axisNumber(v, volume = false))
                val decimals = axisNumber(v, false).substringAfter('.', "").length
                assertTrue("$name: at most one decimal in ${axisNumber(v, false)}", decimals <= 1)
            }
        }
    }

    @Test fun `a half step weight reads one way on the axis and on the card`() {
        assertEquals("73.3", axisNumber(73.25, false))
        assertEquals("73.3", cardWords(73.25))
        assertEquals("74", axisNumber(74.0, false))
    }

    @Test fun `small figures and volumes keep their own writing`() {
        assertEquals("2.75", axisNumber(2.75, false))
        assertEquals("21,634", axisNumber(21_634.4, true))
    }

    @Test fun `a page with a letter on a set carries the legend and one with only numbers does not`() {
        assertEquals(SET_NUMBER_LEGEND, setLegendFor(listOf(SetType.WARMUP, SetType.NORMAL, SetType.NORMAL)))
        assertEquals(SET_NUMBER_LEGEND, setLegendFor(listOf(SetType.NORMAL, SetType.DROP)))
        assertNull(setLegendFor(listOf(SetType.NORMAL, SetType.NORMAL)))
        assertNull(setLegendFor(emptyList()))
        assertEquals("W warm-up · F failure · D drop · a number is a normal set", SET_NUMBER_LEGEND)
    }
}
