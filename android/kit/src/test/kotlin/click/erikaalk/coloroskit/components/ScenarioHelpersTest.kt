package click.erikaalk.coloroskit.components

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 新组件里的纯计算：指示点档位与窗口、加载点透明度、索引条折叠、左滑越界阻尼。 */
class ScenarioHelpersTest {
    @Test
    fun indicatorAllLargeWhenFew() {
        assertArrayEquals(intArrayOf(3, 3, 3, 3, 3, 3), indicatorLevels(6, 0))
    }

    @Test
    fun indicatorShrinksTowardEdges() {
        // 10 页、窗口在开头：4 大 + 中 + 小，共 6 个
        assertArrayEquals(intArrayOf(3, 3, 3, 3, 2, 1, 0, 0, 0, 0), indicatorLevels(10, 0))
        // 窗口在中间：两侧各一个中点，小点让位（最多 6 个）
        assertArrayEquals(intArrayOf(0, 0, 2, 3, 3, 3, 3, 2, 0, 0), indicatorLevels(10, 3))
        assertTrue(indicatorLevels(10, 3).count { it > 0 } <= 6)
    }

    @Test
    fun indicatorWindowMovesOnlyWhenSelectionLeaves() {
        assertEquals(0, indicatorWindow(3, 0, 10))
        assertEquals(1, indicatorWindow(4, 0, 10))
        assertEquals(1, indicatorWindow(2, 1, 10))
        assertEquals(0, indicatorWindow(0, 1, 10))
        assertEquals(6, indicatorWindow(9, 0, 10))
    }

    @Test
    fun loadingDotAlphaFollowsCouiTimeline() {
        assertEquals(0.2f, loadingDotAlpha(0f), 1e-4f)
        assertEquals(0.5f, loadingDotAlpha(133f), 1e-4f)
        assertEquals(1f, loadingDotAlpha(300f), 1e-4f)
        assertEquals(0.5f, loadingDotAlpha(534f), 1e-4f)
        assertEquals(0.2f, loadingDotAlpha(1000f), 1e-4f)
        // 负时刻（错开的点）按周期取模
        assertEquals(loadingDotAlpha(1332f - 333f), loadingDotAlpha(-333f), 1e-4f)
    }

    @Test
    fun indexSlotsKeepEndsAndAlternateDots() {
        assertArrayEquals(IntArray(28) { it }, indexSlots(28, 40))
        val s = indexSlots(28, 10) // 偶数格退一格成奇数，首尾是字母、奇数位是圆点
        assertEquals(9, s.size)
        assertEquals(0, s.first())
        assertEquals(27, s.last())
        assertTrue(s.filterIndexed { i, _ -> i % 2 == 1 }.all { it == -1 })
    }

    @Test
    fun rubberIsInvertible() {
        for (x in listOf(0f, 10f, 100f, 500f)) assertEquals(x, unRubber(rubber(x, 800f), 800f), 0.05f)
        assertTrue(rubber(100f, 800f) < 100f)
    }
}
