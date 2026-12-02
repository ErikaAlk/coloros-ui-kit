package click.erikaalk.coloroskit.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.CoTheme
import click.erikaalk.coloroskit.tokens.CoTokens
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
    fun menuHidesWhenKeyboardCoversFoldSegment() {
        // 横向铰链在 384–400，锚点在下半屏；键盘高 400，加底部留白后下半屏没有可用空间
        val area = CoFloatingArea(bottom = 400f, hinge = Rect(0f, 384f, 720f, 400f))
        rule.setContent {
            CoTheme(dark = false) {
                CompositionLocalProvider(LocalCoFloatingArea provides area) {
                    Box(Modifier.fillMaxSize()) {
                        Box(Modifier.offset(300.dp, 500.dp).size(44.dp)) {
                            CoPopupMenu(true, {}, listOf("重命名", "删除").map { CoMenuItem(it) {} })
                        }
                        Box(Modifier.offset(300.dp, 500.dp).size(44.dp)) { CoToolTip("长按调整顺序", true, {}) { Box(Modifier.size(44.dp)) } }
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("co-popup-menu", useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithTag("co-tool-tip", useUnmergedTree = true).assertDoesNotExist()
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
