package click.erikaalk.coloroskit.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlin.math.roundToInt

private val E = CoTokens.EmptyState

/**
 * 空状态（COUIEmptyStateView，spec 06 §5）：动画区 + 标题 + 可选副标题 + 可选文字按钮，水平居中。
 * 标题写“无 X”“暂无 X”；副标题只在首次使用、有规则、缺前提三种情况写（DESIGN §11.3）；有明确修复动作才给 [actionText]。
 * 容器高度确定时，内容上方留 (容器高 − 内容高) × 0.45；放进滚动列表（高度不定）时上下各留 48dp〔推〕。
 * [image] 是应用自己的插画或动画（库不带资产），容器矮于 200dp 时不画。
 */
@Composable
fun CoEmptyState(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    image: (@Composable () -> Unit)? = null,
) {
    val c = CoTokens.Color
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val bounded = constraints.hasBoundedHeight
        val showImage = image != null && (!bounded || maxHeight >= E.imageMinContainer)
        val content = @Composable {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (showImage) Box(Modifier.size(E.imageWidth, E.imageHeight), contentAlignment = Alignment.Center) { image() }
                BasicText(
                    title, Modifier.widthIn(max = E.titleMaxWidth), maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = E.title.toTextStyle().copy(color = c.label1.current, textAlign = TextAlign.Center),
                )
                subtitle?.let {
                    BasicText(
                        it, Modifier.widthIn(max = E.titleMaxWidth).padding(top = E.subtitleTop), maxLines = 3, overflow = TextOverflow.Ellipsis,
                        style = E.subtitle.toTextStyle().copy(color = c.label2.current, textAlign = TextAlign.Center),
                    )
                }
                if (actionText != null && onAction != null) {
                    BasicText(
                        actionText,
                        Modifier.padding(top = E.actionTop)
                            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onAction)
                            .semantics { role = Role.Button },
                        style = E.action.toTextStyle().copy(color = coThemeColor.primaryText.current),
                    )
                }
            }
        }
        if (!bounded) {
            Box(Modifier.fillMaxWidth().padding(vertical = E.unboundedPaddingV), contentAlignment = Alignment.TopCenter) { content() }
        } else {
            Layout(content, Modifier.fillMaxSize()) { m, cs ->
                val p = m.first().measure(cs.copy(minWidth = 0, minHeight = 0))
                layout(cs.maxWidth, cs.maxHeight) {
                    p.place((cs.maxWidth - p.width) / 2, ((cs.maxHeight - p.height) * E.topRatio).roundToInt().coerceAtLeast(0))
                }
            }
        }
    }
}
