package click.erikaalk.coloroskit.components

import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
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
import click.erikaalk.coloroskit.tokens.CoTokens
import click.erikaalk.coloroskit.tokens.LocalCoDark
import kotlin.math.roundToInt

private val T = CoTokens.TopBar

/** 顶栏上的按钮：给 [icon] 画 40dp 圆形图标键，给 [text] 画最小 60×40dp 的胶囊文字键。 */
class CoBarAction(
    val contentDescription: String,
    val onClick: () -> Unit,
    val text: String? = null,
    val icon: (@Composable (tint: Color) -> Unit)? = null,
)

/**
 * ColorOS 17 顶栏（COUIToolbar，spec 03 §6）。高 52dp（另加状态栏），导航键和菜单项各自是材质按钮。
 * 放在页面最上层、内容滚到它下面；[scrolledPx] 返回内容已滚动的距离，背景按 30dp 渐显。
 * 背景是系统应用用的渐变模糊：比顶栏多出 24dp，模糊半径和页面底色都向下渐变到 0，没有硬边（AppBarBlurHelper）。
 */
@Composable
fun CoTopBar(
    title: String,
    modifier: Modifier = Modifier,
    navigation: CoBarAction? = null,
    actions: List<CoBarAction> = emptyList(),
    scrolledPx: () -> Float = { 0f },
) {
    val density = LocalDensity.current
    val distance = with(density) { T.blurDistance.toPx() }
    // 进度量化成 10 档：档位变了才重设系统材质，滚动时不每帧反射调用
    val step by remember(distance) { derivedStateOf { ((scrolledPx() / distance).coerceIn(0f, 1f) * 10).roundToInt() } }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(modifier.fillMaxWidth()) {
        TopBarBackground(step / 10f, statusTop + T.height)
        Row(
            Modifier.windowInsetsPadding(WindowInsets.statusBars).fillMaxWidth().height(T.height).padding(horizontal = T.paddingH),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            navigation?.let { CoBarButton(it); Spacer(Modifier.width(T.titleGap)) }
            BasicText(
                title, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = CoTokens.Type.headlineS.toTextStyle().copy(color = CoTokens.Color.label1.current),
            )
            actions.forEach { Spacer(Modifier.width(T.buttonGap)); CoBarButton(it) }
        }
    }
}

/** 内容滚动距离（px），给 [CoTopBar] 的 scrolledPx 用。首项滚出后按"已滚很远"处理。 */
fun LazyListState.coScrolledPx(): Float = if (firstVisibleItemIndex > 0) Float.MAX_VALUE else firstVisibleItemScrollOffset.toFloat()

@Composable
private fun TopBarBackground(fraction: Float, barHeight: Dp) {
    val dark = LocalCoDark.current
    val page = CoTokens.Color.bgGrouped.current
    var applied by remember { mutableStateOf(false) }
    AndroidView(
        factory = { View(it) },
        modifier = Modifier.fillMaxWidth().height(barHeight + CoTokens.Material.TopBarBlur.extraHeight),
        update = { v ->
            val f = fraction
            v.post { applied = SystemMaterial.gradientBlurBackground(v, page.toArgb(), dark, f) }
        },
    )
    // 渐变模糊不可用时恢复顶栏原实色背景（AppBarBlurHelper），随滚动淡入
    if (!applied && fraction > 0f) Box(Modifier.fillMaxWidth().height(barHeight).background(page.copy(alpha = fraction)))
}

/** 顶栏材质按钮（ToolbarMaterialEffectDelegate）：TOP_BAR 材质 + CIRCLE_1 / CAPSULE_1 描边 + 焦散，聚光 OPAQUE_SMALL_2（数值同 MEDIUM_2）。 */
@Composable
fun CoBarButton(action: CoBarAction) {
    val c = CoTokens.Color
    val circle = action.text == null
    val shape = if (circle) CoCircleShape else CoCapsuleShape
    val dark = LocalCoDark.current
    // 无模糊回退：亮 couiColorBar，暗 couiColorFillSolid（spec 02 §5.2）
    val fallback = if (dark) c.fillSolid.current else c.bar.current
    val size = Modifier.let { if (circle) it.size(T.buttonSize) else it.heightIn(min = T.buttonSize).widthIn(min = T.textButtonMinWidth) }
    CoMaterialSurface(
        material = { ctx, d -> SystemMaterial.Presets.topBarButton(ctx, d, circle) },
        fallbackColor = fallback,
        shape = shape,
        modifier = size
            .coTouchMotion()
            .coSpotlight(SpotlightSpec.OpaqueMedium2, shape)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = action.onClick)
            .semantics { contentDescription = action.contentDescription; role = Role.Button },
    ) {
        val tint = c.label1.current
        if (circle) Box(Modifier.align(Alignment.Center).size(T.iconSize)) { action.icon?.invoke(tint) }
        else BasicText(
            action.text!!, Modifier.align(Alignment.Center).padding(horizontal = T.textButtonPaddingH), maxLines = 1,
            style = CoTokens.Type.bodyL.toTextStyle().copy(color = tint),
        )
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
