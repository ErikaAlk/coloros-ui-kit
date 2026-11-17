package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private val R = CoTokens.ScrollBar

/** 滚动条要的三个量：进度 0..1、可见比例 0..1、按进度跳转。 */
interface CoScrollbarAdapter {
    val progress: Float
    val visibleFraction: Float
    val scrollable: ScrollableState
    suspend fun scrollToProgress(p: Float)
}

/** [ScrollState]（Column + verticalScroll）的适配：精确。 */
val ScrollState.coScrollbarAdapter: CoScrollbarAdapter get() = object : CoScrollbarAdapter {
    override val progress get() = if (maxValue == 0 || maxValue == Int.MAX_VALUE) 0f else value / maxValue.toFloat()
    override val visibleFraction get() = viewportSize.let { v -> if (v <= 0 || maxValue == Int.MAX_VALUE) 1f else v / (v + maxValue).toFloat() }
    override val scrollable get() = this@coScrollbarAdapter
    override suspend fun scrollToProgress(p: Float) { scrollTo((p * maxValue).toInt()) }
}

/** [LazyListState] 的适配：按可见项的平均高度估算总长（COUIRecyclerView 的滚动条同样是估算）。 */
val LazyListState.coScrollbarAdapter: CoScrollbarAdapter
    get() = object : CoScrollbarAdapter {
        private val info get() = layoutInfo
        private fun avg(): Float = info.visibleItemsInfo.let { v -> if (v.isEmpty()) 1f else v.sumOf { it.size }.toFloat() / v.size }
        private fun viewport() = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
        private fun total() = avg() * info.totalItemsCount + info.beforeContentPadding + info.afterContentPadding
        override val progress: Float
            get() {
                val max = total() - viewport()
                if (max <= 0f) return 0f
                if (!canScrollForward) return 1f
                return ((firstVisibleItemIndex * avg() + firstVisibleItemScrollOffset) / max).coerceIn(0f, 1f)
            }
        override val visibleFraction get() = (viewport() / total().coerceAtLeast(1f)).coerceIn(0f, 1f)
        override val scrollable get() = this@coScrollbarAdapter
        override suspend fun scrollToProgress(p: Float) {
            val target = p * (total() - viewport()).coerceAtLeast(0f)
            val a = avg()
            val i = (target / a).toInt().coerceIn(0, (info.totalItemsCount - 1).coerceAtLeast(0))
            scrollToItem(i, (target - i * a).toInt())
        }
    }

/** [LazyGridState] 的适配：按行估算。 */
val LazyGridState.coScrollbarAdapter: CoScrollbarAdapter
    get() = object : CoScrollbarAdapter {
        private val info get() = layoutInfo
        private fun perRow(): Int = info.visibleItemsInfo.let { v -> if (v.isEmpty()) 1 else v.count { it.row == v.first().row }.coerceAtLeast(1) }
        private fun rowH(): Float = info.visibleItemsInfo.firstOrNull()?.size?.height?.toFloat() ?: 1f
        private fun viewport() = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
        private fun total() = rowH() * ((info.totalItemsCount + perRow() - 1) / perRow())
        override val progress: Float
            get() {
                val max = total() - viewport()
                if (max <= 0f) return 0f
                if (!canScrollForward) return 1f
                return (((firstVisibleItemIndex / perRow()) * rowH() + firstVisibleItemScrollOffset) / max).coerceIn(0f, 1f)
            }
        override val visibleFraction get() = (viewport() / total().coerceAtLeast(1f)).coerceIn(0f, 1f)
        override val scrollable get() = this@coScrollbarAdapter
        override suspend fun scrollToProgress(p: Float) {
            val target = p * (total() - viewport()).coerceAtLeast(0f)
            val row = (target / rowH()).toInt()
            scrollToItem((row * perRow()).coerceIn(0, (info.totalItemsCount - 1).coerceAtLeast(0)), (target - row * rowH()).toInt())
        }
    }

/**
 * 可拖动滚动条（COUIScrollBar，spec 06 §6）：叠在滚动容器右缘（Box 里 Alignment.CenterEnd + fillMaxHeight）。
 * 触控宽 14dp，常态可见 3dp、按住 6dp，全圆角，上内缩 8dp、下 16dp、最短 48dp；停止滚动 2000ms 后淡出（唤起后至少显示 750ms）。
 * 按住滑块拖动按比例跳转；内容不足一屏时不显示。
 */
@Composable
fun CoScrollbar(adapter: CoScrollbarAdapter, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val alpha = remember { Animatable(0f) }
    var pressed by remember { mutableStateOf(false) }
    val a by rememberUpdatedState(adapter)
    val inset by animateFloatAsState(if (pressed) R.insetPressed.value else R.inset.value, R.widthSpring.spec(), label = "thumb")
    val color = R.thumb.current

    // 滚动时出现；停下 2000ms 后淡出，出现后至少留 750ms
    LaunchedEffect(adapter.scrollable) {
        snapshotFlow { a.scrollable.isScrollInProgress || pressed }.collectLatest { busy ->
            if (busy) { if (a.visibleFraction < 1f) alpha.snapTo(1f) }
            else if (alpha.value > 0f) {
                delay(maxOf(R.hideDelay, R.minShow).toLong())
                alpha.animateTo(0f, tween(R.fade))
            }
        }
    }

    fun thumbGeometry(h: Float, top: Float, bottom: Float, min: Float): Pair<Float, Float> {
        val track = (h - top - bottom).coerceAtLeast(0f)
        val len = (track * a.visibleFraction).coerceIn(min.coerceAtMost(track), track)
        return top + (track - len) * a.progress to len
    }

    androidx.compose.foundation.layout.Box(
        modifier.width(R.touchWidth).fillMaxHeight()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (alpha.value <= 0f || a.visibleFraction >= 1f) return@awaitEachGesture
                    val (y0, len) = thumbGeometry(size.height.toFloat(), R.insetTop.toPx(), R.insetBottom.toPx(), R.minLength.toPx())
                    if (down.position.y !in y0..(y0 + len)) return@awaitEachGesture
                    down.consume()
                    pressed = true
                    val grab = down.position.y - y0
                    try {
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) break
                            ch.consume()
                            val track = size.height - R.insetTop.toPx() - R.insetBottom.toPx() - len
                            val p = ((ch.position.y - grab - R.insetTop.toPx()) / track.coerceAtLeast(1f)).coerceIn(0f, 1f)
                            scope.launch { a.scrollToProgress(p) }
                        }
                    } finally { pressed = false }
                }
            }
            .drawBehind {
                if (alpha.value <= 0f || a.visibleFraction >= 1f) return@drawBehind
                val (y, len) = thumbGeometry(size.height, R.insetTop.toPx(), R.insetBottom.toPx(), R.minLength.toPx())
                val i = androidx.compose.ui.unit.Dp(inset).toPx()
                val w = size.width - 2 * i
                drawRoundRect(color.copy(alpha = color.alpha * alpha.value), Offset(i, y), Size(w, len), CornerRadius(w / 2))
            },
    )
}
