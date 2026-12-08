package clean.app

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.max
import kotlin.math.roundToInt

/*
 * Round 58: the frosted cards' blur, made once. A frosted card blurs the page's background alone, and the background does not move while the list
 * does, so the blur of it is the same picture on every frame: it is made once (here, off the main thread, a quarter of the screen's size) and each card
 * shows its own part of it, moved with a layer offset as the card moves. Before, each card on screen blurred its part afresh on every frame of a
 * scroll (Haze), which the phone's trace put at about half of Home's frame (round 56). Haze stays for the moment before the picture is made, and for
 * the glass over the pages themselves (the bar, the plus, the band under the bar), whose source does move.
 */

/** Set once the first still frost has waited out the app's start ([FROST_START_WAIT]); later ones (a new background) are made at once. */
object FrostStart { var waited = false }

/** How long after the data is in the first still frost waits: past the first full screen, Home's tiles and the Library's list (about 1.4 s in). */
const val FROST_START_WAIT = 2500L

/** How much smaller than the screen the still frost is made: the blur is wide (22 dp), so a quarter loses nothing that can be seen. */
internal const val FROST_SCALE = 0.25f

/**
 * The page's background [backdrop], [width] by [height] pixels at [density], drawn a quarter of the size and blurred to match Haze's blur of it
 * ([GlassBlur], a Gaussian that Android draws with sigma 0.577 x radius + 0.5 at Haze's half scale): three box passes of the same width.
 */
fun stillFrost(backdrop: Backdrop, width: Int, height: Int, density: Float, keepGoing: () -> Boolean = { true }): ImageBitmap? {
    val w = max(1, (width * FROST_SCALE).roundToInt())
    val h = max(1, (height * FROST_SCALE).roundToInt())
    val image = ImageBitmap(w, h)
    val canvas = Canvas(image)
    canvas.scale(w.toFloat() / width, h.toFloat() / height)
    // Paper draws nothing until its tiles are made; make them here (the same call the page makes off the main thread).
    if (backdrop.spec.pattern == BgPattern.Paper) Paper.warm(backdrop.look.dark)
    val whole = Rect(0f, 0f, width.toFloat(), height.toFloat())
    if (backdrop.layered) canvas.saveLayer(whole, Paint())
    CanvasDrawScope().draw(Density(density), LayoutDirection.Ltr, canvas, Size(width.toFloat(), height.toFloat())) { backdrop.draw(this, density) }
    if (backdrop.layered) canvas.restore()
    return if (blurInPlace(image, frostRadius(density), keepGoing)) image else null
}

/** The box radius, in the still frost's pixels, of three passes that make Haze's blur at [density]. */
fun frostRadius(density: Float): Int {
    val full = 0.57735f * GlassBlur.value * density + 1f
    return clean.core.boxRadiusFor(full * FROST_SCALE)
}

/**
 * Blurs [image] (opaque) with three box passes of [radius] on each colour, the edge pixel repeating ([boxBlur], the photo background's). False, with the
 * picture left as it is, once [keepGoing] says it is no longer wanted (a newer background or size has started one of its own).
 */
private fun blurInPlace(image: ImageBitmap, radius: Int, keepGoing: () -> Boolean): Boolean {
    val w = image.width
    val h = image.height
    val argb = IntArray(w * h)
    image.readPixels(argb, 0, 0, w, h)
    val channels = Array(3) { c -> FloatArray(w * h) { i -> ((argb[i] shr (16 - 8 * c)) and 0xFF).toFloat() } }
    for (channel in channels) repeat(3) {
        if (!keepGoing()) return false
        boxBlur(channel, w, h, radius)
    }
    if (!keepGoing()) return false
    for (i in argb.indices) {
        val r = channels[0][i].roundToInt().coerceIn(0, 255)
        val g = channels[1][i].roundToInt().coerceIn(0, 255)
        val b = channels[2][i].roundToInt().coerceIn(0, 255)
        argb[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
    writePixels(image, argb)
    return true
}

/** Writes [argb] (opaque, the image's width by its height) into [image]: on Android in one call, elsewhere by [writePixelsByRuns]. */
expect fun writePixels(image: ImageBitmap, argb: IntArray)

/** Writes [argb] (opaque, w x h) into [image], one rectangle per run of the same colour along a row (a blur has long runs). */
fun writePixelsByRuns(image: ImageBitmap, argb: IntArray) {
    val w = image.width
    val h = image.height
    val canvas = Canvas(image)
    val paint = Paint().apply { isAntiAlias = false; blendMode = androidx.compose.ui.graphics.BlendMode.Src }
    for (y in 0 until h) {
        var x = 0
        while (x < w) {
            val c = argb[y * w + x]
            var end = x + 1
            while (end < w && argb[y * w + end] == c) end++
            paint.color = Color(c)
            canvas.drawRect(x.toFloat(), y.toFloat(), end.toFloat(), y + 1f, paint)
            x = end
        }
    }
}

/** The still frost under a card: [frost]'s picture, drawn under the card's content and moved as the card moves. The card clips it to its shape. */
internal fun Modifier.stillFrost(frost: Frost, image: ImageBitmap): Modifier = this then StillFrostElement(frost, image)

private class StillFrostElement(val frost: Frost, val image: ImageBitmap) : ModifierNodeElement<StillFrostNode>() {
    override fun create() = StillFrostNode(frost, image)
    override fun update(node: StillFrostNode) = node.update(frost, image)
    override fun equals(other: Any?) = other is StillFrostElement && other.frost === frost && other.image === image
    override fun hashCode() = frost.hashCode() * 31 + image.hashCode()
}

/**
 * Draws the picture through a layer of its own, recorded once; as the card moves only that layer's offset changes, so neither the picture nor the card's
 * own drawing is done again on a frame where the card has only moved.
 */
private class StillFrostNode(private var frost: Frost, private var image: ImageBitmap) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {
    private var layer: GraphicsLayer? = null
    private var recorded = false

    override fun onAttach() { layer = requireGraphicsContext().createGraphicsLayer() }

    override fun onDetach() {
        layer?.let { requireGraphicsContext().releaseGraphicsLayer(it) }
        layer = null
        recorded = false
    }

    fun update(frost: Frost, image: ImageBitmap) {
        if (image !== this.image || frost !== this.frost) { recorded = false; invalidateDraw() }
        this.frost = frost
        this.image = image
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) = place(coordinates)

    private fun place(coordinates: LayoutCoordinates) {
        val l = layer ?: return
        if (!coordinates.isAttached) return
        // On the screen, not in the root: a sheet or a popup opened from a tab is a window of its own, with a root of its own.
        val at = coordinates.positionOnScreen()
        l.translationX = frost.origin.x - at.x
        l.translationY = frost.origin.y - at.y
    }

    override fun ContentDrawScope.draw() {
        val l = layer
        val size = frost.size
        if (l != null && size.width > 0 && size.height > 0) {
            if (!recorded) {
                l.record(this, layoutDirection, size) { drawImage(image, dstSize = size, filterQuality = FilterQuality.Low) }
                recorded = true
            }
            place(requireLayoutCoordinates())
            drawLayer(l)
        }
        drawContent()
    }
}
