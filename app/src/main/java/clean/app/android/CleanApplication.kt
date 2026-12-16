// Kept in package clean.app: the manifest names the application class, and a name once installed is best left alone.
package clean.app

import android.app.Application
import java.io.File
import kotlin.concurrent.thread
import androidx.work.Configuration
import clean.app.android.AndroidPlatform

/**
 * The application (Round 47, the user's pick "lighter start-up"). Its one job is to let WorkManager start the first time it is needed (the scheduled
 * backup being set, or its job going off) instead of with every start of the app: the manifest takes WorkManager's start-up initializer away, and
 * WorkManager then asks this class for its configuration when it is first used. A scheduled backup still runs when the app is not open, since the
 * phone's job scheduler starts WorkManager for it. Emoji support's initializer is taken away too: it fetched a font through Google Play services, and
 * the phone's own emoji font is used instead.
 */
// Open only so the tests' TestCleanApplication can load native graphics first (see FailureGuardsTest).
open class CleanApplication : Application(), Configuration.Provider {
    /**
     * The one [AndroidPlatform] of the process (2026-12-09). The ViewModel's factory runs once, so a platform made per Activity left the model with the
     * first Activity's instance, whose `activity` was cleared when that Activity was destroyed (a turn to the full-screen chart, a font-size change):
     * the model's haptics went quiet and the photo lock could no longer be asked for. Each Activity now attaches itself to this instance.
     */
    val platform: AndroidPlatform by lazy { AndroidPlatform(this) }

    override fun onCreate() {
        super.onCreate()
        // The exercise animations were taken out of the app (Round 61): any imported earlier are deleted.
        thread { File(filesDir, "animations").deleteRecursively() }
    }

    override val workManagerConfiguration: Configuration get() = Configuration.Builder().build()
}
