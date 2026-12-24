package click.erikaalk.coloroskit.sample

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 首页滚到靠下处点「验证码」输入 12：键盘弹出后输入框和下面的“至少 4 位”都在键盘上方。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SampleKeyboardTest {
    @get:Rule val rule = createAndroidComposeRule<SampleActivity>()

    @Test
    fun codeField_staysAboveKeyboard() {
        val list = rule.onAllNodes(hasScrollToIndexAction()).onFirst()
        list.performScrollToNode(hasText("验证码"))
        val field = rule.onNode(hasSetTextAction() and (hasText("验证码") or hasAnyDescendant(hasText("验证码"))))
        val screen = rule.onRoot().getBoundsInRoot().bottom
        // 把输入框挪到底部悬浮导航栏上方，键盘弹出后会盖住它
        val below = field.getBoundsInRoot().bottom - (screen - 120.dp)
        list.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, with(rule.density) { below.toPx() }) }
        rule.waitForIdle()
        val keyboard = 240.dp
        assertTrue("输入框应当在键盘会盖住的位置", field.getBoundsInRoot().bottom > screen - keyboard)

        field.performClick()
        field.assertIsFocused()
        rule.runOnIdle {
            val px = with(rule.density) { keyboard.roundToPx() }
            // 和系统一样从窗口根部分发：edge-to-edge 下窗口不缩小，键盘高度只经 WindowInsets.ime 传给页面
            ViewCompat.dispatchApplyWindowInsets(
                rule.activity.window.decorView,
                WindowInsetsCompat.Builder()
                    .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, px))
                    .setVisible(WindowInsetsCompat.Type.ime(), true)
                    .build(),
            )
        }
        field.performTextInput("12")
        rule.waitForIdle()

        // 量未裁剪的位置：滚出可见区的节点被列表裁剪后 getBoundsInRoot 是空矩形，会让断言空过
        val visible = screen - keyboard
        val box = field.getUnclippedBoundsInRoot()
        val error = rule.onNodeWithText("至少 4 位").getUnclippedBoundsInRoot()
        assertTrue("错误说明应有高度：$error", error.bottom > error.top)
        assertTrue("输入框 ${box.top}..${box.bottom} 应在键盘上方 $visible", box.top >= 0.dp && box.bottom <= visible)
        assertTrue("错误说明 ${error.top}..${error.bottom} 应在键盘上方 $visible", error.top >= 0.dp && error.bottom <= visible)
    }
}
