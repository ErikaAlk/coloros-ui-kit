package click.erikaalk.coloroskit

import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import click.erikaalk.coloroskit.motion.CoOverscrollFactory
import click.erikaalk.coloroskit.tokens.CoTokens
import click.erikaalk.coloroskit.tokens.CoTypeStyle
import click.erikaalk.coloroskit.tokens.LocalCoDark
import click.erikaalk.coloroskit.tokens.Themed

/**
 * 应用主题色（spec 01 §1.3）：COUI 会被主题替换的那一族颜色。每个应用一个，默认蓝。
 * 组件的主题色一律从这里取（[coThemeColor]），不直接读 `CoTokens.Color.primary*`——那是蓝主题的值。
 * [onPrimary] 是主色底上的文字和图标，默认白。启用增强可读性后，部分内置主题改用 90% 黑（spec 01 §1.5）。
 */
@Immutable
data class CoThemeColor(
    val primary: Themed<Color>,
    val primaryText: Themed<Color>,
    val primaryContainer: Themed<Color>,
    val primaryDisabled: Themed<Color>,
    val focus: Themed<Color>,
    val focusOutline: Themed<Color>,
    val onPrimary: Themed<Color> = CoTokens.Color.onPrimary,
) {
    internal fun readable(): CoThemeColor {
        val text = CoTokens.Readability.PrimaryText
        val ink = CoTokens.Readability.onPrimary
        return when (this) {
            Orange -> copy(primaryText = text.orange, onPrimary = ink)
            SingleFirst -> copy(primaryText = text.singleFirst, onPrimary = ink)
            SingleSecond -> copy(primaryText = text.singleSecond, onPrimary = ink)
            SingleThird -> copy(primaryText = text.singleThird, onPrimary = ink)
            SingleFourth -> copy(primaryText = text.singleFourth, onPrimary = ink)
            SingleFifth -> copy(primaryText = text.singleFifth)
            SingleSixth -> copy(primaryText = text.singleSixth)
            SingleNinth -> copy(primaryText = text.singleNinth)
            SingleTenth -> copy(primaryText = text.singleTenth, onPrimary = ink)
            else -> this
        }
    }

    companion object {
        val Blue = CoTokens.Color.let { CoThemeColor(it.primary, it.primaryText, it.primaryContainer, it.primaryDisabled, it.focus, it.focusOutline, it.onPrimary) }

        /** Theme.COUI.Orange：笔记、指南针、计算器、水平仪。 */
        val Orange = CoTokens.ThemeColor.Orange.let { CoThemeColor(it.primary, it.primaryText, it.primaryContainer, it.primaryDisabled, it.focus, it.focusOutline, it.onPrimary) }

        /** COUIOverlay.Theme.Single，顺序与 coui_theme_arrays_single 一致。 */
        val SingleFirst = CoTokens.ThemeColor.SingleFirst.let { CoThemeColor(it.primary, it.primaryText, it.primaryContainer, it.primaryDisabled, it.focus, it.focusOutline, it.onPrimary) }
        val SingleSecond = CoTokens.ThemeColor.SingleSecond.let { CoThemeColor(it.primary, it.primaryText, it.primaryContainer, it.primaryDisabled, it.focus, it.focusOutline, it.onPrimary) }
        val SingleThird = CoTokens.ThemeColor.SingleThird.let { CoThemeColor(it.primary, it.primaryText, it.primaryContainer, it.primaryDisabled, it.focus, it.focusOutline, it.onPrimary) }
        val SingleFourth = CoTokens.ThemeColor.SingleFourth.let { CoThemeColor(it.primary, it.primaryText, it.primaryContainer, it.primaryDisabled, it.focus, it.focusOutline, it.onPrimary) }
        val SingleFifth = CoTokens.ThemeColor.SingleFifth.let { CoThemeColor(it.primary, it.primaryText, it.primaryContainer, it.primaryDisabled, it.focus, it.focusOutline, it.onPrimary) }
        val SingleSixth = CoTokens.ThemeColor.SingleSixth.let { CoThemeColor(it.primary, it.primaryText, it.primaryContainer, it.primaryDisabled, it.focus, it.focusOutline, it.onPrimary) }
        val SingleSeventh = CoTokens.ThemeColor.SingleSeventh.let { CoThemeColor(it.primary, it.primaryText, it.primaryContainer, it.primaryDisabled, it.focus, it.focusOutline, it.onPrimary) }
        val SingleEighth = CoTokens.ThemeColor.SingleEighth.let { CoThemeColor(it.primary, it.primaryText, it.primaryContainer, it.primaryDisabled, it.focus, it.focusOutline, it.onPrimary) }
        val SingleNinth = CoTokens.ThemeColor.SingleNinth.let { CoThemeColor(it.primary, it.primaryText, it.primaryContainer, it.primaryDisabled, it.focus, it.focusOutline, it.onPrimary) }
        val SingleTenth = CoTokens.ThemeColor.SingleTenth.let { CoThemeColor(it.primary, it.primaryText, it.primaryContainer, it.primaryDisabled, it.focus, it.focusOutline, it.onPrimary) }

        val Singles: List<CoThemeColor> = listOf(SingleFirst, SingleSecond, SingleThird, SingleFourth, SingleFifth, SingleSixth, SingleSeventh, SingleEighth, SingleNinth, SingleTenth)
    }
}

val LocalCoThemeColor = staticCompositionLocalOf { CoThemeColor.Blue }
internal val LocalEnhancedReadability = staticCompositionLocalOf { false }

/** 当前应用的主题色。 */
val coThemeColor: CoThemeColor
    @Composable @ReadOnlyComposable get() = LocalCoThemeColor.current

/**
 * 点按空白处（没有任何控件接住这次点按）时清除焦点，输入框随之失焦、键盘收起（DESIGN §11.6）。
 * 拖动、滚动不算点按；点到按钮、列表行、另一个输入框时由它们自己处理。[CoTheme] 已在根部加上；
 * 对话框、面板这类独立窗口在自己的内容上加（库里的 [CoAlertDialog]、[CoBottomSheet] 已加）。
 * [consume] 为 true 时同时吃掉这次点按（弹层卡片用：不让点击穿到外层的"点外部关闭"）。
 */
fun Modifier.coClearFocusOnTap(consume: Boolean = false): Modifier = composed {
    val focus = LocalFocusManager.current
    pointerInput(consume) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
            val slop = viewConfiguration.touchSlop
            while (true) {
                val ev = awaitPointerEvent(PointerEventPass.Final)
                val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                if ((ch.position - down.position).getDistance() > slop) return@awaitEachGesture
                if (!ch.pressed) {
                    if (!ch.isConsumed) {
                        focus.clearFocus()
                        if (consume) ch.consume()
                    }
                    return@awaitEachGesture
                }
            }
        }
    }
}

/**
 * 应用根部包一层。深色时背景用 #000000（Theme.COUI.Dark 的做法），不依赖系统 force dark；
 * 宿主 Activity 主题应设 android:forceDarkAllowed="false"，避免被系统二次压暗（spec 01 §7）。
 * 同时把所有滚动容器的越界效果换成 COUI 位移回弹（拉伸越界会让系统材质退化）。
 * 键盘（DESIGN §11.6）：把所在 Activity 窗口设成 adjustResize。配合 edge-to-edge，窗口不再被系统整体上推（adjustPan），
 * 键盘高度只通过 `WindowInsets.ime` 逐帧分发，由 imePadding 和库里的弹层、聊天输入栏让出，动画跟随系统键盘；
 * 不这样设时系统默认上推整窗，页面再让一次就会"多出一个键盘区域"（2026-11-17 聊天演示）。点空白处失焦收键盘见 [coClearFocusOnTap]。
 * [themeColor] 是应用的主题色，可以是 COUI 现成的主题，也可以自己构造；怎么用见全局 DESIGN.md 第 4 章（每屏只点一处）。
 */
@Composable
fun CoTheme(dark: Boolean = isSystemInDarkTheme(), themeColor: CoThemeColor = CoThemeColor.Blue, content: @Composable () -> Unit) {
    CoTheme(dark, themeColor, enhancedReadability = false, content = content)
}

/** [enhancedReadability] 同时启用内置主题对比度修正、较大输入提示和键盘焦点环。 */
@Composable
fun CoTheme(dark: Boolean = isSystemInDarkTheme(), themeColor: CoThemeColor = CoThemeColor.Blue, enhancedReadability: Boolean, content: @Composable () -> Unit) {
    val activity = LocalContext.current.findActivity()
    val view = LocalView.current
    // 窗口挂上并完成首次布局之后再设：首次组合时窗口还没加到 WindowManager，那时设的值会被首次布局按"未指定"重新推断成 adjustPan
    //（2026-11-17 PJZ110：首帧设成 0x110 后系统里仍是 adjust=pan；清单里声明 adjustResize 则生效）
    DisposableEffect(activity, view) {
        val apply = Runnable {
            activity?.window?.let { w ->
                val mode = w.attributes.softInputMode
                val resize = (mode and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST.inv()) or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                if (mode != resize) w.setSoftInputMode(resize)
            }
        }
        view.post(apply)
        onDispose { view.removeCallbacks(apply) }
    }
    CompositionLocalProvider(
        LocalCoDark provides dark,
        LocalEnhancedReadability provides enhancedReadability,
        LocalCoThemeColor provides if (enhancedReadability) themeColor.readable() else themeColor,
        LocalOverscrollFactory provides CoOverscrollFactory,
    ) {
        // 不改变布局：最小约束原样传给内容，尺寸等于内容
        Box(Modifier.coClearFocusOnTap(), propagateMinConstraints = true) { content() }
    }
}

/** 按 COUI 字体档位绘制文字。颜色默认 label1。字体族留空走系统字体（ColorOS 上即 OPPO Sans）。 */
@Composable
fun CoText(
    text: String,
    modifier: Modifier = Modifier,
    style: CoTypeStyle = CoTokens.Type.bodyL,
    color: Color = CoTokens.Color.label1.current,
    maxLines: Int = Int.MAX_VALUE,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.toTextStyle().copy(color = color),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
