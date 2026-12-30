package click.erikaalk.coloroskit.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.onSizeChanged
import click.erikaalk.coloroskit.bridge.SmoothPath
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.material.CoCircleShape
import click.erikaalk.coloroskit.material.CoPressMask
import click.erikaalk.coloroskit.material.CoSmoothShape
import click.erikaalk.coloroskit.tokens.CoFullLineHeight
import click.erikaalk.coloroskit.tokens.CoTokens

private val L = CoTokens.List

/** 行在卡片分组里的位置（COUICardListHelper）：决定圆角、额外 2dp 内边距和分割线。 */
enum class CoCardPosition { Head, Middle, Tail, Full }

/** 行尾部件。 */
sealed interface CoTrailing {
    data object None : CoTrailing
    data object Arrow : CoTrailing
    /** 跳转行：右侧文字（摘要字号、最多 2 行）+ 右箭头（COUIJumpPreference）。 */
    data class Status(val text: String, val arrow: Boolean = true) : CoTrailing
    /** 点开弹出菜单的行：右侧当前值 + 上下箭头（COUIMenuPreference）。 */
    data class Menu(val text: String) : CoTrailing
    data class Switch(val checked: Boolean, val onCheckedChange: (Boolean) -> Unit) : CoTrailing
    /** 多选列表的行尾复选框（COUI 的 Checkable 行）：整行是一个可勾选节点，复选框本身不单独接点击、不进无障碍树。 */
    data class CheckBox(val checked: Boolean, val onCheckedChange: (Boolean) -> Unit) : CoTrailing
    /** 库里没有的行尾内容（金额、账户头像这类数据），与标题之间隔 statusGap；[arrow] 为 true 时后面跟右箭头（跳转行）。 */
    data class Custom(val arrow: Boolean = false, val content: @Composable () -> Unit) : CoTrailing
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
 * [cardModifier] 作用在卡片本身（不含左右 16dp 外边距），共享元素转场这类要贴合卡片边界的修饰符放这里。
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
    cardModifier: Modifier = Modifier,
) {
    val c = CoTokens.Color
    val interaction = remember { MutableInteractionSource() }
    val ring = coFocusIndication(RoundedCornerShape(L.cardRadiusNoSmooth))
    var leadW by remember { mutableFloatStateOf(0f) }
    val sw = trailing as? CoTrailing.Switch
    val cb = trailing as? CoTrailing.CheckBox
    val action = when {
        sw != null -> Modifier.toggleable(sw.checked, interaction, indication = ring,enabled = enabled, role = Role.Switch, onValueChange = sw.onCheckedChange)
        cb != null -> Modifier.toggleable(cb.checked, interaction, indication = ring,enabled = enabled, role = Role.Checkbox, onValueChange = cb.onCheckedChange)
        onClick != null -> Modifier.clickable(interaction, indication = ring,enabled = enabled, onClick = onClick)
        else -> Modifier
    }

    // 分割线起点对齐标题左缘（跳过图标）
    CardRowFrame(
        position, modifier, cardModifier, action, interaction.takeIf { onClick != null || sw != null || cb != null },
        dividerStart = { L.paddingH.toPx() + if (leading != null) leadW + L.iconGap.toPx() else 0f },
    ) {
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
                BasicText(title, style = L.title.toTextStyle().copy(color = titleColor))
                summary?.let { BasicText(it, style = L.summary.toTextStyle().copy(color = c.label2.current)) }
            }
            Trailing(trailing, enabled)
        }
    }
}

/**
 * 卡片分组里的一格，内容由调用方给（[CoListItem] 的三层结构放不下的行，比如带金额的流水）。
 * 卡片底色、按位置的圆角、按压蒙层和分割线与 [CoListItem] 是同一份；内容区左右 16dp、上下 10dp、最小高 48dp。
 * [dividerStart] 是分割线起点离卡片左缘的距离：有前置图标时传 16 + 图标宽 + 16，让线对齐文字。
 * [onLongClick] 是长按（进多选这类），长按时振动一下；按压蒙层和点按是同一份。
 * [trailing] 同 [CoListItem]：开关、复选框时整行是一个可切换节点（多选列表用 [CoTrailing.CheckBox]），这时不接点按和长按。
 * [cardModifier] 同 [CoListItem]，作用在卡片本身。
 */
@Composable
fun CoCardRow(
    position: CoCardPosition,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    dividerStart: Dp = L.paddingH,
    trailing: CoTrailing = CoTrailing.None,
    cardModifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val ring = coFocusIndication(RoundedCornerShape(L.cardRadiusNoSmooth))
    val sw = trailing as? CoTrailing.Switch
    val cb = trailing as? CoTrailing.CheckBox
    val action = when {
        sw != null -> Modifier.toggleable(sw.checked, interaction, indication = ring,enabled = enabled, role = Role.Switch, onValueChange = sw.onCheckedChange)
        cb != null -> Modifier.toggleable(cb.checked, interaction, indication = ring,enabled = enabled, role = Role.Checkbox, onValueChange = cb.onCheckedChange)
        onClick != null || onLongClick != null -> Modifier.combinedClickable(interaction, indication = ring,enabled = enabled, role = Role.Button,
            onLongClick = onLongClick, onClick = onClick ?: {})
        else -> Modifier
    }
    CardRowFrame(position, modifier, cardModifier, action, interaction.takeIf { action != Modifier }, dividerStart = { dividerStart.toPx() }) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = L.itemMinHeight).padding(horizontal = L.paddingH, vertical = L.paddingV),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
            Trailing(trailing, enabled)
        }
    }
}

/** 卡片行的外框（COUICardListSelectedItemLayout）：左右缩进 16dp 画卡片，首尾多 2dp 内边距，按压只叠蒙层、不缩放。 */
@Composable
private fun CardRowFrame(
    position: CoCardPosition,
    modifier: Modifier,
    cardModifier: Modifier,
    action: Modifier,
    interaction: MutableInteractionSource?,
    dividerStart: DrawScope.() -> Float,
    content: @Composable BoxScope.() -> Unit,
) {
    val c = CoTokens.Color
    val divider = c.divider.current
    val drawDivider = position == CoCardPosition.Head || position == CoCardPosition.Middle
    Box(modifier.fillMaxWidth().padding(horizontal = L.cardMarginH)) {
        Box(
            cardModifier.fillMaxWidth()
                .coCardProbe(position)
                .clip(cardShape(position))
                .background(c.card.current)
                .then(action)
                .drawBehind {
                    if (!drawDivider) return@drawBehind
                    // 终点距卡片右缘 16dp；0.33dp 在 density 4 下取整为 1px
                    val y = size.height - 1f
                    drawLine(divider, Offset(dividerStart(), y), Offset(size.width - L.paddingH.toPx(), y), strokeWidth = 1f)
                },
        ) {
            // 蒙层铺满整张卡片（含首尾 2dp 内边距），内边距只加给内容
            if (interaction != null) CoPressMask(interaction, RectangleShape, L.pressMask, L.pressMaskMinProgress, Modifier.matchParentSize())
            Box(
                Modifier.padding(
                    top = if (position == CoCardPosition.Head || position == CoCardPosition.Full) L.edgePadding else 0.dp,
                    bottom = if (position == CoCardPosition.Tail || position == CoCardPosition.Full) L.edgePadding else 0.dp,
                ),
                content = content,
            )
        }
    }
}

/**
 * 独立的一张卡片（COUICardView 的外观）：卡片底色、与卡片列表同一档平滑圆角、左右 16dp 外边距，不加阴影。
 * 放图表、摘要这类不是列表行的内容；列表行用 [CoListItem] / [CoCardRow]。
 */
@Composable
fun CoCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(L.paddingH),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = L.cardMarginH)
            .coCardProbe(CoCardPosition.Full)
            .clip(cardShape(CoCardPosition.Full))
            .background(CoTokens.Color.card.current)
            .padding(contentPadding),
        content = content,
    )
}

@Composable
private fun Trailing(t: CoTrailing, enabled: Boolean) {
    val c = CoTokens.Color
    when (t) {
        CoTrailing.None -> {}
        CoTrailing.Arrow -> { Spacer(Modifier.width(L.arrowGap)); Arrow() }
        is CoTrailing.Status -> {
            Assignment(t.text)
            if (t.arrow) { Spacer(Modifier.width(L.arrowGap)); Arrow() }
        }
        is CoTrailing.Menu -> {
            Assignment(t.text)
            Spacer(Modifier.width(L.arrowGap))
            MenuArrow()
        }
        is CoTrailing.Switch -> {
            Spacer(Modifier.width(L.switchGap))
            // 整行是可切换节点，开关本身不可点、不进无障碍树（COUI 的 Checkable 行转发）
            Box(Modifier.clearAndSetSemantics {}) { CoSwitch(t.checked, onCheckedChange = null, enabled = enabled) }
        }
        is CoTrailing.CheckBox -> {
            Spacer(Modifier.width(L.switchGap))
            Box(Modifier.clearAndSetSemantics {}) { CoCheckBox(t.checked, onCheckedChange = null, enabled = enabled) }
        }
        is CoTrailing.Custom -> {
            Spacer(Modifier.width(L.statusGap))
            t.content()
            if (t.arrow) { Spacer(Modifier.width(L.arrowGap)); Arrow() }
        }
    }
}

/** 右侧文字（COUI 的 assignment）：摘要字号、次级色、最多 2 行、右对齐。 */
@Composable
private fun Assignment(text: String) {
    Spacer(Modifier.width(L.statusGap))
    BasicText(
        text, Modifier.widthIn(max = L.statusMaxWidth), maxLines = 2, overflow = TextOverflow.Ellipsis,
        style = L.summary.toTextStyle().copy(color = CoTokens.Color.label2.current, textAlign = TextAlign.End),
    )
}

/** 按 COUI 矢量图的视口坐标画折线（描边 1.4dp、圆头、LabelTertiary）。 */
@Composable
private fun VectorLines(width: Dp, vararg paths: Path.() -> Unit) {
    val color = CoTokens.Color.label3.current
    Canvas(Modifier.size(width, L.arrowHeight)) {
        val k = size.height / 24f
        scale(k, k, pivot = Offset.Zero) {
            paths.forEach { drawPath(Path().apply(it), color, style = Stroke(L.arrowStroke.toPx() / k, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        }
    }
}

/** 右箭头 coui_btn_next：12×24 视口。 */
@Composable
private fun Arrow() = VectorLines(L.arrowWidth, {
    moveTo(5f, 6f); lineTo(10.646f, 11.646f); cubicTo(10.842f, 11.842f, 10.842f, 12.158f, 10.646f, 12.354f); lineTo(5f, 18f)
})

/** 上下箭头 coui_pop_up_next：14×24 视口。 */
@Composable
private fun MenuArrow() = VectorLines(L.menuArrowWidth, {
    moveTo(4.199f, 10f); lineTo(8.328f, 5.413f); cubicTo(8.526f, 5.192f, 8.872f, 5.192f, 9.071f, 5.413f); lineTo(13.199f, 10f)
}, {
    moveTo(13.199f, 14f); lineTo(9.071f, 18.587f); cubicTo(8.872f, 18.808f, 8.526f, 18.808f, 8.328f, 18.587f); lineTo(4.199f, 14f)
})

/** 分组标题（COUIPreferenceCategory 默认 small 档）：12sp medium 次级色，左缩进 32dp 与行内文字对齐。 */
@Composable
fun CoCategoryTitle(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text,
        modifier.fillMaxWidth().padding(start = L.categoryIndent, end = L.categoryIndent, top = L.groupTop + L.categoryMarginV, bottom = L.categoryMarginV),
        style = TextStyle(fontSize = L.categorySize, lineHeight = L.categoryLineHeight, lineHeightStyle = CoFullLineHeight, fontWeight = FontWeight(L.categoryWeight), color = CoTokens.Color.label2.current),
    )
}

/**
 * 可收起的分组标题：点标题收起或展开下面的行，收起时标题后显示 [count]。文字位置与 [CoCategoryTitle] 相同，整行高 48dp。
 * [action] 是标题右侧的图标按钮，图标右缘与行内文字的右缘对齐。
 */
@Composable
fun CoFoldingCategoryTitle(
    text: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    count: Int? = null,
    action: CoBarAction? = null,
) {
    val c = CoTokens.Color
    val style = TextStyle(fontSize = L.categorySize, lineHeight = L.categoryLineHeight, lineHeightStyle = CoFullLineHeight, fontWeight = FontWeight(L.categoryWeight), color = c.label2.current)
    val interaction = remember { MutableInteractionSource() }
    // 蒙层比文字左右各宽 8dp，文字仍从 32dp 处开始
    val outset = L.categoryMarginV
    Row(modifier.fillMaxWidth().heightIn(min = L.itemMinHeight).padding(start = L.categoryIndent - outset), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.weight(1f).heightIn(min = L.itemMinHeight)
                .clickable(interaction, indication = coFocusIndication(CoCapsuleShape), role = Role.Button) { onExpandedChange(!expanded) }
                .semantics { heading(); stateDescription = coExpandState(expanded) }
                .padding(top = L.groupTop),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box {
                CoPressMask(interaction, CoCapsuleShape, L.pressMask, L.pressMaskMinProgress, Modifier.matchParentSize())
                Row(Modifier.padding(horizontal = outset, vertical = L.categoryMarginV), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(text, Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis, style = style)
                    if (!expanded && count != null) BasicText("$count", Modifier.padding(start = L.arrowGap), maxLines = 1, style = style)
                    CoExpandArrow(expanded, Modifier.padding(start = L.arrowGap).size(L.categoryLineHeight.value.dp))
                }
            }
        }
        if (action != null) {
            val press = remember { MutableInteractionSource() }
            val icon = CoTokens.TopBar.iconSize
            Box(
                Modifier.padding(end = L.categoryIndent - (L.itemMinHeight - icon) / 2).size(L.itemMinHeight)
                    .clickable(press, indication = coFocusIndication(CoCircleShape), enabled = action.enabled, role = Role.Button, onClick = action.onClick)
                    .semantics { contentDescription = action.contentDescription }
                    .padding(top = L.groupTop),
                contentAlignment = Alignment.Center,
            ) {
                CoPressMask(press, CoCircleShape, L.pressMask, L.pressMaskMinProgress, Modifier.size(L.itemMinHeight - L.groupTop))
                action.icon?.invoke(if (action.enabled) c.label2.current else c.label3.current)
            }
        }
    }
}

/** 收集行、自动算首中尾位置的卡片分组（适合设置页这类非懒加载列表）。 */
class CoCardGroupScope internal constructor() {
    internal class Row(val key: Any?, val content: @Composable (CoCardPosition) -> Unit)

    internal val rows = mutableListOf<Row>()

    fun item(
        title: String,
        summary: String? = null,
        leading: (@Composable () -> Unit)? = null,
        trailing: CoTrailing = CoTrailing.None,
        enabled: Boolean = true,
        onClick: (() -> Unit)? = null,
    ) {
        rows += Row(null) { p -> CoListItem(title, p, summary = summary, leading = leading, trailing = trailing, enabled = enabled, onClick = onClick) }
    }

    /**
     * 在几个值里选一个的行：行尾是当前值加上下箭头。2～6 个短选项弹出菜单，更多或带说明时用单选对话框，选完立即回调。
     */
    fun choice(
        title: String,
        choices: List<CoChoice>,
        selected: Int,
        onSelect: (Int) -> Unit,
        summary: String? = null,
        placeholder: String = "未选择",
        enabled: Boolean = true,
    ) {
        rows += Row(null) { p ->
            var open by remember { mutableStateOf(false) }
            val short = choices.size <= L.menuMaxChoices && choices.none { it.summary != null }
            Box {
                CoListItem(title, p, summary = summary, enabled = enabled, onClick = { open = true },
                    trailing = CoTrailing.Menu(choices.getOrNull(selected)?.title ?: placeholder))
                if (short) Box(Modifier.matchParentSize().padding(horizontal = L.cardMarginH + L.paddingH)) {
                    CoPopupMenu(open, { open = false }, choices.mapIndexed { i, c -> CoMenuItem(c.title, checked = i == selected, enabled = c.enabled) { onSelect(i) } })
                }
            }
            if (open && !short) CoChoiceDialog({ open = false }, choices, setOf(selected), { onSelect(it.first()) }, title = title)
        }
    }

    /**
     * 自定义内容的一行，见 [CoCardRow]。[swipe] 是左滑露出的操作，见 [CoSwipeActions]。
     * 行会增删时传 [key]（数据的编号），左滑和删除动画的状态跟着数据走，不会留给顶上来的下一行。
     */
    fun row(
        onClick: (() -> Unit)? = null,
        enabled: Boolean = true,
        dividerStart: Dp = L.paddingH,
        onLongClick: (() -> Unit)? = null,
        trailing: CoTrailing = CoTrailing.None,
        swipe: List<CoSwipeAction> = emptyList(),
        key: Any? = null,
        content: @Composable RowScope.() -> Unit,
    ) {
        rows += Row(key) { p ->
            val card = @Composable {
                CoCardRow(p, onClick = onClick, onLongClick = onLongClick, enabled = enabled, dividerStart = dividerStart, trailing = trailing, content = content)
            }
            if (swipe.isEmpty()) card() else CoSwipeActions(swipe, content = card)
        }
    }
}

@Composable
fun CoCardGroup(modifier: Modifier = Modifier, content: CoCardGroupScope.() -> Unit) {
    val rows = CoCardGroupScope().apply(content).rows
    Column(modifier.fillMaxWidth()) {
        rows.forEachIndexed { i, row ->
            key(row.key ?: i) {
                row.content(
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
}
