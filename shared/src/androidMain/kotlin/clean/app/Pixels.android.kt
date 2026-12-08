package clean.app

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap

/** Android: the whole picture in one call (the bitmap of an [ImageBitmap] made in code is mutable). */
actual fun writePixels(image: ImageBitmap, argb: IntArray) {
    image.asAndroidBitmap().setPixels(argb, 0, image.width, 0, 0, image.width, image.height)
}
