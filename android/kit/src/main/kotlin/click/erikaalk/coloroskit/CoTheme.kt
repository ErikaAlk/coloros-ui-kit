package click.erikaalk.coloroskit

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import click.erikaalk.coloroskit.motion.CoOverscrollFactory
import click.erikaalk.coloroskit.tokens.CoTokens
import click.erikaalk.coloroskit.tokens.CoTypeStyle
import click.erikaalk.coloroskit.tokens.LocalCoDark

/**
 * 应用根部包一层。深色时背景用 #000000（Theme.COUI.Dark 的做法），不依赖系统 force dark；
 * 宿主 Activity 主题应设 android:forceDarkAllowed="false"，避免被系统二次压暗（spec 01 §7）。
 * 同时把所有滚动容器的越界效果换成 COUI 位移回弹（拉伸越界会让系统材质退化）。
 */
@Composable
fun CoTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalCoDark provides dark, LocalOverscrollFactory provides CoOverscrollFactory, content = content)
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
