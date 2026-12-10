package clean.app.android

import clean.app.*

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.HapticFeedbackConstants

/**
 * The app's own sounds and buzzes. The sounds are played at the media volume, so they follow it and come
 * through headphones; they are Clean's own, made by `tools/bell/make_bell.py`.
 */
object Feedback {
    private var pool: SoundPool? = null
    private var context: Context? = null
    /** The pool's id of each sound file asked for so far (raw resource to sound id); the others are never decoded. */
    private val ids = HashMap<Int, Int>()
    /** The sound ids that have finished loading. */
    private val ready = HashSet<Int>()
    /** A sound asked to play while it was still loading: its id, volume and when it was asked. */
    private val waiting = HashMap<Int, Pair<Float, Long>>()

    /**
     * Makes the sound pool once and loads the sounds in use: the rest tone, the finish tone and the record chime. Decoding all fourteen
     * files at start-up took about a third of the CPU in the first seconds after the first page (2026-12-03, measured on the emulator),
     * so any other sound is loaded the first time it is played. Asked again it only loads what is new.
     */
    @Synchronized
    fun init(app: Context, rest: RestTone, finish: FinishTone) {
        if (pool == null) {
            context = app.applicationContext
            pool = SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .build()
                .also { p -> p.setOnLoadCompleteListener { loaded, id, status -> onLoaded(loaded, id, status) } }
        }
        for (raw in listOf(rest.raw, finish.raw, CHIME_SOUND)) idFor(raw)
    }

    /** The sound id of [raw], loading it the first time it is asked for; null before [init]. */
    @Synchronized
    private fun idFor(raw: Int): Int? {
        val p = pool ?: return null
        val app = context ?: return null
        return ids.getOrPut(raw) { p.load(app, raw, 1) }
    }

    /** Plays [raw] now if it is loaded, else as soon as it is (within [LATE] of asking; a sound much later than its moment is left out). */
    @Synchronized
    private fun play(raw: Int, volume: Float) {
        val p = pool ?: return
        val id = idFor(raw) ?: return
        if (id in ready) p.play(id, volume, volume, 1, 0, 1f) else waiting[id] = volume to System.currentTimeMillis()
    }

    @Synchronized
    private fun onLoaded(p: SoundPool, id: Int, status: Int) {
        if (status != 0) return
        ready += id
        val (volume, asked) = waiting.remove(id) ?: return
        if (System.currentTimeMillis() - asked <= LATE) p.play(id, volume, volume, 1, 0, 1f)
    }

    private const val LATE = 1_500L

    /** The end of a rest, in the sound chosen. */
    fun bell(tone: RestTone) = play(tone.raw, 1f)

    /** The sound of a finished workout. */
    fun finish(tone: FinishTone, volume: Float) = play(tone.raw, volume)

    /** Two soft rising notes: a new PR. */
    fun chime(volume: Float = 0.8f) = play(CHIME_SOUND, volume)

    /** The rest warning's soft tick (Round 47): the wood block, quietly; loaded the first time it is asked for. */
    fun tick() = play(R.raw.wood_block, 0.45f)


    /** One vibration of [millis]. */
    fun pulse(millis: Long) = vibrate(VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE))


    private fun vibrate(effect: VibrationEffect) {
        runCatching { context?.getSystemService(Vibrator::class.java)?.vibrate(effect) }
    }
}

/** The phone's own effect for each buzz of the app's vocabulary ([Haptic]), `HapticFeedbackConstants` with a fall-back for older phones. */
object AndroidHaptics {
    fun constantFor(kind: Haptic, sdk: Int): Int = when (kind) {
        Haptic.Tick -> if (sdk >= 34) HapticFeedbackConstants.SEGMENT_FREQUENT_TICK else if (sdk >= 27) HapticFeedbackConstants.TEXT_HANDLE_MOVE else HapticFeedbackConstants.CLOCK_TICK
        Haptic.Detent -> if (sdk >= 34) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.CLOCK_TICK
        Haptic.Confirm, Haptic.Set -> if (sdk >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
        Haptic.Heavy -> HapticFeedbackConstants.LONG_PRESS
        Haptic.Reject -> if (sdk >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
    }
}
