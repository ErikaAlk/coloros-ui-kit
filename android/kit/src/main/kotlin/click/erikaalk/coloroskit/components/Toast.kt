package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max

private val T = CoTokens.Toast
private val S = CoTokens.SnackBar

enum class CoToastKind { Message, Success, Error, Loading }

class CoToastAction(val text: String, val onClick: () -> Unit)

@Stable
class CoToast internal constructor(val id: Long, text: String, description: String?, kind: CoToastKind, action: CoToastAction?, duration: Long?) {
    var text by mutableStateOf(text)
        internal set
    var description by mutableStateOf(description)
        internal set
    var kind by mutableStateOf(kind)
        internal set
    var action by mutableStateOf(action)
        internal set

    /** 停留时长，null 表示不自动关闭（进行中）。 */
    internal var duration by mutableStateOf(duration)
    internal var version by mutableIntStateOf(0)
    internal var leaving by mutableStateOf(false)
    internal var height by mutableIntStateOf(0)
}

/** 轻提示队列（spec 12 §3）：新的在最前，同屏最多 [CoTokens.Toast.visible] 条；停留时间只在可见时计算，悬停、按住或展开时暂停。 */
@Stable
class CoToastState {
    internal val items = mutableStateListOf<CoToast>()
    private var next = 0L

    fun show(text: String, description: String? = null, kind: CoToastKind = CoToastKind.Message, action: CoToastAction? = null, durationMillis: Long? = defaultDuration(kind, action)): CoToast {
        val toast = CoToast(next++, text, description, kind, action, durationMillis)
        items.add(0, toast)
        return toast
    }

    /** 原位换内容：进行中换成成功或失败时用，停留时间重新计算。 */
    fun update(toast: CoToast, text: String, description: String? = null, kind: CoToastKind = CoToastKind.Message, action: CoToastAction? = null, durationMillis: Long? = defaultDuration(kind, action)) {
        toast.text = text
        toast.description = description
        toast.kind = kind
        toast.action = action
        toast.duration = durationMillis
        toast.version++
    }

    fun dismiss(toast: CoToast) { toast.leaving = true }

    /** 进行中到成功或失败：进行中至少显示 loadingMin；失败时先换成错误提示，再把异常抛给调用方。 */
    suspend fun <R> track(loading: String, success: (R) -> String, error: (Throwable) -> String, block: suspend () -> R): R = coroutineScope {
        val toast = show(loading, kind = CoToastKind.Loading)
        val floor = async { delay(T.loadingMin.toLong()) }
        val result = runCatching { block() }
        if (result.exceptionOrNull() is CancellationException) {
            dismiss(toast)
            result.getOrThrow()
        }
        floor.await()
        result.onSuccess { update(toast, success(it), kind = CoToastKind.Success) }.onFailure { update(toast, error(it), kind = CoToastKind.Error) }
        result.getOrThrow()
    }

    internal fun remove(toast: CoToast) { items.remove(toast) }

    private fun defaultDuration(kind: CoToastKind, action: CoToastAction?): Long? = when {
        kind == CoToastKind.Loading -> null
        action != null -> T.durationAction.toLong()
        kind == CoToastKind.Error -> T.durationError.toLong()
        else -> S.duration.toLong()
    }
}

/** 堆叠里一条的位置：向上的位移、缩放、不透明度。 */
data class CoToastSlot(val offset: Float, val scale: Float, val alpha: Float)

/** 堆叠布局（四端同一规则）。[heights] 从最前一条排起，长度单位与 [gap]、[peek] 相同。 */
fun coToastSlots(heights: List<Float>, expanded: Boolean, visible: Int, gap: Float, peek: Float, scaleStep: Float): List<CoToastSlot> = heights.indices.map { i ->
    val depth = minOf(i, visible - 1)
    if (expanded) CoToastSlot(-(heights.take(depth).sum() + gap * depth), 1f, if (i < visible) 1f else 0f)
    else CoToastSlot(-peek * depth, 1f - scaleStep * depth, if (i < visible) 1f else 0f)
}

/** 松手是否关闭：滑过距离，或朝滑动方向的速度达到阈值。单位 dp、dp/s。 */
fun coToastDismisses(offset: Float, velocity: Float): Boolean =
    abs(offset) >= T.swipeDistance.value || velocity * offset > 0 && abs(velocity) >= T.swipeVelocity

/**
 * 轻提示容器，放在页面底部居中，整个界面一个。[bottomBar] 为悬浮底栏等底部浮层占的高度（含与导航条的间距），
 * 键盘弹起时改为停在键盘上方。点一下堆叠展开，再点收起；左右或向下滑关闭；无障碍操作里有“关闭”。
 */
@Composable
fun CoToastHost(state: CoToastState, modifier: Modifier = Modifier, bottomBar: Dp = 0.dp) {
    if (state.items.isEmpty()) return
    val density = LocalDensity.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var opened by remember { mutableStateOf(false) }
    var held by remember { mutableStateOf(false) }
    val expanded = (opened || hovered) && state.items.size > 1
    LaunchedEffect(state.items.size) { if (state.items.size < 2) opened = false }
    val ime = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottom = if (ime > nav) ime + T.keyboardGap else nav + maxOf(T.marginH, bottomBar + T.marginH)
    val slots = with(density) {
        coToastSlots(state.items.map { it.height.toFloat() }, expanded, T.visible, T.gap.toPx(), T.peek.toPx(), T.scaleStep)
    }
    Box(modifier.padding(start = T.marginH, end = T.marginH, bottom = bottom).hoverable(interaction), contentAlignment = Alignment.BottomCenter) {
        // 后面的先画，最前一条压在上面
        state.items.asReversed().forEach { toast ->
            key(toast.id) {
                val slot = slots[state.items.indexOf(toast)]
                // 停留时间只在可见时计算：排在第 visible 条之后的，等前面的关闭补位后才开始走
                ToastCard(
                    toast, slot, paused = hovered || held || opened || slot.alpha == 0f, front = state.items.first() === toast,
                    onHold = { held = it },
                    onClick = { if (state.items.size > 1) opened = !opened },
                    onLeave = { state.dismiss(toast) },
                    onGone = { state.remove(toast) },
                )
            }
        }
    }
}

@Composable
private fun ToastCard(toast: CoToast, slot: CoToastSlot, paused: Boolean, front: Boolean, onHold: (Boolean) -> Unit, onClick: () -> Unit, onLeave: () -> Unit, onGone: () -> Unit) {
    val c = CoTokens.Color
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val appear = remember { Animatable(0f) }
    val swipeX = remember { Animatable(0f) }
    val swipeY = remember { Animatable(0f) }
    val offset by animateFloatAsState(slot.offset, T.stack.spec(), label = "toastOffset")
    val scale by animateFloatAsState(slot.scale, T.stack.spec(), label = "toastScale")
    val alpha by animateFloatAsState(slot.alpha, CoTokens.Motion.Effects.medium.spec(), label = "toastAlpha")
    val pausedNow by rememberUpdatedState(paused)
    val leave by rememberUpdatedState(onLeave)
    val gone by rememberUpdatedState(onGone)
    val hold by rememberUpdatedState(onHold)

    LaunchedEffect(toast.leaving) {
        if (toast.leaving) {
            appear.animateTo(0f, S.exit.spec())
            gone()
        } else appear.animateTo(1f, S.enter.spec())
    }
    LaunchedEffect(toast.version, toast.duration) {
        val total = toast.duration ?: return@LaunchedEffect
        var left = total
        var last = withFrameMillis { it }
        while (left > 0) {
            delay(50)
            val now = withFrameMillis { it }
            if (!pausedNow) left -= now - last
            last = now
        }
        leave()
    }

    var lines by remember(toast.version) { mutableIntStateOf(1) }
    val shape = if (lines > 1 || toast.description != null) RoundedCornerShape(S.multiLineRadius) else CoCapsuleShape
    val fade = with(density) { T.swipeFade.toPx() }
    Row(
        Modifier
            .graphicsLayer {
                translationX = swipeX.value
                translationY = offset + swipeY.value
                val s = scale * (S.scaleFrom + (1f - S.scaleFrom) * appear.value)
                scaleX = s; scaleY = s
                this.alpha = (alpha * appear.value * (1f - max(abs(swipeX.value), swipeY.value) / fade)).coerceIn(0f, 1f)
            }
            .onSizeChanged { toast.height = it.height }
            .widthIn(max = T.maxWidth)
            .shadow(S.shadowElevation, shape, ambientColor = S.shadowColor, spotColor = S.shadowColor)
            .background(S.bg.current, shape)
            .pointerInput(toast) {
                val tracker = VelocityTracker()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    hold(true)
                    tracker.resetTracking()
                    tracker.addPosition(down.uptimeMillis, down.position)
                    var horizontal = true
                    val start = awaitTouchSlopOrCancellation(down.id) { change, over ->
                        horizontal = abs(over.x) >= abs(over.y)
                        if (horizontal || over.y > 0) change.consume()
                    }
                    if (start != null) {
                        drag(start.id) { change ->
                            tracker.addPosition(change.uptimeMillis, change.position)
                            val delta = change.positionChange()
                            scope.launch { if (horizontal) swipeX.snapTo(swipeX.value + delta.x) else swipeY.snapTo(max(0f, swipeY.value + delta.y)) }
                            change.consume()
                        }
                        val v = tracker.calculateVelocity()
                        val (value, velocity) = if (horizontal) swipeX.value to v.x else swipeY.value to v.y
                        val axis = if (horizontal) swipeX else swipeY
                        if (toast.kind != CoToastKind.Loading && coToastDismisses(value.toDp().value, velocity.toDp().value)) {
                            scope.launch { axis.animateTo(value + (if (value < 0) -fade else fade), S.exit.spec(), velocity) }
                            leave()
                        } else scope.launch { axis.animateTo(0f, T.settle.spec(), velocity) }
                    }
                    hold(false)
                }
            }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .semantics(mergeDescendants = true) {
                if (front) liveRegion = if (toast.kind == CoToastKind.Error) LiveRegionMode.Assertive else LiveRegionMode.Polite
                if (toast.kind != CoToastKind.Loading) {
                    dismiss { leave(); true }
                    customActions = listOf(CustomAccessibilityAction("关闭") { leave(); true })
                }
            }
            .padding(horizontal = S.paddingH, vertical = S.paddingV),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (toast.kind != CoToastKind.Message) {
            Box(Modifier.padding(end = T.iconGap).size(T.icon), contentAlignment = Alignment.Center) {
                when (toast.kind) {
                    CoToastKind.Loading -> CoLoading()
                    CoToastKind.Success -> ToastGlyph(c.success.current, success = true)
                    else -> ToastGlyph(c.error.current, success = false)
                }
            }
        }
        Column(Modifier.weight(1f, fill = false)) {
            BasicText(
                toast.text, style = TextStyle(fontSize = S.textSize, fontWeight = FontWeight(S.textWeight), color = c.label1.current),
                onTextLayout = { lines = it.lineCount },
            )
            toast.description?.let {
                BasicText(it, Modifier.padding(top = T.descriptionGap), style = CoTokens.Type.bodyXS.toTextStyle().copy(color = c.label2.current))
            }
        }
        toast.action?.let { action ->
            BasicText(
                action.text,
                Modifier.padding(start = T.actionGap).widthIn(max = S.actionMaxWidth)
                    .clickable(remember { MutableInteractionSource() }, indication = coFocusIndication(), enabled = !toast.leaving, role = Role.Button) { leave(); action.onClick() },
                style = TextStyle(fontSize = S.textSize, fontWeight = FontWeight(S.textWeight), color = coThemeColor.primaryText.current),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 成功画勾，失败画圈里的竖线；线宽 1.6dp、圆头，与菜单勾号同一视口。 */
@Composable
private fun ToastGlyph(color: Color, success: Boolean) = Canvas(Modifier.size(T.icon)) {
    val u = size.minDimension / 24f
    val stroke = T.iconStroke.toPx()
    if (success) {
        drawLine(color, Offset(5f * u, 12.5f * u), Offset(10f * u, 17.5f * u), stroke, StrokeCap.Round)
        drawLine(color, Offset(10f * u, 17.5f * u), Offset(19.5f * u, 7f * u), stroke, StrokeCap.Round)
    } else {
        drawCircle(color, 9f * u, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
        drawLine(color, Offset(12f * u, 8f * u), Offset(12f * u, 12.5f * u), stroke, StrokeCap.Round)
        drawLine(color, Offset(12f * u, 16f * u), Offset(12f * u, 16.01f * u), stroke, StrokeCap.Round)
    }
}
