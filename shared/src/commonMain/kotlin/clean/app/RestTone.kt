package clean.app

/** A sound a rest can end with, chosen in Settings; [key] is what is stored (kv `rest.tone`; the last five are 1.0.4's), and Soft bell is used until one is picked. The sound files are in Res.kt. */
enum class RestTone(val key: String, val label: String) {
    SoftBell("soft-bell", "Soft bell"),
    BoxingBell("boxing-bell", "Boxing bell"),
    GlassPing("glass-ping", "Glass ping"),
    Marimba("marimba", "Marimba"),
    TwoNoteRise("two-note-rise", "Two-note rise"),
    Deep("deep", "Deep bell"),
    Bright("bright", "Bell"),
    Gong("gong", "Gong"),
    Soft("soft", "Soft tone"),
    Wood("wood", "Wood block"),
    ;

    companion object {
        fun of(key: String?): RestTone = entries.firstOrNull { it.key == key } ?: SoftBell
    }
}
