package clean.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import clean.app.ui.theme.ACCENTS
import clean.app.ui.theme.Deficiency
import clean.app.ui.theme.Look
import clean.app.ui.theme.PR_GOLD
import clean.app.ui.theme.PR_GOLD_TEXT
import clean.app.ui.theme.PR_NAVY
import clean.app.ui.theme.colorScheme
import clean.app.ui.theme.colourDistance
import clean.app.ui.theme.contrastRatio
import clean.app.ui.theme.hintAlphaFor
import clean.app.ui.theme.hueGap
import clean.app.ui.theme.meaning
import clean.app.ui.theme.over
import clean.app.ui.theme.prColour
import clean.app.ui.theme.prFill
import clean.app.ui.theme.prInk
import clean.app.ui.theme.resolveLook
import clean.app.ui.theme.seenWith
import clean.app.ui.theme.toOklch
import clean.app.ui.theme.workoutSkin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category

/**
 * Audit round 5, "colour that means one thing" (docs/audit-2026-12.md L-2, D-10, L-6): the PR plaque and its gold are exactly as decided (Round 42), and what is not a PR
 * (the amber of the favourite star, the away gym and the warnings; the warm-up; the charts' latest line) is told apart from it in every theme, Dark and Light, Pure black
 * and the colour-blind-safe set; and the changed pairs keep their contrast. The figures are written to `build/audit-round5-colour.txt`.
 */
@Category(Regression::class)
class AuditRound5ColourTest {
    /** The typed value's contrast on the box over the hint's, at the least, in Dark (the step Rohan asked to be visibly larger than round 5's 2.3 to 2.5). */
    private val HINT_STEP_DARK = 3f
    private val report = StringBuilder()

    private fun looks(): List<Look> = buildList {
        for (accent in ACCENTS.keys) for (theme in listOf("dark", "light")) for (black in listOf(false, true)) for (safe in listOf(false, true)) {
            if (black && theme == "light") continue
            add(resolveLook(theme, pureBlack = black, accent = accent, colourBlindSafe = safe))
        }
    }
    private fun name(l: Look) = "${l.themeName}/${if (l.dark) "dark" else "light"}/black=${l.pureBlack}/safe=${l.colourBlindSafe}"

    @Test fun `the PR plaque and the PR mark are exactly as decided in round 42`() {
        assertEquals(0xFFFFC83DL, PR_GOLD); assertEquals(0xFFFFD147L, PR_GOLD_TEXT); assertEquals(0xFF151B36L, PR_NAVY)
        val dark = resolveLook("dark"); val light = resolveLook("light"); val saffron = resolveLook("dark", accent = "Saffron")
        assertEquals(Color(PR_GOLD), dark.prFill); assertEquals(Color(PR_NAVY), dark.prInk); assertEquals(Color(PR_GOLD), dark.prColour)
        assertEquals(Color(PR_NAVY), light.prFill); assertEquals(Color(PR_GOLD_TEXT), light.prInk); assertEquals(Color(PR_NAVY), light.prColour)
        assertEquals(Color(PR_NAVY), saffron.prFill); assertEquals(Color(PR_GOLD_TEXT), saffron.prColour)
    }

    /** What the PR marks of a look are drawn in: the plaque's fill and ink, and the mark that stands on a page. */
    private fun prColours(l: Look) = listOf(l.prFill, l.prInk, l.prColour)

    @Test fun `the amber and the warm-up are told apart from the PR gold in every theme and look`() {
        for (l in looks()) {
            val scheme = l.colorScheme()
            for ((word, c) in listOf("amber (tertiary)" to scheme.tertiary, "warm-up" to l.meaning().warmup)) {
                for (pr in prColours(l)) {
                    val far = colourDistance(c, pr)
                    report.appendLine("%-36s %-18s %s vs PR %s: %.1f".format(name(l), word, c, pr, far))
                    assertTrue("${name(l)}: $word $c is only $far from the PR colour $pr", far >= 10f)
                    // A warm yellow and an orange differ in hue as well as in lightness: at least 18 degrees where both have a hue (the amber 25, the warm-up 19, Dark).
                    val a = c.toOklch(); val b = pr.toOklch()
                    if (a.c > 0.05f && b.c > 0.05f && l.dark) assertTrue("${name(l)}: $word $c is ${hueGap(a.h, b.h)} degrees of hue from $pr", hueGap(a.h, b.h) >= 18f)
                }
                // Colour vision: the dark page's amber and gold are still apart for the two red-green kinds.
                if (l.dark) for (d in listOf(Deficiency.DEUTERANOPIA, Deficiency.PROTANOPIA)) {
                    val seen = colourDistance(c.seenWith(d), l.prColour.seenWith(d))
                    assertTrue("${name(l)}: $word $c is only $seen from the gold with $d", seen >= 7f)
                }
            }
        }
    }

    @Test fun `the amber and the warm-up keep their contrast on the card in every Dark look`() {
        // Light is untouched by the round (its amber 9A5B00 and warm-up A86A00 are as Round 22 left them; Round20ColoursTest guards them).
        for (l in looks().filter { it.dark }) {
            val scheme = l.colorScheme()
            // Text uses (the stalled line, the away gym's name, the warm-up's W): 4.5 : 1.
            val least = 4.5f
            for ((word, c) in listOf("amber (tertiary)" to scheme.tertiary, "warm-up" to l.meaning().warmup)) {
                for ((s, bg) in listOf("card" to l.card, "page" to l.page)) assertTrue("${name(l)}: $word $c on the $s is ${contrastRatio(c, bg)}", contrastRatio(c, bg) >= least)
            }
        }
    }

    @Test fun `the charts' latest line and number keep their contrast and take no meaning colour`() {
        for (l in looks()) {
            val scheme = l.colorScheme()
            for ((s, bg) in listOf("card" to l.card, "page" to l.page)) {
                val line = scheme.primary.copy(alpha = LATEST_LINE_ALPHA).compositeOver(bg)
                assertTrue("${name(l)}: the latest line on the $s is ${contrastRatio(line, bg)}", contrastRatio(line, bg) >= 3f)
                assertTrue("${name(l)}: the latest number on the $s is ${contrastRatio(scheme.onSurface, bg)}", contrastRatio(scheme.onSurface, bg) >= 4.5f)
            }
        }
    }

    @Test fun `a hint value in a Dark set box keeps 3_5 to 1 and sits well below a typed one`() {
        // Rohan, 2026-12-10, "in between": 3.5 : 1 on the box at the least (4.5 looked the same as typed in Graphite), and no brighter than HINT_RATIO_DARK (the dimmest alpha that gets there, per look), so the typed value is
        // at least HINT_STEP_DARK times the hint's contrast on the box (round 5's 0.92 gave 2.3 to 2.5 in the plain looks).
        for (l in looks()) {
            val skin = l.workoutSkin(l.colorScheme(), l.meaning())
            val alpha = if (l.dark) hintAlphaFor(l.muted, skin.boxFill, HINT_RATIO_DARK) else HINT_ALPHA_LIGHT
            val hint = over(l.muted, alpha, skin.boxFill)
            val ratio = contrastRatio(hint, skin.boxFill)
            val typed = contrastRatio(l.text, skin.boxFill)
            report.appendLine("%-36s hint in a set box: %.2f at alpha %.3f (typed %.2f, step %.2f)".format(name(l), ratio, alpha, typed, typed / ratio))
            if (l.dark) {
                assertTrue("${name(l)}: the hint in a set box is $ratio", ratio >= 3.45f)
                assertTrue("${name(l)}: the hint in a set box is $ratio, brighter than it needs to be", ratio <= HINT_RATIO_DARK + 0.1f || alpha >= 0.999f)
                assertTrue("${name(l)}: the typed value is only ${typed / ratio} times the hint", typed / ratio >= HINT_STEP_DARK)
            } else assertTrue("${name(l)}: the Light hint is $ratio", ratio >= 3f)
            assertTrue("${name(l)}: typed and hinted values are ${contrastRatio(l.text, hint)} apart", contrastRatio(l.text, hint) >= if (l.dark) 2.2f else 1.4f)
        }
        java.io.File("build/audit-round5-colour.txt").apply { parentFile.mkdirs() }.writeText(report.toString())
    }

    @Test fun `the totals bar has a line sparkle and the dock keeps its one outline icon per tab`() {
        assertEquals(24f, CleanIcons.SparkleLine.viewportWidth)
        // Rohan, 2026-12-10: "filled icons are not good": the dock shows its outline icons only; the filled twins (L-15) are gone.
        for (name in listOf("DockHomeOn", "DockProgressOn", "DockLibraryOn", "DockProfileOn")) assertTrue("CleanIcons.$name came back", CleanIcons::class.java.declaredFields.none { it.name == name })
        for (icon in listOf(CleanIcons.DockHome, CleanIcons.DockProgress, CleanIcons.DockLibrary, CleanIcons.DockProfile)) assertEquals(24f, icon.viewportHeight, 0f)
    }
}
