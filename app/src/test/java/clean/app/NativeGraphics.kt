package clean.app

import android.graphics.Bitmap
import android.graphics.Canvas

/**
 * Loads Robolectric's native graphics on the test's own thread before a test starts. On GitHub's Linux runner the first load could
 * otherwise happen on a background thread (a photo thumbnail decoded on IO) while the main thread was drawing, and the test JVM then
 * aborted with "JniConstants: Class not found: java/nio/FloatBuffer" (Round30Test and Round31Test, December 2026). Loading it is idempotent.
 */
fun loadNativeGraphicsFirst() {
    val bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    Canvas(bitmap).drawColor(0)
    bitmap.recycle()
}
