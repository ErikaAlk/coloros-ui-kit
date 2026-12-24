package click.erikaalk.coloroskit.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import kotlinx.coroutines.runBlocking
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import click.erikaalk.coloroskit.CoTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * spec 05 §10：聚焦的输入框连同下方错误说明一起留在滚动容器可见区。
 * 2026-12-02 OPD2413 上键盘升起后“至少 4 位”藏在键盘后面：BasicTextField 只把光标所在行滚进来。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TextFieldVisibleTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var code by mutableStateOf("")
    private val list = LazyListState()

    private fun content() {
        rule.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(rule.activity.window, false) }
        rule.setContent {
            CoTheme(dark = false) {
                LazyColumn(Modifier.fillMaxSize().imePadding().testTag("list"), list) {
                    item { Spacer(Modifier.height(600.dp)) }
                    item {
                        CoTextField(code, { code = it }, label = "验证码", error = if (code.length in 1..3) "至少 4 位" else null)
                    }
                    item { Spacer(Modifier.height(600.dp)) }
                }
            }
        }
    }

    /** 把输入框底边滚到 [bottom]，此时错误说明一出现就落在可见区外。 */
    private fun fieldAt(bottom: Dp) {
        rule.runOnIdle { runBlocking { list.scrollToItem(1) } }
        val field = rule.onNode(hasSetTextAction())
        val below = field.getBoundsInRoot().bottom - bottom
        rule.onNodeWithTag("list").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, with(rule.density) { below.toPx() }) }
        rule.waitForIdle()
        val now = field.getBoundsInRoot().bottom
        assertTrue("输入框底边 $now 应在 $bottom", now in bottom - 1.dp..bottom)
    }

    /** 量未裁剪的位置：滚出可见区的节点被列表裁剪后 getBoundsInRoot 是空矩形，会让断言空过。 */
    private fun assertVisible(visible: Dp) {
        val box = rule.onNode(hasSetTextAction()).getUnclippedBoundsInRoot()
        val error = rule.onNodeWithText("至少 4 位").getUnclippedBoundsInRoot()
        assertTrue("错误说明应有高度：$error", error.bottom > error.top)
        assertTrue("输入框 ${box.top}..${box.bottom} 应在可见区 0..$visible", box.top >= 0.dp && box.bottom <= visible)
        assertTrue("错误说明 ${error.top}..${error.bottom} 应在可见区 0..$visible", error.top >= 0.dp && error.bottom <= visible)
    }

    @Test
    fun errorAppearing_scrollsIntoView() {
        content()
        val screen = rule.onNodeWithTag("list").getBoundsInRoot().bottom
        fieldAt(screen)
        val field = rule.onNode(hasSetTextAction())
        field.performClick()
        field.assertIsFocused()
        field.performTextInput("12")
        rule.waitForIdle()
        assertVisible(screen)
    }

    @Test
    fun keyboardRising_keepsFieldAndErrorAbove() {
        content()
        val screen = rule.onNodeWithTag("list").getBoundsInRoot().bottom
        val keyboard = 240.dp
        fieldAt(screen - keyboard / 2)
        val field = rule.onNode(hasSetTextAction())
        field.performClick()
        field.assertIsFocused()
        field.performTextInput("12")
        rule.waitForIdle()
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
        rule.waitForIdle()
        assertVisible(screen - keyboard)
    }
}
