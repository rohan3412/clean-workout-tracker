package clean.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category

/**
 * B3 stage 1 (audit 2026-12-16, mockup 07a): UX-1 the Personal bests figure says it is an estimate, UX-20 a half PR is written as "+ 1 side".
 * Stored numbers are untouched: only the words around them change.
 */
@Category(Regression::class)
class B3Stage1Test {
    // --- UX-1 ---

    @Test fun `the Personal bests page says what its big figure is`() {
        assertEquals("Best estimated one-rep max for each lift", BESTS_CAPTION)
    }

    @Test fun `a best lift figure carries est`() {
        assertEquals("48 kg est.", bestFigure("48", "kg"))
        assertEquals("105.5 lb est.", bestFigure("105.5", "lb"))
        assertEquals("113.3 kg est.", bestFigure("113.3", "kg"))
    }

    // --- UX-20 ---

    @Test fun `a half PR is a side, not a decimal`() {
        assertEquals("3 PRs + 1 side", prsText(3.5))
        assertEquals("1 PR + 1 side", prsText(1.5))
        assertEquals("2 PRs + 1 side", prsText(2.5))
        assertEquals("1 side", prsText(0.5))
    }

    @Test fun `whole PR counts read as before`() {
        assertEquals("0 PRs", prsText(0.0))
        assertEquals("1 PR", prsText(1.0))
        assertEquals("3 PRs", prsText(3.0))
        assertTrue("no decimal point left", !prsText(7.5).contains('.'))
    }
}
