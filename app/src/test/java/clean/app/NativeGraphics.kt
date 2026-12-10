package clean.app

import android.graphics.Bitmap
import android.graphics.Canvas
import java.nio.ByteBuffer

/**
 * Loads Robolectric's native graphics on the test's own thread before a test starts, buffer handling included (the native side looks up
 * `java.nio` classes lazily, the first time a bitmap's pixels go through a buffer). On GitHub's Linux runner that first lookup otherwise
 * happened on the background thread that blurs photo thumbnails, and the test JVM aborted with "JniConstants: Class not found:
 * java/nio/FloatBuffer" (Round30Test and Round31Test, December 2026). Doing it again later costs nothing.
 */
fun loadNativeGraphicsFirst() {
    val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
    Canvas(bitmap).drawColor(0)
    val argb = IntArray(4)
    bitmap.getPixels(argb, 0, 2, 0, 0, 2, 2)
    bitmap.setPixels(argb, 0, 2, 0, 0, 2, 2)
    val buffer = ByteBuffer.allocate(bitmap.byteCount)
    bitmap.copyPixelsToBuffer(buffer)
    buffer.rewind()
    bitmap.copyPixelsFromBuffer(buffer)
    bitmap.recycle()
}
