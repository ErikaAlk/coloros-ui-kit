package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.tokens.CoTokens

private val A = CoTokens.Adaptive

/** 侧边窗格（spec 03 §9）。中屏覆盖内容，大屏推开内容；[content] 收到工具栏起始预留宽度。
 * [toggle] 由应用提供带语义的按钮，参数为当前开合状态与切换回调。紧凑窗口只呈现内容。
 */
@Composable
fun CoSidePane(
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    pane: @Composable () -> Unit,
    content: @Composable (toolbarStartInset: Dp) -> Unit,
    modifier: Modifier = Modifier,
    overlay: Boolean? = null,
    toggle: (@Composable (open: Boolean, onToggle: () -> Unit) -> Unit)? = null,
) {
    val progress = remember { Animatable(if (open) 1f else 0f) }
    LaunchedEffect(open) { progress.animateTo(if (open) 1f else 0f, tween(A.sidePaneDuration, easing = A.sidePaneEase.easing)) }
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        if (maxWidth < A.breakpoint || maxHeight < A.sidePaneMediumHeight) {
            content(A.sidePaneContentInset * 0f)
            return@BoxWithConstraints
        }
        val covering = overlay ?: (maxHeight < A.sidePaneExpandedHeight)
        val p = progress.value
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val mask = CoTokens.Color.scrim.current
        Box(Modifier.fillMaxSize().padding(start = if (covering) A.sidePaneWidth * 0f else A.sidePaneWidth * p)) {
            content(if (toggle == null) A.sidePaneContentInset * 0f else A.sidePaneContentInset * (1f - p))
            if (covering && p > 0f) Box(
                Modifier.fillMaxSize().background(mask.copy(alpha = mask.alpha * p))
                    .semantics { contentDescription = "关闭侧边窗格" }
                    .clickable(remember { MutableInteractionSource() }, indication = null, onClick = { onOpenChange(false) }),
            )
        }
        if (p > 0f) Box(
            Modifier.align(Alignment.CenterStart).width(A.sidePaneWidth).fillMaxHeight()
                .graphicsLayer { translationX = (if (rtl) 1f else -1f) * A.sidePaneWidth.toPx() * (1f - p) },
        ) { pane() }
        if (toggle != null) Box(
            Modifier.align(Alignment.TopStart).padding(start = A.sidePaneButtonStart, top = A.sidePaneButtonTop).size(A.sidePaneButtonSize),
        ) { toggle(open) { onOpenChange(!open) } }
    }
}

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
            .clickable(remember { MutableInteractionSource() }, indication = coFocusIndication(shape), enabled = item.enabled, role = Role.Tab, onClick = onClick)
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

/**
 * 一级导航侧栏（spec 13 §1，排布同网页 Sidebar）：展开与宽屏窗口把一级导航放在左侧，宽 224dp。项高按触控密度取 48dp、圆角 12dp，
 * 24dp 图标加 16 号名称；选中项 fill8 底、实心图标、主题色图标和文字。[header] 放在项上方（如应用名）。
 * 右侧像竖栏一样画 0.33dp 分割线，避开状态栏与导航条，项多时在栏内滚动。
 */
@Composable
fun CoNavigationSidebar(
    items: List<CoNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable ColumnScope.() -> Unit)? = null,
) = NavigationSidebar(items, selectedIndex, onSelect, modifier, header, collapsed = false, onToggle = null)

@Composable
private fun NavigationSidebar(
    items: List<CoNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier,
    header: (@Composable ColumnScope.() -> Unit)?,
    collapsed: Boolean,
    onToggle: (() -> Unit)?,
) {
    val divider = CoTokens.Color.divider.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val horizontal = if (collapsed) (A.railWidth - A.railItem) / 2 else A.sidebarPaddingH
    Column(
        modifier.width(if (collapsed) A.railWidth else A.sidePaneWidth).fillMaxHeight()
            .drawBehind {
                val x = if (rtl) 0.5f else size.width - 0.5f
                drawLine(divider, Offset(x, 0f), Offset(x, size.height), A.divider.toPx().coerceAtLeast(1f))
            }
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Start))
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            .padding(horizontal = horizontal, vertical = A.sidebarPaddingV),
        verticalArrangement = Arrangement.spacedBy(A.sidebarItemGap),
    ) {
        if (onToggle != null) {
            Box(Modifier.padding(start = A.sidebarPaddingH - horizontal)) {
                SidebarToggle(collapsed, onToggle)
            }
        }
        if (!collapsed && header != null) {
            Column(Modifier.padding(start = A.sidebarItemPaddingH, end = A.sidebarItemPaddingH, bottom = A.sidebarHeaderBottom), content = header)
        }
        items.forEachIndexed { i, item ->
            val select: () -> Unit = { if (item.enabled) onSelect(i) }
            if (collapsed) RailItem(item, i == selectedIndex, select)
            else SidebarItem(item, i == selectedIndex, select)
        }
    }
}

@Composable
private fun SidebarToggle(collapsed: Boolean, onClick: () -> Unit) {
    val label = if (collapsed) "展开侧栏" else "折叠侧栏"
    val tint = CoTokens.Color.label1.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val shape = RoundedCornerShape(A.sidebarItemRadius)
    Box(
        Modifier.size(A.sidebarItem)
            .clickable(remember { MutableInteractionSource() }, indication = coFocusIndication(shape), role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(A.railIcon).graphicsLayer { scaleX = if (rtl) -1f else 1f }) {
            val u = size.width / 24f
            drawRoundRect(tint, Offset(3f, 5f) * u, Size(18f, 14f) * u, CornerRadius(2f * u), style = Stroke(1.6f * u))
            drawLine(tint, Offset(9f, 5f) * u, Offset(9f, 19f) * u, 1.6f * u)
            val tip = if (collapsed) 17f else 13f
            val tail = if (collapsed) 13f else 17f
            drawLine(tint, Offset(tail, 9f) * u, Offset(tip, 12f) * u, 1.6f * u, StrokeCap.Round)
            drawLine(tint, Offset(tip, 12f) * u, Offset(tail, 15f) * u, 1.6f * u, StrokeCap.Round)
        }
    }
}

@Composable
private fun SidebarItem(item: CoNavItem, selected: Boolean, onClick: () -> Unit) {
    val c = CoTokens.Color
    val N = CoTokens.FloatingNavBar
    val sel = remember { Animatable(if (selected) 1f else 0f) }
    LaunchedEffect(selected) { sel.animateTo(if (selected) 1f else 0f, tween(if (selected) N.iconFadeIn else N.iconFadeOut)) }
    val tint = when { !item.enabled -> c.label3.current; selected -> coThemeColor.primaryText.current; else -> c.label1.current }
    val shape = RoundedCornerShape(A.sidebarItemRadius)
    Row(
        Modifier.fillMaxWidth().height(A.sidebarItem)
            .background(c.fill8.current.copy(alpha = c.fill8.current.alpha * sel.value), shape)
            .clickable(remember { MutableInteractionSource() }, indication = coFocusIndication(shape), enabled = item.enabled, role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = A.sidebarItemPaddingH),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(A.railIcon)) {
            Box(Modifier.alpha(1f - sel.value)) { item.icon(false, tint) }
            Box(Modifier.alpha(sel.value)) { item.icon(true, tint) }
        }
        Spacer(Modifier.width(A.sidebarIconGap))
        BasicText(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis, style = CoTokens.List.title.toTextStyle().copy(color = tint))
    }
}

/**
 * 按窗口宽度放一级导航（spec 13 §1，与网页 AppShell 的触控布局相同）：紧凑窗口用 [compactBar]（默认悬浮底栏，浮在内容上），
 * 中等窗口用 72dp 竖栏（[CoNavigationRail]），展开与宽屏用 224dp 侧栏（[CoNavigationSidebar]），竖栏和侧栏把内容推到右侧。
 * 侧栏可手动折叠为竖栏。切换分级或折叠时 [content] 留在原处，滚动位置、输入和选中状态不丢。[content] 收到窗口宽度，用来算页边距与按钮宽度（[coButtonWidth]）。
 */
@Composable
fun CoAdaptiveNavigation(
    items: List<CoNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable ColumnScope.() -> Unit)? = null,
    compactBar: @Composable BoxScope.() -> Unit = { CoFloatingNavigationBar(items, selectedIndex, onSelect, Modifier.align(Alignment.BottomCenter)) },
    content: @Composable BoxScope.(windowWidth: Dp) -> Unit,
) {
    var sidebarCollapsed by rememberSaveable { mutableStateOf(false) }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val width = maxWidth
        val windowClass = coWindowClass(width)
        Row(Modifier.fillMaxSize()) {
            when (windowClass) {
                CoWindowClass.Compact -> Unit
                CoWindowClass.Medium -> CoNavigationRail(items, selectedIndex, onSelect, header = header)
                else -> NavigationSidebar(
                    items, selectedIndex, onSelect, Modifier, header, sidebarCollapsed,
                    onToggle = { sidebarCollapsed = !sidebarCollapsed },
                )
            }
            Box(Modifier.weight(1f).fillMaxHeight()) {
                content(width)
                if (windowClass == CoWindowClass.Compact) compactBar()
            }
        }
    }
}
