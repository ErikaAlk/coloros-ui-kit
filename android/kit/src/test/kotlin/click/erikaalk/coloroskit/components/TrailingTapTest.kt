package click.erikaalk.coloroskit.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 行尾复选框只负责显示、整行接勾选（CoTrailing.CheckBox）。点在复选框本身上也得勾得上：
 * 拾笺多选删除发现，复选框里禁用的 toggleable 把点击吃掉了，只有点文字才勾得上。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TrailingTapTest {
    @get:Rule val rule = createComposeRule()

    // 复选框中心离行右缘：卡片外边距 16 + 行内边距 16 + 半个图标 12
    private val checkBoxFromRight = 44.dp

    @Test
    fun cardRow_tapOnTrailingCheckBoxToggles() {
        var checked by mutableStateOf(false)
        rule.setContent {
            Box(Modifier.width(360.dp)) {
                CoCardRow(CoCardPosition.Full, Modifier.testTag("row"), trailing = CoTrailing.CheckBox(checked) { checked = it }) {
                    BasicText("资料", Modifier.weight(1f))
                }
            }
        }
        for (expected in listOf(true, false)) {
            rule.onNodeWithTag("row").performTouchInput { click(Offset(width - checkBoxFromRight.toPx(), centerY)) }
            rule.waitForIdle()
            assertEquals(expected, checked)
        }
    }

    @Test
    fun listItem_tapOnTrailingCheckBoxToggles() {
        var checked by mutableStateOf(false)
        rule.setContent {
            Box(Modifier.width(360.dp)) {
                CoListItem("微信", CoCardPosition.Full, Modifier.testTag("row"), trailing = CoTrailing.CheckBox(checked) { checked = it })
            }
        }
        rule.onNodeWithTag("row").performTouchInput { click(Offset(width - checkBoxFromRight.toPx(), centerY)) }
        rule.waitForIdle()
        assertEquals(true, checked)
    }
}
