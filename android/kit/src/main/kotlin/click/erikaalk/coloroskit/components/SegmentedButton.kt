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
import click.erikaalk.coloroskit.tokens.CoSpring
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

private val S = CoTokens.Segment

/**
 * ColorOS 17 分段按钮（COUISegmentButtonLayout，spec 05 §5）。高 40dp（[tiny] 32dp）。
 * 段宽按文字 + 2×12dp（至少 52dp）；撑满父容器时照 COUI 分配：都窄于均分就等宽，否则窄段保持自身宽度、宽段平分，余下的再分给除最宽外的各段。
 * 指示器位置弹簧 (0.1, 0.4)；宽度单独弹簧，由短变长会冲过头（最多 7dp，Tiny 5dp），由长变短阻尼随宽度差加大；切换时高度先压后弹（最低 0.9 倍）。
 * 按下时高度压到 0.9 倍 (0.5, 0.6)。按住拖动可跨段选中并振动 302，单击不振动。
 * ponytail: 两端的 4dp 橡皮筋没有做。
 */
@Composable
fun CoSegmentedButton(items: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, tiny: Boolean = false) {
    val c = CoTokens.Color
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val inset = if (tiny) S.indicatorInsetTiny else S.indicatorInset
    val extra = with(density) { (if (tiny) S.extraWidthTiny else S.extraWidth).toPx() }
    val onSelectState by rememberUpdatedState(onSelect)
    val current by rememberUpdatedState(selectedIndex) // 手势协程里要读最新的选中项
    var visual by remember { mutableIntStateOf(selectedIndex) } // 拖动时指示器先跟手，松手才回调
    val geo = remember { SegmentGeometry() }
    var geoVersion by remember { mutableIntStateOf(0) }
    val cx = remember { Animatable(0f) } // 指示器中心 px
    val cw = remember { Animatable(0f) } // 指示器宽度 px
    var maxW by remember { mutableIntStateOf(Int.MAX_VALUE) } // 由短变长时的宽度上限
    val pressY = remember { Animatable(1f) }

    // 移到第 i 段：位置、宽度两个弹簧；dip 为 true 时高度按 COUI 切换时的起始速度压一下再弹回
    suspend fun moveTo(i: Int, dip: Boolean) = coroutineScope {
        val w1 = geo.widths[i]
        val c1 = geo.lefts[i] + w1 / 2
        val w0 = cw.value
        if (w0 <= 0f) { cx.snapTo(c1); cw.snapTo(w1); return@coroutineScope }
        val grow = w1 > w0
        val k = (abs(w0 - w1) / max(w0, w1)).pow(2)
        val response = S.widthResponse - (S.widthResponse - S.widthResponseMin) * k
        val bounce = if (grow) S.widthBounce else S.widthBounce - (S.widthBounce - S.widthBounceMin) * k
        maxW = if (grow) (w1 + extra).roundToInt() else Int.MAX_VALUE
        launch { cx.animateTo(c1, S.move.spec()) }
        launch { cw.animateTo(w1, CoSpring(bounce, response).spec(), initialVelocity = S.widthVelocity) }
        if (dip && geo.height > 0f) launch { pressY.animateTo(1f, S.press.spec(), initialVelocity = S.heightVelocity / geo.height) }
    }
    LaunchedEffect(selectedIndex, geoVersion) {
        if (geo.widths.size != items.size) return@LaunchedEffect
        // 点选或外部改值时指示器还没过去，按 COUI 的切换动画走（含高度下压）；拖动选中时已经跟过去了，只重新对齐
        val dip = visual != selectedIndex
        visual = selectedIndex
        moveTo(selectedIndex, dip)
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
        modifier = modifier.height(if (tiny) S.heightTiny else S.height).clip(CoCapsuleShape).background(S.bg.current)
            .drawBehind {
                if (cw.value <= 0f) return@drawBehind
                val ins = inset.toPx()
                val h = (size.height - 2 * ins) * pressY.value.coerceAtLeast(S.pressScale)
                val w = cw.value.coerceAtMost(maxW.toFloat())
                val top = (size.height - h) / 2
                val left = cx.value - w / 2
                val r = CornerRadius(h / 2)
                // 指示器阴影：从指示器顶部下移 2dp 起画
                drawRoundRect(shadow, Offset(left, top + S.shadowOffset.toPx()), Size(w, h), r)
                drawRoundRect(indicator, Offset(left, top), Size(w, h), r)
            }
            .pointerInput(items.size) {
                fun indexAt(px: Float): Int {
                    for (i in geo.lefts.indices) if (px < geo.lefts[i] + geo.widths[i]) return i
                    return geo.lefts.size - 1
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    if (geo.lefts.isEmpty()) return@awaitEachGesture
                    scope.launch { pressY.animateTo(S.pressScale, S.press.spec()) }
                    var i = indexAt(down.position.x)
                    var moved = false
                    while (true) {
                        val ch = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        val j = indexAt(ch.position.x)
                        if (j != i) {
                            i = j; moved = true; visual = j
                            view.performHapticFeedback(302) // 拖动跨段：OPLUS 振动，非 ColorOS 上无效果
                            scope.launch { moveTo(j, dip = false) }
                        }
                    }
                    if (i != current) {
                        onSelectState(i)
                        if (moved) scope.launch { pressY.animateTo(1f, S.press.spec()) }
                    } else {
                        scope.launch { pressY.animateTo(1f, S.press.spec()) }
                        if (moved) scope.launch { moveTo(i, dip = false) }
                    }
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
