package click.erikaalk.coloroskit.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawOutline
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.material.CoCapsuleShape
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.launch
import kotlin.math.abs

private val S = CoTokens.Switch

/** OPLUS 的 GRANULAR_SHORT_VIBRATE；非 ColorOS 上 performHapticFeedback 返回 false，退回 CLOCK_TICK。 */
private const val OPLUS_HAPTIC = 302

/**
 * ColorOS 17 开关（COUISwitch，spec 05）。44×24dp，照 COUI 原样（包括小于 48dp 的触控区）。
 * 音效没做：COUI 用的是 OPPO 自带的 ogg 资产，不能打包。
 */
@Composable
fun CoSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val d = LocalDensity.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val travel = with(d) { (S.width - S.thumbPadding * 2 - S.thumbSize).toPx() }
    val pos = remember { Animatable(if (checked) travel else 0f, 0.1f) }  // 滑块位移 px，最小可见变化 0.1px
    var stretchFrom by remember { mutableStateOf<Float?>(null) }         // 点击切换时的起点（拉伸只在点击时出现）
    val press = remember { Animatable(0f) }
    var dragging by remember { mutableStateOf(false) }
    val latest by rememberUpdatedState(onCheckedChange)
    // 手势协程只在 key 变化时重启，直接读 checked 会一直是第一次触摸时的值：开关只能切一次（bird_alarm 发现）
    val current by rememberUpdatedState(checked)
    val touchSlop = LocalViewConfiguration.current.touchSlop

    // 外部改 checked：用切换弹簧走过去
    LaunchedEffect(checked, travel) {
        if (dragging) return@LaunchedEffect
        val target = if (checked) travel else 0f
        if (pos.value != target) {
            stretchFrom = pos.value
            pos.animateTo(target, S.toggle.spec())
            stretchFrom = null
        }
    }

    fun commit(value: Boolean) {
        if (value == current) return
        if (!view.performHapticFeedback(OPLUS_HAPTIC)) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        latest?.invoke(value)
    }

    val c = CoTokens.Color
    val off = if (enabled) c.controlTrack.current else c.hover.current
    val on = coThemeColor.primary.current.let { if (enabled) it else it.copy(alpha = S.disabledOnAlpha / 255f) }
    val thumbColor = if (enabled) S.thumb else S.thumbDisabled.current
    val pressColor = c.press.current
    val padPx = with(d) { S.thumbPadding.toPx() }
    val thumbPx = with(d) { S.thumbSize.toPx() }
    val shadowR = with(d) { S.thumbShadowRadius.toPx() }
    val shadowDy = with(d) { S.thumbShadowDy.toPx() }
    val shadowColor = S.thumbShadowColor.toArgb()

    val interactive = enabled && onCheckedChange != null
    Spacer(
        modifier
            .size(S.width, S.height)
            .semantics {
                role = Role.Switch
                toggleableState = ToggleableState(checked)
                stateDescription = if (checked) "开启" else "关闭"
            }
            .pointerInput(interactive, travel) {
                if (!interactive) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    scope.launch { press.animateTo(1f, S.pressMask.spec()) }
                    val tracker = VelocityTracker().apply { addPosition(down.uptimeMillis, down.position) }
                    val startPos = pos.value
                    var moved = false
                    var up = false
                    while (true) {
                        val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        tracker.addPosition(c.uptimeMillis, c.position)
                        val dx = c.position.x - down.position.x
                        if (!moved && abs(dx) > touchSlop) { moved = true; dragging = true }
                        if (moved) {
                            // 触点按 x/宽×行程 映射，滑块位移约为手指的 0.45 倍
                            val p = (startPos + dx * travel / size.width).coerceIn(0f, travel)
                            scope.launch { pos.animateTo(p, S.dragFollow.spec()) }
                            c.consume()
                        }
                        if (!c.pressed) {
                            // 抬手要吃掉：开关放在可点的卡片里时（闹钟卡片：点卡片编辑、点开关切换），
                            // 不吃掉的话卡片的点击也会触发（bird_alarm 接入时发现，一点开关就连编辑面板一起打开）
                            c.consume()
                            up = true
                            break
                        }
                    }
                    scope.launch { press.animateTo(0f, S.pressMask.spec()) }
                    if (!up) { dragging = false; return@awaitEachGesture }
                    if (!moved) {
                        commit(!current)
                    } else {
                        val v = tracker.calculateVelocity().x
                        val flingV = with(d) { S.flingVelocity.toPx() }
                        val minDist = with(d) { S.flingMinDistance.toPx() }
                        val endOn = if (abs(v) >= flingV && abs(pos.value - startPos) >= minDist) v > 0 else pos.value >= travel / 2
                        scope.launch {
                            pos.animateTo(if (endOn) travel else 0f, S.dragSnap.spec())
                            dragging = false
                        }
                        commit(endOn)
                    }
                }
            }
            .drawWithCache {
                val track = CoCapsuleShape.createOutline(size, layoutDirection, this)
                onDrawBehind {
                    drawOutline(track, lerp(off, on, (pos.value / travel).coerceIn(0f, 1f)))
                    if (press.value > 0f) drawOutline(track, pressColor.copy(alpha = pressColor.alpha * press.value))
                    // 点击切换时滑块先拉长到 1.3 倍再回落，以左缘为锚点（COUI 原样，往左切换时不对称）
                    val stretch = stretchFrom?.let { from ->
                        val t = (abs(pos.value - from) / travel).coerceIn(0f, 1f)
                        if (t < S.stretchPeak) 1f + (S.stretchMax - 1f) * t / S.stretchPeak
                        else 1f + (S.stretchMax - 1f) * (1f - t) / (1f - S.stretchPeak)
                    } ?: 1f
                    val left = padPx + pos.value
                    drawIntoCanvas { canvas ->
                        val paint = Paint().asFrameworkPaint().apply {
                            isAntiAlias = true
                            color = thumbColor.toArgb()
                            if (enabled) setShadowLayer(shadowR, 0f, shadowDy, shadowColor)
                        }
                        canvas.nativeCanvas.drawRoundRect(left, padPx, left + thumbPx * stretch, padPx + thumbPx, thumbPx / 2, thumbPx / 2, paint)
                    }
                }
            },
    )
}
