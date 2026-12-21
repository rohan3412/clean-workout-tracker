package clean.app.data

import clean.core.Muscle

/**
 * Everything that belongs to one profile, in one place (B10): the tables with a `profileId` column and the kv keys written for a profile. [Repo.deleteProfile]
 * deletes by it, and a per-profile backup keeps only what it names, so a key forgotten here is missed by both the same way and one list is checked.
 */
object ProfileData {
    /** The tables whose rows carry `profileId` (the profile's own row is the `profile` table). */
    val TABLES = listOf("workout_row", "measurement_file", "measurement", "exercise_setting", "template", "program")

    private val BASES = listOf(
        "goal.week", "program", "program.eras", "programs.current", "reward.seen", "target.sets", "deload.snooze", "home.cards", "profile.cards", "home.lift",
        "goal.weight", "welcome", "figure", "tpl.colors", "tpl.colors.scope", "gym.main", "gym.ask", "named", "glint.seen", "ring.closed", "breath.day", "weekpill",
        "isofix.done", "isofix.hidden", "profile.uuid",
    ) + Muscle.entries.map { "target.${it.name}" }

    /** The kv keys that are exactly this profile's (`base:<id>`), and the drafts and records kept under it. */
    fun exactKeys(id: Long): List<String> =
        listOf("draft:$id", "draft:rest:$id", "draft:finished:$id", importLastKey(id), "draft:correct:$id", "draft:correct0:$id", "draft:renames:$id", "draft:isofix:$id", RecentlyDeleted.key(id), RecentlyDeletedTemplates.key(id)) +
            BASES.map { "$it:$id" }

    /** The kv key prefixes of this profile's per-workout and per-exercise keys (`prefix:<id>:...`). */
    fun prefixKeys(id: Long): List<String> =
        listOf("prog:$id:", "sides:$id:", "tag:$id:", "tag.out:$id:", "gym:$id:", "gym.out:$id:", "tpl.color:$id:", "checkin:$id:")
}
