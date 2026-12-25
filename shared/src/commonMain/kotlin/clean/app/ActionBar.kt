package clean.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import clean.app.ui.theme.LocalCleanColors
import clean.app.ui.theme.PillShape
import clean.app.ui.theme.buttonShape
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

/** How long Share says "Shared" before the icon comes back. */
const val SHARED_FLASH_MILLIS = 1600L

/**
 * Round 62 (2026-12-21, sheet 15b, variant B), joined up 2026-12-25: the one row of a page's bottom bar that holds its actions. The page's main action is
 * labelled and takes the width left; Edit, Share and Delete are icons in one capsule. A hold on the capsule names the icon under the finger, above it;
 * sliding goes to the next, letting go does it, letting go off the capsule does nothing. Share opens into "✓ Shared" for a moment after [sharedTick] goes up
 * (the page raises it when the thing was sent). Delete grows out of the bin into "[question]  Cancel  Delete" and only the second Delete deletes.
 * The row is one height in all three states, so the bar never moves. Instant in Light and with animations off.
 */
@Composable
fun ActionBar(
    main: String, onMain: () -> Unit, onEdit: () -> Unit, onShare: () -> Unit, sharedTick: Int, onDelete: () -> Unit,
    question: String, modifier: Modifier = Modifier, mainEnabled: Boolean = true,
) {
    var asking by remember { mutableStateOf(false) }
    var shared by remember { mutableStateOf(false) }
    LaunchedEffect(sharedTick) {
        if (sharedTick > 0) { shared = true; delay(SHARED_FLASH_MILLIS); shared = false }
    }
    // How far the question has grown out of the bin: 0 the bin, 1 the whole row.
    val asked = animateFloatAsState(if (asking) 1f else 0f, if (flourishOn()) Motion.ask() else snap(), label = "ask")
    val growing by remember { androidx.compose.runtime.derivedStateOf { asked.value > 0f } }
    val covered by remember { androidx.compose.runtime.derivedStateOf { asked.value >= 1f } }
    val wash = LocalCleanColors.current.danger.copy(alpha = 0.12f)
    // The question's left edge, going from the bin's own to the row's.
    fun edge(width: Float, bin: Float) = (width - bin) * (1f - asked.value)
    Box(modifier.fillMaxWidth().height(52.dp).testTag("action bar")) {
        if (!(asking && covered)) Box(Modifier.drawWithContent {
            if (asked.value <= 0f) drawContent() else clipRect(right = edge(size.width, 48.dp.toPx())) { this@drawWithContent.drawContent() }
        }) { ActionsRow(main, onMain, onEdit, onShare, shared, { asking = true }, mainEnabled) }
        if (asking || growing) Box(Modifier.drawWithContent {
            val left = edge(size.width, 48.dp.toPx())
            val inset = 2.dp.toPx()
            drawRoundRect(wash, Offset(left, inset), Size(size.width - left, size.height - 2 * inset), CornerRadius(size.height / 2f))
            clipRect(left = left) { this@drawWithContent.drawContent() }
            // The second Delete sits where the bin was, so it answers only once the question is all there: a double tap on the bin never deletes.
        }) { AskRow(question, { asking = false }, { if (asking && asked.value >= 1f) { asking = false; onDelete() } }) }
    }
}

@Composable
private fun ActionsRow(main: String, onMain: () -> Unit, onEdit: () -> Unit, onShare: () -> Unit, shared: Boolean, onAsk: () -> Unit, mainEnabled: Boolean) {
    // Which icon a hold is on (-1 for none), each icon's left and right edge in the capsule, and what letting go on it does.
    var held by remember { mutableStateOf(-1) }
    val edges = remember { FloatArray(6) }
    val names = listOf("Edit", if (shared) "Shared" else "Share", "Delete")
    val acts by rememberUpdatedState(listOf(onEdit, { if (!shared) onShare() }, onAsk))
    val haptic = rememberHaptic()
    fun cell(i: Int) = Modifier.onPlaced { edges[2 * i] = it.positionInParent().x; edges[2 * i + 1] = it.positionInParent().x + it.size.width }
    val lit = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        MainButton(main, onMain, Modifier.weight(1f).height(48.dp).testTag("action main"), enabled = mainEnabled)
        Box {
            Row(
                Modifier.height(48.dp).tile(PillShape).testTag("action capsule").pointerInput(Unit) {
                    // Off the capsule by more than a finger's width, up or down, is a change of mind.
                    val off = 48.dp.toPx()
                    fun at(p: Offset) = if (p.y < -off || p.y > size.height + off) -1 else (0..2).firstOrNull { p.x >= edges[2 * it] && p.x < edges[2 * it + 1] } ?: -1
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        // A press that stays put for the long-press time is a hold; anything else is the icon's own tap.
                        val ended = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                            while (true) {
                                val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                if (!c.pressed || (c.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                            }
                            true
                        }
                        if (ended != null) return@awaitEachGesture
                        held = at(down.position)
                        haptic(Haptic.Tick)
                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                event.changes.forEach { it.consume() }
                                val c = event.changes.firstOrNull { it.id == down.id } ?: break
                                val now = at(c.position)
                                if (now != held) { held = now; if (now >= 0) haptic(Haptic.Tick) }
                                if (!c.pressed) { val pick = held; held = -1; if (pick >= 0) acts[pick](); break }
                            }
                        } finally { held = -1 }
                    }
                },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(cell(0).background(if (held == 0) lit else androidx.compose.ui.graphics.Color.Transparent, CircleShape)) { BarIcon(CleanIcons.Edit, "Edit", onEdit, "action edit") }
                Opening(shared, cell(1).background(if (held == 1) lit else androidx.compose.ui.graphics.Color.Transparent, CircleShape)) { done, _ ->
                    if (done) Row(
                        Modifier.height(48.dp).widthIn(min = 48.dp).padding(horizontal = Space.s).testTag("action shared").semantics { contentDescription = "Shared" },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs),
                    ) {
                        Icon(CleanIcons.Check, null, Modifier.size(20.dp), tint = LocalCleanColors.current.done)
                        Text("Shared", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = LocalCleanColors.current.done, maxLines = 1, softWrap = false)
                    } else BarIcon(CleanIcons.Share, "Share", onShare, "action share")
                }
                Box(cell(2).background(if (held == 2) lit else androidx.compose.ui.graphics.Color.Transparent, CircleShape)) { BarIcon(CleanIcons.Delete, "Delete", onAsk, "action delete") }
            }
            if (held >= 0) Popup(remember(held) { AboveCell((edges[2 * held] + edges[2 * held + 1]) / 2f) }) {
                // Clear of the finger: its name in the solid glass every small card uses.
                Box(Modifier.padding(bottom = Space.l).background(MaterialTheme.colorScheme.inverseSurface, PillShape).padding(horizontal = Space.m, vertical = Space.s).testTag("action name")) {
                    Text(names[held], style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.inverseOnSurface, maxLines = 1)
                }
            }
        }
    }
}

/** Puts a popup above the capsule, centred on [x] (px from its left edge) and kept on the screen. */
private class AboveCell(private val x: Float) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset =
        IntOffset((anchorBounds.left + x - popupContentSize.width / 2f).roundToInt().coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)), anchorBounds.top - popupContentSize.height)
}

@Composable
private fun AskRow(question: String, onCancel: () -> Unit, onYes: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(52.dp).padding(start = Space.s), verticalAlignment = Alignment.CenterVertically) {
        Text(question, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        TextButton(onCancel, Modifier.testTag("action cancel"), shape = buttonShape()) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        DangerButton("Delete", onYes, Modifier.testTag("action confirm"))
    }
}

/** A 48 dp round icon button that dips on press like the app's buttons. */
@Composable
private fun BarIcon(icon: ImageVector, label: String, onClick: () -> Unit, tag: String) {
    val source = remember { MutableInteractionSource() }
    val scale by pressScale(source)
    Box(
        Modifier.size(48.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(CircleShape)
            .clickable(source, androidx.compose.foundation.LocalIndication.current, onClick = onClick).testTag(tag)
            .semantics { role = Role.Button; contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
}
