package click.erikaalk.coloroskit.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.CoTheme
import click.erikaalk.coloroskit.tokens.CoTokens
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ToastReorderTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun toast_swipeDismisses() {
        val state = CoToastState()
        state.show("笔记已恢复至原笔记本", durationMillis = null)
        rule.setContent { CoTheme { Box(Modifier.fillMaxSize()) { CoToastHost(state, Modifier.align(Alignment.BottomCenter)) } } }
        rule.waitForIdle()
        rule.onNodeWithText("笔记已恢复至原笔记本").performTouchInput {
            down(center)
            repeat(8) { moveBy(Offset(10.dp.toPx(), 0f), delayMillis = 16) }
            up()
        }
        rule.waitForIdle()
        rule.onAllNodesWithText("笔记已恢复至原笔记本").assertCountEquals(0)
    }

    @Test
    fun toast_closesAfterDuration() {
        val state = CoToastState()
        state.show("已保存")
        rule.mainClock.autoAdvance = false
        rule.setContent { CoTheme { Box(Modifier.fillMaxSize()) { CoToastHost(state, Modifier.align(Alignment.BottomCenter)) } } }
        rule.mainClock.advanceTimeBy(CoTokens.SnackBar.duration - 800L)
        rule.onAllNodesWithText("已保存").assertCountEquals(1)
        rule.mainClock.advanceTimeBy(2500)
        rule.onAllNodesWithText("已保存").assertCountEquals(0)
    }

    private fun list(onReorder: (List<String>) -> Unit, items: () -> List<String>) = rule.setContent {
        CoTheme {
            CoReorderableList(items(), { it }, { it }, onReorder, Modifier.fillMaxSize()) { item, reorder ->
                CoCardRow(reorder.position) { Box(reorder.handle.size(48.dp).testTag("手柄$item")); androidx.compose.foundation.text.BasicText(item) }
            }
        }
    }

    @Test
    fun reorder_dragHandle() {
        var items by mutableStateOf(listOf("甲", "乙", "丙", "丁"))
        list({ items = it }) { items }
        rule.onNodeWithTag("手柄甲").performTouchInput {
            down(center)
            // 行高约 68dp：拖过第三行的中线、不到第四行的中线
            repeat(18) { moveBy(Offset(0f, 10.dp.toPx()), delayMillis = 32) }
            up()
        }
        rule.waitForIdle()
        assertEquals(listOf("乙", "丙", "甲", "丁"), items)
    }

    /** 先拖一次把手势协程起起来，列表变了再拖，拿到的必须是新列表。 */
    @Test
    fun reorder_usesCurrentItems() {
        var items by mutableStateOf(listOf("甲", "乙", "丙"))
        list({ items = it }) { items }
        rule.onNodeWithTag("手柄甲").performTouchInput { down(center); repeat(3) { moveBy(Offset(0f, 4.dp.toPx())) }; up() }
        rule.runOnIdle { items = listOf("丙", "乙", "甲") }
        rule.waitForIdle()
        rule.onNodeWithTag("手柄甲").performTouchInput {
            down(center)
            repeat(11) { moveBy(Offset(0f, -10.dp.toPx()), delayMillis = 32) }
            up()
        }
        rule.waitForIdle()
        assertEquals(listOf("丙", "甲", "乙"), items)
    }

    @Test
    fun reorder_accessibilityAction() {
        var items by mutableStateOf(listOf("甲", "乙", "丙"))
        list({ items = it }) { items }
        val node = rule.onNodeWithTag("手柄丙").fetchSemanticsNode()
        val actions = generateSequence(node) { it.parent }.first { SemanticsActions.CustomActions in it.config }.config[SemanticsActions.CustomActions]
        rule.runOnIdle { actions.first { it.label == "移到最前" }.action() }
        rule.waitForIdle()
        assertEquals(listOf("丙", "甲", "乙"), items)
    }
}
