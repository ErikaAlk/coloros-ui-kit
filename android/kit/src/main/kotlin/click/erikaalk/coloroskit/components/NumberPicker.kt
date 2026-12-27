package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sign

private val K = CoTokens.Picker

/**
 * 滚轮选择器（COUINumberPicker，spec 05 §8）。可见 3 行；中心带内 20dp 选中色、带外 16dp 浅色，靠裁剪切成两档（没有逐行渐变和 3D）。
 * 拖动跟手；抬手速度 ×1.6（限 750–5000px/s）按 Android 样条算滑行距离、时长 ×1.5，终点对齐整行；慢速松手 300ms 吸附；点上 / 下行各走一格。
 * 每换一个值振动 308。[wrap] 为 true 时首尾相接。字号用 dp，不随系统字体缩放（与 COUI 一致）。默认宽 64dp，由 [modifier] 改。
 * [showDivider] 为 false 时不画中心带两条线：日期、时间这类组合选择器关掉各列的线，由外层统一画一条通栏线（COUIDatePicker）。
 * [unitText] 固定绘制在中心数字旁；[onScrollStopped] 返回停止后的最终数值。[enabled] 为 false 时停止动画并关闭调整操作。
 */
@Composable
fun CoNumberPicker(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    modifier: Modifier = Modifier,
    wrap: Boolean = false,
    format: (Int) -> String = { it.toString() },
    showDivider: Boolean = true,
    enabled: Boolean = true,
    unitText: String? = null,
    semanticLabel: String? = null,
    onScrollStopped: ((Int) -> Unit)? = null,
) {
    val count = range.last - range.first + 1
    val density = LocalDensity.current
    val rowPx = with(density) { K.rowHeight.toPx() }
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val change by rememberUpdatedState(onValueChange)
    val stopped by rememberUpdatedState(onScrollStopped)
    var pos by remember { mutableFloatStateOf((value - range.first).toFloat()) } // 连续位置，单位：行
    var reported by remember { mutableIntStateOf(value) }
    var job by remember { mutableStateOf<Job?>(null) }

    fun index(p: Float) = p.roundToInt().let { if (wrap) it.mod(count) else it.coerceIn(0, count - 1) }
    fun clamp(p: Float) = if (wrap) p else p.coerceIn(0f, (count - 1).toFloat())
    fun reportSelection(result: Int) {
        if (result == reported) return
        reported = result
        change(result)
        view.performHapticFeedback(308)
    }
    fun settle(target: Float, ms: Int, easing: Easing) {
        if (!enabled) return
        job?.cancel()
        job = scope.launch {
            animate(pos, clamp(target), animationSpec = tween(ms, easing = easing)) { v, _ -> pos = v }
            val result = range.first + index(pos)
            reportSelection(result)
            job = null
            stopped?.invoke(result)
        }
    }
    // 离 [value] 最近的位置（首尾相接时不绕远路）
    fun nearest(v: Int): Float {
        val k = v.coerceIn(range) - range.first
        if (!wrap) return k.toFloat()
        val d = (k - index(pos) + count / 2).mod(count) - count / 2
        return pos.roundToInt() + d.toFloat()
    }

    // 位置跨过半行就换值并振动
    LaunchedEffect(range.first, count, wrap, enabled) {
        job?.cancel()
        job = null
        reported = value
        pos = (value - range.first).toFloat()
        snapshotFlow { index(pos) }.collect { i ->
            val v = range.first + i
            if (enabled) reportSelection(v)
        }
    }
    // 外部覆盖优先于手势尚未完成的动画；回传的当前值与 reported 相同。
    LaunchedEffect(value) {
        if (value != reported) {
            job?.cancel()
            job = null
            reported = value
            pos = nearest(value)
        }
    }

    val snapEase = CubicBezierEasing(0f, 0f, 0.4f, 1f)
    val flingEase = CubicBezierEasing(0f, 0.23f, 0.1f, 1f)
    val minFling = with(density) { 50.dp.toPx() } // ViewConfiguration 的最小甩动速度
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val small = TextStyle(fontSize = with(density) { K.textSize.toSp() }, fontWeight = FontWeight(K.textWeight), color = if (enabled) K.color.current else CoTokens.Color.label3.current)
    val big = TextStyle(fontSize = with(density) { K.selectedTextSize.toSp() }, fontWeight = FontWeight(K.textWeight), color = if (enabled) K.selectedColor.current else CoTokens.Color.label3.current)
    val unitStyle = TextStyle(fontSize = with(density) { CoTokens.TimeLimitPicker.inlineUnitSize.toSp() }, color = big.color)
    val line = K.line.current

    // 不用 Canvas：它是 Spacer，只给 widthIn(min) 时自己量出 0 宽，外层只把占位撑到 64dp，实际画布宽 0，
    // 数字全被 clipRect 裁掉、分隔线只剩一截（bird_alarm 接入时发现）。空 Box 取最小约束，默认就是 64dp 宽
    Box(
        modifier.widthIn(min = K.minWidth).height(K.rowHeight * K.rows)
            .semantics {
                if (!enabled) disabled()
                if (semanticLabel != null) contentDescription = semanticLabel
                stateDescription = format(value)
                progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), range.first.toFloat()..range.last.toFloat(), (count - 2).coerceAtLeast(0))
                if (enabled) setProgress { target ->
                    if (!target.isFinite()) return@setProgress false
                    // 无障碍服务指定的是最终刻度。中止惯性滚动，同步提交一次，避免中间刻度回写。
                    job?.cancel()
                    job = null
                    val result = target.roundToInt().coerceIn(range)
                    pos = nearest(result)
                    reportSelection(result)
                    stopped?.invoke(result)
                    true
                }
            }
            .draggable(
                rememberDraggableState { d -> pos = clamp(pos - d / rowPx) },
                Orientation.Vertical,
                enabled = enabled,
                startDragImmediately = job?.isActive == true, // 滑行中按下即停
                onDragStarted = { job?.cancel() },
                onDragStopped = { v ->
                    if (abs(v) < minFling) settle(pos.roundToInt().toFloat(), K.snapDuration, snapEase)
                    else {
                        val (dist, ms) = splineFling((abs(v) * K.flingScale).coerceIn(K.flingMin.toFloat(), K.flingMax.toFloat()), density.density)
                        settle((pos - sign(v) * dist / rowPx).roundToInt().toFloat(), (ms * K.flingDurationScale).roundToInt(), flingEase)
                    }
                },
            )
            .pointerInput(range.first, count, wrap, enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { o ->
                    val step = when {
                        o.y < size.height / 2 - K.bandHalf.toPx() -> -1
                        o.y > size.height / 2 + K.bandHalf.toPx() -> 1
                        else -> 0
                    }
                    if (step != 0) settle(pos.roundToInt() + step.toFloat(), K.snapDuration, snapEase)
                }
            }
            .drawBehind {
                val cy = size.height / 2
                val band = K.bandHalf.toPx()
                val inset = K.lineInset.toPx()
                if (showDivider) {
                    drawLine(line, Offset(inset, cy - band), Offset(size.width - inset, cy - band), 1f)
                    drawLine(line, Offset(inset, cy + band), Offset(size.width - inset, cy + band), 1f)
                }
                for (i in floor(pos).toInt() - 2..ceil(pos).toInt() + 2) {
                    if (!wrap && i !in 0 until count) continue
                    val text = format(range.first + i.mod(count))
                    val y = cy + (i - pos) * rowPx
                    clipRect(bottom = cy - band) { centered(measurer, text, small, y) }
                    clipRect(top = cy + band) { centered(measurer, text, small, y) }
                    clipRect(top = cy - band, bottom = cy + band) { centered(measurer, text, big, y) }
                }
                if (!unitText.isNullOrEmpty()) {
                    val u = CoTokens.TimeLimitPicker
                    val normal = measurer.measure("00", small, maxLines = 1)
                    val unit = measurer.measure(unitText, unitStyle, maxLines = 1)
                    val baseline = cy - normal.size.height / 2f + normal.firstBaseline
                    drawText(unit, topLeft = Offset(size.width / 2 + u.numberWidth.toPx() / 2 + u.unitGap.toPx(), baseline - u.unitBottom.toPx() - unit.firstBaseline))
                }
            },
    )
}

private fun DrawScope.centered(m: TextMeasurer, text: String, style: TextStyle, cy: Float) {
    val r = m.measure(text, style, maxLines = 1)
    drawText(r, topLeft = Offset((size.width - r.size.width) / 2, cy - r.size.height / 2))
}

/**
 * Android OverScroller 的样条滑行：速度（px/s）→ 距离（px）与时长（ms）。摩擦 0.015、拐点 0.35、减速率 ln0.78/ln0.9。
 */
private fun splineFling(v: Float, density: Float): Pair<Float, Float> {
    val coef = 9.80665f * 39.37f * density * 160f * 0.84f * 0.015f
    val decel = (ln(0.78) / ln(0.9)).toFloat()
    val l = ln(0.35f * v / coef)
    return coef * exp(decel / (decel - 1) * l) to 1000f * exp(l / (decel - 1))
}
