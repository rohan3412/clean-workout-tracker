package clean.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import clean.app.ui.theme.LocalCleanColors
import clean.core.time.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import clean.app.data.Profile
import clean.core.shortNumber

/**
 * Editing the profile (name, units, height), opened from the Profile page ("Edit", Height); switching is [ProfileSwitchDialog]. It used to be the
 * first page of Settings; since 1.1.0 Settings has no Profile heading.
 */
@Composable
fun ProfileEditDialog(model: AppModel, onClose: () -> Unit) {
    val profiles by model.profiles.collectAsState()
    val profile by model.profile.collectAsState()
    CleanDialog(
        onDismissRequest = onClose,
        title = { Text("Profile") },
        text = {
            Column(Modifier.dismissKeyboardOnTap().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                profile?.let { p ->
                    var name by remember(p.id) { mutableStateOf(p.name) }
                    var height by remember(p.id) { mutableStateOf(p.heightCm?.let(::shortNumber) ?: "") }
                    CleanTextField(name, { name = it; if (it.isNotBlank()) model.setProfileName(p.id, it.trim()) }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                        Text("Weights in")
                        Choice(listOf("kg", "lb"), p.unit, { it }) { model.setProfileUnit(p.id, it) }
                    }
                    CleanTextField(
                        height, { height = it; model.setProfileHeight(p.id, parseNumber(it)) },
                        label = { Text("Height (cm)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), keyboardActions = clearFocusOnDone(), modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Done") } },
    )
}

/**
 * Switch profile (Rohan, 2026-12-15; B10 mockup 10): the profiles with what each holds ("812 workouts · last 3 days ago"), the current one marked; tapping one
 * switches to it (asking first when a workout is running). Each has a menu: Rename, Back up this profile, Delete. New profile asks a name and makes it there
 * and then, switched to; a name another profile has is refused where it is typed. Delete says what goes, offers a backup first, and is confirmed by sliding.
 */
@Composable
fun ProfileSwitchDialog(model: AppModel, onClose: () -> Unit) {
    val profiles by model.profiles.collectAsState()
    val profile by model.profile.collectAsState()
    var adding by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Profile?>(null) }
    var renaming by remember { mutableStateOf<Profile?>(null) }
    val summaries = remember { mutableStateMapOf<Long, AppModel.ProfileSummary>() }
    LaunchedEffect(profiles) { for (p in profiles) summaries[p.id] = model.profileSummary(p.id) }
    val taken = adding && name.isNotBlank() && model.profileNameTaken(name)
    fun create() { if (name.isNotBlank() && !taken) { model.createProfile(name.trim()); onClose() } }
    CleanDialog(
        onDismissRequest = onClose,
        title = { Text("Switch profile") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                for (p in profiles) {
                    var menu by remember { mutableStateOf(false) }
                    val summary = summaries[p.id]
                    Row(Modifier.fillMaxWidth().testTag("profile ${p.name}"), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clickable { if (p.id != profile?.id) model.requestSwitch(p.id); onClose() }.minTouch()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                                Text(p.name, fontWeight = FontWeight.SemiBold)
                                if (p.id == profile?.id) Text("Active", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            if (summary != null) Text(
                                plural(summary.workouts, "workout") + (summary.last?.let { " · last ${lastDoneWords(it)}" } ?: ""),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Box {
                            IconButton(onClick = { menu = true }, modifier = Modifier.testTag("profile menu ${p.name}")) { Icon(CleanIcons.More, "Options for ${p.name}") }
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem({ Text("Rename") }, { menu = false; renaming = p })
                                DropdownMenuItem({ Text("Back up this profile") }, { menu = false; model.backUpProfile(p.id) })
                                if (profiles.size > 1) DropdownMenuItem({ Text("Delete", color = LocalCleanColors.current.danger) }, { menu = false; deleting = p })
                            }
                        }
                    }
                }
                if (adding) {
                    CleanTextField(
                        name, { name = it }, label = { Text("New profile's name") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        keyboardActions = KeyboardActions(onDone = { create() }),
                    )
                    if (taken) Text("${name.trim()} already exists", Modifier.testTag("name taken"), style = MaterialTheme.typography.bodySmall, color = LocalCleanColors.current.danger)
                }
                else QuietButton("New profile", { adding = true }, Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            if (adding) TextButton(enabled = name.isNotBlank() && !taken, onClick = { create() }) { Text("Create") }
            else TextButton(onClick = onClose) { Text("Close") }
        },
        dismissButton = if (adding) ({ TextButton(onClick = { adding = false; name = "" }) { Text("Cancel") } }) else null,
    )
    renaming?.let { p ->
        var text by remember(p.id) { mutableStateOf(p.name) }
        val clash = text.isNotBlank() && model.profileNameTaken(text, p.id)
        CleanDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Rename ${p.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    CleanTextField(text, { text = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (clash) Text("${text.trim()} already exists", style = MaterialTheme.typography.bodySmall, color = LocalCleanColors.current.danger)
                }
            },
            confirmButton = { TextButton(enabled = text.isNotBlank() && !clash, onClick = { model.setProfileName(p.id, text.trim()); renaming = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Cancel") } },
        )
    }
    deleting?.let { p ->
        val summary = summaries[p.id]
        val other = profiles.firstOrNull { it.id != p.id }
        CleanDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete ${p.name}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Text(
                        (if (summary == null) "Its workouts and measurements" else "${plural(summary.workouts, "workout")}, ${plural(summary.weighIns, "weigh-in")} and ${plural(summary.templates, "template")}") +
                            ", with its photos, goals and settings, are removed from this phone." +
                            (if (profile?.id == p.id && other != null) " ${other.name} is shown instead." else ""),
                    )
                    QuietButton("Back up first", { model.backUpProfile(p.id) }, Modifier.fillMaxWidth().testTag("back up first"))
                    val empty = summary != null && summary.workouts == 0 && summary.weighIns == 0 && summary.templates == 0
                    if (empty) MainButton("Delete ${p.name}", { model.deleteProfile(p.id); deleting = null }, Modifier.fillMaxWidth())
                    else SlideToConfirm("Slide to delete ${p.name}", "Delete ${p.name} and everything in it", { model.deleteProfile(p.id); deleting = null }, Modifier.fillMaxWidth())
                    Text("Its backups in the backup folder stay.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

/** "3 days ago" for a recent workout, else its date (the date of a workout start, `yyyy-MM-dd HH:mm:ss`). */
private fun lastDoneWords(date: String): String {
    val at = parseDate(date) ?: return date
    return clean.core.relativeTime(at, clean.core.currentLocalDateTime()) ?: prettyDay(date)
}
