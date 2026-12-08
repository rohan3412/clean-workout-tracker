package clean.core

import kotlin.math.abs

/**
 * The 1.1.0 look: Dark, Light or Phone, a Pure black background switch (Dark only) and one accent of six. This file is the pure part:
 * what the stored options of an older version turn into. The app writes the result once at start-up ([migrateLook]) and then ignores
 * the old keys (`theme.preset`, `theme.mix.*`, `accent`, `palette`, `background`, `theme`, `mono.*`, `theme.day` ...).
 */
const val LOOK_THEME_KEY = "look.theme"
const val LOOK_BLACK_KEY = "look.black"
const val LOOK_ACCENT_KEY = "look.accent"

/** Written with the new keys so the migration never runs twice, whatever the user changes afterwards. */
const val LOOK_DONE_KEY = "look.v1"

/** The theme choices as stored: `dark`, `light`, `phone`. */
val LOOK_THEMES = listOf("dark", "light", "phone")

/** The six accents of 1.1.0's first look, blue first: what `look.accent` held before [LOOK_V2_KEY]. */
val OLD_ACCENT_CHOICES = listOf("Blue", "Teal", "Green", "Orange", "Pink", "Purple")

/** The eight themes of the first 1.1.0 remake (until Round 34), Graphite first: what `look.accent` held between [LOOK_V2_KEY] and [LOOK_V3_KEY]. */
val OLD_THEME_CHOICES = listOf("Graphite", "Ember", "Crimson", "Moss", "Ocean", "Plum", "Ice", "Rose")

/** The twelve themes of Round 34 (until Round 42), Graphite first: what `look.accent` held between [LOOK_V3_KEY] and [LOOK_V4_KEY]. */
val TWELVE_THEME_CHOICES = listOf("Graphite", "Slate", "Crimson", "Ember", "Saffron", "Green", "Teal", "Lagoon", "Cobalt", "Iris", "Orchid", "Rose")

/** The eight themes (Round 42), Graphite first and the default, then the warm neutral and the colour wheel: what `look.accent` holds now. */
val ACCENT_CHOICES = listOf("Graphite", "Sand", "Crimson", "Saffron", "Chartreuse", "Teal", "Cobalt", "Iris")

/** Written with the theme name so the second migration (six accents to eight themes) never runs twice. */
const val LOOK_V2_KEY = "look.v2"

/** The theme an old accent becomes: Blue is Graphite, Teal Ice, Green Moss, Orange Ember, Pink Rose, Purple Plum; a theme name stays; anything else, or none, is Graphite. */
fun themeFor(old: String?): String = when (val name = old?.trim()) {
    "Blue" -> "Graphite"; "Teal" -> "Ice"; "Green" -> "Moss"; "Orange" -> "Ember"; "Pink" -> "Rose"; "Purple" -> "Plum"
    in OLD_THEME_CHOICES, in TWELVE_THEME_CHOICES -> name!!
    else -> "Graphite"
}

/** Written with the twelve-theme names so the third migration (eight themes to twelve, Round 34) never runs twice. */
const val LOOK_V3_KEY = "look.v3"

/** Round 34: what an eight-theme name becomes. Moss is Green, Ocean Cobalt, Ice Lagoon, Plum Iris; Rose (now a pale blush), Ember, Crimson and Graphite keep their names. */
fun twelveThemeFor(old: String?): String = when (val name = old?.trim()) {
    "Moss" -> "Green"; "Ocean" -> "Cobalt"; "Ice" -> "Lagoon"; "Plum" -> "Iris"
    in TWELVE_THEME_CHOICES -> name!!
    else -> "Graphite"
}

/** Written with the eight-theme names so the fourth migration (twelve themes to eight, Round 42) never runs twice. */
const val LOOK_V4_KEY = "look.v4"

/**
 * Round 42: what a twelve-theme name becomes now that Slate, Ember, Green, Lagoon, Orchid and Rose are gone: the nearest by hue. Slate is Graphite, Ember Saffron, Green Chartreuse,
 * Lagoon Teal, Orchid Iris and Rose Crimson; the eight that stay keep their names; anything else is Graphite.
 */
fun eightThemeFor(old: String?): String = when (val name = old?.trim()) {
    "Slate" -> "Graphite"; "Ember" -> "Saffron"; "Green" -> "Chartreuse"; "Lagoon" -> "Teal"; "Orchid" -> "Iris"; "Rose" -> "Crimson"
    in ACCENT_CHOICES -> name!!
    else -> "Graphite"
}

/** The entries to write once after [migrateTwelveThemes]: the accent in eight-theme names and the marker; null when it has already run. Every background still exists, so none changes. */
fun migrateEightThemes(options: Map<String, String>): Map<String, String>? {
    if (LOOK_V4_KEY in options) return null
    return mapOf(LOOK_ACCENT_KEY to eightThemeFor(options[LOOK_ACCENT_KEY]), LOOK_V4_KEY to "1")
}

/** Round 34: the old background ids that no longer exist, as the id they become (`theme` is "Theme's own"). Blueprint is Grid, Marks is Plus, Default is Plain; a dropped one follows the theme. */
fun twelveBackgroundFor(old: String?): String? = when (old) {
    null, "theme" -> old
    "blueprint" -> "grid"; "marks" -> "plus"; "default" -> "plain"
    "plain", "pools", "corner", "dots", "grid", "plus", "topo", "studio", "paper", "photo", "hatch", "stripes", "rings" -> old
    else -> "theme"
}

/** The entries to write once after [migrateLookTheme]: the accent in twelve-theme names, the background id, and the marker; null when it has already run. */
fun migrateTwelveThemes(options: Map<String, String>): Map<String, String>? {
    if (LOOK_V3_KEY in options) return null
    val out = linkedMapOf(LOOK_ACCENT_KEY to twelveThemeFor(options[LOOK_ACCENT_KEY]), LOOK_V3_KEY to "1")
    twelveBackgroundFor(options["look.background"])?.let { out["look.background"] = it }
    return out
}

/** The entries to write once, after [migrateLook]: the stored accent as a theme name and the marker; null when it has already run. */
fun migrateLookTheme(options: Map<String, String>): Map<String, String>? {
    if (LOOK_V2_KEY in options) return null
    return mapOf(LOOK_ACCENT_KEY to themeFor(options[LOOK_ACCENT_KEY]), LOOK_V2_KEY to "1")
}

/** A colour's hue in degrees, 0 to 360 (0 for a grey). */
fun hueOfRgb(r: Int, g: Int, b: Int): Float {
    val max = maxOf(r, g, b)
    val d = (max - minOf(r, g, b)).toFloat()
    if (d == 0f) return 0f
    return when (max) {
        r -> 60f * (((g - b) / d + 6f) % 6f)
        g -> 60f * ((b - r) / d + 2f)
        else -> 60f * ((r - g) / d + 4f)
    }
}

/** The hue of each accent that was ever on offer (its shade on a dark page), for finding the nearest of the six. */
private val ACCENT_HUES: Map<String, Float> = mapOf(
    "Blue" to hueOfRgb(0x8A, 0xB4, 0xFF), "Teal" to hueOfRgb(0x5F, 0xD4, 0xD0), "Green" to hueOfRgb(0x6F, 0xD3, 0x9A),
    "Orange" to hueOfRgb(0xFF, 0xB0, 0x68), "Pink" to hueOfRgb(0xFF, 0x9E, 0xC4), "Purple" to hueOfRgb(0xC4, 0xA5, 0xFF),
    "Red" to hueOfRgb(0xFF, 0x8A, 0x80),
)

private fun hueGap(a: Float, b: Float): Float = abs(a - b).let { if (it > 180f) 360f - it else it }

private fun nearestOfSix(hue: Float): String = OLD_ACCENT_CHOICES.minBy { hueGap(hue, ACCENT_HUES.getValue(it)) }

/**
 * The accent of the six an old stored accent becomes: itself when it is one of the six; otherwise the nearest by hue (an old Red, or a
 * colour typed as `#AARRGGBB` or `#RRGGBB`); Blue for a grey, for Ink, or for anything unreadable.
 */
fun accentFor(old: String?): String {
    val name = old?.trim().orEmpty()
    if (name in OLD_ACCENT_CHOICES) return name
    if (name == "Red") return nearestOfSix(ACCENT_HUES.getValue("Red"))
    if (!name.startsWith("#")) return "Blue"
    val hex = name.drop(1).let { if (it.length == 8) it.drop(2) else it }
    val rgb = hex.takeIf { it.length == 6 }?.toIntOrNull(16) ?: return "Blue"
    val r = (rgb shr 16) and 0xFF
    val g = (rgb shr 8) and 0xFF
    val b = rgb and 0xFF
    if (maxOf(r, g, b) - minOf(r, g, b) < 30) return "Blue"
    return nearestOfSix(hueOfRgb(r, g, b))
}

/** What an old look became: the theme (`dark`, `light`, `phone`), whether the page is pure black, and the accent. */
data class MigratedLook(val theme: String, val pureBlack: Boolean, val accent: String)

/**
 * The 1.1.0 look for the old stored [options]. The preset decides: `amoled` is Dark with pure black, `dark` Dark, `light` Light, `mono`
 * and `linen` Dark, `daynight` Phone; no preset (or one that is unknown, such as a saved look) is `amoled`, which was the default.
 * The older single options still on top of a preset are honoured as the user saw them: `theme` (`Light`, `Dark`, `System` become
 * Light, Dark, Phone) and, for a dark look, `background` (`Black` or `Dark grey`). A Light look has no pure black. The accent is
 * [accentFor] of the stored `accent`, else the preset's own (orange in `light` and `linen`, blue otherwise). Never throws.
 */
fun migratedLook(options: Map<String, String>): MigratedLook {
    val preset = options["theme.preset"]?.takeIf { it in setOf("amoled", "dark", "light", "mono", "linen", "daynight") } ?: "amoled"
    var theme = when (preset) { "light" -> "light"; "daynight" -> "phone"; else -> "dark" }
    var black = preset == "amoled"
    if (preset != "daynight") when (options["theme"]) {
        "Light" -> theme = "light"
        "Dark" -> theme = "dark"
        "System" -> theme = "phone"
    }
    if (theme != "light") when (options["background"]) {
        "Black" -> black = true
        "Dark grey" -> black = false
    }
    if (theme == "light") black = false
    val own = if (preset == "light" || preset == "linen") "Orange" else "Blue"
    val accent = options["accent"]?.let { accentFor(it) } ?: own
    return MigratedLook(theme, black, accent)
}

/**
 * The entries to write at start-up, or null when it has already run ([LOOK_DONE_KEY] present). A phone with none of the older look
 * keys (a new install) gets only the marker, so the defaults (Dark, pure black off, Blue) apply.
 */
fun migrateLook(options: Map<String, String>): Map<String, String>? {
    if (LOOK_DONE_KEY in options) return null
    val had = listOf("theme.preset", "accent", "palette", "background", "theme").any { it in options }
    if (!had) return mapOf(LOOK_DONE_KEY to "1")
    val look = migratedLook(options)
    return mapOf(LOOK_THEME_KEY to look.theme, LOOK_BLACK_KEY to if (look.pureBlack) "on" else "off", LOOK_ACCENT_KEY to look.accent, LOOK_DONE_KEY to "1")
}
