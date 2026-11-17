package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import click.erikaalk.coloroskit.tokens.CoTokens

private val A = CoTokens.Adaptive

/** 窗口宽 ≥ 600dp（COUI 的中 / 大屏，列表-详情开始双栏的宽度）。 */
fun coIsExpanded(width: Dp): Boolean = width >= A.breakpoint

/** 双栏时主栏宽：clamp(0.4 × 总宽, 280dp, 412dp)（COUIListDetailView）。 */
fun coListPaneWidth(total: Dp): Dp = (total * A.listRatio).coerceIn(A.listMin, A.listMax)

/**
 * 列表-详情（COUIListDetailView，spec 06 §1.4）：宽 ≥ 600dp 时左右双栏，主栏 clamp(0.4 × 总宽, 280, 412dp)，中间 0.33dp 分割线，
 * 详情栏填满剩余，没选中时显示 [placeholder]；紧凑窗口退化为单栏：[showDetail] 为 true 时只显示详情，否则只显示列表。
 * 单栏时详情页的进出转场与返回由应用的导航负责（用 CoPageTransitions），这里只决定显示哪一栏。
 * [list] / [detail] 收到 expanded 参数：双栏时详情页一般不显示返回键。
 */
@Composable
fun CoListDetail(
    showDetail: Boolean,
    list: @Composable (expanded: Boolean) -> Unit,
    detail: @Composable (expanded: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: @Composable () -> Unit = {},
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val total = maxWidth
        if (!coIsExpanded(total)) {
            if (showDetail) detail(false) else list(false)
            return@BoxWithConstraints
        }
        val divider = CoTokens.Color.divider.current
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.width(coListPaneWidth(total)).fillMaxHeight()) { list(true) }
            Box(
                Modifier.weight(1f).fillMaxHeight().drawBehind {
                    val x = if (layoutDirection == LayoutDirection.Rtl) size.width - 0.5f else 0.5f
                    drawLine(divider, Offset(x, 0f), Offset(x, size.height), A.divider.toPx().coerceAtLeast(1f))
                },
            ) { if (showDetail) detail(true) else placeholder() }
        }
    }
}

/**
 * 侧边导航栏（COUINavigationRailView，spec 03 §9）：中 / 大屏把一级导航从底栏移到左侧竖栏。宽 72dp，项 64dp 见方，图标 24dp、
 * 文字 10dp（不随系统字号）、文字顶距 2dp；项选中时底是 8dp 圆角的 fill8〔推〕，图标换实心（同悬浮底栏，不换品牌色）；右侧 0.33dp 分割线。
 * [header] 放在项上方（如新建按钮），竖直方向项从顶部排起，上 4dp、下 16dp。处理状态栏与导航条 inset。
 */
@Composable
fun CoNavigationRail(
    items: List<CoNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val c = CoTokens.Color
    val divider = c.divider.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Column(
        modifier.width(A.railWidth).fillMaxHeight()
            .drawBehind {
                val x = if (rtl) 0.5f else size.width - 0.5f
                drawLine(divider, Offset(x, 0f), Offset(x, size.height), A.divider.toPx().coerceAtLeast(1f))
            }
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start))
            .padding(top = A.railTop, bottom = A.railBottom),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(A.railItemGap),
    ) {
        header?.invoke(this)
        items.forEachIndexed { i, item -> RailItem(item, i == selectedIndex) { if (item.enabled) onSelect(i) } }
    }
}

@Composable
private fun RailItem(item: CoNavItem, selected: Boolean, onClick: () -> Unit) {
    val c = CoTokens.Color
    val N = CoTokens.FloatingNavBar
    val sel = remember { Animatable(if (selected) 1f else 0f) }
    LaunchedEffect(selected) { sel.animateTo(if (selected) 1f else 0f, tween(if (selected) N.iconFadeIn else N.iconFadeOut)) }
    val tint = if (item.enabled) c.label1.current else c.label3.current
    val label = when { !item.enabled -> c.label3.current; selected -> c.label1.current; else -> c.label1Variant.current }
    val shape = RoundedCornerShape(A.railItemRadius)
    Column(
        Modifier.size(A.railItem)
            .background(c.fill8.current.copy(alpha = c.fill8.current.alpha * sel.value), shape)
            .clickable(remember { MutableInteractionSource() }, indication = null, enabled = item.enabled, role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(A.railIcon)) {
            Box(Modifier.alpha(1f - sel.value)) { item.icon(false, tint) }
            Box(Modifier.alpha(sel.value)) { item.icon(true, tint) }
        }
        Spacer(Modifier.height(A.railTextTop))
        BasicText(
            item.label, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = TextStyle(fontSize = with(LocalDensity.current) { A.railText.toSp() }, fontWeight = FontWeight(N.titleWeight), color = label, textAlign = TextAlign.Center),
        )
    }
}
