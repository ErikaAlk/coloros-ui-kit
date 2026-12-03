package click.erikaalk.coloroskit.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onRoot
import kotlinx.coroutines.runBlocking
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.CoTheme
import click.erikaalk.coloroskit.tokens.CoTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    /** 被挤出前三条的提示不计时；前面的关闭后补位，仍能读到并点它的操作。 */
    @Test
    fun toast_queuedWaitsUntilVisible() {
        val state = CoToastState()
        var undone = false
        state.show("已归档 3 篇笔记", action = CoToastAction("撤销") { undone = true })
        val sticky = List(3) { state.show("第${it + 1}条通知", durationMillis = null) }
        rule.mainClock.autoAdvance = false
        rule.setContent { CoTheme { Box(Modifier.fillMaxSize()) { CoToastHost(state, Modifier.align(Alignment.BottomCenter)) } } }
        rule.mainClock.advanceTimeBy(CoTokens.Toast.durationAction + 2000L)
        rule.onAllNodesWithText("已归档 3 篇笔记").assertCountEquals(1)
        rule.runOnIdle { sticky.forEach(state::dismiss) }
        rule.mainClock.advanceTimeBy(1000)
        rule.onNodeWithText("撤销").performClick()
        rule.mainClock.advanceTimeBy(1000)
        assertTrue(undone)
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

    /** 在可以滚动的长列表里把第一行拖到第二位：列表不跟着被移走的首行滚动，原来的第二行在拖动中和放下后都留在顶部可见。 */
    @Test
    fun reorder_firstRowKeepsListInPlace() {
        val rest = (5..20).map { "第${it}项" }
        var items by mutableStateOf(listOf("甲", "乙", "丙", "丁") + rest)
        lateinit var state: LazyListState
        rule.setContent {
            state = rememberLazyListState()
            CoTheme {
                CoReorderableList(items, { it }, { it }, { items = it }, Modifier.fillMaxSize(), state = state) { item, reorder ->
                    CoCardRow(reorder.position) { Box(reorder.handle.size(48.dp).testTag("手柄$item")); androidx.compose.foundation.text.BasicText(item) }
                }
            }
        }
        rule.onNodeWithTag("手柄甲").performTouchInput {
            down(center)
            // 行高约 68dp：扣掉起拖的 slop 后，拖过第二行的中线、不到第三行的中线
            repeat(10) { moveBy(Offset(0f, 10.dp.toPx()), delayMillis = 32) }
        }
        // 手指停在第二行附近，不在自动滚动区：列表应当静止下来
        rule.waitForIdle()
        assertEquals(0, state.firstVisibleItemIndex)
        rule.onNodeWithText("乙").assertIsDisplayed()
        rule.onNodeWithTag("手柄甲").performTouchInput { up() }
        rule.waitForIdle()
        assertEquals(listOf("乙", "甲", "丙", "丁") + rest, items)
        assertEquals(0, state.firstVisibleItemIndex)
        assertEquals(0, state.firstVisibleItemScrollOffset)
        rule.onNodeWithText("乙").assertIsDisplayed()
        rule.onNodeWithText("甲").assertIsDisplayed()
    }

    private fun center(tag: String, dx: Dp = 0.dp): Offset {
        val b = rule.onNodeWithTag(tag).getBoundsInRoot()
        return with(rule.density) { Offset(((b.left + b.right) / 2 + dx).toPx(), ((b.top + b.bottom) / 2).toPx()) }
    }

    /** 第一根手指拖着甲越过乙，第二根手指按在同一手柄上，第一根先松开：立即放下；第二根之后的移动不再拖动。 */
    @Test
    fun reorder_sameGripOriginatingFingerDrops() {
        var items by mutableStateOf(listOf("甲", "乙", "丙", "丁"))
        val written = mutableListOf<List<String>>()
        list({ written += it; items = it }) { items }
        val start = center("手柄甲")
        rule.onRoot().performTouchInput {
            down(0, start)
            repeat(10) { moveBy(0, Offset(0f, 10.dp.toPx()), delayMillis = 32) }
        }
        rule.waitForIdle()
        val same = center("手柄甲", (-8).dp)
        rule.onRoot().performTouchInput { down(1, same); up(0) }
        rule.waitForIdle()
        assertEquals(listOf(listOf("乙", "甲", "丙", "丁")), written)
        rule.onRoot().performTouchInput {
            repeat(8) { moveBy(1, Offset(0f, 10.dp.toPx()), delayMillis = 32) }
            up(1)
        }
        rule.waitForIdle()
        assertEquals(listOf(listOf("乙", "甲", "丙", "丁")), written)
    }

    /**
     * 可以滚动的长列表：第一根手指拖着甲越过乙的中线，第二根手指按在第5项的行身上，然后第一根手指松开。
     * 返回列表状态和写回记录，第二根手指仍按着。
     */
    private fun restingFingerOnRow(): Pair<LazyListState, List<List<String>>> {
        var items by mutableStateOf(listOf("甲", "乙", "丙", "丁") + (5..20).map { "第${it}项" })
        val written = mutableListOf<List<String>>()
        lateinit var state: LazyListState
        rule.setContent {
            state = rememberLazyListState()
            CoTheme {
                CoReorderableList(items, { it }, { it }, { written += it; items = it }, Modifier.fillMaxSize(), state = state) { item, reorder ->
                    CoCardRow(reorder.position) { Box(reorder.handle.size(48.dp).testTag("手柄$item")); androidx.compose.foundation.text.BasicText(item) }
                }
            }
        }
        val start = center("手柄甲")
        rule.onRoot().performTouchInput {
            down(0, start)
            repeat(10) { moveBy(0, Offset(0f, 10.dp.toPx()), delayMillis = 32) }
        }
        rule.waitForIdle()
        val row = rule.onNodeWithText("第5项").getBoundsInRoot()
        val rest = with(rule.density) { Offset(((row.left + row.right) / 2).toPx(), ((row.top + row.bottom) / 2).toPx()) }
        rule.onRoot().performTouchInput { down(1, rest) }
        rule.mainClock.advanceTimeBy(16)
        rule.onRoot().performTouchInput { up(0) }
        rule.mainClock.advanceTimeBy(32)
        return state to written
    }

    /** 拖动中按在别的行上的手指，起拖的手指松开后移动也不滚动列表。 */
    @Test
    fun reorder_restingFingerDoesNotScrollAfterDrop() {
        val (state, written) = restingFingerOnRow()
        rule.onRoot().performTouchInput {
            repeat(13) { moveBy(1, Offset(0f, -10.dp.toPx()), delayMillis = 16) }
            up(1)
        }
        rule.waitForIdle()
        assertEquals(listOf(listOf("乙", "甲", "丙", "丁") + (5..20).map { "第${it}项" }), written)
        assertEquals(0, state.firstVisibleItemIndex)
        assertEquals(0, state.firstVisibleItemScrollOffset)
    }

    /** 拖动放下、按着的手指也抬起后，新按下的手指照常滚动列表。 */
    @Test
    fun reorder_newFingerScrollsAfterDrop() {
        val (state, written) = restingFingerOnRow()
        rule.onRoot().performTouchInput { up(1) }
        rule.waitForIdle()
        val row = rule.onNodeWithText("第6项").getBoundsInRoot()
        val start = with(rule.density) { Offset(((row.left + row.right) / 2).toPx(), ((row.top + row.bottom) / 2).toPx()) }
        rule.onRoot().performTouchInput {
            down(2, start)
            repeat(20) { moveBy(2, Offset(0f, -10.dp.toPx()), delayMillis = 16) }
            up(2)
        }
        rule.waitForIdle()
        assertEquals(1, written.size)
        assertTrue("列表应当滚动：${state.firstVisibleItemIndex}/${state.firstVisibleItemScrollOffset}", state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 0)
    }

    /** 两根手指先后按在甲的手柄上，第二根先松开：第一根照常拖动，松开时提交一次。 */
    @Test
    fun reorder_sameGripOtherFingerLiftsFirst() {
        var items by mutableStateOf(listOf("甲", "乙", "丙", "丁"))
        val written = mutableListOf<List<String>>()
        list({ written += it; items = it }) { items }
        val start = center("手柄甲")
        rule.onRoot().performTouchInput {
            down(0, start)
            down(1, start - Offset(8.dp.toPx(), 0f))
            repeat(10) { moveBy(0, Offset(0f, 10.dp.toPx()), delayMillis = 32) }
            up(1)
            repeat(8) { moveBy(0, Offset(0f, 10.dp.toPx()), delayMillis = 32) }
        }
        rule.waitForIdle()
        assertEquals(emptyList<List<String>>(), written)
        rule.onRoot().performTouchInput { up(0) }
        rule.waitForIdle()
        assertEquals(listOf(listOf("乙", "丙", "甲", "丁")), written)
    }

    /** 第一根手指拖着甲不放，第二根手指拖动丁的手柄再松开：甲的拖动不受影响，只在第一根手指松开时提交一次。 */
    @Test
    fun reorder_secondFingerDoesNotTouchActiveDrag() {
        var items by mutableStateOf(listOf("甲", "乙", "丙", "丁"))
        val written = mutableListOf<List<String>>()
        list({ written += it; items = it }) { items }
        val start = center("手柄甲")
        rule.onRoot().performTouchInput {
            down(0, start)
            repeat(10) { moveBy(0, Offset(0f, 10.dp.toPx()), delayMillis = 32) }
        }
        rule.waitForIdle()
        val other = center("手柄丁")
        rule.onRoot().performTouchInput {
            down(1, other)
            repeat(4) { moveBy(1, Offset(0f, -10.dp.toPx()), delayMillis = 32) }
            up(1)
        }
        rule.waitForIdle()
        assertEquals(emptyList<List<String>>(), written)
        rule.onRoot().performTouchInput {
            repeat(8) { moveBy(0, Offset(0f, 10.dp.toPx()), delayMillis = 32) }
            up(0)
        }
        rule.waitForIdle()
        assertEquals(listOf(listOf("乙", "丙", "甲", "丁")), written)
    }

    /** 长列表滚走再滚回来，行重新进入组合后照样能拖。 */
    @Test
    fun reorder_rowReenteringCompositionStillDrags() {
        val rest = (5..40).map { "第${it}项" }
        var items by mutableStateOf(listOf("甲", "乙", "丙", "丁") + rest)
        lateinit var state: LazyListState
        rule.setContent {
            state = rememberLazyListState()
            CoTheme {
                CoReorderableList(items, { it }, { it }, { items = it }, Modifier.fillMaxSize(), state = state) { item, reorder ->
                    CoCardRow(reorder.position) { Box(reorder.handle.size(48.dp).testTag("手柄$item")); androidx.compose.foundation.text.BasicText(item) }
                }
            }
        }
        rule.runOnIdle { runBlocking { state.scrollToItem(30) } }
        rule.onAllNodesWithText("甲").assertCountEquals(0)
        rule.runOnIdle { runBlocking { state.scrollToItem(0) } }
        rule.onNodeWithTag("手柄甲").performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, 10.dp.toPx()), delayMillis = 32) }
            up()
        }
        rule.waitForIdle()
        assertEquals(listOf("乙", "甲", "丙", "丁") + rest, items)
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

    /** 拖动中宿主删掉一项或重排：放弃这次拖动，不把旧快照写回去。 */
    @Test
    fun reorder_hostDeletesDuringDrag() = hostChangesDuringDrag(listOf("甲", "丙"))

    @Test
    fun reorder_hostReordersDuringDrag() = hostChangesDuringDrag(listOf("丙", "乙", "甲"))

    private fun hostChangesDuringDrag(change: List<String>) {
        var items by mutableStateOf(listOf("甲", "乙", "丙"))
        val written = mutableListOf<List<String>>()
        list({ written += it; items = it }) { items }
        rule.onNodeWithTag("手柄甲").performTouchInput {
            down(center)
            repeat(16) { moveBy(Offset(0f, 10.dp.toPx()), delayMillis = 32) }
        }
        rule.runOnIdle { items = change }
        rule.waitForIdle()
        rule.onNodeWithTag("手柄甲").performTouchInput { repeat(4) { moveBy(Offset(0f, 10.dp.toPx()), delayMillis = 32) }; up() }
        rule.waitForIdle()
        assertEquals(emptyList<List<String>>(), written)
        assertEquals(change, items)
        rule.onAllNodesWithText("乙").assertCountEquals(if ("乙" in change) 1 else 0)
    }

    private data class Note(val id: String, val title: String)

    /** 拖动中宿主只更新了内容（同 key）：放下后交给宿主的是最新内容。 */
    @Test
    fun reorder_hostUpdatesContentDuringDrag() {
        var items by mutableStateOf(listOf(Note("a", "甲"), Note("b", "乙"), Note("c", "丙")))
        rule.setContent {
            CoTheme {
                CoReorderableList(items, { it.id }, { it.title }, { items = it }, Modifier.fillMaxSize()) { item, reorder ->
                    CoCardRow(reorder.position) { Box(reorder.handle.size(48.dp).testTag("手柄${item.id}")); androidx.compose.foundation.text.BasicText(item.title) }
                }
            }
        }
        rule.onNodeWithTag("手柄a").performTouchInput {
            down(center)
            repeat(16) { moveBy(Offset(0f, 10.dp.toPx()), delayMillis = 32) }
        }
        rule.runOnIdle { items = items.map { if (it.id == "b") it.copy(title = "乙（已同步）") else it } }
        rule.waitForIdle()
        rule.onNodeWithTag("手柄a").performTouchInput { repeat(4) { moveBy(Offset(0f, 10.dp.toPx()), delayMillis = 32) }; up() }
        rule.waitForIdle()
        assertEquals(listOf(Note("b", "乙（已同步）"), Note("c", "丙"), Note("a", "甲")), items)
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
