package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.material.CoCircleShape
import click.erikaalk.coloroskit.motion.coTouchMotion
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private val R = CoTokens.RedDot
private val T = CoTokens.Stepper
private val D = CoTokens.StatusDot

/**
 * 红点（COUIHintRedDot，spec 05 §12）。[count] 为 null 画 6dp 纯点，否则画数字胶囊（1/2/3 位宽 16/20/26dp，≥ 1000 显示"···"）。
 * [visible] 切换时 scale 0↔1，520ms cubic(0.3,0,0.1,1)。
 */
@Composable
fun CoRedDot(count: Int? = null, modifier: Modifier = Modifier, visible: Boolean = true) {
    val scale by animateFloatAsState(if (visible) 1f else 0f, tween(R.duration, easing = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)), label = "redDot")
    val text = when { count == null -> null; count >= 1000 -> "···"; else -> count.toString() }
    val w = when { text == null -> R.dot; text.length <= 1 -> R.width1; text.length == 2 -> R.width2; else -> R.width3 }
    Box(
        modifier.graphicsLayer { scaleX = scale; scaleY = scale }
            .size(w, if (text == null) R.dot else R.height).clip(CoCapsuleShape).background(R.bg.current)
            .semantics { contentDescription = if (count == null) "有新通知" else "有 $count 条新通知" },
        contentAlignment = Alignment.Center,
    ) {
        if (text != null) BasicText(
            text, maxLines = 1,
            style = TextStyle(fontSize = with(LocalDensity.current) { R.textSize.toSp() }, fontWeight = FontWeight.Medium, color = R.text, textAlign = TextAlign.Center),
        )
    }
}

/** 列表行左侧的状态：处理中为加载圈，需要处理为橙色实心，有新内容为主题色实心，空闲为空心。 */
enum class CoStatus { Working, Attention, New, Idle }

/** 状态标记（spec 05 §12）。四种状态占位相同，切换时文字不移位。[contentDescription] 是读屏文字，和行内文字一起朗读。 */
@Composable
fun CoStatusDot(status: CoStatus, contentDescription: String, modifier: Modifier = Modifier) {
    val described = modifier.semantics { this.contentDescription = contentDescription }
    if (status == CoStatus.Working) {
        CoLoading(described)
        return
    }
    val color = when (status) {
        CoStatus.Attention -> D.attention.current
        CoStatus.New -> coThemeColor.primary.current
        else -> CoTokens.Color.label2.current
    }
    Canvas(described.size(D.size)) {
        val r = D.dot.toPx() / 2
        val stroke = D.stroke.toPx()
        if (status == CoStatus.Idle) drawCircle(color, r - stroke / 2, style = Stroke(stroke)) else drawCircle(color, r)
    }
}

/**
 * 步进器（COUIStepperView，spec 05 §9）。两个 32dp 圆钮夹着数字；到上 / 下限时对应按钮禁用；
 * 长按每 100ms 走一步（不加速），每步振动 308（OPLUS 常量，非 ColorOS 上不振）。
 */
@Composable
fun CoStepper(value: Int, onValueChange: (Int) -> Unit, modifier: Modifier = Modifier, min: Int = -999, max: Int = 9999, step: Int = 1) {
    val c = CoTokens.Color
    val view = LocalView.current
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onValueChange)
    fun go(d: Int): Boolean {
        val next = (current + d).coerceIn(min, max)
        if (next == current) return false
        change(next)
        view.performHapticFeedback(308)
        return true
    }
    Row(modifier.semantics { stateDescription = value.toString() }, verticalAlignment = Alignment.CenterVertically) {
        StepButton(false, value > min, "减少") { go(-step) }
        BasicText(
            value.toString(), Modifier.padding(horizontal = T.numberGap).widthIn(min = T.numberMinWidth), maxLines = 1,
            style = TextStyle(fontSize = T.numberSize, fontWeight = FontWeight.Medium, color = c.label1.current, textAlign = TextAlign.Center),
        )
        StepButton(true, value < max, "增加") { go(step) }
    }
}

@Composable
private fun StepButton(plus: Boolean, enabled: Boolean, label: String, onStep: () -> Boolean) {
    val c = CoTokens.Color
    val icon = if (enabled) c.label1.current else c.divider.current
    val step by rememberUpdatedState(onStep)
    Canvas(
        Modifier.size(T.buttonSize).coTouchMotion(enabled = enabled).clip(CoCircleShape).background(T.buttonBg.current)
            .semantics { role = Role.Button; contentDescription = label; if (enabled) onClick { step(); true } }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(onPress = {
                    coroutineScope {
                        val repeat = launch {
                            step()
                            delay(400) // 长按起步
                            while (step()) delay(T.repeat.toLong())
                        }
                        tryAwaitRelease()
                        repeat.cancel()
                    }
                })
            },
    ) {
        val s = T.iconSize.toPx() / 2
        val w = T.iconStroke.toPx()
        drawLine(icon, Offset(center.x - s, center.y), Offset(center.x + s, center.y), w, StrokeCap.Round)
        if (plus) drawLine(icon, Offset(center.x, center.y - s), Offset(center.x, center.y + s), w, StrokeCap.Round)
    }
}
