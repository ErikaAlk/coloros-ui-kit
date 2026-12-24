package click.erikaalk.coloroskit.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.focusable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import click.erikaalk.coloroskit.material.CoSmoothShape
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.launch
import kotlin.math.abs

private val D = CoTokens.Drag

/** 把 [from] 处的项移到 [to]。 */
fun <T> List<T>.coMoved(from: Int, to: Int): List<T> = toMutableList().apply { add(to, removeAt(from)) }

/** 拖到边缘时的滚动速度（dp/s）：离边 [CoTokens.Drag.edge] 以内按距离线性加快，到边缘及以外为最大值。 */
fun coAutoScrollSpeed(position: Float, extent: Float): Float {
    val edge = D.edge.value
    return when {
        position < edge -> -D.scrollMax * ((edge - position) / edge).coerceAtMost(1f)
        position > extent - edge -> D.scrollMax * ((position - extent + edge) / edge).coerceAtMost(1f)
        else -> 0f
    }
}

/** 拖动项移到了第几位：它的中线越过某一项的中线就换到那一位。[heights] 为各项高度，[offset] 为相对起点的位移。 */
fun coReorderTarget(heights: List<Float>, from: Int, offset: Float): Int {
    val tops = heights.runningFold(0f) { sum, h -> sum + h }
    val center = tops[from] + heights[from] / 2 + offset
    var target = from
    if (offset > 0) while (target < heights.lastIndex && center > tops[target + 1] + heights[target + 1] / 2) target++
    else while (target > 0 && center < tops[target - 1] + heights[target - 1] / 2) target--
    return target
}

/**
 * 列表、各行与各手柄的布局坐标，用来把指针位置换算到列表坐标。只在手势里读取，不触发重组。
 * 只保存当前在组合里的行，行离开组合时由 [forget] 移除。
 */
private class Places {
    var list: LayoutCoordinates? = null
    val rows = mutableMapOf<Any, LayoutCoordinates>()
    val handles = mutableMapOf<Any, LayoutCoordinates>()

    /** 接收手势的节点：手柄拖动时是手柄，整行长按拖动时是这一行。 */
    fun receiver(key: Any, handle: Boolean): LayoutCoordinates = (if (handle) handles else rows).getValue(key).also {
        check(it.isAttached) { "key 为 $key 的行已经移出布局" }
    }

    fun forget(key: Any) {
        rows.remove(key)
        handles.remove(key)
    }
}

/**
 * 只跟着 [id] 这根手指拖动：它抬起时返回 true，被别处消费或取消时返回 false。foundation 的 drag 在原来的手指抬起后
 * 会换到另一根还按着的手指，这里不换；同一节点上其他手指的移动一并消费，不让它们滚动列表。
 */
private suspend fun AwaitPointerEventScope.dragOnly(id: PointerId, onDrag: (PointerInputChange) -> Unit): Boolean {
    while (true) {
        val event = awaitPointerEvent()
        val change = event.changes.firstOrNull { it.id == id } ?: return false
        if (change.isConsumed) return false
        if (!change.pressed) return true
        if (change.positionChange() != Offset.Zero) onDrag(change)
        event.changes.forEach { it.consume() }
    }
}

/** 等这个节点上的手指全部抬起，期间的移动都消费掉。 */
private suspend fun AwaitPointerEventScope.absorbUntilAllUp() {
    var event = currentEvent
    while (event.changes.any { it.pressed }) {
        event = awaitPointerEvent()
        event.changes.forEach { if (it.pressed) it.consume() }
    }
}

/** 一行的拖拽状态，传给行内容。 */
class CoReorderItem(
    /** 卡片分组里的位置；拖动中为 Full。 */
    val position: CoCardPosition,
    val dragging: Boolean,
    /** 加在手柄上的修饰符：按下移动即拖，键盘空格提起、上下键移动、空格放下、Esc 取消。 */
    val handle: Modifier,
)

/**
 * 可拖拽排序的列表（spec 12 §4）。整行触控长按起拖（鼠标移动起拖），手柄按下即拖；靠近上下边缘自动滚动；
 * 每一行带“上移、下移、移到最前、移到最后”的无障碍操作。松手才调用 [onReorder]。
 * [label] 给读屏用；[itemContent] 里一般放 [CoCardRow]，把 [CoReorderItem.position] 和 [CoReorderItem.handle] 传下去。
 */
@Composable
fun <T> CoReorderableList(
    items: List<T>,
    key: (T) -> Any,
    label: (T) -> String,
    onReorder: (List<T>) -> Unit,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(),
    itemContent: @Composable (item: T, reorder: CoReorderItem) -> Unit,
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var order by remember { mutableStateOf(items) }
    var dragKey by remember { mutableStateOf<Any?>(null) }
    var keyboard by remember { mutableStateOf(false) }
    var onHandle by remember { mutableStateOf(false) }
    // 发起这次触摸拖动的那一次手势。另一根手指在别的手柄或行上起拖时拿不到它，移动和松手都不碰这次拖动
    var owner by remember { mutableStateOf<Any?>(null) }
    var announcement by remember { mutableStateOf("") }
    // 拖动项相对拖动开始时那一行的位移（含自动滚动补偿）；画出来的位移 = offset − 当前位置与起点之间的行高和
    val offset = remember { Animatable(0f) }
    var scrollSpeed by remember { mutableFloatStateOf(0f) }
    val sizes = remember { mutableMapOf<Any, Int>() }
    val places = remember { Places() }
    var base by remember { mutableStateOf(items) }
    var heights by remember { mutableStateOf(emptyList<Float>()) }
    var from by remember { mutableIntStateOf(0) }
    var target by remember { mutableIntStateOf(0) }
    // 手势协程只在 key 变化时重启，会变的参数都从这里读
    val commit by rememberUpdatedState(onReorder)
    val latest by rememberUpdatedState(items)
    val keyOf by rememberUpdatedState(key)
    val labelOf by rememberUpdatedState(label)
    var settling by remember { mutableStateOf(false) }

    /** 宿主在拖动中改了列表（增删或重排）：放弃这次拖动，按最新列表显示，不写回旧快照。 */
    fun abort() {
        val k = dragKey ?: return
        scrollSpeed = 0f
        keyboard = false
        settling = false
        dragKey = null
        owner = null
        order = latest
        scope.launch { offset.snapTo(0f) }
        announcement = "列表已更新，已取消移动${base.firstOrNull { keyOf(it) == k }?.let(labelOf) ?: ""}"
    }

    LaunchedEffect(items) {
        when {
            dragKey == null -> order = items
            !settling && items.map(keyOf) != base.map(keyOf) -> abort()
            // 结构没变、内容更新了：拖动中的列表换成最新对象，放下时交出去的也是最新内容
            !settling -> {
                val byKey = items.associateBy(keyOf)
                base = items
                order = order.map { byKey.getValue(keyOf(it)) }
            }
        }
    }

    fun place(index: Int) = "第 ${index + 1} 项，共 ${order.size} 项"

    /**
     * 换成调整后的顺序。LazyColumn 默认按第一个可见项的 key 保持滚动位置：第一行被移走时列表会跟着它滚动，
     * 原来的第二行被推出视口。这里改为按位置保持，排序前后视口停在同一处。
     */
    fun rearrange(next: List<T>) {
        state.requestScrollToItem(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset)
        order = next
    }

    /** 起点到第 [to] 位之间的行高和（向下为正）。 */
    fun slot(to: Int): Float = if (to >= from) heights.subList(from + 1, to + 1).sum() else -heights.subList(to, from).sum()

    fun retarget(to: Int) {
        if (to == target) return
        target = to
        rearrange(base.coMoved(from, to))
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** 提起 [k]。已经有拖动时不提起，返回 false。触摸拖动传入发起它的手势 [by]，键盘提起时为空。 */
    fun begin(k: Any, by: Any?): Boolean {
        if (dragKey != null) return false
        owner = by
        base = order
        from = base.indexOfFirst { keyOf(it) == k }
        target = from
        val own = sizes[k] ?: 0
        heights = base.map { (sizes[keyOf(it)] ?: own).toFloat() }
        dragKey = k
        keyboard = by == null
        scope.launch { offset.snapTo(0f) }
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        announcement = "已提起${labelOf(base[from])}"
        return true
    }

    fun move(dy: Float) {
        if (dragKey == null) return
        val next = offset.value + dy
        scope.launch { offset.snapTo(next) }
        retarget(coReorderTarget(heights, from, next))
    }

    fun end(cancelled: Boolean) {
        val k = dragKey ?: return
        if (settling) return
        if (latest.map(keyOf) != base.map(keyOf)) return abort()
        scrollSpeed = 0f
        val byKey = latest.associateBy(keyOf)
        if (cancelled) retarget(from) else if (order.map(keyOf) != latest.map(keyOf)) commit(order.map { byKey.getValue(keyOf(it)) })
        announcement = if (cancelled) "已取消移动${labelOf(base[from])}" else "${labelOf(base[from])}已放到${place(target)}"
        keyboard = false
        settling = true
        scope.launch {
            offset.animateTo(slot(target), D.settle.spec())
            if (dragKey == k) {
                dragKey = null
                owner = null
                settling = false
                order = latest
            }
        }
    }

    fun step(by: Int) {
        val to = (target + by).coerceIn(0, order.lastIndex)
        if (to == target) return
        retarget(to)
        announcement = "${labelOf(base[from])}，${place(to)}"
        scope.launch { offset.animateTo(slot(to), D.settle.spec()) }
        scope.launch { state.animateScrollToItem((to - 1).coerceAtLeast(0)) }
    }

    // 自动滚动：滚多少，拖动项的位移就补多少。列表在这个方向上已经到头（或内容不足一屏）时不再逐帧请求，
    // 等到能滚动了再继续
    LaunchedEffect(scrollSpeed) {
        if (scrollSpeed == 0f) return@LaunchedEffect
        val speed = scrollSpeed
        fun scrollable() = if (speed < 0) state.canScrollBackward else state.canScrollForward
        while (true) {
            if (!scrollable()) snapshotFlow { scrollable() }.first { it }
            var last = withFrameNanos { it }
            while (scrollable()) {
                val now = withFrameNanos { it }
                move(state.scrollBy(with(density) { (speed * (now - last) / 1e9f) * this.density }))
                last = now
            }
        }
    }

    suspend fun PointerInputScope.reorderGesture(k: Any, immediate: Boolean) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = immediate)
            // 手柄先收到按下，整行的长按让给它
            if (immediate) onHandle = true else if (onHandle) {
                waitForUpOrCancellation()
                onHandle = false
                return@awaitEachGesture
            }
            val mouse = down.type == PointerType.Mouse
            // 起拖的那根手指：越过 slop 前按下的手指抬起时，awaitTouchSlopOrCancellation 会换成另一根还按着的手指
            val finger = if (immediate || mouse) {
                awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }?.id
            } else {
                // 长按期间移动超过 slop 或抬起都不起拖，让给列表滚动
                val slop = D.longPressSlop.toPx()
                var moved = Offset.Zero
                withTimeoutOrNull(D.longPress.toLong()) {
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        moved += change.positionChange()
                        if (!change.pressed || change.isConsumed || abs(moved.x) > slop || abs(moved.y) > slop) break
                    }
                }.let { if (it == null) down.id else null }
            }
            if (finger == null) return@awaitEachGesture
            val gesture = Any()
            if (!begin(k, gesture)) {
                // 已经有别的手指在拖：这根手指的移动吃掉，不去滚动列表，也不碰那次拖动
                absorbUntilAllUp()
                return@awaitEachGesture
            }
            val done = dragOnly(finger) { change ->
                // 宿主改了列表时这次拖动已被放弃，之后可能又有新的拖动开始
                if (owner !== gesture) return@dragOnly
                // 手指相对列表的位置决定自动滚动速度。指针位置和接收它的节点坐标属于同一次布局，
                // 直接换算到列表坐标；换位后行的新位置要到下一帧才排好，不能拿行的布局位置和新的平移量拼在一起算
                val list = places.list ?: error("列表还没有完成布局")
                val y = list.localPositionOf(places.receiver(k, immediate), change.position).y
                move(change.positionChange().y)
                scrollSpeed = with(density) { coAutoScrollSpeed(y.toDp().value, list.size.height.toDp().value) }
            }
            if (owner === gesture) end(cancelled = !done)
            // 同一手柄或同一行上还按着的其他手指不接手，也不滚动列表
            absorbUntilAllUp()
        }
    }

    Box(modifier) {
        LazyColumn(Modifier.onGloballyPositioned { places.list = it }, state = state, contentPadding = contentPadding) {
            itemsIndexed(order, key = { _, item -> key(item) }) { index, item ->
                val k = key(item)
                val lifted = dragKey == k
                val lift by animateFloatAsState(if (lifted) 1f else 0f, D.lift.spec(), label = "dragLift")
                val shape = remember { CoSmoothShape(CoTokens.List.cardRadiusNoSmooth, CoTokens.List.cardWeight) }
                val position = when {
                    lifted || order.size == 1 -> CoCardPosition.Full
                    index == 0 -> CoCardPosition.Head
                    index == order.lastIndex -> CoCardPosition.Tail
                    else -> CoCardPosition.Middle
                }
                DisposableEffect(k) { onDispose { places.forget(k) } }
                val handleInteraction = remember { MutableInteractionSource() }
                val handle = if (!enabled) Modifier else Modifier
                    .onGloballyPositioned { places.handles[k] = it }
                    .pointerInput(k) { reorderGesture(k, immediate = true) }
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        val mine = dragKey == k && keyboard
                        when (event.key) {
                            Key.Spacebar, Key.Enter -> { if (mine) end(cancelled = false) else begin(k, by = null); true }
                            Key.DirectionUp -> mine.also { if (it) step(-1) }
                            Key.DirectionDown -> mine.also { if (it) step(1) }
                            Key.Escape -> mine.also { if (it) end(cancelled = true) }
                            else -> false
                        }
                    }
                    .indication(handleInteraction, coFocusIndication())
                    .focusable(interactionSource = handleInteraction)
                    .semantics {
                        contentDescription = "拖动排序：${label(item)}"
                        stateDescription = place(index)
                    }
                Box(
                    Modifier
                        .zIndex(if (lifted) 1f else 0f)
                        .then(if (lifted) Modifier else Modifier.animateItem(placementSpec = D.shift.spec()))
                        .onSizeChanged { sizes[k] = it.height }
                        .graphicsLayer {
                            if (lifted) translationY = offset.value - slot(target)
                            val s = 1f + (D.liftScale - 1f) * lift
                            scaleX = s; scaleY = s
                        }
                        .then(if (lift > 0f) Modifier.shadow(D.elevation * lift, shape, ambientColor = D.shadowColor, spotColor = D.shadowColor) else Modifier)
                        .then(if (enabled) Modifier.onGloballyPositioned { places.rows[k] = it }.pointerInput(k) { reorderGesture(k, immediate = false) } else Modifier)
                        .semantics {
                            if (!enabled) return@semantics
                            fun action(text: String, to: Int) = CustomAccessibilityAction(text) {
                                val at = order.indexOfFirst { key(it) == k }
                                val dest = to.coerceIn(0, order.lastIndex)
                                if (dragKey != null || at == dest) return@CustomAccessibilityAction false
                                rearrange(order.coMoved(at, dest))
                                announcement = "${label(item)}已移到${place(dest)}"
                                commit(order)
                                true
                            }
                            customActions = buildList {
                                if (index > 0) { add(action("上移", index - 1)); add(action("移到最前", 0)) }
                                if (index < order.lastIndex) { add(action("下移", index + 1)); add(action("移到最后", order.lastIndex)) }
                            }
                        },
                ) { itemContent(item, CoReorderItem(position, lifted, handle)) }
            }
        }
        // 读屏播报
        Box(Modifier.size(1.dp).semantics { liveRegion = LiveRegionMode.Polite; contentDescription = announcement })
    }
}
