package clean.app.android

import clean.app.R
import clean.app.FinishTone
import clean.app.RestTone

/*
 * The raw sound files, which stay in the app's own resources: the shared screens never touch them, only the phone's sound pool and
 * the rest notification channel do. (The font is a Compose resource in `shared`.)
 */

/** The sound file of a rest tone. */
internal val RestTone.raw: Int
    get() = when (this) {
        RestTone.SoftBell -> R.raw.soft_bell
        RestTone.BoxingBell -> R.raw.boxing_bell
        RestTone.GlassPing -> R.raw.glass_ping
        RestTone.Marimba -> R.raw.marimba
        RestTone.TwoNoteRise -> R.raw.two_note_rise
        RestTone.Deep -> R.raw.bell_deep
        RestTone.Bright -> R.raw.bell
        RestTone.Gong -> R.raw.gong
        RestTone.Soft -> R.raw.tone_soft
        RestTone.Wood -> R.raw.wood_block
    }

/** The sound file of a finish tone. */
internal val FinishTone.raw: Int
    get() = when (this) {
        FinishTone.RisingTriad -> R.raw.finish_triad
        FinishTone.WarmChord -> R.raw.finish_chord
        FinishTone.BrightFlourish -> R.raw.finish_flourish
    }

/** The sound a new record makes. */
internal val CHIME_SOUND: Int = R.raw.chime
