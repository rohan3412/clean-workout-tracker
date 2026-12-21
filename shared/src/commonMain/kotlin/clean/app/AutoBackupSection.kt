package clean.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import clean.app.platform.LocalPlatform
import clean.app.ui.theme.LocalCleanColors
import clean.core.AUTO_BACKUP_KEEP
import clean.core.AutoBackupFrequency
import clean.core.backupLeftOut
import clean.core.backupLeftOutText
import clean.core.currentLocalDateTime
import clean.core.relativeTime

/** The kv keys of the scheduled backup (`android/AutoBackup.kt` is what runs it). */
object AutoBackupKeys {
    const val FOLDER = "autobackup.folder"
    const val FREQ = "autobackup.freq"
    const val LAST = "autobackup.last"
    const val ERROR = "autobackup.error"
    /** B10: the fingerprint of the data in the last backup and that backup's name (`<fingerprint>|<name>`), so an unchanged phone makes no new one. */
    const val FINGERPRINT = "autobackup.fp"
    /** B10 gap: "off" leaves the pictures (progress photos and moments) out of the scheduled and "Back up now" backups; absent is in. */
    const val PHOTOS = "autobackup.photos"
    /** B10 gap: the ids of profiles left out of those backups, `3,7` (absent: none). */
    const val LEAVE = "autobackup.leave"
    /** What a backup attempt answers when the data is the same as in the latest backup and nothing was written (not an error). */
    const val SAME = "same as the latest backup"
    /** Round 57 (the user: the Back up button "just says failed without giving a reason"): the sentence when Clean may no longer write to the chosen
     * folder (its permission was taken back, or the folder is gone); the notice then offers to choose it again. */
    const val FOLDER_LOST = "Clean is no longer allowed to write to the backup folder. Choose it again"
}

/** How often the "Last backup" line is worked out again while the page is open, so "12 minutes ago" keeps up. */
private const val REFRESH_MILLIS = 60_000L

/**
 * Settings, Backup and sync: the folder with a small "Back up" button at its end (Round 36, moved there in Round 38; the same backup to the same folder at once), the frequency and when it last ran, said relative to now
 * for the first week and as a date after. Quiet: a line each, the error only when there is one.
 */
@androidx.compose.runtime.Composable
fun AutoBackupSection(model: AppModel) {
    val platform = LocalPlatform.current
    val options by model.options.collectAsState()
    val folder = options[AutoBackupKeys.FOLDER].orEmpty()
    val freq = AutoBackupFrequency.of(options[AutoBackupKeys.FREQ])
    val folderName = remember(folder) { if (folder.isEmpty()) null else runCatching { platform.folderName(folder) }.getOrNull() ?: "Chosen folder" }
    val pick = platform.rememberFolderPicker { picked ->
        if (picked != null) {
            // The permission is kept across restarts of the phone; the one for a folder left behind is given back.
            if (folder.isNotEmpty() && folder != picked) runCatching { platform.releaseFolder(folder) }
            model.setOption(AutoBackupKeys.FOLDER, picked)
            model.setOption(AutoBackupKeys.ERROR, null)
            if (freq == null) {
                model.setOption(AutoBackupKeys.FREQ, AutoBackupFrequency.WEEKLY.key)
                platform.scheduleAutoBackup(AutoBackupFrequency.WEEKLY)
            }
        }
    }
    if (model.backupSame) CleanDialog(
        onDismissRequest = { model.backupSame = false },
        title = { Text("Same as the latest backup") },
        text = { Text("Nothing has changed since the latest backup in this folder, so a new one would be an identical copy.") },
        confirmButton = { MainButton("Cancel", { model.backupSame = false }, Modifier.testTag("backup same cancel")) },
        dismissButton = { TextButton(onClick = { model.backUpAnyway() }, modifier = Modifier.testTag("backup anyway")) { Text("Back up anyway") } },
    )
    // The clock the "Last backup" line is said against: looked at again every minute while the page is open.
    var now by remember { mutableStateOf(currentLocalDateTime()) }
    LaunchedEffect(Unit) { while (true) { delay(REFRESH_MILLIS); now = currentLocalDateTime() } }
    SettingsGroup(
        "Automatic backup",
        footer = "Each profile gets its own folder inside the one you chose, and the whole app goes into All profiles. Each keeps the newest $AUTO_BACKUP_KEEP, and nothing new is written when nothing has changed. Renaming a profile renames its folder; deleting a profile leaves its backups. Your earlier backups stay where they are and still restore. It runs on the phone, when the battery is not low.",
    ) {
        // Round 38: "Back up now" is a small button at the end of the Folder row (the rest of the row still picks the folder); it shows its progress itself.
        SettingsRow(
            "Folder", value = if (folder.isEmpty()) "Not chosen" else null, summary = folderName, onClick = { pick() }, chevron = folder.isEmpty(),
            trailing = if (folder.isEmpty()) null else ({
                SmallButton(
                    if (model.backingUpNow) "Backing up" else BACK_UP_NOW, { model.backUpNow(chooseFolder = pick) }, Modifier.testTag("back up now"),
                    enabled = !model.backingUpNow, busy = model.backingUpNow, description = if (model.backingUpNow) "Backing up now" else "Back up now",
                )
            }),
        )
        if (folder.isNotEmpty()) {
            val choices = listOf(null) + AutoBackupFrequency.entries
            ChoiceRow("Frequency") {
                Segmented(choices, freq, { it?.label ?: "Off" }) { chosen ->
                    model.setOption(AutoBackupKeys.FREQ, chosen?.key)
                    platform.scheduleAutoBackup(chosen)
                }
            }
            val last = options[AutoBackupKeys.LAST]
            val lastAt = last?.let(::parseDate)
            SettingsRow("Last backup", value = if (last == null) "None yet" else lastAt?.let { relativeTime(it, now) } ?: prettyDate(last))
            options[AutoBackupKeys.ERROR]?.takeIf { it.isNotEmpty() }?.let { NoteRow(it, quiet = true, color = LocalCleanColors.current.danger) }
        }
    }
    if (folder.isNotEmpty()) WhatGoesIn(model, options)
}

/** B10 gap (2026-12-21): what a scheduled or "Back up now" backup leaves out: the pictures, and any profile (not the last one, so a backup is never empty). */
@androidx.compose.runtime.Composable
private fun WhatGoesIn(model: AppModel, options: Map<String, String>) {
    val profiles by model.profiles.collectAsState()
    val left = backupLeftOut(options[AutoBackupKeys.LEAVE])
    val kept = profiles.filter { it.id !in left }
    SettingsGroup(
        "What goes in",
        footer = "A backup made without pictures restores without them. A profile left out is not in its own folder or in All profiles; backups it already has stay. Back up everything in Data always holds all of it.",
    ) {
        SettingsSwitch(
            "Include photos", options[AutoBackupKeys.PHOTOS] != "off", { model.setOption(AutoBackupKeys.PHOTOS, if (it) null else "off") },
            Modifier.testTag("backup photos"), summary = "Progress photos and moments",
        )
        if (profiles.size > 1) for (p in profiles) {
            val on = p.id !in left
            SettingsSwitch(
                "Back up ${p.name}", on, { model.setOption(AutoBackupKeys.LEAVE, backupLeftOutText(options[AutoBackupKeys.LEAVE], p.id, !it)) },
                Modifier.testTag("backup profile ${p.id}"), summary = if (on) null else "Left out of backups", enabled = !on || kept.size > 1,
            )
        }
    }
}
