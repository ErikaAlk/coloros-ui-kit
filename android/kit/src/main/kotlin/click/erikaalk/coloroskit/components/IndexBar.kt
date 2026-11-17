package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlin.math.roundToInt

private val X = CoTokens.IndexBar

/** COUI 默认的键：* A … Z #。 */
val CoIndexKeys: List<String> = listOf("*") + ('A'..'Z').map { it.toString() } + "#"

/**
 * 高度放不下全部键时要显示的条目（COUITouchSearchView 的折叠）：能放 [fit] 格就显示 fit 格，首尾保留，奇数位用圆点代替被折叠的键。
 * 返回每格对应的键下标，-1 表示圆点。
 */
internal fun indexSlots(count: Int, fit: Int): IntArray {
    if (fit >= count) return IntArray(count) { it }
    val m = (if (fit % 2 == 0) fit - 1 else fit).coerceAtLeast(1)
    if (m == 1) return intArrayOf(0)
    val letters = (m + 1) / 2
    return IntArray(m) { i -> if (i % 2 == 1) -1 else ((i / 2) * (count - 1).toFloat() / (letters - 1)).roundToInt() }
}

/** 竖条里实际画字的那段高度（px）。 */
private fun androidx.compose.ui.unit.Density.usedHeight(count: Int, height: Float): Float {
    val top = X.paddingV.toPx()
    val cell = X.cell.toPx()
    val gap = X.cellGap.toPx()
    val n = indexSlots(count, ((height - 2 * top + gap) / (cell + gap)).toInt()).size
    return n * cell + (n - 1) * gap
}

/**
 * 字母索引条（COUITouchSearchView，spec 06 §12）：贴在列表右缘，宽 39dp、右距 5dp；每格 14dp、间距 2dp，字 12dp（不随系统字号）。
 * 按住拖动时在左侧 8dp 处弹出 48dp 圆形气泡显示当前键（出现 350ms、消失 300ms，缩放 0.8↔1），每换一个键振动一次并回调 [onSelect]。
 * 高度不够时把部分键折叠成圆点，触摸仍按全部键均分。放在 Box 里用 Alignment.CenterEnd 对齐，高度由 [modifier] 给（通常 fillMaxHeight）。
 * [enabledKeys] 不为 null 时，不在里面的键画成 label3 且不回调（没有对应条目的字母）。
 */
@Composable
fun CoIndexBar(
    onSelect: (key: String) -> Unit,
    modifier: Modifier = Modifier,
    keys: List<String> = CoIndexKeys,
    enabledKeys: Set<String>? = null,
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val select by rememberUpdatedState(onSelect)
    val enabled by rememberUpdatedState(enabledKeys)
    var active by remember { mutableIntStateOf(-1) }      // 按住的键，-1 未按
    var popupKey by remember { mutableStateOf("") }
    var popupY by remember { mutableFloatStateOf(0f) }
    val popup = remember { Animatable(0f) }
    LaunchedEffect(active >= 0) {
        if (active >= 0) popup.animateTo(1f, X.ease.tween(X.popupEnter)) else popup.animateTo(0f, X.ease.tween(X.popupExit))
    }
    val text = X.text.current
    val disabled = CoTokens.Color.label3.current
    val highlight = coThemeColor.primaryText.current
    val keyStyle = TextStyle(fontSize = with(density) { X.textSize.toSp() }, fontWeight = FontWeight.Medium)

    Box(
        modifier.width(X.width + X.marginEnd).fillMaxHeight().padding(end = X.marginEnd)
            .semantics { contentDescription = "字母索引" }
            .pointerInput(keys) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    fun hit(y: Float) {
                        // 按画出来的那段（居中、可能折叠过）均分给全部键
                        val used = usedHeight(keys.size, size.height.toFloat())
                        val top = (size.height - used) / 2
                        val i = (((y - top) / used.coerceAtLeast(1f)) * keys.size).toInt().coerceIn(0, keys.size - 1)
                        popupY = y.coerceIn(top, top + used)
                        if (i != active) {
                            active = i
                            popupKey = keys[i]
                            view.performHapticFeedback(308)
                            if (enabled?.contains(keys[i]) != false) select(keys[i])
                        }
                    }
                    down.consume()
                    hit(down.position.y)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        ch.consume()
                        hit(ch.position.y)
                    }
                    active = -1
                }
            }
            .drawBehind {
                val top = X.paddingV.toPx()
                val cell = X.cell.toPx()
                val gap = X.cellGap.toPx()
                val slots = indexSlots(keys.size, ((size.height - 2 * top + gap) / (cell + gap)).toInt())
                val used = usedHeight(keys.size, size.height)
                var y = (size.height - used) / 2
                slots.forEach { k ->
                    if (k < 0) drawCircle(text, X.dotSize.toPx() / 2, Offset(size.width / 2, y + cell / 2))
                    else {
                        val color = when {
                            k == active -> highlight
                            enabledKeys != null && keys[k] !in enabledKeys -> disabled
                            else -> text
                        }
                        val r = measurer.measure(keys[k], keyStyle.copy(color = color))
                        drawText(r, topLeft = Offset((size.width - r.size.width) / 2, y + (cell - r.size.height) / 2))
                    }
                    y += cell + gap
                }
            },
    ) {
        // 气泡：竖条左侧 8dp，纵向跟手，距顶至少 60dp
        if (popup.value > 0f) {
            val sizePx = with(density) { X.popupSize.toPx() }
            val minTop = with(density) { X.popupTopMin.toPx() }
            val dx = with(density) { -(X.popupGap + X.popupSize).toPx() }
            Box(
                Modifier.align(Alignment.TopStart)
                    .offset { IntOffset(dx.roundToInt(), (popupY - sizePx / 2).coerceAtLeast(minTop - sizePx / 2).roundToInt()) }
                    .requiredSize(X.popupSize)
                    .graphicsLayer {
                        val s = X.popupScaleFrom + (1f - X.popupScaleFrom) * popup.value
                        scaleX = s; scaleY = s; alpha = popup.value
                    }
                    .shadow(CoTokens.Shadow.FallbackLevel2.elevation, CircleShape, ambientColor = CoTokens.Shadow.FallbackLevel2.color, spotColor = CoTokens.Shadow.FallbackLevel2.color)
                    .background(CoTokens.Color.surfaceTop.current, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(popupKey, style = TextStyle(fontSize = X.popupTextSize, fontWeight = FontWeight.Medium, color = X.popupText.current))
            }
        }
    }
}
