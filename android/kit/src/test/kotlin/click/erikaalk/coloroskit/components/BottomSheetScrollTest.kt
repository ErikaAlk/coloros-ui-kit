package click.erikaalk.coloroskit.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.CoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

/** 面板里的内容滚到顶之后继续下拉，关闭面板；没到顶时只滚内容。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BottomSheetScrollTest {
    @get:Rule val rule = createComposeRule()

    private var dismissed = 0
    private val scroll = ScrollState(0)
    private var dirty by mutableStateOf(false)

    private fun content() {
        show()
        // 入场等窗口画完第一帧再过 200ms 才开始。Robolectric 不画对话框窗口，这里替它报一次“画完了”
        rule.waitForIdle()
        rule.runOnUiThread { requireNotNull(ShadowDialog.getLatestDialog().window).decorView.viewTreeObserver.dispatchOnDraw() }
        ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
        rule.waitForIdle()
        val root = rule.onNodeWithTag("list", useUnmergedTree = true).fetchSemanticsNode()
        assertTrue("面板没有升起来：${root.positionInWindow}", root.positionInWindow.y < 2000f)
    }

    private fun show() = rule.setContent {
        CoTheme(dark = false) {
            CoBottomSheet(onDismissRequest = { dismissed++ }, dirty = dirty) {
                val cancel = LocalCoBottomSheetCancel.current
                BasicText("取消", Modifier.testTag("cancel").clickable(onClick = cancel))
                Column(Modifier.height(300.dp).testTag("list").verticalScroll(scroll)) {
                    repeat(20) { Box(Modifier.fillMaxWidth().height(60.dp)) }
                }
            }
        }
    }

    @Test
    fun pullingDownAtTopDismisses() {
        content()
        rule.onNodeWithTag("list", useUnmergedTree = true).performTouchInput { swipeDown(durationMillis = 80) }
        rule.waitForIdle()
        assertEquals(1, dismissed)
    }

    @Test
    fun unsavedChangesNeedTheSameGestureTwice() {
        content()
        dirty = true
        rule.waitForIdle()
        rule.onNodeWithTag("list", useUnmergedTree = true).performTouchInput { swipeDown(durationMillis = 80) }
        rule.waitForIdle()
        assertEquals(0, dismissed)
        rule.onNodeWithText("再次下拉关闭", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("cancel", useUnmergedTree = true).performClick()
        rule.waitForIdle()
        assertEquals("换一种方式时重新提示", 0, dismissed)
        rule.onNodeWithText("再点一次“取消”关闭", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("cancel", useUnmergedTree = true).performClick()
        rule.waitForIdle()
        assertEquals(1, dismissed)
    }

    @Test
    fun scrolledContentScrollsBackFirst() {
        content()
        rule.onNodeWithTag("list", useUnmergedTree = true).performTouchInput { swipeUp(durationMillis = 400) }
        rule.waitForIdle()
        val scrolled = scroll.value
        assertEquals("上滑时面板不动", 0, dismissed)
        assertTrue("内容要先滚起来，现在是 $scrolled", scrolled > 60)
        rule.onNodeWithTag("list", useUnmergedTree = true).performTouchInput { swipeDown(startY = centerY, endY = centerY + 60f, durationMillis = 400) }
        rule.waitForIdle()
        assertEquals(0, dismissed)
        assertTrue(scroll.value < scrolled)
    }
}
