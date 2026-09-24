package click.erikaalk.coloroskit.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.onSizeChanged
import click.erikaalk.coloroskit.bridge.SmoothPath
import click.erikaalk.coloroskit.material.CoPressMask
import click.erikaalk.coloroskit.material.CoSmoothShape
import click.erikaalk.coloroskit.tokens.CoTokens

private val L = CoTokens.List

/** 行在卡片分组里的位置（COUICardListHelper）：决定圆角、额外 2dp 内边距和分割线。 */
enum class CoCardPosition { Head, Middle, Tail, Full }

/** 行尾部件。 */
sealed interface CoTrailing {
    data object None : CoTrailing
    data object Arrow : CoTrailing
    data class Status(val text: String, val arrow: Boolean = true) : CoTrailing
    data class Switch(val checked: Boolean, val onCheckedChange: (Boolean) -> Unit) : CoTrailing
}

private fun cardShape(position: CoCardPosition): CoSmoothShape {
    val smooth = SmoothPath.available
    val r = if (smooth) L.cardRadius else L.cardRadiusNoSmooth
    return CoSmoothShape(r, L.cardWeight, top = position == CoCardPosition.Head || position == CoCardPosition.Full,
        bottom = position == CoCardPosition.Tail || position == CoCardPosition.Full)
}

/**
 * 卡片化列表的一行（COUIPreference / COUIBaseListItemView + COUICardListSelectedItemLayout）。
 * 行铺满宽度，卡片在内部左右缩进 16dp 绘制；按压只叠蒙层、不缩放。放进 LazyColumn 时自己传 [position]。
 */
@Composable
fun CoListItem(
    title: String,
    position: CoCardPosition,
    modifier: Modifier = Modifier,
    summary: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: CoTrailing = CoTrailing.None,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val c = CoTokens.Color
    val shape = cardShape(position)
    val interaction = remember { MutableInteractionSource() }
    var leadW by remember { mutableFloatStateOf(0f) }
    val divider = c.divider.current
    val drawDivider = position == CoCardPosition.Head || position == CoCardPosition.Middle
    val sw = trailing as? CoTrailing.Switch
    val action = when {
        sw != null -> Modifier.toggleable(sw.checked, interaction, indication = null, enabled = enabled, role = Role.Switch, onValueChange = sw.onCheckedChange)
        onClick != null -> Modifier.clickable(interaction, indication = null, enabled = enabled, onClick = onClick)
        else -> Modifier
    }

    Box(modifier.fillMaxWidth().padding(horizontal = L.cardMarginH)) {
        Box(
            Modifier.fillMaxWidth()
                .clip(shape)
                .background(c.card.current)
                .then(action)
                .drawBehind {
                    if (!drawDivider) return@drawBehind
                    // 起点对齐标题左缘（跳过图标），终点距卡片右缘 16dp；0.33dp 在 density 4 下取整为 1px
                    val start = L.paddingH.toPx() + if (leading != null) leadW + L.iconGap.toPx() else 0f
                    val y = size.height - 1f
                    drawLine(divider, Offset(start, y), Offset(size.width - L.paddingH.toPx(), y), strokeWidth = 1f)
                }
                .padding(
                    top = if (position == CoCardPosition.Head || position == CoCardPosition.Full) L.edgePadding else 0.dp,
                    bottom = if (position == CoCardPosition.Tail || position == CoCardPosition.Full) L.edgePadding else 0.dp,
                ),
        ) {
            if (onClick != null || sw != null) CoPressMask(interaction, androidx.compose.ui.graphics.RectangleShape, L.pressMask, L.pressMaskMinProgress, Modifier.matchParentSize())
            Row(
                Modifier.fillMaxWidth().heightIn(min = L.itemMinHeight).padding(horizontal = L.paddingH),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                leading?.let {
                    Box(Modifier.padding(vertical = L.iconPaddingV).onSizeChanged { s -> leadW = s.width.toFloat() }) { it() }
                    Spacer(Modifier.width(L.iconGap))
                }
                Column(
                    Modifier.weight(1f).padding(vertical = L.paddingV),
                    verticalArrangement = Arrangement.Center,
                ) {
                    val titleColor = if (enabled) c.label1.current else c.label3.current
                    BasicText(title, style = TextStyle(fontSize = L.title.size, lineHeight = L.title.lineHeight, fontWeight = FontWeight(L.title.weight), color = titleColor))
                    summary?.let {
                        BasicText(it, style = TextStyle(fontSize = L.summary.size, lineHeight = L.summary.lineHeight, color = c.label2.current))
                    }
                }
                Trailing(trailing, enabled)
            }
        }
    }
}

@Composable
private fun Trailing(t: CoTrailing, enabled: Boolean) {
    val c = CoTokens.Color
    when (t) {
        CoTrailing.None -> {}
        CoTrailing.Arrow -> { Spacer(Modifier.width(L.arrowGap)); Arrow() }
        is CoTrailing.Status -> {
            Spacer(Modifier.width(L.statusGap))
            // COUI 右侧状态文字用 dp，不随系统字号缩放
            BasicText(t.text, Modifier.widthIn(max = L.statusMaxWidth), maxLines = 1,
                style = TextStyle(fontSize = with(LocalDensity.current) { L.statusSize.toSp() }, color = c.label2.current))
            if (t.arrow) { Spacer(Modifier.width(L.arrowGap)); Arrow() }
        }
        is CoTrailing.Switch -> {
            Spacer(Modifier.width(L.switchGap))
            // 整行是可切换节点，开关本身不可点、不进无障碍树（COUI 的 Checkable 行转发）
            Box(Modifier.clearAndSetSemantics {}) { CoSwitch(t.checked, onCheckedChange = null, enabled = enabled) }
        }
    }
}

/** 右箭头：12×24dp 折线，描边 1.4dp、圆头，LabelTertiary。 */
@Composable
private fun Arrow() {
    val color = CoTokens.Color.label3.current
    Canvas(Modifier.size(L.arrowWidth, L.arrowHeight)) {
        val s = L.arrowStroke.toPx()
        val w = size.width
        val h = size.height
        drawLine(color, Offset(w * 0.3f, h * 0.33f), Offset(w * 0.72f, h * 0.5f), s, StrokeCap.Round)
        drawLine(color, Offset(w * 0.72f, h * 0.5f), Offset(w * 0.3f, h * 0.67f), s, StrokeCap.Round)
    }
}

/** 分组标题（COUIPreferenceCategory 默认 small 档）：12sp medium 次级色，左缩进 32dp 与行内文字对齐。 */
@Composable
fun CoCategoryTitle(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text,
        modifier.fillMaxWidth().padding(start = L.categoryIndent, end = L.categoryIndent, top = L.groupTop + L.categoryMarginV, bottom = L.categoryMarginV),
        style = TextStyle(fontSize = L.categorySize, lineHeight = L.categoryLineHeight, fontWeight = FontWeight(L.categoryWeight), color = CoTokens.Color.label2.current),
    )
}

/** 收集行、自动算首中尾位置的卡片分组（适合设置页这类非懒加载列表）。 */
class CoCardGroupScope internal constructor() {
    internal val rows = mutableListOf<@Composable (CoCardPosition) -> Unit>()

    fun item(
        title: String,
        summary: String? = null,
        leading: (@Composable () -> Unit)? = null,
        trailing: CoTrailing = CoTrailing.None,
        enabled: Boolean = true,
        onClick: (() -> Unit)? = null,
    ) {
        rows += { p -> CoListItem(title, p, summary = summary, leading = leading, trailing = trailing, enabled = enabled, onClick = onClick) }
    }
}

@Composable
fun CoCardGroup(modifier: Modifier = Modifier, content: CoCardGroupScope.() -> Unit) {
    val rows = CoCardGroupScope().apply(content).rows
    Column(modifier.fillMaxWidth()) {
        rows.forEachIndexed { i, row ->
            row(
                when {
                    rows.size == 1 -> CoCardPosition.Full
                    i == 0 -> CoCardPosition.Head
                    i == rows.lastIndex -> CoCardPosition.Tail
                    else -> CoCardPosition.Middle
                },
            )
        }
    }
}
