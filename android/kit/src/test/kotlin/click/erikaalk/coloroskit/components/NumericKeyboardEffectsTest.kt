package click.erikaalk.coloroskit.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NumericKeyboardEffectsTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun entryUsesResourceStaggerAndCompletes() {
        assertEquals(9, numericKeyEntryOrder(10, false))
        assertEquals(10, numericKeyEntryOrder(11, false))
        assertEquals(10, numericKeyEntryOrder(10, true))
        assertEquals(0f, numericKeyEntry(0f, 0).first)
        assertEquals(1f, numericKeyEntry(0f, 0).second)
        assertTrue(numericKeyEntry(250f, 0).first > numericKeyEntry(250f, 8).first)
        assertEquals(1f, numericKeyEntry(676f, 11).first)
        assertEquals(0f, numericKeyEntry(676f, 11).second)
    }

    @Test
    fun disabledDuringPressDoesNotDispatchAndCanBeEnabledAgain() {
        var enabled by mutableStateOf(true)
        var calls = 0
        rule.setContent { CoNumericKeyboard(onDigit = { calls++ }, enabled = enabled, lightEffect = true) }
        rule.onNodeWithText("1").performTouchInput { down(center) }
        rule.runOnIdle { enabled = false }
        rule.waitForIdle()
        rule.onNodeWithText("1").performTouchInput { up() }
        rule.waitForIdle()
        assertEquals(0, calls)
        rule.runOnIdle { enabled = true }
        rule.onNodeWithText("1").performClick()
        rule.waitForIdle()
        assertEquals(1, calls)
    }

    @Test
    fun entryDoesNotAcceptInputBeforeVisible() {
        rule.mainClock.autoAdvance = false
        rule.setContent { CoNumericKeyboard(onDigit = {}, animateEntry = true, lightEffect = true) }
        rule.onNodeWithText("1").assertIsNotEnabled()
        rule.mainClock.advanceTimeBy(750)
        rule.onNodeWithText("0").assertIsEnabled()
    }
}
