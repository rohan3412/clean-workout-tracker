package clean.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clean.app.ui.theme.LocalCleanColors
import clean.app.ui.theme.buttonShape
import kotlinx.coroutines.delay

/** How long Share says "Shared" before the icon comes back. */
const val SHARED_FLASH_MILLIS = 1600L

/**
 * Round 62 (2026-12-21, sheet 15b, variant B): the one row of a page's bottom bar that holds its actions. The page's main action is labelled and
 * takes the width left; Edit, Share and Delete are icons. Share answers in its own place ("✓ Shared") for a moment after [sharedTick] goes up
 * (the page raises it when the thing was sent). Delete turns the whole row into "[question]  Cancel  Delete" and only the second Delete deletes.
 * The row is one height in all three states, so the bar never moves. Cross-fades only when `LocalMotion` is on.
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
    val motion = LocalMotion.current
    val rowModifier = modifier.fillMaxWidth().height(52.dp).testTag("action bar")
    if (!motion) {
        Box(rowModifier) { if (asking) AskRow(question, { asking = false }, { asking = false; onDelete() }) else ActionsRow(main, onMain, onEdit, onShare, shared, { asking = true }, mainEnabled) }
        return
    }
    AnimatedContent(asking, rowModifier, transitionSpec = { fadeIn(Motion.actionSwap()) togetherWith fadeOut(Motion.actionSwap()) }, label = "action bar") { ask ->
        if (ask) AskRow(question, { asking = false }, { asking = false; onDelete() }) else ActionsRow(main, onMain, onEdit, onShare, shared, { asking = true }, mainEnabled)
    }
}

@Composable
private fun ActionsRow(main: String, onMain: () -> Unit, onEdit: () -> Unit, onShare: () -> Unit, shared: Boolean, onAsk: () -> Unit, mainEnabled: Boolean) {
    Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
        MainButton(main, onMain, Modifier.weight(1f).height(48.dp).testTag("action main"), enabled = mainEnabled)
        BarIcon(CleanIcons.Edit, "Edit", onEdit, "action edit")
        if (shared) {
            // The same height as the icons, so the row does not move; the words are the answer.
            Row(
                Modifier.height(48.dp).widthIn(min = 48.dp).padding(horizontal = Space.s).testTag("action shared")
                    .semantics { contentDescription = "Shared" },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs),
            ) {
                Icon(CleanIcons.Check, null, Modifier.size(20.dp), tint = LocalCleanColors.current.done)
                Text("Shared", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = LocalCleanColors.current.done)
            }
        } else BarIcon(CleanIcons.Share, "Share", onShare, "action share")
        BarIcon(CleanIcons.Delete, "Delete", onAsk, "action delete")
    }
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
