package clean.app

/** A sound a finished workout can make, chosen in Settings and played when Finish chime is on; [key] is what is stored (kv `finish.tone`), and Rising triad is used until one is picked. The sound files are in Res.kt. */
enum class FinishTone(val key: String, val label: String) {
    RisingTriad("rising-triad", "Rising triad"),
    WarmChord("warm-chord", "Warm chord"),
    BrightFlourish("bright-flourish", "Bright flourish"),
    ;

    companion object {
        fun of(key: String?): FinishTone = entries.firstOrNull { it.key == key } ?: RisingTriad
    }
}
