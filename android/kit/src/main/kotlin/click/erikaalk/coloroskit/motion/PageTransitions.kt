package click.erikaalk.coloroskit.motion

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset
import click.erikaalk.coloroskit.tokens.CoCurve
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlin.math.roundToInt

private val P = CoTokens.PageTransition

/**
 * ColorOS 17 页面转场（Theme.COUI 的 Animation.COUI.Activity，spec 07 §7）。给 Navigation Compose 的 NavHost 或 AnimatedContent 用：
 *
 * ```
 * NavHost(nav, start,
 *     enterTransition = { CoPageTransitions.enter() }, exitTransition = { CoPageTransitions.exit() },
 *     popEnterTransition = { CoPageTransitions.popEnter() }, popExitTransition = { CoPageTransitions.popExit() })
 * ```
 *
 * 新页从右侧整页滑入，旧页向左让出 30%；返回反过来。四段都是 350ms 曲线（不是弹簧），
 * 所以返回手势预览（predictive back）可以按手指进度拖动，NavHost 会自己 seek。
 * 默认旧页变暗（Theme.COUI 原版，淡到 0.5）：2026-11-17 在 PJZ110 上逐帧看过设置进二级页，系统转场里旧页同样变暗（spec 07 §7.1）。
 * [dim] = false 是 NoAlpha 变体。透明度与位移用同一条曲线〔推：COUI 写的是 ease〕。
 *
 * **宿主必须加 [coPageHost]**（NavHost / AnimatedContent 的 modifier）：变暗是旧页透明度 1 → 0.5，衬在黑底上才等于系统转场的"叠 50% 黑"。
 * 衬在浅色窗口背景上会整屏发灰、看起来闪一下（2026-11-17 sample 录屏：全屏平均亮度 25 → 58 → 25）。
 */
/** 页面转场宿主：给 NavHost / AnimatedContent 的 modifier 加上，旧页变暗时衬黑（见 [CoPageTransitions]）。 */
fun Modifier.coPageHost(): Modifier = background(Color.Black)

object CoPageTransitions {
    private fun <T> spec(curve: CoCurve): FiniteAnimationSpec<T> = curve.tween(P.duration)

    private fun frac(width: Int, f: Float) = (width * f).roundToInt()

    /** 打开：新页进入（上层），translateX 100% → 0。 */
    fun enter(): EnterTransition = slideInHorizontally(spec<IntOffset>(P.enter)) { frac(it, P.enterFrom) }

    /** 打开：旧页让位，translateX 0 → −30%；[dim] 时透明度 1 → 0.5。 */
    fun exit(dim: Boolean = true): ExitTransition =
        slideOutHorizontally(spec<IntOffset>(P.exit)) { frac(it, P.exitTo) } +
            if (dim) fadeOut(spec(P.exit), targetAlpha = P.dimAlpha) else ExitTransition.None

    /** 返回：下层回位，translateX −30% → 0；[dim] 时透明度 0.5 → 1。 */
    fun popEnter(dim: Boolean = true): EnterTransition =
        slideInHorizontally(spec<IntOffset>(P.popEnter)) { frac(it, P.exitTo) } +
            if (dim) fadeIn(spec(P.popEnter), initialAlpha = P.dimAlpha) else EnterTransition.None

    /** 返回：上层离开，translateX 0 → 100%。 */
    fun popExit(): ExitTransition = slideOutHorizontally(spec<IntOffset>(P.popExit)) { frac(it, P.enterFrom) }

    /** 系统已将手指位移换算为进度，直接按该进度移动两页。 */
    fun previewEnter(dim: Boolean = true): EnterTransition =
        slideInHorizontally(tween(P.duration, easing = LinearEasing)) { frac(it, -CoTokens.PageTransition.Predictive.parallax) } +
            if (dim) fadeIn(tween(P.duration, easing = LinearEasing), initialAlpha = P.dimAlpha) else EnterTransition.None

    fun previewExit(): ExitTransition =
        slideOutHorizontally(tween(P.duration, easing = LinearEasing)) { frac(it, P.enterFrom) }
}
