package clean.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Rohan's video (2026-12-15): switching the Statistics card's range, the figures rolled in with gaps between the characters ("522, 291",
 * "121h 2 4m") and closed up with a jump a moment after they had stopped. The roll's last frame must be the text at rest, pixel for pixel,
 * with the app's tight number style (letter spacing -0.02 em) and without it.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-xhdpi")
class RollLandsTest {
    @get:Rule val compose = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    /** The window as drawn now (capturing through the rule waits for a redraw that never comes under Robolectric). */
    private fun shot(): IntArray { val v = compose.activity.window.decorView; val b = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b)); return IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) } }

    private val pairs = listOf("13,028" to "522,291", "3h 55m" to "121h 24m", "62" to "1818", "4" to "139", "522,291" to "13,028", "121h 24m" to "0s")

    private fun mismatch(style: TextStyle): List<String> {
        val overlay = mutableStateOf(false)
        val pair = mutableStateOf(pairs[0])
        compose.setContent {
            Box(Modifier.fillMaxSize().background(Color.Black).padding(8.dp)) {
                val (from, to) = pair.value
                if (overlay.value) RollOverlay(AnnotatedString(from), AnnotatedString(to), { 1f }, style, FontWeight.SemiBold)
                else Text(AnnotatedString(to), style = style, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
        }
        val wrong = mutableListOf<String>()
        for (p in pairs) {
            pair.value = p; overlay.value = false; compose.waitForIdle()
            val rest = shot()
            overlay.value = true; compose.waitForIdle()
            val last = shot()
            val off = rest.indices.count { i -> val a = rest[i]; val b = last[i]; maxOf(kotlin.math.abs((a shr 16 and 255) - (b shr 16 and 255)), kotlin.math.abs((a shr 8 and 255) - (b shr 8 and 255)), kotlin.math.abs((a and 255) - (b and 255))) > 24 }
            if (off > 4) wrong += "${p.first} -> ${p.second}: $off px differ between the roll's last frame and the text at rest"
        }
        return wrong
    }

    @Test fun theRollEndsOnTheTextAtRestWithTightSpacing() {
        val wrong = mismatch(TextStyle(color = Color.White, fontSize = 22.sp, letterSpacing = (-0.02).em))
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }

    @Test fun theRollEndsOnTheTextAtRestWithPlainSpacing() {
        val wrong = mismatch(TextStyle(color = Color.White, fontSize = 22.sp))
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }
}
