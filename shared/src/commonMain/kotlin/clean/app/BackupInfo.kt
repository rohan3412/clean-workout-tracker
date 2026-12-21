package clean.app

/** What a backup's manifest says (the zip's `clean-backup.json`). */
class BackupManifest(
    val db: Int, val created: String, val app: String,
    /** `all` for the whole app (every backup before B10), `profile` for one profile's backup, which names it (B10, Q15). */
    val scope: String = "all", val profileId: Long? = null, val profileName: String = "", val profileUuid: String = "",
) {
    val isProfile: Boolean get() = scope == "profile"
}

/** The counts shown to the user about a database: a backup's, or the phone's own. */
class BackupContents(val profiles: List<String>, val workouts: Int, val first: String?, val last: String?, val weighIns: Int, val templates: Int)

/** A backup that has been looked at without changing anything. */
class BackupInspected(val manifest: BackupManifest, val contents: BackupContents)
