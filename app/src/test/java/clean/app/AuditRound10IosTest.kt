package clean.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import clean.app.android.AndroidHaptics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Audit round 10, the iPhone fixes that live in shared code (docs/audit-2026-12.md P-5, P-8, P-9). The rest of the round (launch arguments, launch colour,
 * grabber, icons) is iOS-only and is checked by compiling and by CI.
 */
@Category(Regression::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi")
class AuditRound10IosTest {
    @get:Rule val compose = createComposeRule()

    @Test fun aTapOnEmptyGroundTakesTheFocusFromAFieldAndATapOnTheFieldKeepsIt() {
        var focused = false
        compose.setContent {
            var text by remember { mutableStateOf("") }
            Column(Modifier.fillMaxSize().dismissKeyboardOnTap()) {
                BasicTextField(
                    text, { text = it }, Modifier.fillMaxWidth().height(48.dp).testTag("field").onFocusChanged { focused = it.isFocused },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), keyboardActions = clearFocusOnDone(),
                )
                Box(Modifier.fillMaxWidth().height(300.dp).testTag("ground"))
            }
        }
        compose.onNodeWithTag("field").performClick(); compose.waitForIdle()
        assertTrue("a tap on the field focuses it", focused)
        compose.onNodeWithTag("field").performTouchInput { click() }; compose.waitForIdle()
        assertTrue("and a second tap on it does not drop the focus", focused)
        compose.onNodeWithTag("ground").performClick(); compose.waitForIdle()
        assertFalse("a tap on empty ground clears it", focused)
    }

    @Test fun theTransferPageIsCalledImportAndExportWhereThereIsNoHealthSection() {
        assertEquals("Import and export", pageTitle(PAGE_TRANSFER, hasHealth = false))
        assertEquals(PAGE_TRANSFER, pageTitle(PAGE_TRANSFER, hasHealth = true))
        assertEquals(PAGE_BACKUP, pageTitle(PAGE_BACKUP, hasHealth = false))
    }

    @Test fun theLinkTipUsesTheHomeScreenWordsOnTheIPhoneAndTheLauncherWordsOnAndroid() {
        assertTrue(aboutTips(apple = false).any { "launcher icon" in it })
        assertFalse(aboutTips(apple = false).any { "Home Screen" in it })
        assertTrue(aboutTips(apple = true).any { "Home Screen quick actions" in it })
        assertFalse(aboutTips(apple = true).any { "launcher" in it })
        assertEquals(aboutTips(false).size, aboutTips(true).size)
    }

    @Test fun aSetTickIsItsOwnBuzzThatAndroidPlaysAsTheSameClickAsBefore() {
        for (sdk in listOf(26, 29, 30, 34, 35)) assertEquals(AndroidHaptics.constantFor(Haptic.Confirm, sdk), AndroidHaptics.constantFor(Haptic.Set, sdk))
        assertEquals(Haptic.Confirm.rank, Haptic.Set.rank)
        HapticGate.reset()
        assertTrue(HapticGate.allows(Haptic.Set, 1_000)); assertFalse("two ticks together are one buzz", HapticGate.allows(Haptic.Set, 1_050))
        HapticGate.reset()
    }
}
