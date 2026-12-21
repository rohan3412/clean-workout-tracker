package clean.app

import clean.core.PrKind
import clean.core.SetItem
import clean.core.SetType
import clean.core.WorkoutRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * B9, charts and lists that mislead (audit 2026-12-16): UX-24 the PR history never reads a drop as a gain, and source guards for the page choices
 * (UX-4 the exercise chart opens on Est. 1RM, UX-42 counts are steps). Not run on a device.
 */
class B9ChartsTest {
    private fun row(date: String, w: Double, r: Int, kinds: Set<PrKind>) =
        PrRow(date, "X", SetItem(WorkoutRow("1", date, "A", "1", "X", "1", w.toString(), r.toString(), "", "", "", "", ""), SetType.NORMAL), kinds)

    private val figure = { r: PrRow, k: PrKind -> if (k == PrKind.REPS) r.set.reps?.toDouble() else r.set.weight }

    /** A lifter back from a break: heavy first, then a lighter weight for many more reps wins the Weight record (the dimmed-bar rule), then heavier again. */
    @Test fun aRecordThatDidNotRiseNeverReadsAsAGain() {
        val rows = listOf(
            row("2026-01-05 10:00:00", 30.0, 25, setOf(PrKind.WEIGHT, PrKind.REPS)),
            row("2026-02-02 10:00:00", 25.0, 30, setOf(PrKind.WEIGHT, PrKind.REPS)),
            row("2026-03-02 10:00:00", 32.5, 20, setOf(PrKind.WEIGHT)),
            row("2026-04-06 10:00:00", 32.5, 32, setOf(PrKind.REPS)),
        )
        val lines = prLines(rows, "kg", figure)
        assertEquals("First record", lines[0])
        println(lines)
        for (l in lines) assertTrue("a falling figure is worded as a gain: $l", !Regex("(Weight|Reps) [−-]").containsMatchIn(l))
        assertTrue(lines[1], lines[1].contains("more reps than any heavier set"))
        assertTrue(lines[1], lines[1].contains("Reps +5 reps"))
        assertEquals("Weight +7.5 kg", lines[2])
        assertEquals("Reps +2 reps", lines[3])
        // The old per-kind rise (prImprovements) kept the −5 in this very list; it now keeps only rises.
        assertTrue(prImprovements(rows, figure).all { m -> m.values.all { it == null || it > 0.0 } })
    }

    @Test fun theExerciseChartOpensOnEst1RmWithCompareShapesLast() {
        val src = java.io.File("../shared/src/commonMain/kotlin/clean/app/Exercises.kt").readText()
        assertTrue("opens on the first chart, not the four-line one", src.contains("var chart by rememberSaveable(loadType) { mutableStateOf(0) }"))
        assertTrue(src.contains("\"Compare shapes\""))
        assertTrue("no chip called All on the chart choice", !src.contains("else if (it < 0) \"All\""))
    }

    @Test fun theCountChartsOfTrendsAreSteps() {
        val src = java.io.File("../shared/src/commonMain/kotlin/clean/app/Trends.kt").readText()
        assertTrue(src.contains("TREND_COUNTS = setOf(\"Workouts a week\", \"Working sets a week\")"))
        assertTrue(src.contains("steps = title in TREND_COUNTS"))
    }
}
