package clean.app

import androidx.compose.ui.graphics.ImageBitmap

actual fun writePixels(image: ImageBitmap, argb: IntArray) = writePixelsByRuns(image, argb)
