package clean.app.data

/** How long a deleted workout waits in "Recently deleted" before it is gone (Rohan's Q16). */
const val RECENTLY_DELETED_DAYS = 30
private const val DAY_MILLIS = 86_400_000L

/** One deleted workout: its rows exactly as stored, its tag and gym (kept apart from the rows), and when it was deleted (milliseconds). */
class DeletedWorkout(val at: Long, val tag: String?, val gym: String?, val rows: List<RowEntity>) {
    val date: String get() = rows.first().date
    val name: String get() = rows.first().workoutName
    /** Whole days left before it is gone (a part of a day counts as a day). */
    fun daysLeft(now: Long): Int = (((at + RECENTLY_DELETED_DAYS * DAY_MILLIS - now) + DAY_MILLIS - 1) / DAY_MILLIS).toInt().coerceAtLeast(0)
    fun expired(now: Long): Boolean = now >= at + RECENTLY_DELETED_DAYS * DAY_MILLIS
}

/** The record of a profile's deleted workouts, newest first, as kv text (`draft:deleted:<profile>`, a `draft:` key so the options flow never carries it). */
object RecentlyDeleted {
    fun key(profileId: Long) = "draft:deleted:$profileId"

    fun toText(list: List<DeletedWorkout>): String = JSONArray(list.map { d ->
        JSONObject().put("at", d.at).put("tag", d.tag ?: "").put("hasTag", d.tag != null).put("gym", d.gym ?: "").put("hasGym", d.gym != null)
            .put("rows", IsoFixSaved(d.rows).toText())
    }).toString()

    fun fromText(text: String?): List<DeletedWorkout> = runCatching {
        val a = JSONArray(text ?: return emptyList())
        (0 until a.length()).mapNotNull { i ->
            val o = a.getJSONObject(i)
            val rows = IsoFixSaved.fromText(o.getString("rows"))?.rows?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            DeletedWorkout(o.getLong("at"), if (o.optBoolean("hasTag")) o.getString("tag") else null, if (o.optBoolean("hasGym")) o.getString("gym") else null, rows)
        }
    }.getOrDefault(emptyList())
}
