package clean.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import clean.app.platform.LocalPlatform
import clean.app.ui.theme.SmallShape
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** B12 (MF-9): the machine photo's path for [exercise] on the active profile, or null. Off the main thread. */
suspend fun AppModel.machinePhotoOf(exercise: String): String? {
    val id = activeId.value ?: return null
    return withContext(ioDispatcher) { platform.machinePhotoPath(id, exercise) }
}

/**
 * Files the picture at [source] as [exercise]'s machine photo (replacing one); [camera] says it is the camera's temporary file, which goes afterwards.
 * [done] gets the new path, or null when it could not be filed (the old photo is then still there).
 */
fun AppModel.setMachinePhoto(exercise: String, source: String, camera: Boolean, done: (String?) -> Unit = {}) {
    val id = activeId.value ?: return
    viewModelScope.launch {
        val ok = withContext(ioDispatcher) { platform.setMachinePhoto(id, exercise, source).also { if (camera) platform.discardStaged(source) } }
        if (!ok) message = "That could not be read as a photo"
        done(machinePhotoOf(exercise))
    }
}

/** Takes [exercise]'s machine photo off the phone. */
fun AppModel.removeMachinePhoto(exercise: String, done: () -> Unit = {}) {
    val id = activeId.value ?: return
    viewModelScope.launch {
        withContext(ioDispatcher) { platform.removeMachinePhoto(id, exercise) }
        message = "Machine photo removed"
        done()
    }
}

/** The exercise page's "Machine photo" (Info tab): the user's own picture of the machine or its seat setting, small, tapping it opens it full screen; Replace and Remove. */
@Composable
fun MachinePhotoSection(model: AppModel, name: String) {
    val platform = LocalPlatform.current
    val id = model.activeId.collectAsState().value
    var path by remember(id, name) { mutableStateOf<String?>(null) }
    var thumb by remember(id, name) { mutableStateOf<ImageBitmap?>(null) }
    var adding by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf(false) }
    var full by remember { mutableStateOf(false) }
    LaunchedEffect(id, name) { path = model.machinePhotoOf(name) }
    LaunchedEffect(path) { thumb = path?.let { decodeThumb(platform, it, 640, false) } }
    val pick = platform.rememberPhotoPicker(false) { picked -> picked.firstOrNull()?.let { model.setMachinePhoto(name, it, false) { p -> if (p != null) path = p } } }
    val take = platform.rememberCamera { shot -> shot?.let { model.setMachinePhoto(name, it, true) { p -> if (p != null) path = p } } }
    Section("Machine photo", Modifier.settleNext(), spacing = Space.s) {
        thumb?.let { image ->
            Image(
                image, "Your photo of the machine for $name. Opens full screen.",
                Modifier.fillMaxWidth().heightIn(max = 180.dp).clip(SmallShape).clickable(role = Role.Button) { full = true }.testTag("machine photo"),
                contentScale = ContentScale.Fit,
            )
        }
        if (path == null) Text("Which machine, and the seat or pin setting you use. Kept on this phone and in your backup.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            TextButton(onClick = { adding = true }, modifier = Modifier.testTag("machine photo add")) { Text(if (path == null) "Add a photo" else "Replace") }
            if (path != null) TextButton(onClick = { asking = true }, modifier = Modifier.testTag("machine photo remove")) { Text("Remove", color = MaterialTheme.colorScheme.error) }
        }
    }
    if (adding) Sheet({ adding = false }, "Machine photo") {
        SheetRow("Take a photo", CleanIcons.Face) {
            adding = false
            if (!take()) model.message = "There is no camera app on this phone"
        }
        SheetRow("Choose from the phone", CleanIcons.Add) { adding = false; pick() }
    }
    if (asking) CleanDialog(
        onDismissRequest = { asking = false },
        title = { Text("Remove the photo?") },
        text = { Text("The photo of the machine for $name is deleted from this phone.") },
        dismissButton = { TextButton({ asking = false }) { Text("Keep") } },
        confirmButton = { TextButton({ asking = false; model.removeMachinePhoto(name) { path = null; thumb = null } }) { Text("Remove", color = MaterialTheme.colorScheme.error) } },
    )
    if (full) MachinePhotoFull(path, name) { full = false }
}

/** The photo at the size of the screen on black; a tap anywhere puts it away. Decoded off the main thread, not kept. */
@Composable
private fun MachinePhotoFull(path: String?, name: String, onClose: () -> Unit) {
    val platform = LocalPlatform.current
    var bitmap by remember(path) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(path) { bitmap = path?.let { withContext(ioDispatcher) { platform.decodeStored(it, platform.screenLongSidePx, light = false) } } }
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black).clickable(onClickLabel = "Close", onClick = onClose).statusBarsPadding().testTag("machine photo full"), contentAlignment = Alignment.Center) {
            bitmap?.let { Image(it, "Your photo of the machine for $name. Tap to close.", Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
        }
    }
}
