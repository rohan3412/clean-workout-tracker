package clean.app

import androidx.compose.ui.graphics.Color
import clean.app.ui.theme.ACCENTS
import clean.app.ui.theme.Look
import clean.app.ui.theme.colorScheme
import clean.app.ui.theme.contrastRatio
import clean.app.ui.theme.meaning
import clean.app.ui.theme.resolveLook
import clean.app.ui.theme.setBoxFill
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category

/**
 * B11 (audit AI-5, Q24): the meaning colours are text (the warm-up "W", the failure and drop letters, fatigue words) and sit on the page, the card and the
 * set box. Each of them reaches 4.5 : 1 on all three, in every theme, Dark and Light, with Pure black and the colour-blind-safe set. The ratio is computed
 * from the real tokens (`Look.meaning()`, `Look.setBoxFill()`), not from copied hex values.
 */
@Category(Regression::class)
class B11ContrastTest {
    private fun looks(): List<Look> = buildList {
        for (accent in ACCENTS.keys) for (theme in listOf("dark", "light")) for (black in listOf(false, true)) for (safe in listOf(false, true)) {
            if (black && theme == "light") continue
            add(resolveLook(theme, pureBlack = black, accent = accent, colourBlindSafe = safe))
        }
    }
    private fun name(l: Look) = "${l.themeName}/${if (l.dark) "dark" else "light"}/black=${l.pureBlack}/safe=${l.colourBlindSafe}"

    @Test fun `every meaning colour is 4_5 to 1 on the page the card and the set box`() {
        val bad = ArrayList<String>()
        for (l in looks()) {
            val m = l.meaning()
            val colours = mapOf("done" to m.done, "warm-up" to m.warmup, "failure" to m.failure, "drop" to m.drop, "danger" to m.danger,
                "ready" to m.ready, "recovering" to m.recovering, "fatigued" to m.fatigued, "underweight" to m.underweight)
            val surfaces = mapOf("page" to l.page, "card" to l.card, "set box" to l.setBoxFill())
            for ((word, c) in colours) for ((s, bg) in surfaces) {
                val r = contrastRatio(c, bg)
                if (r < 4.5f) bad += "${name(l)}: $word on the $s is %.2f".format(r)
            }
        }
        assertTrue("under 4.5 : 1:\n" + bad.joinToString("\n"), bad.isEmpty())
    }

    @Test fun `the amber of the favourite star is 4_5 to 1 on the set box as well`() {
        for (l in looks()) {
            val c = l.colorScheme().tertiary
            for ((s, bg) in listOf("page" to l.page, "card" to l.card, "set box" to l.setBoxFill()))
                assertTrue("${name(l)}: amber on the $s is ${contrastRatio(c, bg)}", contrastRatio(c, bg) >= 4.5f)
        }
    }

    @Test fun `Light's warm-up is a darker brown than the amber it was and keeps its hue`() {
        val old = Color(0xFFA86A00)
        val now = resolveLook("light").meaning().warmup
        assertTrue("warm-up $now is not darker than $old", now.red + now.green + now.blue < old.red + old.green + old.blue)
        assertTrue("warm-up $now lost its red-over-blue amber hue", now.red > now.green && now.green > now.blue)
    }
}
