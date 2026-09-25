package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.motion.TouchPhysics
import click.erikaalk.coloroskit.motion.coTouchMotion
import click.erikaalk.coloroskit.tokens.CoSpring
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

private val S = CoTokens.Segment

/**
 * ColorOS 17 分段按钮（COUISegmentButtonLayout，spec 05 §5）。高 40dp（[tiny] 32dp）。
 * 整个控件带按压跟手（缩放、橡皮筋位移、形变，spec 08），指示器另有自己的按压与橡皮筋。
 * 段宽按文字 + 2×12dp（至少 52dp）；撑满父容器时照 COUI 分配：都窄于均分就等宽，否则窄段保持自身宽度、宽段平分，余下的再分给除最宽外的各段。
 * 指示器位置弹簧 (0.1, 0.4)；宽度单独弹簧，由短变长会冲过头（最多 7dp，Tiny 5dp），由长变短阻尼随宽度差加大；每次切换高度先压后弹（最低 0.9 倍）。
 * 按住选中段时指示器按尺寸整体缩小；拖到别的段（判定区两侧内缩 5dp）立即选中并振动 302，单击不振动。
 * 在选中段内或拖出两端时指示器走橡皮筋，最远移到按压让出的空间（中间段再多 5dp），松手弹回。
 */
@Composable
fun CoSegmentedButton(items: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, tiny: Boolean = false) {
    val c = CoTokens.Color
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val inset = if (tiny) S.indicatorInsetTiny else S.indicatorInset
    val extra = with(density) { (if (tiny) S.extraWidthTiny else S.extraWidth).toPx() }
    val switchPx = with(density) { S.switchDistance.toPx() }
    val onSelectState by rememberUpdatedState(onSelect)
    var visual by remember { mutableIntStateOf(selectedIndex) } // 指示器所在段，点选、拖动时先于外部状态更新
    val geo = remember { SegmentGeometry() }
    var geoVersion by remember { mutableIntStateOf(0) }
    val cx = remember { Animatable(0f) } // 指示器中心 px
    val cw = remember { Animatable(0f) } // 指示器宽度 px
    var maxW by remember { mutableIntStateOf(Int.MAX_VALUE) } // 由短变长时的宽度上限
    val dipY = remember { Animatable(1f) } // 切换时的高度比例
    val press = remember { Animatable(1f, 0.0005f) } // 按住选中段时指示器的整体缩放

    // 移到第 i 段：位置、宽度两个弹簧；dip 为 true 时高度按 COUI 切换时的起始速度压一下再弹回
    suspend fun moveTo(i: Int, dip: Boolean) = coroutineScope {
        val w1 = geo.widths[i]
        val c1 = geo.lefts[i] + w1 / 2
        val w0 = cw.value
        val fromRest = !geo.moving // 位置弹簧没在跑（静止或正在橡皮筋）
        geo.moving = true
        geo.anchor = c1
        // COUI 的位置弹簧夹在首末两段中心之间，两端不会冲出去。橡皮筋是另一个弹簧，位置弹簧不接它的速度，从范围内静止起步
        val lo = geo.lefts.first() + geo.widths.first() / 2
        val hi = geo.lefts.last() + geo.widths.last() / 2
        if (w0 > 0f && fromRest) cx.snapTo(cx.value.coerceIn(lo, hi))
        cx.updateBounds(lo, hi)
        if (w0 <= 0f) { cx.snapTo(c1); cw.snapTo(w1); geo.moving = false; return@coroutineScope }
        val grow = w1 > w0
        val k = (abs(w0 - w1) / max(w0, w1)).pow(2)
        val response = S.widthResponse - (S.widthResponse - S.widthResponseMin) * k
        val bounce = if (grow) S.widthBounce else S.widthBounce - (S.widthBounce - S.widthBounceMin) * k
        maxW = if (grow) (w1 + extra).roundToInt() else Int.MAX_VALUE
        launch { cx.animateTo(c1, S.move.spec()); geo.moving = false; geo.armed = true } // 被新的切换打断时由新的负责清标志
        launch { cw.animateTo(w1, CoSpring(bounce, response).spec(), initialVelocity = S.widthVelocity) }
        if (dip && geo.height > 0f) launch { dipY.animateTo(1f, S.dip.spec(), initialVelocity = S.heightVelocity / geo.height) }
    }
    fun select(i: Int, haptic: Boolean) {
        visual = i
        onSelectState(i)
        if (haptic) view.performHapticFeedback(302) // 拖动跨段：OPLUS 振动，非 ColorOS 上无效果
        scope.launch(start = CoroutineStart.UNDISPATCHED) { moveTo(i, dip = true) } // 立即置位，下一个触点不会误走橡皮筋
    }
    LaunchedEffect(selectedIndex) {
        // 外部改值或无障碍点选；自己选中的已经跟过去了
        if (visual == selectedIndex) return@LaunchedEffect
        visual = selectedIndex
        if (geo.widths.size == items.size) moveTo(selectedIndex, dip = true)
    }
    LaunchedEffect(geoVersion) {
        if (geo.widths.size == items.size) moveTo(visual, dip = false) // 第一次布局直接放好，之后段宽变了重新对齐
    }
    val indicator = S.indicator.current
    val shadow = S.shadow.current

    Layout(
        content = {
            items.forEachIndexed { i, label ->
                Box(
                    Modifier.semantics { role = Role.Button; selected = i == visual; if (i != selectedIndex) onClick { onSelectState(i); true } },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        label, Modifier.padding(horizontal = S.paddingH), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = TextStyle(fontSize = S.textSize, fontWeight = FontWeight(S.textWeight), color = c.label1.current),
                    )
                }
            }
        },
        modifier = modifier.height(if (tiny) S.heightTiny else S.height).coTouchMotion().clip(CoCapsuleShape).background(S.bg.current)
            .drawBehind {
                if (cw.value <= 0f) return@drawBehind
                val ins = inset.toPx()
                val s = press.value
                val h = (size.height - 2 * ins) * dipY.value.coerceAtLeast(S.dipMin) * s
                val w = cw.value.coerceAtMost(maxW.toFloat()) * s
                // 指示器不画出轨道内边距（橡皮筋拉到两端时被截住）
                val left = max(cx.value - w / 2, ins)
                val right = min(cx.value + w / 2, size.width - ins)
                val top = (size.height - h) / 2
                val r = CornerRadius(h / 2)
                // 指示器阴影：从指示器顶部下移 2dp 起画
                drawRoundRect(shadow, Offset(left, top + S.shadowOffset.toPx()), Size(right - left, h), r)
                drawRoundRect(indicator, Offset(left, top), Size(right - left, h), r)
            }
            .pointerInput(items.size) {
                // 拖动时各段判定区两侧内缩 shrink，落在缝里或两端外返回 −1
                fun indexAt(px: Float, shrink: Float): Int {
                    for (i in geo.lefts.indices) if (px >= geo.lefts[i] + shrink && px <= geo.lefts[i] + geo.widths[i] - shrink) return i
                    return -1
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    if (geo.lefts.isEmpty()) return@awaitEachGesture
                    val x0 = down.position.x
                    val w0 = cw.value.coerceAtMost(maxW.toFloat())
                    // 按在选中段或指示器上才进入拖动；按在别的段只在松手时选中
                    val dragging = indexAt(x0, 0f) == visual || abs(x0 - cx.value) <= w0 * press.value / 2 + S.indicatorHitSlopPx
                    val phys = TouchPhysics(w0, geo.height, density)
                    if (dragging) {
                        geo.lastX = x0
                        geo.anchor = cx.value
                        scope.launch { press.animateTo(phys.pressTarget, phys.pressIn.spec()) }
                    }
                    var x = x0
                    var up = false
                    while (true) {
                        val ch = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        x = ch.position.x
                        if (!ch.pressed) { up = true; break }
                        if (!dragging) continue
                        if (abs(x - x0) > viewConfiguration.touchSlop) ch.consume() // 认领拖动，父级不再滚动
                        val j = indexAt(x, switchPx)
                        if (j >= 0 && j != visual) select(j, haptic = true)
                        else if (!geo.moving) {
                            // 橡皮筋：位置动画停下后以当时的手指为起点，最远移到按压让出的空间，中间段再多 5dp
                            if (geo.armed) { geo.lastX = x; geo.armed = false }
                            val d = x - geo.lastX
                            if (d != 0f) {
                                val free = (1f - press.value) * cw.value.coerceAtMost(maxW.toFloat()) / 2
                                val m = if (visual == 0 || visual == items.lastIndex) free else free + switchPx
                                cx.updateBounds(null, null)
                                scope.launch(start = CoroutineStart.UNDISPATCHED) { cx.animateTo(geo.anchor + if (m > 0f) phys.rubber(d, S.rubberCoef, m) else 0f, S.rubber.spec()) }
                            }
                        }
                    }
                    val j = indexAt(x, if (dragging) switchPx else 0f)
                    if (dragging) {
                        scope.launch { press.animateTo(1f, phys.pressOut.spec()) }
                        if (!geo.moving) {
                            cx.updateBounds(null, null)
                            scope.launch { cx.animateTo(geo.lefts[visual] + geo.widths[visual] / 2, S.rubber.spec()) }
                        }
                    }
                    if (up && j >= 0 && j != visual) select(j, haptic = false)
                }
            },
    ) { measurables, constraints ->
        val ins = inset.roundToPx()
        val height = constraints.maxHeight
        val min = S.minSegmentWidth.roundToPx()
        val natural = measurables.map { max(it.maxIntrinsicWidth(height), min) }
        val avail = constraints.maxWidth - 2 * ins
        val widths = if (constraints.hasFixedWidth || natural.sum() > avail) distribute(natural, avail) else natural
        val placeables = measurables.mapIndexed { i, m -> m.measure(Constraints.fixed(widths[i], height)) }
        val total = widths.sum() + 2 * ins
        var x = ins
        val lefts = FloatArray(widths.size) { i -> (x.toFloat()).also { x += widths[i] } }
        val ws = FloatArray(widths.size) { widths[it].toFloat() }
        if (!lefts.contentEquals(geo.lefts) || !ws.contentEquals(geo.widths)) {
            geo.lefts = lefts; geo.widths = ws; geo.height = (height - 2 * ins).toFloat()
            geoVersion++
        }
        layout(max(total, constraints.minWidth), height) {
            var px = ins
            placeables.forEachIndexed { i, p -> p.place(px, 0); px += widths[i] }
        }
    }
}

private class SegmentGeometry {
    var lefts = FloatArray(0)
    var widths = FloatArray(0)
    var height = 0f
    var anchor = 0f // 橡皮筋原点：按下时的指示器中心，切换后为目标段中心
    var lastX = 0f // 橡皮筋起算的手指位置
    var armed = false // 位置动画停下后，下一次拖动重新取起点
    var moving = false // 位置弹簧在跑
}

/**
 * COUI 的段宽分配（calculateChildrenWidths）：按自身宽度从小到大，窄于当前均分的保持自身宽度，其余平分剩下的空间；
 * 全都窄于最初的均分就全部等宽；分完还有剩余，平分给除最宽外的各段。
 */
internal fun distribute(natural: List<Int>, total: Int): List<Int> {
    val n = natural.size
    if (n == 0) return emptyList()
    val order = natural.indices.sortedBy { natural[it] }
    val out = FloatArray(n)
    var rest = total.toFloat()
    var share = rest / n
    var i = 0
    var retried = -1
    while (i < n) {
        val w = natural[order[i]].toFloat()
        if (w < share) {
            out[order[i]] = w; rest -= w; i++
        } else if (retried == i) {
            while (i < n) { out[order[i]] = share; i++ }
            rest = 0f
        } else {
            share = rest / (n - i); retried = i
        }
    }
    if (retried == -1) return List(n) { (total.toFloat() / n).roundToInt() }
    if (rest > 0f && n > 1) for (k in 0 until n - 1) out[order[k]] += rest / (n - 1)
    return out.map { it.roundToInt() }
}
