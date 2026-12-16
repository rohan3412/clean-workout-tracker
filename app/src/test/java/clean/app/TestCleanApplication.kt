package clean.app

/**
 * Robolectric uses this in place of [CleanApplication] in every test (its convention: "Test" + the manifest's application class, same package).
 * It loads native graphics on the test thread before anything else runs. On GitHub's Linux runner the first native buffer lookup
 * otherwise happened on a background thread (photo thumbnails) and aborted the whole test JVM with "JniConstants: Class not found:
 * java/nio/FloatBuffer": Round30Test and Round31Test (fixed per class, 2026-12-10), then Round39Test (2026-12-15). Now every class is covered.
 */
class TestCleanApplication : CleanApplication() {
    override fun onCreate() {
        loadNativeGraphicsFirst()
        super.onCreate()
    }
}
