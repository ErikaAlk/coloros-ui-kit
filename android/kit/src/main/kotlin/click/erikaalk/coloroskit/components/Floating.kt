package click.erikaalk.coloroskit.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import click.erikaalk.coloroskit.findActivity
import kotlinx.coroutines.flow.flowOf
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

/**
 * 定位结果：左上角、最终方位、可用高度、箭头中心在交叉轴上离浮层起边的距离、可用宽度。浮层的实际尺寸不超过可用宽高。
 * [hidden] 为 true 时没有可用空间（例如键盘盖住了锚点所在的折叠分区），浮层不显示，空间恢复后再显示。
 */
@Immutable
data class CoFloatingPlacement(val x: Float, val y: Float, val side: CoFloatingSide, val maxHeight: Float, val arrow: Float, val maxWidth: Float, val hidden: Boolean)

/**
 * 锚定浮层的定位（spec 12 §2，四端同一规则）：间距 → 翻转 → 平移 → 限高 → 箭头，可用区优先。
 * [bounds] 是可用区域（窗口扣掉边缘留白，折叠屏再扣掉铰链另一侧，见 [coFloatingBounds]）。所有长度同一单位。
 */
fun coFloatingPlacement(
    anchor: Rect,
    content: Size,
    bounds: Rect,
    side: CoFloatingSide = CoFloatingSide.Bottom,
    align: CoFloatingAlign = CoFloatingAlign.Center,
    gap: Float,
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
    // 限高、限宽：主轴取所在一侧的空间（键盘压矮时同样缩小），交叉轴取可用区；可用区被占满时为 0
    val width = max(0f, bounds.width)
    val height = max(0f, bounds.height)
    val maxHeight = if (vertical) space(placed).coerceIn(0f, height) else height
    val maxWidth = if (vertical) width else space(placed).coerceIn(0f, width)
    val w = min(content.width, maxWidth)
    val h = min(content.height, maxHeight)
    // 可用区优先：推回 [low, high] 之内
    fun inside(value: Float, size: Float, low: Float, high: Float) = value.coerceIn(low, max(low, high - size))

    fun cross(start: Float, end: Float, size: Float, low: Float, high: Float): Float {
        val wanted = when (align) {
            CoFloatingAlign.Start -> start
            CoFloatingAlign.Center -> (start + end - size) / 2
            CoFloatingAlign.End -> end - size
        }
        // 平移后与锚点保持重叠，锚点或浮层太小时重叠其中较小的整段；锚点落在可用区外时以可用区为准
        val keep = minOf(keepOverlap, end - start, size).coerceAtLeast(0f)
        return inside(inside(wanted, size, low, high).coerceIn(start + keep - size, end - keep), size, low, high)
    }
    val x = if (vertical) cross(anchor.left, anchor.right, w, bounds.left, bounds.right)
    else inside(if (placed == CoFloatingSide.Right) anchor.right + gap else anchor.left - gap - w, w, bounds.left, bounds.right)
    val y = if (!vertical) cross(anchor.top, anchor.bottom, h, bounds.top, bounds.bottom)
    else inside(if (placed == CoFloatingSide.Bottom) anchor.bottom + gap else anchor.top - gap - h, h, bounds.top, bounds.bottom)
    val (center, length) = if (vertical) anchor.center.x - x to w else anchor.center.y - y to h
    val inset = arrowPadding + arrowHalf
    val arrow = if (length < inset * 2) length / 2 else center.coerceIn(inset, length - inset)
    return CoFloatingPlacement(x, y, placed, maxHeight, arrow, maxWidth, hidden = maxWidth <= 0f || maxHeight <= 0f)
}

/**
 * 可用区域：窗口扣掉边缘留白；有铰链时只留锚点中心所在的那一半，并离铰链 [hingeGap]。
 * 留白、键盘和铰链把这一块占满时返回宽或高为 0 的区域，不会左右或上下颠倒。
 */
fun coFloatingBounds(window: Rect, anchor: Rect, left: Float, top: Float, right: Float, bottom: Float, hinge: Rect? = null, hingeGap: Float = 0f): Rect {
    val area = Rect(window.left + left, window.top + top, window.right - right, window.bottom - bottom)
    val half = when {
        hinge == null -> area
        hinge.height >= hinge.width ->
            if (anchor.center.x <= hinge.center.x) area.copy(right = min(area.right, hinge.left - hingeGap)) else area.copy(left = max(area.left, hinge.right + hingeGap))
        else ->
            if (anchor.center.y <= hinge.center.y) area.copy(bottom = min(area.bottom, hinge.top - hingeGap)) else area.copy(top = max(area.top, hinge.bottom + hingeGap))
    }
    return half.copy(right = max(half.left, half.right), bottom = max(half.top, half.bottom))
}

/**
 * 窗口里浮层不能用的部分：[left]…[bottom] 是系统栏、刘海与键盘占的像素（`WindowInsets.safeDrawing`），
 * [hinge] 是折叠铰链在窗口里的像素矩形，没有就是 null。用 [rememberCoFloatingArea] 取当前值。
 */
@Immutable
data class CoFloatingArea(val left: Float = 0f, val top: Float = 0f, val right: Float = 0f, val bottom: Float = 0f, val hinge: Rect? = null) {
    /** 浮层的可用区域：再扣掉 COUI 边缘留白，有铰链时只留锚点那一半（[coFloatingBounds]）。 */
    fun bounds(window: Size, anchor: Rect, side: Float, top: Float, bottom: Float, hingeGap: Float): Rect =
        coFloatingBounds(Rect(0f, 0f, window.width, window.height), anchor, left + side, this.top + top, right + side, this.bottom + bottom, hinge, hingeGap)
}

/** 指定浮层的不可用区域，替代从窗口读取的值：界面嵌在自定义窗口里时用，测试也用它模拟折叠屏与键盘。 */
val LocalCoFloatingArea = staticCompositionLocalOf<CoFloatingArea?> { null }

/** 当前窗口的系统栏、刘海、键盘与折叠铰链，键盘弹起、展开或折叠时更新；提供了 [LocalCoFloatingArea] 时用它。 */
@Composable
fun rememberCoFloatingArea(): CoFloatingArea {
    val given = LocalCoFloatingArea.current
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val safe = WindowInsets.safeDrawing
    val activity = LocalContext.current.findActivity()
    val layout by remember(activity) { activity?.let { WindowInfoTracker.getOrCreate(it).windowLayoutInfo(it) } ?: flowOf(null) }.collectAsState(initial = null)
    val hinge = layout?.displayFeatures?.filterIsInstance<FoldingFeature>()?.firstOrNull { it.isSeparating }?.bounds
    return given ?: CoFloatingArea(
        safe.getLeft(density, direction).toFloat(), safe.getTop(density).toFloat(), safe.getRight(density, direction).toFloat(), safe.getBottom(density).toFloat(),
        hinge?.let { Rect(it.left.toFloat(), it.top.toFloat(), it.right.toFloat(), it.bottom.toFloat()) },
    )
}

/**
 * 给 [androidx.compose.ui.window.Popup] 用的定位器。[outset] 是内容四周为阴影留的透明边，定位按里面的卡片算。
 * [area] 为系统栏、键盘与折叠铰链（[rememberCoFloatingArea]），浮层不落到键盘后面、不跨铰链。
 */
class CoFloatingPositionProvider(
    private val density: Density,
    private val side: CoFloatingSide = CoFloatingSide.Bottom,
    private val align: CoFloatingAlign = CoFloatingAlign.Center,
    private val gap: Dp = F.gap,
    private val outset: Dp = F.gap * 0f,
    private val area: CoFloatingArea = CoFloatingArea(),
    private val onPlaced: (CoFloatingPlacement) -> Unit = {},
) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset = with(density) {
        val room = outset.toPx()
        val content = Size(popupContentSize.width - room * 2, popupContentSize.height - room * 2)
        val anchor = Rect(anchorBounds.left.toFloat(), anchorBounds.top.toFloat(), anchorBounds.right.toFloat(), anchorBounds.bottom.toFloat())
        val bounds = area.bounds(windowSize.toSize(), anchor, F.marginSide.toPx(), F.marginTop.toPx(), F.marginBottom.toPx(), F.hingeGap.toPx())
        val mirrored = if (layoutDirection == LayoutDirection.Rtl) when (align) {
            CoFloatingAlign.Start -> CoFloatingAlign.End
            CoFloatingAlign.End -> CoFloatingAlign.Start
            CoFloatingAlign.Center -> CoFloatingAlign.Center
        } else align
        val placement = coFloatingPlacement(
            anchor, content, bounds, side, mirrored, gap.toPx(), F.keepOverlap.toPx(), F.arrowPadding.toPx(), CoTokens.ToolTip.arrowWidth.toPx() / 2,
        )
        onPlaced(placement)
        IntOffset((placement.x - room).roundToInt(), (placement.y - room).roundToInt())
    }
}
