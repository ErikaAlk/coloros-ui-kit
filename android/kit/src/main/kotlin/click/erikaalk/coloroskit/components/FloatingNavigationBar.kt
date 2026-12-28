package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.material.CoCircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.bridge.SystemMaterial
import click.erikaalk.coloroskit.material.CoMaterialSurface
import click.erikaalk.coloroskit.material.SpotlightSpec
import click.erikaalk.coloroskit.material.coSpotlight
import click.erikaalk.coloroskit.motion.coTouchMotion
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlin.math.floor

private val N = CoTokens.FloatingNavBar

/** 悬浮导航和上下留白的总高度。页面另行处理系统导航栏 inset。 */
val CoFloatingNavigationBarHeight = N.barPaddingTop + N.height + N.toNavBar

/**
 * 全屏滚动页的末尾留白。传给列表的 contentPadding，或放在 verticalScroll 之后。
 * 键盘由页面的 imePadding 处理。固定按钮单独避开系统导航区。
 */
@Composable
fun coScrollBottomPadding(
    floatingNavigation: Boolean = false,
    spacing: Dp = CoTokens.List.listBottomPadding,
): Dp {
    val gestureArea = WindowInsets.navigationBars.exclude(WindowInsets.ime)
        .asPaddingValues().calculateBottomPadding()
    return gestureArea + spacing + if (floatingNavigation) CoFloatingNavigationBarHeight else 0.dp
}

/** 导航项。图标由应用提供：[selected] 为 true 时画实心图形，否则线框（COUI 选中态换图形、不换品牌色）。 */
class CoNavItem(
    val label: String,
    val enabled: Boolean = true,
    val icon: @Composable (selected: Boolean, tint: Color) -> Unit,
)

/**
 * 附属圆钮（相册样式，胶囊两侧）。COUI 不给它设无障碍描述，这里要求必填。
 * [primary] 为 true 时是这一页的主操作：外观换成悬浮按钮（主题色、同为 56dp），和胶囊排在同一行，不盖住列表内容。
 */
class CoAccessory(
    val contentDescription: String,
    val onClick: () -> Unit,
    val primary: Boolean = false,
    val icon: @Composable (tint: Color) -> Unit,
)

/**
 * ColorOS 17 底部悬浮导航栏（COUIBottomFloatingNavigationBar / AccessoryNavigationBar，spec 03 §1–2）。
 * 直接叠放在页面底部，组件处理系统导航栏 inset。胶囊和附属圆钮外保持透明。
 * 用 [CoFloatingNavigationBarHeight] 为列表末尾留出空间，页面底部不叠加渐变遮罩。
 */
@Composable
fun CoFloatingNavigationBar(
    items: List<CoNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    startAccessory: CoAccessory? = null,
    endAccessory: CoAccessory? = null,
    visible: Boolean = true,
    dispatchWhenAlreadySelected: Boolean = false,
) {
    val alpha by animateFloatAsState(if (visible) 1f else 0f, N.showAlpha.spec(), label = "navAlpha")
    val scale by animateFloatAsState(if (visible) 1f else N.hiddenScale, N.showScale.spec(), label = "navScale")
    // 隐藏只是透明加缩小：还留在组合里就还会接住点击，挡住下面的内容、悄悄切换选中项（2026-09-25 拾笺接入时发现）。
    // 淡出途中不再派发，淡完整个拿出组合，点击落到下面的页面
    val gone by remember(visible) { derivedStateOf { !visible && alpha == 0f } }
    if (gone) return
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = N.barPaddingH, end = N.barPaddingH, top = N.barPaddingTop, bottom = N.toNavBar)
            .graphicsLayer { this.alpha = alpha; scaleX = scale; scaleY = scale },
    ) {
        // 右侧圆钮出现、消失时胶囊平滑让位；消失的那一个留到淡出播完
        val endRoom by animateDpAsState(if (endAccessory != null) N.accessorySize + N.accessoryGap else 0.dp, N.showScale.spec(), label = "navRoom")
        var lastEnd by remember { mutableStateOf(endAccessory) }
        if (endAccessory != null) lastEnd = endAccessory
        val accessoryRoom = (if (startAccessory != null) N.accessorySize + N.accessoryGap else 0.dp) + endRoom.coerceAtLeast(0.dp)
        val itemWidth = itemWidth(maxWidth - accessoryRoom, items.size)
        val capsuleWidth = N.padding * 2 + itemWidth * items.size + N.itemSpacing * (items.size - 1)
        Box(Modifier.fillMaxWidth().height(N.height)) {
            // 默认整屏居中；居中会压到圆钮时向另一侧让开
            val overlap = (accessoryRoom - (this@BoxWithConstraints.maxWidth - capsuleWidth) / 2).coerceAtLeast(0.dp)
            val shift = when {
                startAccessory == null -> -overlap
                endAccessory == null -> overlap
                else -> 0.dp
            }
            startAccessory?.let { AccessoryButton(it, visible, Modifier.align(Alignment.CenterStart)) }
            lastEnd?.let { if (endAccessory != null || endRoom > 0.dp) AccessoryButton(it, visible && endAccessory != null, Modifier.align(Alignment.CenterEnd)) }
            Capsule(
                items, selectedIndex, onSelect, dispatchWhenAlreadySelected, itemWidth, visible,
                Modifier.align(Alignment.Center).offset(x = shift).width(capsuleWidth),
            )
        }
    }
}

/** item 宽 = min(上限, (可用宽 − 两侧内边距 − 间距) / n)，截断到整 px。上限默认 70dp。 */
@Composable
private fun itemWidth(available: Dp, n: Int, max: Dp = N.itemMaxWidth): Dp {
    val d = LocalDensity.current
    val raw = (available - N.padding * 2 - N.itemSpacing * (n - 1)) / n
    return with(d) { floor(minOf(max, raw).toPx()).toDp() }
}

/** 编辑工具栏的一项：图标 + 文字。图标由应用提供。 */
class CoToolItem(
    val label: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val icon: @Composable (tint: Color) -> Unit,
)

/**
 * 编辑工具栏（COUIBottomFloatingEditToolbar，spec 03 §4，小屏竖排）：多选时顶替悬浮导航栏，放在同一位置。
 * 胶囊、材质、跟手、光斑与导航栏相同；只有一项时宽到 148dp，所有项禁用时胶囊不跟手。
 * 显示 / 隐藏是整栏从底下滑进滑出，要一直放在组合里、用 [visible] 切换才有动画；滑出后拿出组合，不接点击。
 */
@Composable
fun CoFloatingEditToolbar(items: List<CoToolItem>, visible: Boolean, modifier: Modifier = Modifier) {
    val shown by animateFloatAsState(if (visible) 1f else 0f, N.editShow.spec(), label = "editToolbar")
    val gone by remember(visible) { derivedStateOf { !visible && shown == 0f } }
    if (gone) return
    val active by rememberUpdatedState(visible)
    val c = CoTokens.Color
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .graphicsLayer { translationY = (1f - shown) * size.height }
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = N.barPaddingH, end = N.barPaddingH, top = N.barPaddingTop, bottom = N.toNavBar),
    ) {
        val width = itemWidth(maxWidth, items.size, if (items.size == 1) N.editSingleItemMaxWidth else N.itemMaxWidth)
        val anyEnabled = items.any { it.enabled }
        CoMaterialSurface(
            material = { col, dark -> SystemMaterial.Presets.floatingBar(col, dark) },
            fallbackColor = c.bar.current,
            shape = CoCapsuleShape,
            fallbackElevation = CoTokens.Shadow.FallbackLevel2.elevation,
            fallbackShadowColor = CoTokens.Shadow.FallbackLevel2.color,
            modifier = Modifier
                .align(Alignment.Center)
                .height(N.height)
                .coTouchMotion(enabled = anyEnabled)
                .coSpotlight(SpotlightSpec.OpaqueMedium2, CoCapsuleShape, enabled = anyEnabled),
        ) {
            Row(
                Modifier.padding(horizontal = N.padding).align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(N.itemSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    val tint = if (item.enabled) c.label1.current else c.label3.current
                    Column(
                        Modifier.width(width).height(N.itemHeight)
                            .clickable(remember { MutableInteractionSource() }, indication = coFocusIndication(CoCapsuleShape), enabled = item.enabled,
                                role = Role.Button) { if (active) item.onClick() },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Spacer(Modifier.height(N.iconTop))
                        Box(Modifier.size(N.iconSize)) { item.icon(tint) }
                        Spacer(Modifier.height(N.titleGap))
                        BasicText(
                            item.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontSize = with(LocalDensity.current) { N.titleSize.toSp() },
                                fontWeight = FontWeight(N.titleWeight),
                                color = tint,
                                textAlign = TextAlign.Center,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Capsule(
    items: List<CoNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    dispatchWhenAlreadySelected: Boolean,
    itemWidth: Dp,
    visible: Boolean,
    modifier: Modifier,
) {
    val shape = CoCapsuleShape
    val active by rememberUpdatedState(visible)
    // 按住横向滑动时经过的项立即变为选中（只改视觉），抬手对最终项派发一次（spec 03 §1）
    var pressedIndex by remember { mutableStateOf<Int?>(null) }
    val shown = pressedIndex ?: selectedIndex
    val current by rememberUpdatedState(selectedIndex)
    val select by rememberUpdatedState(onSelect)
    val density = LocalDensity.current
    CoMaterialSurface(
        material = { c, dark -> SystemMaterial.Presets.floatingBar(c, dark) },
        fallbackColor = CoTokens.Color.bar.current,
        shape = shape,
        fallbackElevation = CoTokens.Shadow.FallbackLevel2.elevation,
        fallbackShadowColor = CoTokens.Shadow.FallbackLevel2.color,
        modifier = modifier
            .height(N.height)
            .coTouchMotion()
            .coSpotlight(SpotlightSpec.OpaqueMedium2, shape)
            .semantics { collectionInfo = CollectionInfo(rowCount = 1, columnCount = items.size) }
            .pointerInput(items, itemWidth, dispatchWhenAlreadySelected) {
                val pad = with(density) { N.padding.toPx() }
                val step = with(density) { (itemWidth + N.itemSpacing).toPx() }
                fun indexAt(x: Float) = ((x - pad) / step).toInt().coerceIn(0, items.lastIndex).takeIf { items[it].enabled }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
                    val downIndex = indexAt(down.position.x)
                    pressedIndex = downIndex ?: pressedIndex
                    var last = downIndex
                    var slidOff = false
                    while (true) {
                        val c = awaitPointerEvent(PointerEventPass.Main).changes.firstOrNull { it.id == down.id } ?: break
                        if (!c.pressed) {
                            val target = last
                            val fire = target != null && (target != current || (dispatchWhenAlreadySelected && !slidOff))
                            if (fire && active) select(target!!)
                            break
                        }
                        indexAt(c.position.x)?.let { i ->
                            if (i != downIndex) slidOff = true
                            last = i
                            pressedIndex = i
                        }
                    }
                    pressedIndex = null
                }
            },
    ) {
        Row(
            Modifier.padding(horizontal = N.padding).align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(N.itemSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { i, item ->
                NavItem(item, selected = i == shown, width = itemWidth,
                    modifier = Modifier.semantics {
                        role = Role.Tab
                        selected = i == selectedIndex
                        collectionItemInfo = CollectionItemInfo(0, 1, i, 1)
                        if (i != selectedIndex && item.enabled) onClick { onSelect(i); true }
                    })
            }
        }
    }
}

@Composable
private fun NavItem(item: CoNavItem, selected: Boolean, width: Dp, modifier: Modifier) {
    val c = CoTokens.Color
    val labelColor = when {
        !item.enabled -> c.label3.current
        selected -> c.label1.current
        else -> c.label1Variant.current
    }
    val iconTint = if (item.enabled) c.label1.current else c.label3.current
    // 两态图形交叉淡入 200ms、淡出 100ms（spec 01 §6）
    val selAlpha = remember { Animatable(if (selected) 1f else 0f) }
    LaunchedEffect(selected) {
        selAlpha.animateTo(if (selected) 1f else 0f, tween(if (selected) N.iconFadeIn else N.iconFadeOut))
    }
    Column(modifier.width(width).height(N.itemHeight), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(N.iconTop))
        Box(Modifier.size(N.iconSize)) {
            Box(Modifier.alpha(1f - selAlpha.value)) { item.icon(false, iconTint) }
            Box(Modifier.alpha(selAlpha.value)) { item.icon(true, iconTint) }
        }
        Spacer(Modifier.height(N.titleGap))
        BasicText(
            item.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            // COUI 标题固定 10dp，不随系统字号缩放（用户决定照原样）
            style = TextStyle(
                fontSize = with(LocalDensity.current) { N.titleSize.toSp() },
                fontWeight = FontWeight(N.titleWeight),
                color = labelColor,
                textAlign = TextAlign.Center,
            ),
        )
    }
}

@Composable
private fun AccessoryButton(a: CoAccessory, visible: Boolean, modifier: Modifier) {
    if (a.primary) {
        CoFloatingButton(a.onClick, modifier, visible = visible, contentDescription = a.contentDescription, icon = a.icon)
        return
    }
    CoMaterialSurface(
        material = { c, dark -> SystemMaterial.Presets.accessory(c, dark) },
        fallbackColor = CoTokens.Color.bar.current,
        shape = CoCircleShape,
        fallbackElevation = CoTokens.Shadow.FallbackLevel2.elevation,
        fallbackShadowColor = CoTokens.Shadow.FallbackLevel2.color,
        modifier = modifier
            .size(N.accessorySize)
            .coTouchMotion()
            .coSpotlight(SpotlightSpec.OpaqueMedium2, CoCircleShape)
            .clickable(remember { MutableInteractionSource() }, indication = coFocusIndication(CoCircleShape), enabled = visible, onClick = a.onClick)
            .semantics { contentDescription = a.contentDescription; role = Role.Button },
    ) {
        Box(Modifier.align(Alignment.Center)) { a.icon(CoTokens.Color.label1.current) }
    }
}
