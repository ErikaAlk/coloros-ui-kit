package click.erikaalk.coloroskit.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.CoTheme
import click.erikaalk.coloroskit.tokens.CoTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 菜单与气泡的实际尺寸和位置都在可用区里：窄的折叠分区、键盘弹起时的长气泡（spec 12 §2）。窗口 720×800dp，密度 1。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w720dp-h800dp-mdpi")
class FloatingComponentTest {
    @get:Rule val rule = createComposeRule()
    private val f = CoTokens.Floating

    private fun screen(tag: String): Rect {
        val node = rule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        val at = node.positionOnScreen
        return Rect(at.x, at.y, at.x + node.size.width, at.y + node.size.height)
    }

    @Test
    fun menuFitsNarrowFoldSegment() {
        // 铰链在 180–196：左半可用宽 180 − 16 − 16 = 148，比菜单最小宽度还窄
        val hinge = Rect(180f, 0f, 196f, 800f)
        rule.setContent {
            CoTheme(dark = false) {
                CompositionLocalProvider(LocalCoFloatingArea provides CoFloatingArea(hinge = hinge)) {
                    Box(Modifier.fillMaxSize()) {
                        Box(Modifier.offset(100.dp, 100.dp).size(44.dp)) {
                            CoPopupMenu(true, {}, listOf("重命名", "移到其他笔记本", "复制链接", "删除").map { CoMenuItem(it) {} })
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        val menu = screen("co-popup-menu")
        assertTrue("菜单 $menu 在左半可用区里", menu.left >= f.marginSide.value - 0.5f && menu.right <= hinge.left - f.hingeGap.value + 0.5f)
    }

    @Test
    fun menuClosesWhenKeyboardCoversFoldSegment() {
        // 横向铰链在 384–400，锚点在下半屏；键盘高 400，加底部留白后下半屏没有可用空间
        val area = CoFloatingArea(bottom = 400f, hinge = Rect(0f, 384f, 720f, 400f))
        var menu by mutableStateOf(true)
        var tip by mutableStateOf(true)
        var taps = 0
        val focus = FocusRequester()
        rule.setContent {
            CoTheme(dark = false) {
                CompositionLocalProvider(LocalCoFloatingArea provides area) {
                    Box(Modifier.fillMaxSize()) {
                        // 上半屏左上角的按钮，不在键盘下面
                        Box(Modifier.size(120.dp, 60.dp).testTag("below").focusRequester(focus).focusable().clickable { taps++ })
                        Box(Modifier.offset(300.dp, 500.dp).size(44.dp)) {
                            CoPopupMenu(menu, { menu = false }, listOf("重命名", "删除").map { CoMenuItem(it) {} })
                        }
                        Box(Modifier.offset(300.dp, 500.dp).size(44.dp)) { CoToolTip("长按调整顺序", tip, { tip = false }) { Box(Modifier.size(44.dp)) } }
                    }
                }
            }
        }
        rule.waitForIdle()
        // 菜单和气泡都请求了关闭，弹窗窗口已移除，不再接走点击和键盘焦点
        assertFalse("菜单请求关闭", menu)
        assertFalse("气泡请求关闭", tip)
        rule.onAllNodes(isPopup()).assertCountEquals(0)
        rule.onNodeWithTag("below").performClick()
        assertEquals(1, taps)
        rule.runOnIdle { focus.requestFocus() }
        rule.onNodeWithTag("below").assertIsFocused()
    }

    @Test
    fun longTipStaysAboveKeyboard() {
        val keyboard = 500f
        // 约 1300 字，自然高度远超锚点上方的可用高度
        val text = List(60) { "仅在连接 Wi-Fi 时同步附件，移动网络下暂停同步" }.joinToString("")
        rule.setContent {
            CoTheme(dark = false) {
                CompositionLocalProvider(LocalCoFloatingArea provides CoFloatingArea(bottom = keyboard)) {
                    Box(Modifier.fillMaxSize()) {
                        Box(Modifier.offset(300.dp, 200.dp).size(44.dp)) { CoToolTip(text, true, {}) { Box(Modifier.size(44.dp)) } }
                    }
                }
            }
        }
        rule.waitForIdle()
        val tip = screen("co-tool-tip")
        assertTrue("气泡 $tip 不落到键盘后面", tip.bottom <= 800 - keyboard - f.marginBottom.value + CoTokens.ToolTip.arrowHeight.value + 0.5f)
        assertTrue("气泡 $tip 不出顶部安全区", tip.top >= f.marginTop.value - CoTokens.ToolTip.arrowHeight.value - 0.5f)
        assertTrue("气泡 $tip 在锚点上方", tip.bottom <= 200f + 0.5f)
    }
}
