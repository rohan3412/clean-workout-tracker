package clean.app.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import clean.app.BackupContents
import clean.app.BackupFormat
import clean.app.BackupInspected
import clean.app.RestTone
import clean.app.data.Repo
import clean.core.AutoBackupFrequency
import clean.core.Moment
import clean.core.Photo
import clean.core.Pose
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month

/**
 * Everything the app's screens and model need from the phone that common Kotlin cannot do: files, pickers, the share sheet, sounds,
 * notifications and alarms, Health Connect, widgets, the phone's language and clock. The types are plain Kotlin (strings, bytes,
 * kotlinx-datetime, Compose images and lambdas); a file or folder the user picked is an opaque `String` handle that only the
 * platform understands, and so is the path of a file kept in the app's own storage. Android's is `clean.app.android.AndroidPlatform`.
 *
 * Screens get it from [LocalPlatform]; [clean.app.AppModel] is handed it for the code that is not in a composition.
 */
interface Platform {
    // ---- The phone's clock and language

    /** A clock that only runs forward (milliseconds since the phone started), for gaps between touches. */
    fun uptimeMillis(): Long

    /** Whether the phone shows the time as 24 hours. */
    val use24HourClock: Boolean

    /** [at] in the phone's language, in the java.time pattern letters (`EEE d MMM, HH:mm`). */
    fun formatLocalized(pattern: String, at: LocalDateTime): String
    fun formatLocalized(pattern: String, day: LocalDate): String

    /** [day] in the phone's own best pattern for the [skeleton] (`EEEdMMM`), as the phone's locale writes it. */
    fun formatBestPattern(skeleton: String, day: LocalDate): String

    fun weekdayName(day: DayOfWeek, full: Boolean): String
    fun monthName(month: Month, full: Boolean): String

    /** [value] with the phone's thousands separator (`12,345`). */
    fun formatThousands(value: Long): String

    /** [value] to [decimals] places as the phone's number formatting writes it (`%.2f`); [phoneLocale] false gives the plain dot of the invariant locale. */
    fun formatFixed(value: Double, decimals: Int, phoneLocale: Boolean = true): String

    // ---- The app and the phone it runs on

    /** Whether this is an Apple phone (the iPhone app): screens that word or behave things the platform's way read it through [LocalPlatform] (audit round 10, P-9). */
    val apple: Boolean get() = false

    /**
     * How long a timed offer (the Undo bar) stays when the person uses a screen reader or switch access: [default] for everyone else, and the phone's own
     * "time to take action" or 2.5 times [default] at the least for those (audit AI-6).
     */
    fun accessibilityTimeoutMillis(default: Long): Long = default

    /** When the build's signature stops working, as epoch milliseconds: only an iPhone build signed with a free Apple ID has one (7 days; audit AI-21), null elsewhere. */
    val signedUntilMillis: Long? get() = null

    /** Whether a screen reader (TalkBack, VoiceOver) or switch access is running: things that move on their own, such as the calendar's drift back, stay still then (audit AI-15). */
    val screenReaderOn: Boolean get() = false

    /** Says [text] aloud to a screen reader as an announcement (VoiceOver: some Compose versions keep a live region silent, audit AI-13); nothing when none runs. */
    fun announce(text: String) {}

    /** Whether this is a debug build. */
    val isDebuggable: Boolean

    /** The app's version name, as the next "What's new" compares it. */
    val appVersionName: String?

    /** Whether glass has to be drawn solid: the phone cannot blur, or has its high-contrast text setting on. Read when the app starts. */
    val solidGlassForced: Boolean

    /** Whether the phone is short of memory or has its battery saver on, so the app may offer the Balanced performance tier once. Read when the app starts. */
    val lowPowerHint: Boolean get() = false

    /** The phone's own "Remove animations" setting; read again each time the app comes to the front. */
    val systemAnimationsOff: Boolean

    /** Whether the app's notifications reach the user: the permission is held (or not needed, before Android 13) and they are not switched off in the phone's settings. */
    val notificationsPermitted: Boolean

    /** Opens the phone's settings page for this app's notifications. */
    fun openNotificationSettings()

    /** True on Android 12 and 12L while exact alarms are not allowed: a rest alert is then set inexact and may come minutes late. False everywhere else, where nothing needs allowing. */
    val exactAlarmsBlocked: Boolean

    /** Opens the phone's page where exact alarms are allowed for this app. */
    fun openExactAlarmSettings()

    /** The longer side of the screen in pixels, the size a photo is decoded to for full-screen viewing. */
    val screenLongSidePx: Int

    // ---- The speed check (Round 49, `SpeedCheck.kt`); nothing of it leaves the phone

    /** The phone's maker, model and system version, for the head of the speed check's lines; empty where it is not known. */
    val deviceLabel: String get() = ""

    /** How long the app took from its process starting to [firstFrameUptime] (a [uptimeMillis] reading), or null where the phone does not say. */
    fun startupMillis(firstFrameUptime: Long): Long? = null

    /** Starts noting how long each frame takes to draw, as the phone itself reports it; null where it reports none (iOS for now). */
    fun watchFrames(): FrameWatch? = null
    /** Whether [watchFrames] gives frame times here, so the speed check is offered. */
    val canWatchFrames: Boolean get() = false

    /** A line for the developer log (debug builds only show it). */
    fun log(message: String)

    /** A text file bundled with the app (`exercise_info.json`, `changes.md`), or null when it is missing. Blocking. */
    fun readBundledText(name: String): String?

    /** A font file imported by an older version, left in the app's folder, is deleted. */
    fun removeLeftoverFonts()

    /** Keeps the screen on while on (the running workout). */
    fun keepScreenOn(on: Boolean)

    /** Turns the screen onto its side for a full-screen chart while on, upright again when off. */
    fun landscape(on: Boolean)

    /** Makes the status bar's icons light or dark; returns what they were (null when they cannot be read). */
    fun setStatusBarIconsDark(dark: Boolean): Boolean?

    /** Inside a dialog's content: its window blinks in and out in place, as every page does (when motion is on). */
    @Composable fun BlinkWindow()

    /** Inside a dialog's content: its window has no animation of its own, for one that moves its content itself. */
    @Composable fun CutWindow()

    // ---- The data

    /** The repository over the app's database, opened once and shared. */
    fun createRepo(): Repo

    /** Redraws the home-screen widgets and brings the launcher shortcuts up to date. */
    fun refreshWidgets()
    /** The refresh asked for as the app starts: Android skips it when the widgets were drawn by this version today (they follow every change as it is made). */
    fun refreshWidgetsAtStart() = refreshWidgets()

    /** Makes the launcher icon the one of the [theme]. */
    fun applyAppIcon(theme: String)

    /** Starts, changes or stops the scheduled backup ([frequency] null is off). */
    fun scheduleAutoBackup(frequency: AutoBackupFrequency?)

    /** Runs the scheduled backup into the chosen folder at once and records how it went (Round 36). Null when it worked, else the sentence that says why not. */
    suspend fun backupNow(force: Boolean = false): String?

    // ---- Sounds and buzzes

    /** Gets the sounds ready: at least the chosen rest tone, the chosen finish tone and the record chime (Android loads any other the first time it plays). Asked again it does only what is new. */
    fun prepareFeedback(rest: RestTone, finish: clean.app.FinishTone)
    fun bell(tone: RestTone)
    fun chime(volume: Float = 0.8f)
    /** The rest warning's soft tick (Round 47): the wood block, quietly. */
    fun softTick()
    /** The sound of a finished workout, [tone] at [volume]. */
    fun finishSound(tone: clean.app.FinishTone, volume: Float = 0.7f)
    /** One buzz of the app's vocabulary ([clean.app.Haptic]): the phone's own effect for it (Android's `HapticFeedbackConstants` with a fall-back on older phones, the iPhone's Taptic generators). Screens go through `rememberHaptic`, which also honours Haptic ticks and doubles nothing. */
    fun haptic(kind: clean.app.Haptic)
    fun pulse(millis: Long)

    // ---- Notifications and alarms

    /** Sets the alarms for a rest ending at [end] (clock milliseconds) and shows its countdown, for when the app is behind; with [inWorkoutNotice] the workout notification shows the countdown, so no notification of its own. [accent] is the look's accent (ARGB), passed in so the Android side need not read it from the database on the main thread (2026-12-09). */
    fun scheduleRestAlert(end: Long, key: String?, total: Int, next: String?, inWorkoutNotice: Boolean, accent: Int, buzz: Boolean, tone: RestTone?)
    fun cancelRestAlert()

    /**
     * The notification of the workout in progress; its clock counts up from [since] (when the last rest ended, or the workout's start before the first one);
     * with [rest] it shows that rest (its countdown, the next set, "+15 s" and "Skip") in place of the separate rest notification.
     */
    /** [afterRest]: [since] is the end of a rest, and the clock shows the time past it in minus; otherwise it counts the workout up from [since]. */
    fun postWorkoutNotice(name: String, since: Long, text: String?, rest: NoticeRest? = null, afterRest: Boolean = false)
    fun cancelWorkoutNotice()

    /** The alarm of the workout-day reminder, from the stored [days] and [time]. */
    fun syncWorkoutReminder(days: String?, time: String?)

    /** The running app's own way of changing its rest from the notification's buttons (true adds [REST_NOTIFICATION_MORE] seconds, false skips). */
    var onRestNotificationAction: ((Boolean) -> Unit)?

    /** Asks for the notification permission; the callback says whether it was given. */
    @Composable fun rememberNotificationPermissionRequest(onResult: (Boolean) -> Unit): () -> Unit

    // ---- Health Connect

    /** Whether Settings shows the Health section at all; the iPhone app has none (HealthKit needs a paid developer account). */
    val hasHealth: Boolean get() = true

    fun healthAvailable(): Boolean
    suspend fun healthAllowed(): Boolean
    suspend fun healthStepsToday(): Long?
    /**
     * Does what [request] asks of Health Connect (writes in batches, removes by id, the grant checked once) and says what went through.
     * Never throws except for cancellation; a failure is in the report.
     */
    suspend fun healthApply(request: clean.core.HealthRequest): clean.core.HealthReport

    /** Takes away every record Clean wrote, any profile (a delete by time range, which Health Connect limits to the app's own data); null when it went through. */
    suspend fun healthRemoveAll(): clean.core.HealthFailure?

    /** What Clean has sent to Health Connect, as `encodeLedger` wrote it: kept on the phone, outside the database, so a restore does not change it. */
    fun healthLedger(): String
    fun setHealthLedger(text: String)

    /** Asks for the writing of workouts and weights, or, with [steps], the reading of steps; the callback says whether it was given. */
    @Composable fun rememberHealthPermissionRequest(steps: Boolean, onResult: (Boolean) -> Unit): () -> Unit

    // ---- After a restore (`RestoreCheck.kt`)

    /** Set when a backup has been put back, until the page of what this phone still needs is closed. Kept outside the database, which the restore replaces. */
    var restoreCheck: Boolean

    /** Whether the app may still write to the folder [handle] names. */
    fun folderWritable(handle: String): Boolean

    suspend fun healthStepsAllowed(): Boolean

    // ---- Pickers and the files they name

    /** The phone's file saver; the returned function takes the suggested name, the callback the handle (null when cancelled). */
    @Composable fun rememberFileSaver(mimeType: String, onPicked: (String?) -> Unit): (String) -> Unit

    /** The phone's file picker for any file. */
    @Composable fun rememberFilePicker(onPicked: (String?) -> Unit): () -> Unit

    /** The phone's folder picker; the platform keeps the access to the folder across restarts. */
    @Composable fun rememberFolderPicker(onPicked: (String?) -> Unit): () -> Unit

    /** The phone's photo picker, one or several pictures; the callback gets their handles. */
    @Composable fun rememberPhotoPicker(multiple: Boolean, onPicked: (List<String>) -> Unit): () -> Unit

    /** The camera; the returned function starts it and says false when there is no camera app, the callback gets the handle of the picture taken (null when cancelled). */
    @Composable fun rememberCamera(onShot: (String?) -> Unit): () -> Boolean

    /** The phone's date picker and then its time picker; [onPick] gets the choice, with [initial]'s seconds. Not in the future. */
    fun pickDateTime(initial: LocalDateTime, onPick: (LocalDateTime) -> Unit)

    /** Round 56: the phone's date picker alone, for a day (Settings' Gyms). Not in the future. By default the date and time pickers, keeping the date. */
    fun pickDate(initial: kotlinx.datetime.LocalDate, onPick: (kotlinx.datetime.LocalDate) -> Unit) = pickDateTime(LocalDateTime(initial, kotlinx.datetime.LocalTime(12, 0))) { onPick(it.date) }

    /** The phone's time picker. */
    fun pickTime(hour: Int, minute: Int, onPick: (hour: Int, minute: Int) -> Unit)

    suspend fun readFile(handle: String): ByteArray
    suspend fun writeFile(handle: String, bytes: ByteArray)

    /** The name of the folder [handle] names (null when it is gone), and the end of the app's access to one it no longer uses. */
    fun folderName(handle: String): String?
    fun releaseFolder(handle: String)

    /** Copies a picked file into the app's cache and returns the path of the copy. */
    suspend fun stageFile(handle: String): String
    /** The name the user knows the picked file by (`workouts.csv`), or null when it cannot be had cheaply; shown on the check page (B5 stage 3). */
    fun fileName(handle: String): String? = null
    fun discardStaged(path: String)

    /** The bytes of a staged file; the copy is deleted. */
    suspend fun takeStaged(path: String): ByteArray

    // ---- Sharing

    /** Hands a file to the share sheet. */
    fun shareFile(name: String, bytes: ByteArray, mimeType: String)
    fun shareText(text: String)
    fun copyToClipboard(label: String, text: String)
    fun encodePng(image: ImageBitmap): ByteArray

    // ---- Backup (Settings, Data)

    suspend fun writeBackup(handle: String)
    fun isBackup(path: String): Boolean

    /** What the backup at [path] holds; throws with a sentence fit to show when it cannot be restored. Blocking. */
    fun inspectBackup(path: String): BackupInspected

    /** What the phone holds now. Blocking. */
    fun currentContents(): BackupContents

    /** Replaces the phone's database and files with the backup's; the app has to be [restartApp]ed after. Blocking. */
    fun applyBackup(path: String)

    /**
     * Puts one profile's backup (B10) back as a new profile ([replace] null) or over the profile [replace]; nothing is changed when it fails. Returns the name of the profile
     * that holds the data. No restart is needed. Blocking. Not on the iPhone yet.
     */
    fun applyProfileBackup(path: String, replace: Long?): String = throw BackupFormat.Refused("Restoring one profile is not on the iPhone yet")

    /** Backs up profile [id] into its folder inside the chosen backup folder; null when it worked, else the sentence that says why not. */
    suspend fun backupProfile(id: Long): String? = "Backing up one profile is not on the iPhone yet"

    /**
     * The backups in the chosen backup folder [folder] (every subfolder one level down, and the loose ones of the old layout), for the in-app list of what to restore.
     * Each has a handle [stageFile] opens. Blocking; empty when the folder cannot be read. Not on the iPhone yet (its backups are one folder of whole-app zips).
     */
    fun listBackups(folder: String): List<clean.core.FoundBackup> = emptyList()

    /** Takes everything the app keeps off the phone; then [restartApp]. Blocking. */
    fun wipeEverything()

    /** Starts the app again so everything is read afresh: on Android a new process (it does not return), on iOS a new model under the same screen. */
    fun restartApp()

    // ---- Pictures kept in the app's storage (all blocking: call them off the main thread)

    fun listPhotos(profile: Long): List<Photo>
    fun photoPath(profile: Long, name: String): String
    fun addPhoto(profile: Long, source: String, pose: Pose, exifDate: Boolean): Photo?
    fun changePhoto(profile: Long, photo: Photo, at: LocalDateTime, pose: Pose): Photo?

    /** Takes the photo out of the folder into a place to be thrown away after the Undo; its path, or null. */
    fun removePhotoAside(profile: Long, photo: Photo): String?
    fun restorePhoto(profile: Long, photo: Photo, aside: String): Boolean
    fun discardAside(path: String)
    fun photoBytes(profile: Long, name: String): ByteArray?

    /** Two photos side by side with a line of text under each and [middle] between, as JPEG bytes. */
    fun comparePhotos(profile: Long, left: Photo, right: Photo, leftText: String, rightText: String, middle: List<String>): ByteArray?

    fun listMoments(profile: Long): List<Moment>
    fun momentPath(profile: Long, name: String): String
    fun addMoment(profile: Long, source: String): Moment?
    fun removeMomentsAside(profile: Long, moments: List<Moment>, batch: String): String?
    fun restoreMoments(profile: Long, aside: String)
    fun momentBytes(profile: Long, name: String): ByteArray?

    /**
     * Gives [pic] the moment [at] and the pose [pose] (null: a snapshot) by renaming its file, from one folder to the other when the kind changes (Round 39); the picture as it is
     * now, or null when it could not be moved. A taken name gets a second (a photo) or a new id (a snapshot) until it is free.
     */
    fun refile(profile: Long, pic: clean.core.Pic, at: LocalDateTime, pose: Pose?): clean.core.Pic?

    /** Whether the phone has a lock the app can ask: a fingerprint or face, or a PIN, pattern or password. False on a phone with none set. */
    val canAuthenticate: Boolean

    /**
     * Asks the phone's own lock (biometric, or the PIN, pattern or password as the fallback) with [reason] as its prompt, and calls [onResult] on the main thread with
     * whether the person got through; false for a cancel or a failure. Round 31: the "Lock photos" switch.
     */
    fun authenticate(reason: String, onResult: (Boolean) -> Unit)

    /** A stored picture cut to about [px] on its longer side; [light] keeps two bytes a dot (thumbnails), otherwise four. Null when it cannot be read. */
    fun decodeStored(path: String, px: Int, light: Boolean): ImageBitmap?

    /** The profile's picture (a square, at most 512 px), or null when it has none. */
    fun loadAvatar(profile: Long): ImageBitmap?
    fun setAvatar(profile: Long, source: String): Boolean
    fun deleteAvatar(profile: Long)

    /** Takes every picture of the profile (photos, moments, avatar) off the phone. */
    fun deleteProfilePictures(profile: Long)

    /** B12 (MF-9): the path of the user's own picture of [exercise]'s machine, or null when it has none. Blocking. */
    fun machinePhotoPath(profile: Long, exercise: String): String?

    /** Files the picture at [source] as [exercise]'s machine photo (turned upright, at most 2048 px, no EXIF), replacing any; false when it cannot be read or is too big to scale (KB-16). Blocking. */
    fun setMachinePhoto(profile: Long, exercise: String, source: String): Boolean

    /** Takes [exercise]'s machine photo off the phone. Blocking. */
    fun removeMachinePhoto(profile: Long, exercise: String)

    // ---- Drawing the phone does for us

    /** Text drawn straight on a chart's canvas, the way the chart has always drawn its labels. */
    fun labelPaint(argb: Int, textSizePx: Float, bold: Boolean): LabelPaint

    /** Which whole pixels of a [width] x [height] area [path] covers; for picking a muscle on the body figure. */
    fun hitRegion(path: Path, width: Int, height: Int): HitRegion
}

/** A paint for [Platform.labelPaint]: the text size in pixels, its opacity (0 to 255) and the drawing of one line. */
interface LabelPaint {
    val textSize: Float
    var alpha: Int
    fun draw(canvas: Canvas, text: String, x: Float, y: Float)
    /** How wide [text] is when drawn, in pixels (2026-12-09, audit L-10: a label at a chart's right edge is moved in to fit). */
    fun width(text: String): Float
}

/**
 * One frame: [totalMs] from when it should have started to when the phone finished it (what the eye sees), [appMs] the part the app's own
 * thread spent on it (input, animation, measuring and drawing the commands; the rest is the phone drawing them, the blur included), and
 * whether it was [late] for the screen's refresh. Round 55: [frameMs] is how long one frame lasts on the screen it was drawn for
 * (16.7 ms at 60 Hz, 8.3 at 120), so a phone with a faster screen is judged against its own, shorter frame.
 */
class FrameTime(val totalMs: Double, val appMs: Double, val late: Boolean, val frameMs: Double = FRAME_MS_60HZ)

/** One frame at 60 a second, for a phone that does not say its screen's rate. */
const val FRAME_MS_60HZ = 1000.0 / 60

/** Frame times being noted since [Platform.watchFrames]; [stop] ends it and gives each frame, oldest first. */
fun interface FrameWatch {
    fun stop(): List<FrameTime>
}

/** Whether a whole pixel is inside a shape. */
fun interface HitRegion {
    fun contains(x: Int, y: Int): Boolean
}

/** Seconds the rest notification's "+15 s" adds. */
const val REST_NOTIFICATION_MORE = 15

val LocalPlatform = staticCompositionLocalOf<Platform> { error("No Platform provided: the host (MainActivity) provides LocalPlatform") }

/** A rest running while the workout notification is shown: when it ends (clock milliseconds), where it is stored, its length in seconds and the next set in words. */
class NoticeRest(val end: Long, val key: String?, val total: Int, val next: String?, val accent: Int? = null)
