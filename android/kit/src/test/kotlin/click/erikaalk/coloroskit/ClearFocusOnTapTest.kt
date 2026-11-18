package click.erikaalk.coloroskit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import click.erikaalk.coloroskit.components.CoSearchBar
import click.erikaalk.coloroskit.components.CoSearchBarState
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** DESIGN §11.7：点输入框以外的空白处失焦收键盘；点按钮、拖动不算（2026-11-17 用户反馈搜索框点外部不失焦）。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClearFocusOnTapTest {
    @get:Rule val rule = createComposeRule()

    private var text by mutableStateOf("")
    private var clicks by mutableIntStateOf(0)
    private var lost = 0

    private fun content() = rule.setContent {
        CoTheme(dark = false) {
            Column(Modifier.fillMaxSize()) {
                BasicTextField(text, { text = it }, Modifier.testTag("field").onFocusChanged { if (!it.isFocused) lost++ })
                Box(Modifier.size(80.dp).testTag("button").clickable { clicks++ })
                Box(Modifier.height(300.dp).fillMaxSize().testTag("blank"))
            }
        }
    }

    /**
     * 断言"焦点丢过一次"而不是"现在没焦点"：Robolectric 不在触摸模式，焦点清掉后系统会把它还给第一个可聚焦的控件；
     * 真机在触摸模式下不会，2026-11-17 PJZ110 上点聊天空白处键盘收起（mInputShown=false）。
     */
    @Test
    fun searchBar_tracksFocusAndPreservesQueryUntilCancelled() {
        val state = CoSearchBarState()
        text = "相册"
        rule.setContent {
            CoTheme(dark = false) {
                Column {
                    CoSearchBar(text, { text = it }, state = state)
                    BasicTextField("", {}, Modifier.testTag("other"))
                }
            }
        }
        val search = rule.onAllNodes(hasSetTextAction())[0]
        search.performClick()
        rule.runOnIdle { assertTrue(state.editing) }
        rule.onNodeWithTag("other").performClick()
        rule.onNodeWithTag("other").assertIsFocused()
        rule.runOnIdle {
            assertEquals(false, state.editing)
            assertEquals("相册", text)
        }
        search.performClick()
        rule.runOnIdle { assertTrue(state.editing) }
        rule.onNodeWithText("取消").performClick()
        rule.runOnIdle {
            assertEquals(false, state.editing)
            assertEquals("", text)
        }
    }

    @Test
    fun tapBlank_clearsFocus() {
        content()
        rule.onNodeWithTag("field").performClick()
        rule.onNodeWithTag("field").assertIsFocused()
        lost = 0
        rule.onNodeWithTag("blank").performClick()
        rule.waitForIdle()
        assertTrue("点空白处后输入框应失焦", lost > 0)
    }

    @Test
    fun tapButton_keepsFocusAndClicks() {
        content()
        rule.onNodeWithTag("field").performClick()
        lost = 0
        rule.onNodeWithTag("button").performClick()
        assertEquals(1, clicks)
        assertEquals("点按钮不应让输入框失焦", 0, lost)
    }

    @Test
    fun dragOnBlank_keepsFocus() {
        content()
        rule.onNodeWithTag("field").performClick()
        lost = 0
        rule.onNodeWithTag("blank").performTouchInput { swipeUp() }
        assertEquals("拖动不应让输入框失焦", 0, lost)
    }
}
