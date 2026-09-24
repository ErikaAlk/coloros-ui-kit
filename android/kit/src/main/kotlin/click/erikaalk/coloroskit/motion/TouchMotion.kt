package click.erikaalk.coloroskit.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import click.erikaalk.coloroskit.tokens.CoSpring
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign

private val T = CoTokens.TouchMotion

/** 由控件尺寸算出的跟手参数（spec 08 §2、§4、§5）。 */
internal class TouchPhysics(w: Float, h: Float, d: Density) {
    private val area = w * h
    private val aspect = if (w > 0 && h > 0) max(w / h, h / w) else 1f
    val candy = aspect > 2f
    val rubberMax = with(d) { T.rubberMax.toPx().roundToInt().toFloat() }
    val deformDist = with(d) { T.deformDist.toPx() }

    /** 贝塞尔 (0,0,0,1) 的闭式解：y = 3·x^(2/3) − 2x。 */
    private fun ease(x: Float) = 3f * x.pow(2f / 3f) - 2f * x

    val pressTarget: Float = run {
        val minA = with(d) { T.pressAreaMin.toPx().roundToInt() }.let { (it * it).toFloat() }
        val maxA = with(d) { T.pressAreaMax.toPx().roundToInt() }.let { (it * it).toFloat() }
        val areaS = T.pressScaleMin + (T.pressScaleMax - T.pressScaleMin) * ease(((area - minA) / (maxA - minA)).coerceIn(0f, 1f))
        val s = if (aspect <= T.pressAspectMin) areaS else {
            val x = ((aspect - T.pressAspectMin) / (T.pressAspectMax - T.pressAspectMin)).coerceIn(0f, 1f)
            (areaS + T.pressScaleMin + (T.pressAspectScaleMax - T.pressScaleMin) * ease(x)) / 2f
        }
        s.coerceIn(0.4f, 1f)
    }

    /** 形变上限：面积用原始 px²（与 COUI 一致，随 density 变化）。 */
    val deformMax: Float = run {
        val a = area.toInt().toFloat()
        if (a <= T.deformMinArea) T.deformMax else {
            val decay = min((T.deformK2 / 1000f) * (aspect - 1f) + (T.deformK1 / 1_000_000f) * ln(a / T.deformMinArea), 1f)
            max(1.03f + 0.17f * (1f - decay), 1.03f)
        }
    }

    val pressIn: CoSpring = if (candy) T.candyPress else T.jellyPress
    val pressOut: CoSpring = if (candy) T.candyRelease else T.jellyRelease

    val handUp: CoSpring = run {
        val small = with(d) { T.handUpAreaSmall.toPx() }.let { it * it }
        val large = with(d) { T.handUpAreaLarge.toPx() }.let { it * it }
        val t = CubicBezierEasing(0.55026454f, 0f, 0.8915344f, 0.18783069f).transform(((area - small) / (large - small)).coerceIn(0f, 1f))
        CoSpring(T.handUpBounce, T.handUpResponseSmall + (T.handUpResponseLarge - T.handUpResponseSmall) * t)
    }

    /** 橡皮筋：t(d) = sign(d)·M·(1 − 1/(1 + c|d|/M))。 */
    fun rubber(x: Float, c: Float = T.rubberCoef, m: Float = rubberMax) = sign(x) * m * (1f - 1f / (1f + c * abs(x) / m))
    fun rubberInverse(t: Float, c: Float = T.rubberCoef, m: Float = rubberMax) =
        if (abs(t) >= m) sign(t) * Float.MAX_VALUE / 4 else sign(t) * m * abs(t) / (c * (m - abs(t)))

    /** 单轴拉伸量 s(|d|) = 1 + (Smax − 1)·R(|d|)/D。 */
    private fun stretch(x: Float) = 1f + (deformMax - 1f) * rubber(abs(x), T.deformCoef, deformDist) / deformDist

    /** 双轴对数域混合，满足 sx·sy = 1。 */
    fun deform(dx: Float, dy: Float): Pair<Float, Float> {
        val sum = abs(dx) + abs(dy)
        if (sum == 0f) return 1f to 1f
        val wx = abs(dx) / sum
        val sX = stretch(dx)
        val sY = stretch(dy)
        val sx = sX.pow(wx) * (1f / sY).pow(1f - wx)
        return sx to 1f / sx
    }
}

/**
 * ColorOS 17 的按压跟手：按压缩放 + 橡皮筋位移 + 面积守恒形变，松手回弹（spec 08）。
 * 作用在整个容器上（悬浮底栏胶囊、附属圆钮、按钮），不消费事件，子项照常可点。
 */
fun Modifier.coTouchMotion(
    enabled: Boolean = true,
    deform: Boolean = true,
    rubber: Boolean = true,
    press: Boolean = true,
): Modifier = composed {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val pressS = remember { Animatable(1f, 0.0005f) }
    val defX = remember { Animatable(1f, 0.0005f) }
    val defY = remember { Animatable(1f, 0.0005f) }
    val tx = remember { Animatable(0f, 0.5f) }
    val ty = remember { Animatable(0f, 0.5f) }
    var size by remember { mutableStateOf(IntSize.Zero) }

    this
        .onSizeChanged { size = it }
        .pointerInput(enabled, deform, rubber, press) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val p = TouchPhysics(size.width.toFloat(), size.height.toFloat(), density)
                // 动画中途再次按下：用反函数反推起点，衔接不跳变
                val start = down.position - Offset(p.rubberInverse(tx.value), p.rubberInverse(ty.value))
                if (press) scope.spring(pressS, p.pressTarget, p.pressIn, fromRest = true)
                try {
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val d = change.position - start
                        if (abs(d.x) < T.deadZone && abs(d.y) < T.deadZone) continue
                        if (rubber) {
                            scope.spring(tx, p.rubber(d.x), T.follow)
                            scope.spring(ty, p.rubber(d.y), T.follow)
                        }
                        if (deform) {
                            val (sx, sy) = p.deform(d.x, d.y)
                            scope.spring(defX, sx, T.follow)
                            scope.spring(defY, sy, T.follow)
                        }
                    }
                } finally {
                    // 松手：COUI 的回弹初速度实际为 0，从静止开始（spec 08 §5）
                    scope.spring(tx, 0f, p.handUp, fromRest = true)
                    scope.spring(ty, 0f, p.handUp, fromRest = true)
                    listOf(defX, defY).forEach { a ->
                        if (abs(a.value - 1f) < T.deformSnap) scope.launch { a.snapTo(1f) } else scope.spring(a, 1f, p.handUp, fromRest = true)
                    }
                    scope.spring(pressS, 1f, p.pressOut, fromRest = true)
                }
            }
        }
        .graphicsLayer {
            scaleX = pressS.value + defX.value - 1f
            scaleY = pressS.value + defY.value - 1f
            translationX = tx.value
            translationY = ty.value
        }
}

private fun CoroutineScope.spring(a: Animatable<Float, *>, target: Float, s: CoSpring, fromRest: Boolean = false) = launch {
    if (fromRest) a.snapTo(a.value)
    a.animateTo(target, s.spec())
}
