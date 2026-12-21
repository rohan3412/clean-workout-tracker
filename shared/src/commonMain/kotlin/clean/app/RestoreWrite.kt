package clean.app

/** The file calls a restore makes, so the order of them can be tested with a fake; the iPhone's are `Fs`. Writing makes the folders it needs. */
interface RestoreFs {
    fun exists(path: String): Boolean
    fun write(path: String, bytes: ByteArray): Boolean
    fun copy(from: String, to: String): Boolean
    fun move(from: String, to: String): Boolean
    fun delete(path: String)
}

/** How an iPhone restore puts a backup's files in place (KB-3). */
object RestoreWrite {
    const val ASIDE = "before-restore"
    private fun join(a: String, b: String) = a.trimEnd('/') + "/" + b

    /**
     * Replaces the database at `root/dbName` and the folders in [folders] with the backup's. [carried] are the files of those folders by their name
     * below [root], read one at a time. [closeDb] closes the live database, once everything is staged.
     */
    fun swap(fs: RestoreFs, root: String, tmp: String, dbName: String, db: ByteArray, folders: List<String>, carried: List<Pair<String, () -> ByteArray>>, closeDb: () -> Unit) {
        val live = join(root, dbName)
        val aside = join(root, ASIDE)
        val stage = join(tmp, "restore-stage")
        // 1. Before anything is closed or deleted: the old database (and its log) kept, the new files written beside, each write checked. A failure here changes nothing.
        try {
            if (fs.exists(live)) {
                fs.delete(aside)
                for (suffix in listOf("", "-wal")) if (fs.exists(live + suffix) && !fs.copy(live + suffix, join(aside, dbName + suffix)))
                    throw BackupFormat.Refused("A copy of what is on this phone now could not be made, so nothing was changed")
            }
            fs.delete(stage)
            if (!fs.write(join(stage, dbName), db)) throw BackupFormat.Refused("The database could not be written, so nothing was changed")
            for ((name, bytes) in carried) if (!fs.write(join(stage, name), bytes()))
                throw BackupFormat.Refused("A photo or file in this backup could not be written, so nothing was changed")
        } catch (e: Exception) {
            fs.delete(stage)
            throw e
        }
        // 2. Closed, the new database moved over the old; a failure from here on is [BackupFormat.Interrupted], the old database put back when it can be.
        closeDb()
        try {
            for (suffix in listOf("", "-wal", "-shm", "-journal")) fs.delete(live + suffix)
            if (!fs.move(join(stage, dbName), live)) throw BackupFormat.Interrupted("The database could not be put in place")
            // The photos and places belong to the database being put back, so the phone's own go either way.
            for (folder in folders) {
                fs.delete(join(root, folder))
                if (fs.exists(join(stage, folder)) && !fs.move(join(stage, folder), join(root, folder))) throw BackupFormat.Interrupted("A folder of this backup could not be put in place")
            }
            fs.delete(stage)
        } catch (e: Exception) {
            if (!fs.exists(live)) for (suffix in listOf("", "-wal")) fs.copy(join(aside, dbName + suffix), live + suffix)
            fs.delete(stage)
            throw if (e is BackupFormat.Interrupted) e else BackupFormat.Interrupted("The restore stopped part way")
        }
    }
}
