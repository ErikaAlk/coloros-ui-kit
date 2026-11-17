package click.erikaalk.coloroskit.motion

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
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
 * 默认旧页不变暗：ColorOS 17 的 WMShell 把 Activity 转场换成 `oplus_*_slide_*`，位移和曲线相同但透明度保持 1（spec 07 §7.1），
 * 页内转场与之一致。[dim] = true 是 Theme.COUI 原版（旧页淡到 0.5），透明度与位移用同一条曲线〔推：COUI 写的是 ease，未逐帧核对〕。
 */
object CoPageTransitions {
    private fun <T> spec(curve: CoCurve): FiniteAnimationSpec<T> = curve.tween(P.duration)

    private fun frac(width: Int, f: Float) = (width * f).roundToInt()

    /** 打开：新页进入（上层），translateX 100% → 0。 */
    fun enter(): EnterTransition = slideInHorizontally(spec<IntOffset>(P.enter)) { frac(it, P.enterFrom) }

    /** 打开：旧页让位，translateX 0 → −30%；[dim] 时透明度 1 → 0.5。 */
    fun exit(dim: Boolean = false): ExitTransition =
        slideOutHorizontally(spec<IntOffset>(P.exit)) { frac(it, P.exitTo) } +
            if (dim) fadeOut(spec(P.exit), targetAlpha = P.dimAlpha) else ExitTransition.None

    /** 返回：下层回位，translateX −30% → 0；[dim] 时透明度 0.5 → 1。 */
    fun popEnter(dim: Boolean = false): EnterTransition =
        slideInHorizontally(spec<IntOffset>(P.popEnter)) { frac(it, P.exitTo) } +
            if (dim) fadeIn(spec(P.popEnter), initialAlpha = P.dimAlpha) else EnterTransition.None

    /** 返回：上层离开，translateX 0 → 100%。 */
    fun popExit(): ExitTransition = slideOutHorizontally(spec<IntOffset>(P.popExit)) { frac(it, P.enterFrom) }
}
