package clean.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import clean.core.time.*
import kotlinx.datetime.LocalDate

/**
 * The breadcrumb (stage 5 of the program revamp, Rohan's pick: the plain text trail). One part of the trail: [index] is the place in `AppModel.stack` it jumps back
 * to, -1 for the tab the pages were opened over.
 */
data class TrailPart(val label: String, val index: Int)

/** The trail shown for one page: every part up to that page, and what a tap on a part does. */
class Trail(val parts: List<TrailPart>, val jump: (Int) -> Unit)

/** The trail of the page at the top of the stack in `LocalTrail`; null when there is none to show (depth 1 or 2, or a page with no bar). */
val LocalTrail = staticCompositionLocalOf<Trail?> { null }

/** The trail starts to show once the stack is this deep: Back is enough for fewer pages. */
const val TRAIL_FROM_DEPTH = 3

/** The trail down to the page at [upTo] in [stack]: the tab first, then each page, titled by [title]; empty while the stack is shallower than [TRAIL_FROM_DEPTH]. */
fun trailOf(tab: Tab, stack: List<Screen>, upTo: Int = stack.lastIndex, title: (Screen) -> String): List<TrailPart> {
    if (upTo + 1 < TRAIL_FROM_DEPTH) return emptyList()
    return listOf(TrailPart(tab.label, -1)) + (0..upTo).map { TrailPart(title(stack[it]), it) }
}

/**
 * [parts] cut to about [budget] characters (the separators count): when they are too long, the middle ones become one null, drawn as "…", keeping the first (the
 * tab) and as many of the last as fit, at least the current page.
 */
fun fitTrail(parts: List<TrailPart>, budget: Int): List<TrailPart?> {
    fun width(list: List<TrailPart?>) = list.sumOf { (it?.label?.length ?: 1) } + 3 * (list.size - 1)
    if (parts.size <= 2 || width(parts) <= budget) return parts
    for (keep in parts.size - 2 downTo 1) {
        val cut = listOf(parts.first(), null) + parts.takeLast(keep)
        if (width(cut) <= budget || keep == 1) return cut
    }
    return parts
}

/** A page's own title, as its bar shows it. */
fun AppModel.titleOf(screen: Screen): String = when (screen) {
    Screen.Active -> "Workout"
    Screen.Correct -> "Correct workout"
    Screen.Settings -> "Settings"
    Screen.ExerciseSetup -> "Exercise setup"
    is Screen.TemplateEdit -> if (screen.id == null) "New template" else "Edit template"
    is Screen.WorkoutDetail -> shownName(allWorkouts.value.firstOrNull { it.date == screen.date }?.name ?: "")
    is Screen.ExerciseDetail -> screen.name
    Screen.Chart -> "Chart"
    is Screen.Summary -> "Summary"
    is Screen.Week -> "Week of " + (runCatching { prettyDay(LocalDate.parse(screen.monday)) }.getOrDefault(screen.monday))
    is Screen.MeasurementDetail -> screen.file
    is Screen.MuscleDetail -> screen.muscle.label
    is Screen.HeadDetail -> screen.head.label
    is Screen.Routine -> shownName(screen.name)
    is Screen.TemplateStats -> templates.value.firstOrNull { it.id == screen.id }?.name ?: "Template"
    is Screen.ProgramPage -> programs.value.firstOrNull { it.id == screen.id }?.name ?: "Program"
    Screen.Trends -> "Trends"
    Screen.Explore -> "Explore"
    is Screen.Month -> runCatching { YearMonth.parse(screen.month).format(MONTH_TITLE) }.getOrDefault(screen.month)
    is Screen.PrTimeline -> "PR history"
    is Screen.Calendar -> "Calendar"
    Screen.Bmi -> "BMI"
    Screen.TrainingSplit -> "Push, pull, legs"
    Screen.RecentlyDeleted -> "Recently deleted"
    is Screen.Overall -> screen.exercise
    is Screen.Family -> screen.parent
    is Screen.NoteReview -> "Notes to variations"
    Screen.Trophies -> "Trophies"
    Screen.ProgramEras -> "Program PRs"
    Screen.PersonalBests -> "Personal bests"
    Screen.History -> "History"
    Screen.Body -> "Body"
    Screen.Measurements -> "Measurements"
    Screen.Photos, Screen.Moments -> "Photos"
    is Screen.Photo -> "Photo"
    is Screen.PhotoCompare -> "Compare"
    is Screen.YearReview -> "Year in review"
}

/** The trail for [screen], which is in the stack (null when it is not, or the stack is shallow). */
fun AppModel.trailFor(screen: Screen?): Trail? {
    val at = stack.lastIndexOf(screen ?: return null)
    if (at < 0) return null
    val parts = trailOf(tab, stack, at, ::titleOf)
    return if (parts.isEmpty()) null else Trail(parts, ::jumpTo)
}

/** Text of about this many dp per character, for how many characters of trail fit a line. */
private const val CHAR_DP = 7

/** The trail in the top bar: muted parts that jump back when tapped, the current page last in the text colour. */
@Composable
fun Breadcrumb(trail: Trail) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 4.dp).testTag("breadcrumb")) {
        val fitted = fitTrail(trail.parts, (maxWidth.value / CHAR_DP).toInt())
        Row(verticalAlignment = Alignment.CenterVertically) {
            fitted.forEachIndexed { i, part ->
                val last = i == fitted.lastIndex
                if (i > 0) Text("›", Modifier.padding(horizontal = 6.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                when {
                    part == null -> Text("…", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    last -> Text(part.label, Modifier.weight(1f, fill = false).testTag("crumb:here"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    else -> Text(
                        part.label,
                        Modifier.heightIn(min = 40.dp).clickable(onClickLabel = "Go back to ${part.label}") { trail.jump(part.index) }.semantics { role = Role.Button }.testTag("crumb:${part.index}")
                            .padding(vertical = 10.dp),
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
