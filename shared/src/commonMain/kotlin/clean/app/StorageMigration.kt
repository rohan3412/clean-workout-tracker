package clean.app

/** The file calls the one-time move of the iPhone's data makes, so the order of them can be tested with a fake; the iPhone's are `Fs`. */
interface MigrationFs {
    fun exists(path: String): Boolean
    fun mkdirs(path: String)
    fun write(path: String, text: String): Boolean
    fun copy(from: String, to: String): Boolean
    fun move(from: String, to: String): Boolean
    fun delete(path: String)
}

/**
 * Audit AI-4 (B11, Q23): on an iPhone the database and pictures were in Documents, which the Files app lists and iCloud and computer backups carry. They move
 * once to `Library/Application Support/Clean`, which is marked out of backups. The move is safe to interrupt at any step: everything is first copied into a
 * staging folder beside the new one, with a marker inside it; the staging folder is then renamed to the new one (one step), and only then is the old data
 * deleted. Killed before the rename, the old data is untouched and the next start begins again; killed after it, the next start finishes the deleting. The
 * database and its log are copied together while nothing has the database open (this runs before the first use of the storage folder).
 */
object StorageMigration {
    /** What lives in the storage folder: the database with its log and index, and the folders and files beside it. */
    val ITEMS = listOf("clean.db", "clean.db-wal", "clean.db-shm", "photos", "moments", "avatars", "animations", "saved-state.txt", RestoreWrite.ASIDE)
    const val MARKER = ".migrated"

    private fun join(a: String, b: String) = a.trimEnd('/') + "/" + b

    /** Moves the data from [legacy] to [root] if that has not been done. True when [root] is the place to use; false (nothing lost) when the move could not be made, and [legacy] stays in use. */
    fun run(fs: MigrationFs, legacy: String, root: String, staging: String): Boolean {
        if (fs.exists(join(root, MARKER))) { dropLegacy(fs, legacy); return true }
        // A root with no marker is not ours (the rename is one step), so it is left alone and the old place stays in use.
        if (fs.exists(root)) return false
        fs.delete(staging)
        fs.mkdirs(staging)
        for (item in ITEMS) if (fs.exists(join(legacy, item)) && !fs.copy(join(legacy, item), join(staging, item))) { fs.delete(staging); return false }
        if (!fs.write(join(staging, MARKER), "1")) { fs.delete(staging); return false }
        if (!fs.move(staging, root)) { fs.delete(staging); return false }
        dropLegacy(fs, legacy)
        return true
    }

    /** The old copies, once the new place has its marker. */
    private fun dropLegacy(fs: MigrationFs, legacy: String) { for (item in ITEMS) if (fs.exists(join(legacy, item))) fs.delete(join(legacy, item)) }
}
