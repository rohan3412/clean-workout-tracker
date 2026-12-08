package clean.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import clean.app.platform.Platform
import clean.app.ui.theme.cardShape
import clean.core.Change
import clean.core.Release
import clean.core.parseChanges

/** The app's list of changes, `assets/changes.md`, newest version first. */
fun readChanges(platform: Platform): List<Release> =
    runCatching { parseChanges(platform.readBundledText("changes.md") ?: error("no changes file")) }.getOrDefault(emptyList())

/** How many of a version's changes the What's new page gives a place of their own: the first ones in `changes.md`; the rest are under "See everything". */
const val WHATS_NEW_HIGHLIGHTS = 6

/** The first changes of a release, the ones the What's new page shows. */
fun highlightsOf(release: Release): List<Change> = release.changes.take(WHATS_NEW_HIGHLIGHTS)

/** The picture beside a highlight, chosen by the first word of its headline (`Look`, `Progress`, ...); a star when it is none of these. */
fun highlightIcon(title: String): ImageVector = when (title.substringBefore(' ').trimEnd(':', ',').lowercase()) {
    "look" -> CleanIcons.Eye
    "cards" -> CleanIcons.Forward
    "hold" -> CleanIcons.Pin
    "logging" -> CleanIcons.DumbbellLine
    "progress" -> CleanIcons.TabProgress
    "performance" -> CleanIcons.Bolt
    "history", "records" -> CleanIcons.History
    "body" -> CleanIcons.Body
    "backup", "data" -> CleanIcons.Folder
    "timer", "rest" -> CleanIcons.TimerLine
    else -> CleanIcons.Star
}

/**
 * What's new, once after an update (`AppModel.whatsNew`) and from Settings, About: a page over the app, one change at a time (the user's pick
 * "B", 2026-11-30). A big picture in a disc of the accent's tint, the headline and one line, dots that jump to a card, Next, and a Skip until the
 * last card, where Next turns into Continue. Only the running version is ever shown, never the earlier ones. Back closes it, like Skip. Moving between
 * cards is the blink every window has.
 */
@Composable
fun WhatsNewPage(release: Release, backdrop: Backdrop, onClose: () -> Unit) {
    val story = highlightsOf(release).ifEmpty { release.changes }
    var index by rememberSaveable { mutableIntStateOf(0) }
    val last = index >= story.lastIndex
    val motion = LocalMotion.current
    Dialog(onDismissRequest = onClose, properties = fullScreenDialogProperties()) {
        BlinkWindow()
        // The page carries the background, as every page does (Round 36); a clear surface over it, not the flat ground.
        Surface(Modifier.fillMaxSize().drawBackdrop(backdrop).testTag("whatsnew page"), color = androidx.compose.ui.graphics.Color.Transparent) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = Space.l)) {
                Row(Modifier.fillMaxWidth().padding(top = Space.m), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                        Text("What's new", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text("Clean ${release.version}", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    }
                    if (!last) SmallButton("Skip", onClose)
                }
                AnimatedContent(
                    index, Modifier.weight(1f).fillMaxWidth().pointerInput(story.size) {
                        // A swipe is the same as Next or going back one card.
                        var drag = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { drag = 0f },
                            onDragEnd = { if (drag < -80f) index = (index + 1).coerceAtMost(story.lastIndex) else if (drag > 80f) index = (index - 1).coerceAtLeast(0) },
                        ) { _, amount -> drag += amount }
                    },
                    transitionSpec = { Motion.blinkIn(motion) togetherWith Motion.blinkOut(motion) }, label = "whats new",
                ) { i -> Highlight(story[i.coerceIn(0, story.lastIndex)]) }
                Dots(story.size, index, Modifier.align(Alignment.CenterHorizontally)) { index = it }
                MainButton(if (last) "Continue" else "Next", { if (last) onClose() else index += 1 }, Modifier.fillMaxWidth().padding(vertical = Space.m))
            }
        }
    }
}

/** One change on its own card: a picture in a disc of the accent's tint, the headline and the line under it, centred. */
@Composable
private fun Highlight(change: Change) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(120.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(highlightIcon(change.title), null, Modifier.size(54.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(Space.xl))
        Text(change.title, Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        if (change.text.isNotEmpty()) {
            Spacer(Modifier.height(Space.s))
            Text(change.text, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

/** The dots under a story: the card shown is a long one in the accent; a tap on a dot jumps to its card. */
@Composable
private fun Dots(count: Int, at: Int, modifier: Modifier = Modifier, onPick: (Int) -> Unit) {
    Row(modifier.padding(vertical = Space.s), horizontalArrangement = Arrangement.spacedBy(Space.xs), verticalAlignment = Alignment.CenterVertically) {
        for (k in 0 until count) {
            val on = k == at
            Box(
                Modifier.size(width = if (on) 24.dp else 8.dp, height = 8.dp).clip(CircleShape)
                    .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f))
                    .clickable(onClickLabel = "Go to card ${k + 1}") { onPick(k) },
            )
        }
    }
}

/** Every version's changes, newest first, for the What's new page and Settings, About. */
@Composable
fun ChangeList(releases: List<Release>) {
    for (r in releases) {
        Text(r.version + (r.date?.let { "  ·  $it" } ?: ""), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        for (c in r.changes) Text("• " + c.title + if (c.text.isNotEmpty()) ": ${c.text}" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
