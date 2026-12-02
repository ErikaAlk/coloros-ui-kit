package click.erikaalk.coloroskit.components

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import click.erikaalk.coloroskit.tokens.CoTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 菜单与气泡用的定位器要扣掉键盘、系统栏，并且不跨折叠铰链（spec 12 §2）。密度取 1，像素即 dp。 */
class FloatingAreaTest {
    private val f = CoTokens.Floating
    private val window = IntSize(720, 800)
    private val content = IntSize(168, 216)

    private fun place(anchor: IntRect, area: CoFloatingArea, align: CoFloatingAlign = CoFloatingAlign.End, size: IntSize = content): Pair<CoFloatingPlacement, Int> {
        var placed: CoFloatingPlacement? = null
        val offset = CoFloatingPositionProvider(Density(1f), CoFloatingSide.Bottom, align, f.gap, area = area) { placed = it }
            .calculatePosition(anchor, window, LayoutDirection.Ltr, size)
        return placed!! to offset.y
    }

    @Test
    fun keyboardShrinksRoomBelow() {
        val anchor = IntRect(300, 200, 344, 244)
        val (open, _) = place(anchor, CoFloatingArea())
        assertEquals(CoFloatingSide.Bottom, open.side)
        // 键盘占掉底部 320：下方只剩 800 − 320 − 32 − 244 − 8 = 196，上方 176，取下方并限高
        val ime = 320f
        val (shut, y) = place(anchor, CoFloatingArea(bottom = ime))
        assertEquals(CoFloatingSide.Bottom, shut.side)
        assertEquals(196f, shut.maxHeight, 0.01f)
        assertTrue("菜单底边落在键盘上方", y + shut.maxHeight <= window.height - ime - f.marginBottom.value + 0.01f)
    }

    @Test
    fun keyboardFlipsWhenAboveFits() {
        // 下方被键盘挡住、上方放得下：翻到上方，整块在键盘之上
        val (placed, y) = place(IntRect(300, 420, 344, 464), CoFloatingArea(bottom = 320f))
        assertEquals(CoFloatingSide.Top, placed.side)
        assertTrue(y + content.height <= 420)
    }

    @Test
    fun hingeKeepsPopupOnAnchorHalf() {
        val hinge = Rect(352f, 0f, 368f, 800f)
        val wide = IntSize(240, 100)
        val (left, _) = place(IntRect(300, 100, 344, 144), CoFloatingArea(hinge = hinge), CoFloatingAlign.Start, wide)
        assertTrue("左半屏的浮层不越过铰链", left.x + wide.width <= hinge.left - f.hingeGap.value + 0.01f)
        val (right, _) = place(IntRect(380, 100, 424, 144), CoFloatingArea(hinge = hinge), CoFloatingAlign.End, wide)
        assertTrue("右半屏的浮层不越过铰链", right.x >= hinge.right + f.hingeGap.value - 0.01f)
    }

    @Test
    fun systemBarsAreExcluded() {
        val (placed, y) = place(IntRect(300, 40, 344, 84), CoFloatingArea(top = 48f, bottom = 48f), size = IntSize(168, 760))
        assertTrue(y >= 48 + f.marginTop.value - 0.01f)
        assertTrue(y + placed.maxHeight <= window.height - 48 - f.marginBottom.value + 0.01f)
    }
}
