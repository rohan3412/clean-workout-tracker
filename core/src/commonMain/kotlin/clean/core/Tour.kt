package clean.core

/*
 * The tour (the user's pick, 2026-11-30: a spotlight on the real screens, offered after the intro and from Settings, About and help). Rebuilt 2026-12-03 at the
 * user's word ("no smooth transitions and it stays on the home page, there is no showing of the workout page"): six steps, every one lighting a part of a
 * screen. The first two are on Home; the other four are on a practice workout that grows out of the plus, made up for the tour and never stored.
 */

/** One step of the tour: what it is called, what it says, the part of the screen it lights ([target], a key the screen registers), and whether that is on the practice workout ([onWorkout]). */
data class TourStep(val title: String, val text: String, val target: String, val onWorkout: Boolean = false)

/** The keys a screen registers for the tour to light. */
object TourTarget {
    const val TABS = "tabs"
    const val PLUS = "plus"
    /** The practice workout's first set: its weight and reps boxes. */
    const val SET_FIELDS = "set fields"
    /** The same set's tick box. */
    const val SET_TICK = "set tick"
    /** The rest bar that comes up when the set is ticked. */
    const val REST = "rest"
    /** The workout's Finish button. */
    const val FINISH = "finish"
}

/** The step that ticks the practice set, so its rest is running from there on. */
const val TOUR_REST_STEP = 4

val TOUR_STEPS: List<TourStep> = listOf(
    TourStep("Four tabs", "Home is today, Progress is your history and charts, the Library holds the exercises, and Profile is you and your body.", TourTarget.TABS),
    TourStep("Start a workout here", "Tap + to start from a template or from nothing. Each exercise fills in what you lifted last time.", TourTarget.PLUS),
    TourStep("Type the weight and reps", "This is a practice workout, so nothing here is saved. Tap a box and the number pad comes up. An empty box takes last time's number.", TourTarget.SET_FIELDS, onWorkout = true),
    TourStep("Tick the set", "Tick it when the set is done. Tap a number or a name anywhere to see where it comes from.", TourTarget.SET_TICK, onWorkout = true),
    TourStep("The rest timer starts itself", "Ticking a working set starts a rest. Switch on Alert outside the app in Settings and it rings even with the screen off.", TourTarget.REST, onWorkout = true),
    TourStep("Finish and see your records", "Finish saves the workout and shows how it went. A new personal record gets the plaque, like this set.", TourTarget.FINISH, onWorkout = true),
)

/**
 * What the plus step says when a workout is already running: the plus is then the running workout's pill, so "Tap +" would point at something
 * that is not there (2026-12-03, the tour taken from Settings during a workout).
 */
const val TOUR_PLUS_RUNNING_TEXT = "Your workout in progress waits here; tap it to go back. When none is running this is the +, which starts one from a template or from nothing."

/** Where a step's card sits: at the top of the screen, in the middle (nothing lit, as for the offer), or at the bottom. */
enum class TourCardPlace { TOP, MIDDLE, BOTTOM }

/**
 * Where the card goes so it never covers the lit part: on the side of it with room for the card (the screen less [safeTop] and [safeBottom], with [margin]
 * from the screen's edge and from the lit part), the roomier side when both have room; when neither has room (a very small screen), the roomier side all
 * the same. Nothing lit is the middle.
 */
fun tourCardPlace(screenHeight: Float, cardHeight: Float, litTop: Float?, litBottom: Float?, safeTop: Float, safeBottom: Float, margin: Float): TourCardPlace {
    if (litTop == null || litBottom == null) return TourCardPlace.MIDDLE
    val above = litTop - safeTop - 2 * margin
    val below = screenHeight - safeBottom - litBottom - 2 * margin
    val aboveFits = above >= cardHeight
    val belowFits = below >= cardHeight
    return when {
        aboveFits && !belowFits -> TourCardPlace.TOP
        belowFits && !aboveFits -> TourCardPlace.BOTTOM
        else -> if (below >= above) TourCardPlace.BOTTOM else TourCardPlace.TOP
    }
}

/** The card's top edge for a [place]: [margin] under the safe top, [margin] over the safe bottom, or centred. */
fun tourCardTop(place: TourCardPlace, screenHeight: Float, cardHeight: Float, safeTop: Float, safeBottom: Float, margin: Float): Float = when (place) {
    TourCardPlace.TOP -> safeTop + margin
    TourCardPlace.BOTTOM -> screenHeight - safeBottom - margin - cardHeight
    TourCardPlace.MIDDLE -> (screenHeight - cardHeight) / 2f
}

/** The lit window ([left], [top], [right], [bottom] grown by [pad] on each side), kept [inset] inside the screen so its ring is never cut off at an edge. */
fun tourSpot(left: Float, top: Float, right: Float, bottom: Float, pad: Float, width: Float, height: Float, inset: Float): FloatArray {
    val l = (left - pad).coerceIn(inset, (width - inset).coerceAtLeast(inset))
    val t = (top - pad).coerceIn(inset, (height - inset).coerceAtLeast(inset))
    val r = (right + pad).coerceIn(l, (width - inset).coerceAtLeast(l))
    val b = (bottom + pad).coerceIn(t, (height - inset).coerceAtLeast(t))
    return floatArrayOf(l, t, r, b)
}
