package click.erikaalk.coloroskit.tokens

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import kotlin.math.PI
import kotlin.math.sqrt

/** 当前是否深色。由 CoTheme 提供。 */
val LocalCoDark = staticCompositionLocalOf { false }

/** 分亮暗的 token 值。 */
data class Themed<T>(val light: T, val dark: T) {
    fun of(dark: Boolean): T = if (dark) this.dark else light

    val current: T
        @Composable @ReadOnlyComposable get() = of(LocalCoDark.current)
}

/** COUI 弹簧：阻尼比 = 1 − bounce，刚度 = (2π / response)²，质量 1。 */
data class CoSpring(val bounce: Float, val response: Float) {
    val dampingRatio: Float get() = 1f - bounce
    val stiffness: Float get() = (2 * PI / (if (response == 0f) 1f else response)).let { (it * it).toFloat() }

    /** Flutter 等价阻尼系数 2ζ√k，给文档和测试用。 */
    val damping: Float get() = 2f * dampingRatio * sqrt(stiffness)

    fun <T> spec(visibilityThreshold: T? = null): SpringSpec<T> = spring(dampingRatio, stiffness, visibilityThreshold)
}

/** 三次贝塞尔缓动 (x1, y1, x2, y2)，同 CSS cubic-bezier 与 DTCG cubicBezier。 */
data class CoCurve(val x1: Float, val y1: Float, val x2: Float, val y2: Float) {
    val easing: Easing get() = CubicBezierEasing(x1, y1, x2, y2)

    fun <T> tween(durationMillis: Int, delayMillis: Int = 0): TweenSpec<T> = androidx.compose.animation.core.tween(durationMillis, delayMillis, easing)
}

/**
 * 十次多项式缓动（相册 `Polynomial10Interpolator`）：y = Σ aᵢ·t^(i+1) / Σaᵢ，结果截到 0–1。
 * 系数和必须大于 0、个数必须为 10，与原实现的检查相同。
 */
class CoPolynomialCurve(factors: FloatArray) {
    private val a = factors.copyOf()
    private val scale: Float

    init {
        require(a.size == 10) { "多项式缓动需要 10 个系数，实际 ${a.size}" }
        val sum = a.sum()
        require(sum > 0f) { "多项式缓动的系数和必须大于 0，实际 $sum" }
        scale = 1f / sum
    }

    fun transform(t: Float): Float {
        var p = t
        var y = 0f
        for (c in a) { y += c * p; p *= t }
        return (y * scale).coerceIn(0f, 1f)
    }

    val easing: Easing get() = Easing(::transform)

    fun <T> tween(durationMillis: Int, delayMillis: Int = 0): TweenSpec<T> = androidx.compose.animation.core.tween(durationMillis, delayMillis, easing)
}

/** 完整行盒：不裁首行上方和末行下方的行距（Compose 默认会裁）。组件里手写 TextStyle 带行高时都要带上它。 */
val CoFullLineHeight = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

/**
 * 字体档位。字号、行高用 sp（跟随系统字号）；少数固定 dp 的场合由组件自己换算。
 * 行高是完整行盒（同 Android TextView、Figma、Flutter）：Compose 默认会裁掉首行上方和末行下方的行距，这里关掉。
 */
data class CoTypeStyle(val size: TextUnit, val lineHeight: TextUnit, val weight: Int) {
    fun toTextStyle(): TextStyle = TextStyle(
        fontSize = size, lineHeight = lineHeight, fontWeight = FontWeight(weight),
        lineHeightStyle = CoFullLineHeight,
    )
}
