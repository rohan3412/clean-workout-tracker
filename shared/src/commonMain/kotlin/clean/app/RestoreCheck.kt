package clean.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clean.app.platform.LocalPlatform
import clean.app.platform.Platform
import clean.core.AutoBackupFrequency
import clean.core.workoutNotifOn

/** What a backup cannot bring with it: it belongs to the phone (or to this install of the app) and is given again here. */
private enum class Missing(val title: String, val why: String, val action: String?) {
    NOTIFICATIONS("Notifications", "For the rest timer's alert, the workout on the lock screen and your reminders.", "Allow"),
    HEALTH("Health Connect", "You had workouts and weigh-ins sent to it.", "Allow"),
    STEPS("Today's steps", "Home showed your steps, read from Health Connect.", "Allow"),
    FOLDER("Backup folder", "Automatic backups need the folder chosen again.", "Choose"),
    SCREEN_LOCK("Photo lock", "Your photos are locked, and this phone has no screen lock to open them with. Add one in the phone's settings.", null),
}

private suspend fun isMissing(item: Missing, platform: Platform, options: Map<String, String>): Boolean {
    val folder = options[AutoBackupKeys.FOLDER].orEmpty()
    return when (item) {
        Missing.NOTIFICATIONS -> !platform.notificationsPermitted &&
            (workoutNotifOn(options["workout.notif"]) || options["rest.background"] == "on" || !options["remind.days"].isNullOrEmpty())
        Missing.HEALTH -> options["health"] == "on" && platform.healthAvailable() && !platform.healthAllowed()
        Missing.STEPS -> options["health.steps"] == "on" && platform.healthAvailable() && !platform.healthStepsAllowed()
        Missing.FOLDER -> folder.isNotEmpty() && !platform.folderWritable(folder)
        Missing.SCREEN_LOCK -> options["photos.lock"] == "on" && !platform.canAuthenticate
    }
}

/**
 * Shown once after a restore, before the app: what this phone still has to be asked for, each with its own button, all of it skippable.
 * With nothing to ask it closes itself.
 */
@Composable
fun RestoreCheckScreen(model: AppModel) {
    val platform = LocalPlatform.current
    val options by model.options.collectAsState()
    // What was missing when the page opened; a row stays, marked done, once it has been given.
    var asked by remember { mutableStateOf<List<Missing>?>(null) }
    var left by remember { mutableStateOf(emptySet<Missing>()) }
    var again by remember { mutableIntStateOf(0) }
    // Android stops showing its prompt after two refusals, so after one the button goes to the phone's settings instead.
    var refused by remember { mutableStateOf(false) }
    LaunchedEffect(model.loaded, options, again, model.permissionChecks) {
        if (!model.loaded || options.isEmpty()) return@LaunchedEffect
        val rows = asked ?: Missing.entries.filter { isMissing(it, platform, options) }
        if (asked == null) {
            // The scheduled backup is the phone's own job and did not come with the data.
            platform.scheduleAutoBackup(AutoBackupFrequency.of(options[AutoBackupKeys.FREQ]))
            if (rows.isEmpty()) { model.closeRestoreCheck(); return@LaunchedEffect }
        }
        left = rows.filter { isMissing(it, platform, options) }.toSet()
        asked = rows
    }
    val notifications = platform.rememberNotificationPermissionRequest { granted ->
        if (!granted) refused = true
        again++
    }
    val health = platform.rememberHealthPermissionRequest(false) { again++ }
    val steps = platform.rememberHealthPermissionRequest(true) { again++ }
    val folder = platform.rememberFolderPicker { picked ->
        if (picked != null) {
            val frequency = AutoBackupFrequency.of(options[AutoBackupKeys.FREQ])
            model.setOption(AutoBackupKeys.FOLDER, picked)
            model.setOption(AutoBackupKeys.ERROR, null)
            platform.scheduleAutoBackup(frequency)
        }
        again++
    }
    val rows = asked ?: return
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = Space.l)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Space.l)) {
                Column(Modifier.padding(top = Space.l), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Text("Finish setting up", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text("Your data is back. These belong to the phone, so a backup cannot carry them.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SettingsGroup(null) {
                    for (item in rows) SettingsRow(
                        item.title, Modifier.testTag("restore ${item.name}"), summary = item.why,
                        value = if (item !in left) "Done" else null,
                        trailing = item.action?.takeIf { item in left }?.let { label ->
                            {
                                val toSettings = item == Missing.NOTIFICATIONS && refused
                                SmallButton(if (toSettings) "Open settings" else label, {
                                    when (item) {
                                        Missing.NOTIFICATIONS -> if (toSettings) platform.openNotificationSettings() else notifications()
                                        Missing.HEALTH -> health()
                                        Missing.STEPS -> steps()
                                        Missing.FOLDER -> folder()
                                        Missing.SCREEN_LOCK -> Unit
                                    }
                                }, description = "$label: ${item.title}")
                            }
                        },
                    )
                }
            }
            NoticeToast(model, Modifier.fillMaxWidth())
            MainButton(if (left.isEmpty()) "Continue" else "Skip for now", { model.closeRestoreCheck() }, Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = Space.s))
        }
    }
}
