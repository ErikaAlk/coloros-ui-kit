package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.material.CoSmoothShape
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val S = CoTokens.SlideView

/** 左滑露出的一个操作（COUISlideMenuItem）。[destructive] 为 true 时底色是错误色，点了先播删除动画再回调。图标、文字至少给一个。 */
class CoSwipeAction(
    val label: String,
    val onClick: () -> Unit,
    val destructive: Boolean = false,
    val background: Color? = null,
    val icon: (@Composable (tint: Color) -> Unit)? = null,
)

/** 左滑行的状态：[open] / [close] 由应用调用（比如同一列表只允许一行展开时，展开新行前收起旧行）。 */
@Stable
class CoSwipeState internal constructor(internal val scope: CoroutineScope) {
    internal val offset = Animatable(0f)   // ≤ 0，px
    internal var menuWidth = 0f   // 组合时按操作数算出，不需要触发重组
    internal var rowWidth = 0f
    internal var raw = 0f          // 这次拖动的手指距离（未加越界阻尼），px
    /** 删除动画的行高比例：1 = 原高，0 = 收完。 */
    internal val height = Animatable(1f)
    internal var deleting by mutableStateOf(false)
    internal var deleteStart = 0f

    val isOpen: Boolean get() = offset.targetValue < 0f && !deleting

    fun open() {
        if (deleting) return
        // 同一时刻只展开一行
        opened?.takeIf { it !== this }?.close()
        opened = this
        scope.launch { offset.animateTo(-menuWidth, S.snap.spec()) }
    }
    fun close() { release(); if (!deleting) scope.launch { offset.animateTo(0f, S.collapseEase.tween(S.collapse)) } }

    internal fun release() { if (opened === this) opened = null }

    private companion object { var opened: CoSwipeState? = null }

    internal suspend fun delete(then: () -> Unit) {
        if (deleting) return
        deleteStart = offset.value
        deleting = true
        offset.animateTo(deleteStart - rowWidth, S.deleteEase.tween(S.deleteSlide))
        height.animateTo(0f, S.deleteEase.tween(S.deleteCollapse))
        then()
    }
}

@Composable
fun rememberCoSwipeState(): CoSwipeState {
    val scope = rememberCoroutineScope()
    val state = remember { CoSwipeState(scope) }
    DisposableEffect(state) { onDispose { state.release() } }
    return state
}

/**
 * 左滑操作（COUISlideView，spec 06 §11）：行内容左滑露出右侧操作（RTL 镜像）。
 * 横向位移过 8px 且 |dx| × 0.8 > |dy| 才接管，之后父列表不再拦截；拉过菜单宽后按回弹阻尼衰减。
 * 松手：速度 < −1000px/s 展开、> 1000px/s 收起，否则看是否过菜单宽一半；吸附弹簧阻尼 1、刚度 200。
 * [fastDelete] 为 true 时拉过"菜单宽 + 48dp"（或快甩且过"菜单宽 + 30dp"）直接删除：行内容滑出 330ms、行高收起 400ms，结束后回调 [onDelete]。
 * 点 [CoSwipeAction.destructive] 的操作播同一段删除动画，结束后回调该操作的 onClick；其他操作立即回调并收起。
 * 删除动画结束后应用应把这一项从数据里移除（行此时高度为 0）。
 * [rounded] 为 true 时是卡片列表里的样式（MENU_ITEM_ROUND_RECT_STYLE）：每个操作是独立的 12dp 圆角块，块间 4dp、左 8dp、右 12dp；
 * 否则是贴满行高的矩形。读屏通过自定义操作触发每一项。
 */
@Composable
fun CoSwipeActions(
    actions: List<CoSwipeAction>,
    modifier: Modifier = Modifier,
    state: CoSwipeState = rememberCoSwipeState(),
    rounded: Boolean = true,
    fastDelete: Boolean = false,
    onDelete: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dir = if (rtl) -1f else 1f
    val itemW = with(density) { S.itemWidth.toPx() }
    val gap = with(density) { S.roundGap.toPx() }
    val start = with(density) { S.roundStart.toPx() }
    val end = with(density) { S.roundEnd.toPx() }
    val n = actions.size
    state.menuWidth = if (n == 0) 0f else if (rounded) n * itemW + (n - 1) * gap + start + end else n * itemW
    val latestDelete by rememberUpdatedState(onDelete)
    val latestFast by rememberUpdatedState(fastDelete)
    val error = CoTokens.Color.error.current

    fun runAction(a: CoSwipeAction) {
        if (state.deleting) return
        if (a.destructive) state.scope.launch { state.delete(a.onClick) }
        else { a.onClick(); state.close() }
    }

    Box(
        modifier.fillMaxWidth()
            .clipToBounds()
            .layout { m, c ->
                val p = m.measure(c)
                val h = (p.height * state.height.value).roundToInt()
                layout(p.width, h) { p.place(0, 0) }
            }
            .onSizeChanged { state.rowWidth = it.width.toFloat() }
            .semantics {
                customActions = actions.map { a -> CustomAccessibilityAction(a.label) { runAction(a); true } }
            }
            .pointerInputSwipe(state, dir) { velocity ->
                val off = -state.offset.value
                // 快速删除按手指实际拖过的距离判断（越界阻尼后的显示位移很难再多走 48dp）〔推〕
                val pulled = state.raw
                val w = state.menuWidth
                val fast = latestFast && latestDelete != null
                when {
                    fast && (pulled > w + S.fastDeleteExtra.value * density.density ||
                        (velocity < -S.flingVelocity && pulled > w + S.fastDeleteFlingExtra.value * density.density)) ->
                        state.scope.launch { state.delete { latestDelete?.invoke() } }
                    velocity < -S.flingVelocity -> state.open()
                    velocity > S.flingVelocity -> state.close()
                    off > w / 2 -> state.open()
                    else -> state.close()
                }
            },
    ) {
        // 菜单：贴在行尾，随露出比例展开。位置和宽度只在布局阶段读 offset，拖动和删除动画逐帧不重组
        if (n > 0) Box(Modifier.matchParentSize().offset {
            IntOffset(if (state.deleting) (state.offset.value - state.deleteStart).roundToInt() else 0, 0)
        }) {
            actions.forEachIndexed { i, a ->
                // 从行尾往前数第 k 项；露出不足时按比例收拢，越界时最前面一项吃掉多出的宽度
                val k = n - 1 - i
                val baseRight = if (rounded) end + k * (itemW + gap) else k * itemW
                val bg = a.background ?: if (a.destructive) error else CoTokens.Color.label3.current
                val shape = if (rounded) CoSmoothShape(CoTokens.Radius.m, CoTokens.Radius.weightCustom) else RectangleShape
                Box(
                    Modifier.align(Alignment.CenterEnd)
                        .offset {
                            val revealed = -(if (state.deleting) state.deleteStart else state.offset.value)
                            val frac = if (state.menuWidth > 0f) (revealed / state.menuWidth).coerceIn(0f, 1f) else 0f
                            IntOffset((-baseRight * frac).roundToInt(), 0)
                        }
                        .layout { m, c ->
                            val revealed = -(if (state.deleting) state.deleteStart else state.offset.value)
                            val frac = if (state.menuWidth > 0f) (revealed / state.menuWidth).coerceIn(0f, 1f) else 0f
                            val extra = if (i == 0) (revealed - state.menuWidth).coerceAtLeast(0f) else 0f
                            val w = (itemW * frac + extra).roundToInt().coerceAtLeast(0)
                            val p = m.measure(c.copy(minWidth = w, maxWidth = w))
                            layout(w, p.height) { if (w > 0) p.place(0, 0) }
                        }
                        .fillMaxHeight()
                        .padding(vertical = if (rounded) S.roundGap else 0.dp)
                        .clip(shape)
                        .background(bg)
                        .clickable(remember { MutableInteractionSource() }, indication = null) { runAction(a) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (a.icon != null) a.icon.invoke(S.text)
                    else BasicText(
                        a.label, Modifier.padding(horizontal = S.textPaddingH), maxLines = 1, softWrap = false,
                        style = TextStyle(fontSize = S.textSize, color = S.text, textAlign = TextAlign.Center),
                    )
                }
            }
        }
        Box(Modifier.offset { IntOffset(state.offset.value.roundToInt(), 0) }) { content() }
    }
}

/**
 * 横向拖动：按下后先观察，横向过 8px 且 |dx|×0.8 > |dy| 才接管（之后消费事件，父列表收不到）；纵向先过阈值就放手。
 * 不读会变的参数：状态全在 [state] 里，松手逻辑经 [onRelease]（调用方用 rememberUpdatedState 读最新值）。
 * 注意 [onRelease] 本身是第一次触摸时捕获的 lambda，它里面只能读 rememberUpdatedState 和 [state]。
 */
private fun Modifier.pointerInputSwipe(state: CoSwipeState, dir: Float, onRelease: (velocity: Float) -> Unit): Modifier =
    pointerInput(state, dir) {
        awaitEachGesture {
            // 在 Initial 阶段看事件：先于行内容，接管后消费掉，行内容的点按随之取消
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (state.deleting) return@awaitEachGesture
            // 按在露出的菜单上：交给菜单项自己的点击，不拦截
            val revealed = -state.offset.value
            val inMenu = if (dir > 0) down.position.x > size.width - revealed else down.position.x < revealed
            if (revealed > 0f && inMenu) return@awaitEachGesture
            val tracker = VelocityTracker()
            tracker.addPosition(down.uptimeMillis, down.position)
            var dx = 0f
            var dy = 0f
            var dragging = false
            while (true) {
                val ev = awaitPointerEvent(PointerEventPass.Initial)
                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                if (!ch.pressed) {
                    if (dragging) {
                        tracker.addPosition(ch.uptimeMillis, ch.position)
                        onRelease(tracker.calculateVelocity().x * dir)
                    } else if (state.isOpen) { ch.consume(); state.close() } // 展开时点内容区只收起，不触发行点击
                    break
                }
                val d = ch.positionChange()
                tracker.addPosition(ch.uptimeMillis, ch.position)
                if (!dragging) {
                    dx += d.x; dy += d.y
                    if (abs(dx) > S.touchSlopPx && abs(dx) * S.slopRatio > abs(dy)) dragging = true
                    else if (abs(dy) > S.touchSlopPx) break
                    else continue
                }
                ch.consume()
                val w = state.menuWidth
                val range = (state.rowWidth - w).coerceAtLeast(1f)
                // 当前"原始"位移：越界部分按回弹阻尼的反函数还原，再叠上这一帧的手指位移
                val cur = -state.offset.value
                val raw = if (cur <= w) cur else w + unRubber(cur - w, range)
                val next = (raw - d.x * dir).coerceAtLeast(0f)
                val shown = if (next <= w) next else w + rubber(next - w, range)
                state.raw = next
                state.scope.launch { state.offset.snapTo(-shown) }
            }
        }
    }

/** 越界衰减（spec 06 §6 calcRealOverScrollDist 的形状）：位移 × 0.4 × (1 − 已越界 / 范围) 的积分近似。 */
internal fun rubber(x: Float, range: Float): Float {
    val g = CoTokens.List.overscrollGain
    return range * (1f - kotlin.math.exp(-g * x / range))
}

internal fun unRubber(y: Float, range: Float): Float {
    val g = CoTokens.List.overscrollGain
    return -range / g * kotlin.math.ln((1f - y / range).coerceAtLeast(1e-4f))
}

