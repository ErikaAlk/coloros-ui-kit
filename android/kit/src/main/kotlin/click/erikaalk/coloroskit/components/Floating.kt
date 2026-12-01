package click.erikaalk.coloroskit.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.PopupPositionProvider
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val F = CoTokens.Floating

enum class CoFloatingSide { Top, Bottom, Left, Right }

enum class CoFloatingAlign { Start, Center, End }

/** 定位结果：左上角、最终方位、主轴可用空间、箭头中心在交叉轴上离浮层起边的距离。 */
@Immutable
data class CoFloatingPlacement(val x: Float, val y: Float, val side: CoFloatingSide, val maxHeight: Float, val arrow: Float)

/**
 * 锚定浮层的定位（spec 12 §2，四端同一规则）：间距 → 翻转 → 平移 → 限高 → 箭头。
 * [bounds] 是可用区域（窗口扣掉边缘留白，折叠屏再扣掉铰链另一侧，见 [coFloatingBounds]）。所有长度同一单位。
 */
fun coFloatingPlacement(
    anchor: Rect,
    content: Size,
    bounds: Rect,
    side: CoFloatingSide = CoFloatingSide.Bottom,
    align: CoFloatingAlign = CoFloatingAlign.Center,
    gap: Float,
    minHeight: Float,
    keepOverlap: Float,
    arrowPadding: Float,
    arrowHalf: Float,
): CoFloatingPlacement {
    val vertical = side == CoFloatingSide.Top || side == CoFloatingSide.Bottom
    fun space(s: CoFloatingSide) = when (s) {
        CoFloatingSide.Top -> anchor.top - gap - bounds.top
        CoFloatingSide.Bottom -> bounds.bottom - anchor.bottom - gap
        CoFloatingSide.Left -> anchor.left - gap - bounds.left
        CoFloatingSide.Right -> bounds.right - anchor.right - gap
    }
    val opposite = when (side) {
        CoFloatingSide.Top -> CoFloatingSide.Bottom
        CoFloatingSide.Bottom -> CoFloatingSide.Top
        CoFloatingSide.Left -> CoFloatingSide.Right
        CoFloatingSide.Right -> CoFloatingSide.Left
    }
    val need = if (vertical) content.height else content.width
    val placed = when {
        need <= space(side) -> side
        need <= space(opposite) -> opposite
        else -> if (space(side) >= space(opposite)) side else opposite
    }
    val available = if (vertical) max(minHeight, space(placed)) else bounds.height
    val w = min(content.width, bounds.width)
    val h = if (vertical) min(content.height, available) else min(content.height, bounds.height)

    fun cross(start: Float, end: Float, size: Float, low: Float, high: Float): Float {
        val wanted = when (align) {
            CoFloatingAlign.Start -> start
            CoFloatingAlign.Center -> (start + end - size) / 2
            CoFloatingAlign.End -> end - size
        }
        val shifted = wanted.coerceIn(low, max(low, high - size))
        // 平移后仍与锚点保持重叠，锚点太小时重叠整个锚点
        val keep = min(keepOverlap, end - start)
        return shifted.coerceIn(start + keep - size, end - keep)
    }
    val x = if (vertical) cross(anchor.left, anchor.right, w, bounds.left, bounds.right)
    else if (placed == CoFloatingSide.Right) anchor.right + gap else anchor.left - gap - w
    val y = if (!vertical) cross(anchor.top, anchor.bottom, h, bounds.top, bounds.bottom)
    else if (placed == CoFloatingSide.Bottom) anchor.bottom + gap else anchor.top - gap - h
    val (center, length) = if (vertical) anchor.center.x - x to w else anchor.center.y - y to h
    val inset = arrowPadding + arrowHalf
    val arrow = if (length < inset * 2) length / 2 else center.coerceIn(inset, length - inset)
    return CoFloatingPlacement(x, y, placed, available, arrow)
}

/** 可用区域：窗口扣掉边缘留白；有铰链时只留锚点中心所在的那一半，并离铰链 [hingeGap]。 */
fun coFloatingBounds(window: Rect, anchor: Rect, left: Float, top: Float, right: Float, bottom: Float, hinge: Rect? = null, hingeGap: Float = 0f): Rect {
    val area = Rect(window.left + left, window.top + top, window.right - right, window.bottom - bottom)
    if (hinge == null) return area
    val upright = hinge.height >= hinge.width
    return if (upright) {
        if (anchor.center.x <= hinge.center.x) area.copy(right = min(area.right, hinge.left - hingeGap)) else area.copy(left = max(area.left, hinge.right + hingeGap))
    } else {
        if (anchor.center.y <= hinge.center.y) area.copy(bottom = min(area.bottom, hinge.top - hingeGap)) else area.copy(top = max(area.top, hinge.bottom + hingeGap))
    }
}

/**
 * 给 [androidx.compose.ui.window.Popup] 用的定位器。[outset] 是内容四周为阴影留的透明边，定位按里面的卡片算。
 * [hinge] 为折叠铰链在窗口里的像素矩形（`WindowLayoutInfo` 的 FoldingFeature.bounds），没有就传 null。
 */
class CoFloatingPositionProvider(
    private val density: Density,
    private val side: CoFloatingSide = CoFloatingSide.Bottom,
    private val align: CoFloatingAlign = CoFloatingAlign.Center,
    private val gap: Dp = F.gap,
    private val outset: Dp = F.gap * 0f,
    private val hinge: Rect? = null,
    private val onPlaced: (CoFloatingPlacement) -> Unit = {},
) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset = with(density) {
        val room = outset.toPx()
        val content = Size(popupContentSize.width - room * 2, popupContentSize.height - room * 2)
        val anchor = Rect(anchorBounds.left.toFloat(), anchorBounds.top.toFloat(), anchorBounds.right.toFloat(), anchorBounds.bottom.toFloat())
        val window = windowSize.toSize()
        val bounds = coFloatingBounds(
            Rect(0f, 0f, window.width, window.height), anchor,
            F.marginSide.toPx(), F.marginTop.toPx(), F.marginSide.toPx(), F.marginBottom.toPx(), hinge, F.hingeGap.toPx(),
        )
        val mirrored = if (layoutDirection == LayoutDirection.Rtl) when (align) {
            CoFloatingAlign.Start -> CoFloatingAlign.End
            CoFloatingAlign.End -> CoFloatingAlign.Start
            CoFloatingAlign.Center -> CoFloatingAlign.Center
        } else align
        val placement = coFloatingPlacement(
            anchor, content, bounds, side, mirrored, gap.toPx(), F.minHeight.toPx(), F.keepOverlap.toPx(), F.arrowPadding.toPx(), CoTokens.ToolTip.arrowWidth.toPx() / 2,
        )
        onPlaced(placement)
        IntOffset((placement.x - room).roundToInt(), (placement.y - room).roundToInt())
    }
}
