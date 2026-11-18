package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import click.erikaalk.coloroskit.tokens.CoTokens

private val I = CoTokens.PageIndicator

/**
 * 每个点的大小档：3 大、2 中、1 小、0 隐藏（COUIPageIndicator）。大点窗口最多 4 个、从 [windowStart] 起；
 * 窗口外第 1 个点为中、第 2 个为小，再往外隐藏；同时显示超过 [maxVisible] 个时先去掉小点。页数不超过 [maxVisible] 时全是大点。
 */
internal fun indicatorLevels(count: Int, windowStart: Int, maxVisible: Int = I.maxVisible): IntArray {
    if (count <= maxVisible) return IntArray(count) { 3 }
    val large = maxVisible - 2
    val ws = windowStart.coerceIn(0, count - large)
    val lv = IntArray(count) { i ->
        val d = if (i < ws) ws - i else if (i >= ws + large) i - (ws + large - 1) else 0
        when (d) { 0 -> 3; 1 -> 2; 2 -> 1; else -> 0 }
    }
    if (lv.count { it > 0 } > maxVisible) for (i in lv.indices) if (lv[i] == 1) lv[i] = 0
    return lv
}

/** 大点窗口跟着选中页移动：选中页走出窗口时把窗口推过去一格，留在窗口内时不动。 */
internal fun indicatorWindow(current: Int, windowStart: Int, count: Int, maxVisible: Int = I.maxVisible): Int {
    if (count <= maxVisible) return 0
    val large = maxVisible - 2
    val ws = when {
        current < windowStart -> current
        current > windowStart + large - 1 -> current - large + 1
        else -> windowStart
    }
    return ws.coerceIn(0, count - large)
}

/**
 * 页面指示点（COUIPageIndicator，spec 05 §15）：6dp 点、间距 3dp；最多显示 6 个，靠边的点逐级缩成 4.5dp、2.5dp。
 * [page] 是当前页、[pageOffset] 是翻页进度（-1..1，配合 Pager 的 currentPageOffsetFraction 传入时选中点跟手移动），
 * 选中点用弹簧（阻尼 1、刚度 1500）跟随。[onPageClick] 不为 null 时点点跳页。读屏朗读"第 x 页，共 n 页"。
 */
@Composable
fun CoPageIndicator(
    pageCount: Int,
    page: Int,
    modifier: Modifier = Modifier,
    pageOffset: Float = 0f,
    onPageClick: ((Int) -> Unit)? = null,
    description: (page: Int, count: Int) -> String = { p, n -> "第 ${p + 1} 页，共 $n 页" },
) {
    if (pageCount <= 0) return
    // 窗口位置取决于上一次的位置（选中页走出窗口才推），不需要触发重组，用普通数组记住
    val window = remember(pageCount) { intArrayOf(indicatorWindow(page, 0, pageCount)) }
    val target = (page + pageOffset).coerceIn(0f, (pageCount - 1).toFloat())
    val sel = remember(pageCount) { Animatable(target) }
    LaunchedEffect(target) {
        if (pageOffset != 0f) sel.snapTo(target) else sel.animateTo(target, I.follow.spec())
    }
    val p = sel.value.coerceIn(0f, (pageCount - 1).toFloat())
    val a = p.toInt()
    val b = (a + 1).coerceAtMost(pageCount - 1)
    val f = p - a
    val left = indicatorWindow(a, window[0], pageCount)
    val right = indicatorWindow(b, window[0], pageCount)
    SideEffect { window[0] = if (f == 0f || left >= window[0]) left else right }
    val from = indicatorLevels(pageCount, left)
    val to = indicatorLevels(pageCount, right)
    fun diameter(level: Int) = when (level) { 3 -> I.dot.value; 2 -> I.dotMedium.value; 1 -> I.dotSmall.value; else -> 0f }
    val sizes = from.indices.map { diameter(from[it]) * (1 - f) + diameter(to[it]) * f }
    val gaps = from.indices.map {
        I.gap.value * ((if (from[it] > 0) 1 - f else 0f) + (if (to[it] > 0) f else 0f))
    }
    val width = sizes.sum() + gaps.sum() - I.gap.value
    val latestSizes by rememberUpdatedState(sizes)
    val latestGaps by rememberUpdatedState(gaps)
    val color = I.color.current
    val selected = I.selected.current
    val click by rememberUpdatedState(onPageClick)
    Canvas(
        modifier.width(Dp(width)).height(I.dot)
            .semantics {
                contentDescription = description(page, pageCount)
                stateDescription = description(page, pageCount)
            }
            .pointerInput(pageCount) {
                detectTapGestures { o ->
                    val c = click ?: return@detectTapGestures
                    var x = 0f
                    for (i in 0 until pageCount) {
                        val s = Dp(latestSizes[i]).toPx()
                        if (s <= 0f) continue
                        val gap = Dp(latestGaps[i]).toPx()
                        if (o.x < x + s + gap / 2) { c(i); return@detectTapGestures }
                        x += s + gap
                    }
                }
            },
    ) {
        val centers = FloatArray(pageCount)
        var x = 0f
        for (i in 0 until pageCount) {
            val s = Dp(sizes[i]).toPx()
            centers[i] = x + s / 2
            if (s > 0f) { drawCircle(color, s / 2, Offset(x + s / 2, size.height / 2)); x += s + Dp(gaps[i]).toPx() }
        }
        // 选中点：在相邻两点中心之间插值
        val cx = centers[a] + (centers[b] - centers[a]) * f
        val r = (Dp(sizes[a]).toPx() * (1 - f) + Dp(sizes[b]).toPx() * f) / 2
        drawCircle(selected, r, Offset(cx, size.height / 2))
    }
}

/**
 * 展开箭头（COUIRotateView，spec 05 §16）：折叠 / 展开时朝下的箭头旋转 180°，400ms Path(0.133, 0, 0.3, 1)。
 * 放在可折叠标题行的行尾；整行负责点击与"展开 / 收起"的读屏状态（见 [stateDescription] 用法），箭头本身不进无障碍树。
 */
@Composable
fun CoExpandArrow(expanded: Boolean, modifier: Modifier = Modifier, tint: androidx.compose.ui.graphics.Color = CoTokens.Color.label3.current) {
    val E = CoTokens.ExpandArrow
    val angle by animateFloatAsState(if (expanded) 180f else 0f, E.ease.tween(E.duration), label = "expand")
    Canvas(modifier.size(E.size).graphicsLayer { rotationZ = angle }) {
        val k = size.minDimension / 24f
        val path = Path().apply { moveTo(7f * k, 10f * k); lineTo(12f * k, 15f * k); lineTo(17f * k, 10f * k) }
        drawPath(path, tint, style = Stroke(E.stroke.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** 给可折叠标题行用的读屏状态文案（COUIRotateView 在"展开"与"收起"之间切换）。 */
fun coExpandState(expanded: Boolean): String = if (expanded) "已展开" else "已收起"
