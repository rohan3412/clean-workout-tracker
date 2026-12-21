package clean.core

/** Which folder of the chosen backup folder a backup was found in (B10 gap, 2026-12-21: the in-app list for picking a backup). */
enum class FoundKind { WHOLE, PROFILE, OLDER }

/** One backup file found in the chosen folder: [handle] is what the phone opens it by, [owner] the profile's name for a [FoundKind.PROFILE] one. */
class FoundBackup(val handle: String, val name: String, val kind: FoundKind, val owner: String, val size: Long, val modified: Long)

/** The backups of one profile, of the whole app, or of the old single-folder layout, newest first. */
class BackupGroup(val kind: FoundKind, val title: String, val items: List<FoundBackup>)

/** The older loose backups of the single-folder layout, as the list calls them. */
const val OLDER_BACKUPS_TITLE = "Older backups (all profiles)"

private val STAMP_AT_END = Regex("""(\d{4}-\d{2}-\d{2}) (\d{2})(\d{2})(?: \(\d+\))?\.zip""")

/** Whether [name] is a zip Clean's scheduled or manual backup wrote (any layout); anything else the user keeps in the folder is not listed. */
fun isBackupZipName(name: String): Boolean = isAutoBackupName(name) || isProfileBackupName(name) || isWholeBackupName(name)

/** The time in a backup's name, as a stored date (`2026-12-16 09:30:00`), or null. It sorts as text. */
fun backupNameDate(name: String): String? = STAMP_AT_END.find(name)?.destructured?.let { (day, h, m) -> "$day $h:$m:00" }

/**
 * [found] grouped for the list: the whole-app backups first, then each profile (the one with the newest backup first), then the older loose ones last. Inside a
 * group the newest comes first, by the time in the name and, failing that, by the file's own time.
 */
fun groupBackups(found: List<FoundBackup>): List<BackupGroup> {
    val newest = compareByDescending<FoundBackup> { backupNameDate(it.name) ?: "" }.thenByDescending { it.modified }.thenByDescending { it.name }
    val groups = found.groupBy { it.kind to (if (it.kind == FoundKind.PROFILE) it.owner else "") }.map { (key, items) ->
        val title = when (key.first) { FoundKind.WHOLE -> WHOLE_BACKUP_FOLDER; FoundKind.OLDER -> OLDER_BACKUPS_TITLE; FoundKind.PROFILE -> key.second }
        BackupGroup(key.first, title, items.sortedWith(newest))
    }
    val top = { g: BackupGroup -> g.items.first().let { backupNameDate(it.name) ?: "" } }
    return groups.sortedWith(compareBy<BackupGroup> { it.kind.ordinal }.thenByDescending { if (it.kind == FoundKind.PROFILE) top(it) else "" }.thenBy { it.title.lowercase() })
}

/** A file size in words: `812 KB`, `4.2 MB` (one decimal under 10), no locale formatting. */
fun backupSizeText(bytes: Long): String {
    if (bytes < 1000) return "$bytes B"
    if (bytes < 999_500) return "${(bytes + 500) / 1000} KB"
    val tenths = (bytes + 50_000) / 100_000
    return if (tenths < 100) "${tenths / 10}.${tenths % 10} MB" else "${(bytes + 500_000) / 1_000_000} MB"
}

// --- What a backup leaves out (B10 gap, 2026-12-21) ---

/** The profile ids stored as left out of the scheduled and "Back up now" backups (`autobackup.leave`, `3,7`); anything that is not a number is ignored. */
fun backupLeftOut(text: String?): Set<Long> = text.orEmpty().split(',').mapNotNull { it.trim().toLongOrNull() }.toSet()

/** [text] with profile [id] left out ([out] true) or put back in; null (nothing stored) when no profile is left out. */
fun backupLeftOutText(text: String?, id: Long, out: Boolean): String? =
    (if (out) backupLeftOut(text) + id else backupLeftOut(text) - id).sorted().joinToString(",").ifEmpty { null }
