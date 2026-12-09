package clean.app.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import clean.core.ACCENT_CHOICES

/**
 * One theme in one mode (Round 34, `artifacts/round6/themes-proposal.md`; Round 42 kept eight): the page, the card (white in Light), text and quiet text, the accent and the ink on it,
 * the good and bad colours, and the four chart colours that follow the accent. Dark and Light are designed separately; the values are computed and checked (WCAG contrast,
 * colour-vision difference). A PR has no colour of its own here: it is the one navy-and-gold plaque (see [PR_GOLD]).
 */
class ModeColours(
    val page: Color, val card: Color, val text: Color, val muted: Color, val accent: Color, val ink: Color,
    val good: Color, val bad: Color, val series: List<Color>,
) {
}

private fun mode(page: Long, card: Long, text: Long, muted: Long, accent: Long, ink: Long, good: Long, bad: Long, series: List<Long>) =
    ModeColours(Color(page), Color(card), Color(text), Color(muted), Color(accent), Color(ink), Color(good), Color(bad), series.map { Color(it) })

/** One of the eight themes: its Dark and its Light colours. */
class ThemeDef(val dark: ModeColours, val light: ModeColours) {
    val ground: Color get() = dark.page
    val accent: Color get() = dark.accent
    val ink: Color get() = dark.ink
    val lightAccent: Color get() = light.accent
    /** The colour that lightens the Dark page to the card at 5.5 % (the card is the proposal's own value), for the raised steps and previews. */
    val tint: Color get() = tintFor(dark.page, dark.card)
    /** The ambient light behind the top of a tab page, alpha included (white 7 % in Graphite, else the accent at 15 %). */
    val ambient: Color get() = if (dark.accent == THEME_GRAPHITE_ACCENT) Color.White.copy(alpha = 0.07f) else dark.accent.copy(alpha = 0.15f)
}

private val THEME_GRAPHITE_ACCENT = Color(0xFFF4F4F5)

/** The colour that, laid over [page] at 5.5 %, gives [card]. */
private fun tintFor(page: Color, card: Color): Color {
    fun c(p: Float, k: Float) = (p + (k - p) / 0.055f).coerceIn(0f, 1f)
    return Color(c(page.red, card.red), c(page.green, card.green), c(page.blue, card.blue))
}

/** The eight themes on offer (Round 42), Graphite first and the default; then the warm neutral and the colour wheel. Colours are checked in the research notes (`docs/research-notes-2026-12.md`). */
val THEMES: Map<String, ThemeDef> = linkedMapOf(
    "Graphite" to ThemeDef(
        dark = mode(0xFF0E0E0F, 0xFF1B1B1C, 0xFFF2F2F3, 0xFFA3A3A7, 0xFFF4F4F5, 0xFF111113, 0xFF2FD3A6, 0xFFE5534B, listOf(0xFFE1BE8E, 0xFF8D8952, 0xFF6788B3, 0xFFBEBEF4)),
        light = mode(0xFFF1F1F0, 0xFFFFFFFF, 0xFF121212, 0xFF5F5F5B, 0xFF1A1A1C, 0xFFFFFFFF, 0xFF047C5D, 0xFFC0352D, listOf(0xFF947446, 0xFF534F18, 0xFF304E75, 0xFF7574A5)),
    ),
    "Sand" to ThemeDef(
        dark = mode(0xFF100E0C, 0xFF1D1A17, 0xFFF3EFEA, 0xFFACA399, 0xFFD6C3A8, 0xFF1A1510, 0xFF2BC4DB, 0xFFE55852, listOf(0xFFE8B838, 0xFF6B9BF0, 0xFF9E7838, 0xFF7AE0F5)),
        light = mode(0xFFF3EFEA, 0xFFFFFFFF, 0xFF1D1916, 0xFF635B52, 0xFF66513B, 0xFFFFFFFF, 0xFF04738A, 0xFFC21E62, listOf(0xFF9E720A, 0xFF147D8D, 0xFF2C4DA8, 0xFF8A3B6E)),
    ),
    "Crimson" to ThemeDef(
        dark = mode(0xFF120B0B, 0xFF1F1818, 0xFFF4EFEE, 0xFFADA1A1, 0xFFEB4F55, 0xFF1E0F10, 0xFF2FD3A6, 0xFFD454A6, listOf(0xFFE2C162, 0xFF16BBBC, 0xFFB1E8FE, 0xFF6A81CE)),
        light = mode(0xFFFAEDEC, 0xFFFFFFFF, 0xFF201818, 0xFF665756, 0xFFB4232A, 0xFFFFFFFF, 0xFF047C5D, 0xFF8A1E72, listOf(0xFF258E6A, 0xFF02707E, 0xFF1D4D87, 0xFF7470B9)),
    ),
    "Saffron" to ThemeDef(
        dark = mode(0xFF100D07, 0xFF1D1A13, 0xFFF2F0EC, 0xFFA9A49B, 0xFFFAC13B, 0xFF191306, 0xFF2FD3A6, 0xFFE5534B, listOf(0xFFC3656F, 0xFF8BF7CA, 0xFF5188CD, 0xFFBDBCFE)),
        light = mode(0xFFF4F0E6, 0xFFFFFFFF, 0xFF1D1A14, 0xFF605A4E, 0xFF996304, 0xFFFFFFFF, 0xFF047C5D, 0xFF9D050A, listOf(0xFF7E3126, 0xFF067272, 0xFF6176BB, 0xFF573C7F)),
    ),
    "Chartreuse" to ThemeDef(
        dark = mode(0xFF0C0F08, 0xFF181C13, 0xFFF0F2EC, 0xFFA4AA9B, 0xFFBBE336, 0xFF141A06, 0xFF1ED4C8, 0xFFE5535B, listOf(0xFF67A3FE, 0xFFD98A42, 0xFFC985D4, 0xFF8CE6F5)),
        light = mode(0xFFEFF3E6, 0xFFFFFFFF, 0xFF191D12, 0xFF59604C, 0xFF587300, 0xFFFFFFFF, 0xFF027885, 0xFFA81540, listOf(0xFF2B4EA8, 0xFF9E3B5C, 0xFF04788A, 0xFF5C4408)),
    ),
    "Teal" to ThemeDef(
        dark = mode(0xFF070F0D, 0xFF131C1A, 0xFFECF1F0, 0xFF9CA8A4, 0xFF54D4B8, 0xFF061713, 0xFF0DCBEA, 0xFFE5534B, listOf(0xFFBF6583, 0xFFD09945, 0xFFEAE381, 0xFF9D99ED)),
        light = mode(0xFFE7F3F0, 0xFFFFFFFF, 0xFF151C1A, 0xFF4F5F5A, 0xFF0D6D5E, 0xFFFFFFFF, 0xFF08768B, 0xFFBC312A, listOf(0xFF733E01, 0xFF94771A, 0xFF6176BB, 0xFF573C7F)),
    ),
    "Cobalt" to ThemeDef(
        dark = mode(0xFF0B0D13, 0xFF181A20, 0xFFEEF0F4, 0xFFA0A5AE, 0xFF6489FE, 0xFF0E141F, 0xFF2FD3A6, 0xFFE5534B, listOf(0xFFB0A946, 0xFFBCF09F, 0xFF60D4FE, 0xFFB86797)),
        light = mode(0xFFECF0FA, 0xFFFFFFFF, 0xFF181B20, 0xFF555B66, 0xFF2A44BC, 0xFFFFFFFF, 0xFF047C5D, 0xFFC0352D, listOf(0xFF94771A, 0xFF475403, 0xFF028A9B, 0xFF6D3369)),
    ),
    "Iris" to ThemeDef(
        dark = mode(0xFF0E0C12, 0xFF1B191F, 0xFFF1EFF4, 0xFFA6A3AC, 0xFFBA8FF6, 0xFF15111D, 0xFF2FD3A6, 0xFFE5534B, listOf(0xFFBF6583, 0xFFD09945, 0xFFEAE381, 0xFF96EFFE)),
        light = mode(0xFFF1EEF8, 0xFFFFFFFF, 0xFF1B191F, 0xFF5C5865, 0xFF6D37AE, 0xFFFFFFFF, 0xFF047C5D, 0xFFC0352D, listOf(0xFF7C350E, 0xFF94771A, 0xFF025763, 0xFF3082B5)),
    ),
).also { check(it.keys.toList() == ACCENT_CHOICES) }

/** The four colours that follow the accent in a chart, per theme: for a dark page, then for a light one (the proposal's series; the first line is always the accent). */
val SERIES: Map<String, Pair<List<Color>, List<Color>>> = THEMES.mapValues { it.value.dark.series to it.value.light.series }

/** The accents of the themes: the shade used on a dark background, then the one used on a light background. */
val ACCENTS: Map<String, Pair<Color, Color>> = THEMES.mapValues { it.value.dark.accent to it.value.light.accent }

/**
 * What the screens read: every colour and switch of the current look, already resolved. Plain data. The Material colour scheme is built
 * from it (`Look.colorScheme()` in Theme.kt). A look is Dark or Light, the Pure black switch (Dark) and one of eight themes.
 */
data class Look(
    val dark: Boolean,
    /** Whether the page is black (Dark only): the old AMOLED. */
    val pureBlack: Boolean,
    /** The theme's name (one of `THEMES`). */
    val themeName: String,
    /** The page (the theme's ground), the raised surfaces under cards and boxes, and the colour of text and of quiet text. */
    val page: Color,
    val raised: Color,
    val higher: Color,
    val text: Color,
    val muted: Color,
    /** The accent on a dark background, then on a light one. */
    val accent: Pair<Color, Color>,
    /** The calendar, body figure and chart shading, least to most: four steps of the accent (greys for Graphite) from dim to bright. */
    val scale: List<Color>,
    /** The colours of a chart's lines when it has several, for this look: the accent, then the theme's family (see [SERIES]). */
    val series: List<Color> = emptyList(),
    /** The colour of text and icons on an accent fill. */
    val ink: Color,
    /** The theme's light with its alpha: drawn behind the top of a tab page. */
    val ambient: Color,
    /** The fill of a card (the ground's tint at 5.5 % in Dark, white in Light) and of a tile (4.5 %), solid. */
    val card: Color,
    val tile: Color,
    /** The colour the theme lightens its surfaces with. */
    val tint: Color,
    /** The theme's own good and bad colours for this mode (Round 34): done and ready, failure and fatigued; and [pr], the colour of a PR mark standing on a page (Round 41, [prMarkColour]). */
    val good: Color,
    val bad: Color,
    val pr: Color,
    /** Whether the meaning colours are the blue-to-orange set (kv `theme.cbsafe`). */
    val colourBlindSafe: Boolean = false,
)

/** [colour] at [alpha] laid over [base], blended in sRGB like a translucent fill (Compose's `lerp` blends in Oklab, which makes a few per cent of white far too dark on black). */
fun over(colour: Color, alpha: Float, base: Color): Color = colour.copy(alpha = alpha).compositeOver(base)

/** The page: what [Look.page] is, under the name the remake's spec uses. */
val Look.ground: Color get() = page

/** The accent as it is drawn on this look's page. */
val Look.orange: Color get() = if (dark) accent.first else accent.second

/** The colour scale of an accent: four steps from dim to bright, from the page (Dark) or from white (Light) up to the accent itself (B3). */
fun accentScale(accent: Pair<Color, Color>, dark: Boolean, page: Color): List<Color> =
    if (dark) listOf(0.28f, 0.5f, 0.75f, 1f).map { lerp(page, accent.first, it) }
    else listOf(0.3f, 0.5f, 0.75f, 1f).map { lerp(Color.White, accent.second, it) }

/**
 * Round 22, Graphite in Light. Its accent is near-black, so everything made by tinting with it (the boxes `over(accent, 0.16, white)`, the raised step, the
 * page) comes out a flat, dark grey and the shared tokens fall short. The page takes 5.5 % (card against page 1.11 : 1, as Apple's grouped grey is), the quiet
 * text is darkened to 4.5 : 1 on the set boxes (the darkest surface text sits on), and the four steps of the calendar, body figure and bars start at 3 : 1
 * against page and card (they began at 1.9 : 1, as light as the figure's untrained grey) and keep 1.6 : 1 or more between steps.
 */
val GRAPHITE_LIGHT_SCALE = listOf(Color(0xFF8A8A8A), Color(0xFF626262), Color(0xFF3E3E3F), Color(0xFF1A1A1C))

/**
 * The look for a stored choice: [theme] is `dark`, `light` or `phone` (follows [systemDark]); [pureBlack] only matters in Dark; [accent] is a
 * theme's name in `THEMES` (anything else is Graphite). Round 34: Dark and Light are each the theme's own colours (page, card, text, quiet text, accent,
 * ink, good, bad, PR, series); the Dark card is the proposal's (the tint at 5.5 % over the ground), the tile 4.5 % and the higher step 10 % of the same
 * tint; with Pure black the page is black and the same tint lies over it. In Light the card and tile are white.
 */
fun resolveLook(theme: String = "dark", pureBlack: Boolean = false, accent: String = "Graphite", systemDark: Boolean = false, colourBlindSafe: Boolean = false): Look {
    val dark = when (theme) { "light" -> false; "phone" -> systemDark; else -> true }
    val name = if (accent in THEMES) accent else "Graphite"
    val def = THEMES.getValue(name)
    val m = if (dark) def.dark else def.light
    val colours = def.dark.accent to def.light.accent
    val black = dark && pureBlack
    val graphiteLight = !dark && name == "Graphite"
    val page = if (black) Color.Black else m.page
    val raised = if (dark) over(def.tint, 0.055f, page) else Color.White
    val tile = if (dark) over(def.tint, 0.045f, page) else Color.White
    val higher = if (dark) over(def.tint, 0.10f, page) else over(def.light.accent, 0.10f, Color.White)
    val ambient = if (dark) def.ambient else def.light.accent.copy(alpha = def.ambient.alpha / 2f)
    return Look(
        dark = dark, pureBlack = black, themeName = name, page = page, raised = raised, higher = higher,
        text = m.text, muted = m.muted,
        accent = colours, scale = if (graphiteLight) GRAPHITE_LIGHT_SCALE else accentScale(colours, dark, page),
        series = listOf(m.accent) + m.series, ink = m.ink, ambient = ambient,
        card = raised, tile = tile, tint = def.tint, good = m.good, bad = m.bad, pr = prMarkColour(dark, name), colourBlindSafe = colourBlindSafe,
    )
}

/** What the shared pieces read: the card, the button, the charts and the calendar all follow it. */
val LocalLook = staticCompositionLocalOf { resolveLook() }

/** The look [t] of the way from [a] to [b]: every colour blended, the words (Dark or Light, the theme's name) those of [b]. Used to cross-fade a change of look. */
fun lerpLook(a: Look, b: Look, t: Float): Look = when {
    t <= 0f -> a
    t >= 1f -> b
    else -> b.copy(
        page = lerp(a.page, b.page, t), raised = lerp(a.raised, b.raised, t), higher = lerp(a.higher, b.higher, t),
        text = lerp(a.text, b.text, t), muted = lerp(a.muted, b.muted, t),
        accent = lerp(a.accent.first, b.accent.first, t) to lerp(a.accent.second, b.accent.second, t),
        scale = b.scale.mapIndexed { i, c -> lerp(a.scale.getOrElse(i) { c }, c, t) },
        series = b.series.mapIndexed { i, c -> lerp(a.series.getOrElse(i) { c }, c, t) },
        ink = lerp(a.ink, b.ink, t), good = lerp(a.good, b.good, t), bad = lerp(a.bad, b.bad, t), pr = lerp(a.pr, b.pr, t), ambient = lerp(a.ambient, b.ambient, t), card = lerp(a.card, b.card, t), tile = lerp(a.tile, b.tile, t), tint = lerp(a.tint, b.tint, t),
    )
}

/**
 * The PR plaque (I-151, decided 2026-11-30, built Round 42): midnight navy and luminous gold, the same in every theme (a PR has no colour of its own any more).
 * On a dark page the pill is flat gold ([PR_GOLD]) with navy text ([PR_NAVY]) and a warm glow ([PR_GLOW]); on a light page it is flat navy with gold text ([PR_GOLD_TEXT]), a faint
 * gold halo and a quiet gold wash over the PR row ([PR_WASH]). Saffron Dark takes the navy pill too: its accent is a gold 1.9 (Oklab x 100) from the pill's.
 */
const val PR_GOLD = 0xFFFFC83DL
const val PR_GOLD_TEXT = 0xFFFFD147L
const val PR_NAVY = 0xFF151B36L
const val PR_GLOW = 0xFFFF8A00L
const val PR_WASH = 0xFFF5B82EL

/** Whether the plaque is the navy pill with gold text: every Light look, and Saffron Dark. */
val Look.prNavy: Boolean get() = !dark || themeName == "Saffron"

/** The plaque's fill and the colour of what is written on it. */
val Look.prFill: Color get() = Color(if (prNavy) PR_NAVY else PR_GOLD)
val Look.prInk: Color get() = Color(if (prNavy) PR_GOLD_TEXT else PR_NAVY)

/** The colour of a PR mark that stands on the page or a card rather than on the plaque (a star, a count, a dot): gold on a dark page, navy on a light one. */
fun prMarkColour(dark: Boolean, theme: String): Color = Color(if (!dark) PR_NAVY else if (theme == "Saffron") PR_GOLD_TEXT else PR_GOLD)

/** The colour of a PR mark in this look (see [prMarkColour]). */
val Look.prColour: Color get() = pr
