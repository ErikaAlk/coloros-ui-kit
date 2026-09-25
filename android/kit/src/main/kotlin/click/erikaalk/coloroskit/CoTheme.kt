package click.erikaalk.coloroskit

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
import click.erikaalk.coloroskit.motion.CoOverscrollFactory
import click.erikaalk.coloroskit.tokens.CoTokens
import click.erikaalk.coloroskit.tokens.CoTypeStyle
import click.erikaalk.coloroskit.tokens.LocalCoDark
import click.erikaalk.coloroskit.tokens.Themed

/**
 * 应用主题色（spec 01 §1.3）：COUI 会被主题替换的那一族颜色。每个应用一个，默认蓝。
 * 组件的主题色一律从这里取（[coThemeColor]），不直接读 `CoTokens.Color.primary*`——那是蓝主题的值。
 * onPrimary 各主题都是白，仍取 `CoTokens.Color.onPrimary`。
 */
@Immutable
data class CoThemeColor(
    val primary: Themed<Color>,
    val primaryText: Themed<Color>,
    val primaryContainer: Themed<Color>,
    val primaryDisabled: Themed<Color>,
    val focus: Themed<Color>,
    val focusOutline: Themed<Color>,
) {
    companion object {
        val Blue = CoTokens.Color.let { CoThemeColor(it.primary, it.primaryText, it.primaryContainer, it.primaryDisabled, it.focus, it.focusOutline) }

        /** Theme.COUI.Orange：笔记、指南针、计算器、水平仪。 */
        val Orange = CoTokens.ThemeColor.Orange.let { CoThemeColor(it.primary, it.primaryText, it.primaryContainer, it.primaryDisabled, it.focus, it.focusOutline) }
    }
}

val LocalCoThemeColor = staticCompositionLocalOf { CoThemeColor.Blue }

/** 当前应用的主题色。 */
val coThemeColor: CoThemeColor
    @Composable @ReadOnlyComposable get() = LocalCoThemeColor.current

/**
 * 应用根部包一层。深色时背景用 #000000（Theme.COUI.Dark 的做法），不依赖系统 force dark；
 * 宿主 Activity 主题应设 android:forceDarkAllowed="false"，避免被系统二次压暗（spec 01 §7）。
 * 同时把所有滚动容器的越界效果换成 COUI 位移回弹（拉伸越界会让系统材质退化）。
 * [themeColor] 是应用的主题色，可以是 COUI 现成的主题，也可以自己构造；怎么用见全局 DESIGN.md 第 4 章（每屏只点一处）。
 */
@Composable
fun CoTheme(dark: Boolean = isSystemInDarkTheme(), themeColor: CoThemeColor = CoThemeColor.Blue, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalCoDark provides dark,
        LocalCoThemeColor provides themeColor,
        LocalOverscrollFactory provides CoOverscrollFactory,
        content = content,
    )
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
