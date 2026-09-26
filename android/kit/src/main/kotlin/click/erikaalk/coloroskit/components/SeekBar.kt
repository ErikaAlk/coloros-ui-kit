package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.material.SpotlightSpec
import click.erikaalk.coloroskit.material.coSpotlight
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val B = CoTokens.SeekBar

/**
 * ColorOS 17 滑块（COUISeekBar，spec 05 §6）。轨道 20dp 胶囊，按下放大 1.4 倍；白色滑块点嵌在进度胶囊末端，按下 6→8dp。
 * 点击跳转 (0, 0.3)，拖动柔性跟手 (0, 0.15)；拖动振动 305、到端 306（OPLUS 常量，非 ColorOS 上不振），同一进度值只振一次。
 * 松手速度超过 100px/s 时继续甩动（线性阻尼 15，速度上限 8000px/s），到端停下；按压光斑 OPAQUE_MEDIUM_1 裁在轨道内（需系统材质）。
 * [value] 取 0..1；进度按 [steps] 份计振动与无障碍步进。
 * ponytail: 没做纹理滑块的三层高光，需要时按 spec 05 §6 补。
 */
@Composable
fun CoSeekBar(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    steps: Int = 100,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val c = CoTokens.Color
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val shown = remember { Animatable(value).apply { updateBounds(0f, 1f) } } // 画出来的进度：跟手有弹簧滞后
    val press = remember { Animatable(0f) } // 轨道放大进度
    val thumbGrow = remember { Animatable(0f) }
    var dragging by remember { mutableStateOf(false) }
    val change by rememberUpdatedState(onValueChange)
    val finished by rememberUpdatedState(onValueChangeFinished)
    LaunchedEffect(value) { if (!dragging) shown.animateTo(value, B.jump.spec()) }

    val track = B.track.current
    val progress = coThemeColor.let { if (enabled) it.primary.current else it.primaryDisabled.current }
    val thumb = if (enabled) B.thumb else B.thumbDisabled.current
    val shadow = B.thumbShadow.current
    // 光斑裁在轨道内，轨道随按压放大
    val density = LocalDensity.current
    val trackShape = remember(density) {
        GenericShape { size, _ ->
            val pad = with(density) { B.paddingH.toPx() }
            val h = with(density) { B.trackHeight.toPx() } * (1f + (B.pressedScale - 1f) * press.value)
            addRoundRect(RoundRect(pad - h / 2, (size.height - h) / 2, size.width - pad + h / 2, (size.height + h) / 2, CornerRadius(h / 2)))
        }
    }

    Canvas(
        modifier.fillMaxWidth().height(B.trackHeight * B.pressedScale + 8.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f, steps - 1)
                if (enabled) setProgress { change(it.coerceIn(0f, 1f)); true }
            }
            .coSpotlight(SpotlightSpec.OpaqueMedium1, trackShape, enabled)
            .pointerInput(enabled, steps) {
                if (!enabled) return@pointerInput
                val pad = B.paddingH.toPx()
                fun valueAt(x: Float) = ((x - pad) / (size.width - 2 * pad)).coerceIn(0f, 1f)
                var lastStep = (value * steps).roundToInt()
                fun haptic(v: Float) {
                    val step = (v * steps).roundToInt()
                    if (step == lastStep) return
                    lastStep = step
                    view.performHapticFeedback(if (step == 0 || step == steps) 306 else 305)
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val tracker = VelocityTracker().apply { addPosition(down.uptimeMillis, down.position) }
                    scope.launch { press.animateTo(1f, B.trackSpring.spec()) }
                    scope.launch { thumbGrow.animateTo(1f, B.thumbGrow.spec()) }
                    var v = valueAt(down.position.x)
                    scope.launch { shown.animateTo(v, B.jump.spec()) } // 点击跳转
                    change(v); haptic(v)
                    while (true) {
                        val ch = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        dragging = true
                        tracker.addPosition(ch.uptimeMillis, ch.position)
                        v = valueAt(ch.position.x)
                        ch.consume()
                        scope.launch { shown.animateTo(v, B.follow.spec()) }
                        change(v); haptic(v)
                    }
                    scope.launch { press.animateTo(0f, B.trackSpring.spec()) }
                    scope.launch { thumbGrow.animateTo(0f, B.thumbShrink.spec()) }
                    // 甩动：速度按 e^(-15t) 衰减（exponentialDecay 的衰减率是 4.2 × frictionMultiplier）
                    val vx = tracker.calculateVelocity().x
                    if (dragging && abs(vx) > B.flingMin) {
                        val vv = vx.coerceIn(-B.flingMax.toFloat(), B.flingMax.toFloat()) / (size.width - 2 * pad)
                        scope.launch {
                            // this.value 是滑块走到的位置；只写 value 会解析成组件参数（局部名优先于接收者成员），一直报回旧值
                            shown.animateDecay(vv, exponentialDecay(B.flingDamping / 4.2f)) { change(this.value); haptic(this.value) }
                            dragging = false
                            finished?.invoke()
                        }
                    } else {
                        dragging = false
                        finished?.invoke()
                    }
                }
            },
    ) {
        val pad = B.paddingH.toPx()
        val h = B.trackHeight.toPx() * (1f + (B.pressedScale - 1f) * press.value)
        val cy = size.height / 2
        val x = pad + (size.width - 2 * pad) * shown.value.coerceIn(0f, 1f)
        val left = pad - h / 2
        val right = size.width - pad + h / 2
        val r = CornerRadius(h / 2)
        drawRoundRect(track, Offset(left, cy - h / 2), Size(right - left, h), r)
        drawRoundRect(progress, Offset(left, cy - h / 2), Size(x + h / 2 - left, h), r)
        val tr = B.thumbRadius.toPx() + (B.thumbRadiusPressed.toPx() - B.thumbRadius.toPx()) * thumbGrow.value
        // 滑块阴影：半径 4dp、下移 2dp
        drawIntoCanvas { canvas ->
            val p = Paint().asFrameworkPaint().apply {
                isAntiAlias = true
                color = thumb.toArgb()
                setShadowLayer(B.thumbShadowRadius.toPx(), 0f, B.thumbShadowY.toPx(), shadow.toArgb())
            }
            canvas.nativeCanvas.drawCircle(x, cy, tr, p)
        }
    }
}
