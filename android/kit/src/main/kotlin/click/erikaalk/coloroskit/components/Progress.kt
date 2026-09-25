package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.tokens.CoTokens

private val P = CoTokens.Progress

/** 水平进度条（COUIHorizontalProgressBar，spec 05 §7）：胶囊，轨道 divider 色、进度主题色，无动画。[value] 0..1。 */
@Composable
fun CoProgressBar(value: Float, modifier: Modifier = Modifier, height: Dp = P.barHeight, color: Color = coThemeColor.primary.current) {
    val track = P.track.current
    val progress = color
    Canvas(modifier.fillMaxWidth().height(height).semantics { progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f) }) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = r)
        drawRoundRect(progress, size = Size(size.width * value.coerceIn(0f, 1f), size.height), cornerRadius = r)
    }
}

/** 环形进度（COUICircleProgressBar）：底环 ringTrack，进度主题色，12 点方向起顺时针。[large] 26dp，否则 18dp。 */
@Composable
fun CoCircleProgress(value: Float, modifier: Modifier = Modifier, large: Boolean = false) {
    val track = coThemeColor.primaryContainer.current // = ringTrack（蓝主题下的值）
    val progress = coThemeColor.primary.current
    val d = if (large) P.ringLarge else P.ringSmall
    val w = if (large) P.ringLargeStroke else P.ringSmallStroke
    Canvas(modifier.size(d).semantics { progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f) }) {
        val sw = w.toPx()
        val inset = Offset(sw / 2, sw / 2)
        val s = Size(size.width - sw, size.height - sw)
        drawArc(track, 0f, 360f, false, inset, s, style = Stroke(sw))
        drawArc(progress, -90f, 360f * value.coerceIn(0f, 1f), false, inset, s, style = Stroke(sw, cap = StrokeCap.Round))
    }
}

/**
 * 加载圈（COUILoadingView）：底环 + 旋转的圆头弧，1000ms 一圈，弧长在 60°–120° 间往复。[large] 26dp，否则 18dp。
 * spec 里另有"6 个点、一圈 480ms"的常量，未能确认对应哪种样式，这里用弧线版。
 */
@Composable
fun CoLoading(modifier: Modifier = Modifier, large: Boolean = false) {
    val t = rememberInfiniteTransition(label = "loading")
    val angle by t.animateFloat(0f, 360f, infiniteRepeatable(tween(P.spinDuration, easing = LinearEasing)), label = "angle")
    val sweep by t.animateFloat(P.arcMin, P.arcMax, infiniteRepeatable(tween(P.spinDuration / 2), RepeatMode.Reverse), label = "sweep")
    val track = coThemeColor.primaryContainer.current
    val progress = coThemeColor.primary.current
    val d = if (large) P.ringLarge else P.ringSmall
    val w = if (large) P.ringLargeStroke else P.ringSmallStroke
    Canvas(modifier.size(d).semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }) {
        val sw = w.toPx()
        val inset = Offset(sw / 2, sw / 2)
        val s = Size(size.width - sw, size.height - sw)
        drawArc(track, 0f, 360f, false, inset, s, style = Stroke(sw))
        drawArc(progress, angle - 90f, sweep, false, inset, s, style = Stroke(sw, cap = StrokeCap.Round))
    }
}
