package click.erikaalk.coloroskit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.CoTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalComposeUiApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FocusRingTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun existingThemeKeepsFocusAppearance() {
        rule.setContent {
            CoTheme(dark = false) { assertTrue(coFocusIndication() == null) }
        }
    }

    @Test
    fun ringShowsOnKeyboardFocusOnly() {
        val focus = FocusRequester()
        lateinit var modes: InputModeManager
        rule.setContent {
            modes = LocalInputModeManager.current
            CoTheme(dark = false, enhancedReadability = true) {
                Box(
                    Modifier.testTag("t").focusRequester(focus).size(40.dp).background(Color.White)
                        .clickable(remember { MutableInteractionSource() }, indication = coFocusIndication(RectangleShape)) {},
                )
            }
        }
        fun edge() = rule.onNodeWithTag("t").captureToImage().toPixelMap().let { it[1, it.height / 2].luminance() }
        assertTrue("未聚焦时没有环", edge() > 0.9f)
        rule.runOnIdle {
            modes.requestInputMode(InputMode.Keyboard)
            focus.requestFocus()
        }
        rule.waitForIdle()
        assertTrue("键盘聚焦时内侧有深色环", edge() < 0.2f)
    }
}
