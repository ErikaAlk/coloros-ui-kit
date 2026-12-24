package click.erikaalk.coloroskit.components

import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import click.erikaalk.coloroskit.bridge.MaterialState
import click.erikaalk.coloroskit.bridge.MaterialVendor
import click.erikaalk.coloroskit.bridge.ShadowEdge
import click.erikaalk.coloroskit.material.LocalCoDrawableMaterial
import click.erikaalk.coloroskit.material.LocalCoWindowBlurred
import click.erikaalk.coloroskit.material.coShadowEdge
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import click.erikaalk.coloroskit.bridge.SystemMaterial
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.material.CoCircleShape
import click.erikaalk.coloroskit.material.CoMaterialSurface
import click.erikaalk.coloroskit.material.SpotlightSpec
import click.erikaalk.coloroskit.material.coSpotlight
import click.erikaalk.coloroskit.motion.coTouchMotion
import click.erikaalk.coloroskit.tokens.CoFullLineHeight
import click.erikaalk.coloroskit.tokens.CoTokens
import click.erikaalk.coloroskit.tokens.LocalCoDark
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

private val T = CoTokens.TopBar

/**
 * 顶栏上的按钮：给 [icon] 画 40dp 圆形图标键，给 [text] 画最小 60×40dp 的胶囊文字键。
 * [menu] 非空时点按在按钮下方弹出这组菜单（顶栏“更多”），不再调用 [onClick]。
 * [enabled] 为 false 时文字和图标转 Tertiary、不响应（面板顶栏的“完成”在内容无效时）。
 */
class CoBarAction(
    val contentDescription: String,
    val onClick: () -> Unit = {},
    val text: String? = null,
    val icon: (@Composable (tint: Color) -> Unit)? = null,
    val menu: List<CoMenuItem>? = null,
    val enabled: Boolean = true,
)

/**
 * ColorOS 17 顶栏（COUIToolbar，spec 03 §6）。高 52dp（另加状态栏），导航键和菜单项各自是材质按钮。
 * 放在页面最上层、内容滚到它下面；[scrolledPx] 返回内容已滚动的距离，背景按 30dp 渐显。**必填**（2026-11-17 起）：
 * 不传时顶栏永远没有背景，页面只好把内容 padding 到顶栏下面，违反 DESIGN §8（顶栏背景必须是渐变模糊）。
 * 列表用 `listState::coScrolledPx`、Column 用 `{ scroll.value.toFloat() }`；确实不滚动的页面传 `{ 0f }`。
 * 背景是系统应用用的渐变模糊：比顶栏多出 24dp，模糊半径和页面底色都向下渐变到 0，没有硬边（AppBarBlurHelper）。
 *
 * [largeTitle] 为 true 时是大标题（COUICollapsingToolbarLayout）：展开区 110dp，内容顶部要留 状态栏 + [CoTokens.TopBar.largeTitleHeight]；
 * 标题 32dp 随滚动上移并缩到 24dp，落进顶栏（有导航键时落在它右边），收完之后背景模糊才开始渐显。
 * 传 [snap] 时，滚动停在半收起处会吸附到最近的一端。
 */
/**
 * 大标题吸附要滚多少，null 表示不动。不到一半回展开，过一半收起（收不完就停在内容末尾）。
 * **停在内容末尾时不吸附**：内容只比屏幕高一点、标题收不完的页面，退回展开会把刚滚出来的最后几行又藏回去，
 * 一松手整页弹回顶部，底下的内容永远看不到（2026-09-24 用户反馈）。标题停在半收起是两害取其轻。
 */
internal fun largeTitleSnapDelta(scrolled: Float, range: Float, atEnd: Boolean): Float? = when {
    scrolled <= 0f || scrolled >= range || atEnd -> null
    scrolled < range / 2 -> -scrolled
    else -> range - scrolled
}

@Composable
fun CoTopBar(
    title: String,
    modifier: Modifier = Modifier,
    navigation: CoBarAction? = null,
    actions: List<CoBarAction> = emptyList(),
    scrolledPx: () -> Float,
    largeTitle: Boolean = false,
    snap: ScrollableState? = null,
) {
    val density = LocalDensity.current
    val distance = with(density) { T.blurDistance.toPx() }
    // 大标题先收起（110 − 52 = 58dp），收完再算背景渐显
    val range = if (largeTitle) with(density) { (T.largeTitleHeight - T.height).toPx() } else 0f
    // 进度量化成 10 档：档位变了才重设系统材质，滚动时不每帧反射调用
    val step by remember(distance, range) { derivedStateOf { (((scrolledPx() - range) / distance).coerceIn(0f, 1f) * 10).roundToInt() } }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    if (largeTitle && snap != null) {
        LaunchedEffect(snap, range) {
            snapshotFlow { snap.isScrollInProgress }.collect { scrolling ->
                if (scrolling) return@collect
                // 手指离开到惯性滑动开始之间，isScrollInProgress 会短暂是 false。主线程一忙这一瞬间就会被看到，
                // 吸附抢在惯性前面把页面拉回去——快速一甩反而弹回来，慢慢滚没有惯性所以不会（2026-09-25 用户反馈）。
                // 等一帧再确认真的停了：惯性滑动是在松手的那个事件里启动的，到下一帧一定已经开始
                withFrameNanos { }
                if (snap.isScrollInProgress) return@collect
                val delta = largeTitleSnapDelta(scrolledPx(), range, atEnd = !snap.canScrollForward) ?: return@collect
                // 吸附途中用户再按住会以更高优先级打断滚动，animateScrollBy 抛 CancellationException。
                // 不接住的话它会结束整个 collect，这一页之后再也不吸附；自己的协程真被取消时照常抛出
                try {
                    snap.animateScrollBy(delta, T.largeTitleSnap.spec())
                } catch (e: CancellationException) {
                    currentCoroutineContext().ensureActive()
                }
            }
        }
    }
    Box(modifier.fillMaxWidth()) {
        TopBarBackground(step / 10f, statusTop + T.height)
        Row(
            Modifier.windowInsetsPadding(WindowInsets.statusBars).fillMaxWidth().height(T.height).padding(horizontal = T.paddingH),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            navigation?.let { CoBarButton(it); Spacer(Modifier.width(T.titleGap)) }
            if (largeTitle) Spacer(Modifier.weight(1f))
            else BasicText(
                title, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = CoTokens.Type.headlineS.toTextStyle().copy(color = CoTokens.Color.label1.current),
            )
            actions.forEach { Spacer(Modifier.width(T.buttonGap)); CoBarButton(it) }
        }
        if (largeTitle) LargeTitle(title, navigation != null, range, scrolledPx)
    }
}

/** 大标题：按 32dp 排版，滚动时只改图层的平移和缩放（不重排、不重组），收起后 24dp 落进顶栏。 */
@Composable
private fun LargeTitle(title: String, hasNavigation: Boolean, range: Float, scrolledPx: () -> Float) {
    val density = LocalDensity.current
    val ease = remember { CubicBezierEasing(0.33f, 0f, 0.67f, 1f) }
    val x0 = with(density) { T.paddingH.toPx() }
    val x1 = with(density) { (T.paddingH + if (hasNavigation) T.buttonSize + T.titleGap else 0.dp).toPx() }
    val y0 = with(density) { T.largeTitleCenter.toPx() }
    val y1 = with(density) { (T.height / 2).toPx() }
    val scale = T.largeTitleCollapsedSize / T.largeTitleSize
    BasicText(
        title,
        Modifier.windowInsetsPadding(WindowInsets.statusBars)
            .padding(end = T.paddingH * 2) // 平移 16dp 后右侧仍留 16dp
            .graphicsLayer {
                val f = ease.transform((scrolledPx() / range).coerceIn(0f, 1f))
                transformOrigin = TransformOrigin(0f, 0.5f)
                translationX = x0 + (x1 - x0) * f
                translationY = y0 + (y1 - y0) * f - size.height / 2
                scaleX = 1f + (scale - 1f) * f; scaleY = scaleX
            }
            .semantics { heading() },
        maxLines = 1, overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            fontSize = with(density) { T.largeTitleSize.toSp() }, fontWeight = FontWeight(T.largeTitleWeight),
            color = CoTokens.Color.label1.current, lineHeightStyle = CoFullLineHeight,
        ),
    )
}

/** 内容滚动距离（px），给 [CoTopBar] 的 scrolledPx 用。首项滚出后按"已滚很远"处理。 */
fun LazyListState.coScrolledPx(): Float = if (firstVisibleItemIndex > 0) Float.MAX_VALUE else firstVisibleItemScrollOffset.toFloat()

@Composable
internal fun TopBarBackground(fraction: Float, barHeight: Dp, fromBottom: Boolean = false) {
    val ctx = LocalContext.current
    var settingsVersion by remember { mutableIntStateOf(0) }
    DisposableEffect(ctx) {
        val stop = MaterialState.observe(ctx) { settingsVersion++ }
        onDispose { stop() }
    }
    val dark = LocalCoDark.current
    val page = CoTokens.Color.bgGrouped.current
    var applied by remember { mutableStateOf(false) }
    AndroidView(
        factory = { View(it) },
        // fromBottom（聊天输入栏托底）时填满父容器，由调用方给出包含向上淡出区和导航栏的高度
        modifier = (if (fromBottom) Modifier.fillMaxSize() else Modifier.fillMaxWidth().height(barHeight + CoTokens.Material.TopBarBlur.extraHeight))
            .onSizeChanged { if (MaterialVendor.current == MaterialVendor.HYPER_OS) settingsVersion++ }, // 澎湃的渐变长度按像素给，尺寸变化后要更新
        update = { v ->
            settingsVersion
            val f = fraction
            v.post { applied = SystemMaterial.gradientBlurBackground(v, page.toArgb(), dark, f, fromBottom) { applied = false } }
        },
    )
    // 渐变模糊不可用时恢复顶栏原实色背景（AppBarBlurHelper），随滚动淡入
    if (!applied && fraction > 0f) Box(
        (if (fromBottom) Modifier.fillMaxSize().padding(top = CoTokens.Material.TopBarBlur.extraHeight) else Modifier.fillMaxWidth().height(barHeight))
            .background(page.copy(alpha = fraction)),
    )
}

/** 顶栏材质按钮（ToolbarMaterialEffectDelegate）：TOP_BAR 材质 + CIRCLE_1 / CAPSULE_1 描边 + 焦散，聚光 OPAQUE_SMALL_2（数值同 MEDIUM_2）。 */
@Composable
fun CoBarButton(action: CoBarAction) = BarButton(action)

/** [textStyle] / [textPaddingH] 给搜索栏“取消”这类字号不同的胶囊文字键用（SearchBarFunctionButton：14sp medium，左右 16dp）。 */
@Composable
internal fun BarButton(action: CoBarAction, textStyle: TextStyle = CoTokens.Type.bodyL.toTextStyle(), textPaddingH: Dp = T.textButtonPaddingH, shadow: Float = 1f) {
    val c = CoTokens.Color
    val circle = action.text == null
    val shape = if (circle) CoCircleShape else CoCapsuleShape
    val dark = LocalCoDark.current
    // 无模糊回退：亮 couiColorBar，暗 couiColorFillSolid（spec 02 §5.2）
    val fallback = if (dark) c.fillSolid.current else c.bar.current
    val size = Modifier.let { if (circle) it.size(T.buttonSize) else it.heightIn(min = T.buttonSize).widthIn(min = T.textButtonMinWidth) }
    var menuOpen by remember { mutableStateOf(false) }
    val touch = size
        .coTouchMotion(enabled = action.enabled)
        .coSpotlight(SpotlightSpec.OpaqueMedium2, shape, enabled = action.enabled)
        .clickable(remember { MutableInteractionSource() }, indication = coFocusIndication(shape), enabled = action.enabled) {
            if (action.menu != null) menuOpen = true else action.onClick()
        }
        .semantics { contentDescription = action.contentDescription; role = Role.Button }
    val content: @Composable BoxScope.() -> Unit = {
        val tint = if (action.enabled) c.label1.current else c.label3.current
        if (circle) Box(Modifier.align(Alignment.Center).size(T.iconSize)) { action.icon?.invoke(tint) }
        else BasicText(
            action.text!!, Modifier.align(Alignment.Center).padding(horizontal = textPaddingH), maxLines = 1,
            style = textStyle.copy(color = tint),
        )
    }
    // 菜单放在按钮所在的 Box 里，锚点就是按钮自己
    Box {
        if (LocalCoDrawableMaterial.current) {
            // 已做窗口级模糊的容器里（面板、对话框）不再各开视图模糊，画半透明底 + 软件边缘光，同 CoButton 次按钮〔推〕
            val ctx = LocalContext.current
            val windowBlurred = LocalCoWindowBlurred.current
            Box(
                touch.clip(shape).background(if (windowBlurred) CoTokens.Button.drawableSecondaryBg.current else CoTokens.Button.secondaryBg.current)
                    .coShadowEdge(ShadowEdge.CAPSULE, ShadowEdge.buttonStroke(CoButtonType.Secondary.ordinal, action.enabled, dark), weight = 1f,
                        enabled = windowBlurred && MaterialState.strokeEnabled(ctx), above = true),
                content = content,
            )
        } else {
            CoMaterialSurface(
                material = { ctx, d -> SystemMaterial.Presets.topBarButton(ctx, d, circle, shadowFraction = shadow) },
                fallbackColor = fallback,
                shape = shape,
                modifier = touch,
                content = content,
            )
        }
        action.menu?.let { CoPopupMenu(menuOpen, { menuOpen = false }, it) }
    }
}

/** 返回箭头（24dp，线宽 1.8dp、圆头）：按常见形状自绘，不含 OPPO 图标资源。 */
@Composable
fun CoBackIcon(tint: Color) = Canvas(Modifier.size(T.iconSize)) {
    val u = size.minDimension / 24f
    val p = Path().apply {
        moveTo(19.5f * u, 12f * u); lineTo(5f * u, 12f * u)
        moveTo(11f * u, 5.5f * u); lineTo(4.5f * u, 12f * u); lineTo(11f * u, 18.5f * u)
    }
    drawPath(p, tint, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/**
 * 面板顶栏（全局 DESIGN.md §8）：左“取消”或“关闭”，中间标题，右“完成 / 保存 / 添加”。放在 [CoBottomSheet] 内容最上面。
 * “取消”表示放弃改动，“关闭”表示关掉只读内容；只读面板不传 [confirm]。
 * 按钮是顶栏胶囊文字键，标题取对话框标题档 headlineS〔推：COUI 面板工具栏未逆向，按顶栏尺寸排〕。
 */
@Composable
fun CoPanelTitleBar(title: String, dismiss: CoBarAction, confirm: CoBarAction? = null) {
    Row(
        Modifier.fillMaxWidth().height(T.height).padding(horizontal = T.paddingH),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoBarButton(dismiss)
        BasicText(
            title, Modifier.weight(1f).padding(horizontal = T.titleGap).semantics { heading() },
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = CoTokens.Type.headlineS.toTextStyle().copy(color = CoTokens.Color.label1.current, textAlign = TextAlign.Center),
        )
        if (confirm != null) CoBarButton(confirm) else Spacer(Modifier.width(T.textButtonMinWidth))
    }
}
