package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.material.CoSmoothShape
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private val T = CoTokens.ToolTip
private val F = CoTokens.Floating

/**
 * 气泡提示（COUIToolTips，spec 04 §5）。包在锚点外面：[visible] 为 true 时在锚点上方弹出（放不下就放下方），箭头指向锚点中心。
 * 主题色底白字，距屏幕边 16dp；缩放以箭尖为轴心，进场 scale 弹簧 (0.2, 0.4)、alpha (0.2, 0.3)，出场反向、320ms 后移除，期间不接收点击。
 * 点气泡或外部都会调 [onDismissRequest]。
 */
@Composable
fun CoToolTip(text: String, visible: Boolean, onDismissRequest: () -> Unit, modifier: Modifier = Modifier, anchor: @Composable () -> Unit) {
    Box(modifier) {
        anchor()
        ToolTipPopup(text, visible, onDismissRequest)
    }
}

@Composable
private fun ToolTipPopup(text: String, visible: Boolean, onDismissRequest: () -> Unit) {
    var showing by remember { mutableStateOf(visible) }
    val scale = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            showing = true
            launch { scale.animateTo(1f, T.enterScale.spec()) }
            alpha.animateTo(1f, T.enterAlpha.spec())
        } else if (showing) {
            launch { scale.animateTo(0f, T.enterScale.spec()) }
            launch { alpha.animateTo(0f, tween(T.exitDuration)) }
            delay(T.exitDuration.toLong())
            showing = false
        }
    }
    if (!showing) return

    val density = LocalDensity.current
    var placement by remember { mutableStateOf<CoFloatingPlacement?>(null) }
    val area = rememberCoFloatingArea()
    val provider = remember(density, area) { TipPosition(density, area) { placement = it } }
    val above = placement?.side != CoFloatingSide.Bottom
    val arrowX = placement?.arrow ?: 0f
    val shape = remember(above, arrowX) { TipShape(above, arrowX) }
    // 气泡的实际宽高不超过可用区：折叠屏上为锚点所在的一半，键盘弹起时扣掉键盘；放不下的长文在气泡里滚动
    val maxWidth = with(density) { placement?.maxWidth?.toDp() ?: (LocalWindowInfo.current.containerSize.width.toDp() - T.screenMargin * 2) }
    val maxHeight = with(density) { placement?.maxHeight?.toDp()?.plus(T.arrowHeight * 2) ?: Dp.Infinity }
    // 没有可用空间时（键盘盖住了锚点所在的分区）立即移除气泡并请求关闭，与菜单一致
    val hidden = placement?.hidden == true
    LaunchedEffect(hidden) {
        if (hidden) {
            showing = false
            onDismissRequest()
        }
    }
    if (hidden) return
    Popup(popupPositionProvider = provider, onDismissRequest = onDismissRequest, properties = PopupProperties(focusable = false)) {
        BasicText(
            text,
            Modifier
                .graphicsLayer {
                    transformOrigin = TransformOrigin(if (size.width > 0f) arrowX / size.width else 0.5f, if (above) 1f else 0f)
                    scaleX = scale.value.coerceAtLeast(0f); scaleY = scaleX
                    this.alpha = alpha.value.coerceIn(0f, 1f)
                }
                .testTag("co-tool-tip")
                .widthIn(max = maxWidth)
                .heightIn(max = maxHeight)
                .shadow(T.shadowElevation, shape, ambientColor = T.shadowColor, spotColor = T.shadowColor)
                .background(coThemeColor.primary.current, shape) // = toolTip.bg（蓝主题下的值）
                .clickable(remember { MutableInteractionSource() }, indication = null, enabled = visible, onClick = onDismissRequest)
                .padding(vertical = T.arrowHeight) // 上下都留出箭头位置，箭头画在其中一侧
                .padding(T.padding)
                .verticalScroll(rememberScrollState()),
            style = CoTokens.Type.bodyS.toTextStyle().copy(color = coThemeColor.onPrimary.current),
        )
    }
}

/** 气泡在锚点上方居中（放不下就下方），左右离屏幕边至少 16dp；箭头 x 限制在圆角以内。 */
private class TipPosition(private val d: Density, private val area: CoFloatingArea, private val onPlace: (CoFloatingPlacement) -> Unit) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val arrowH = with(d) { T.arrowHeight.toPx() }
        val anchor = Rect(anchorBounds.left.toFloat(), anchorBounds.top.toFloat(), anchorBounds.right.toFloat(), anchorBounds.bottom.toFloat())
        // 统一定位规则（spec 12 §2）。箭尖贴锚点，间距就是箭头高；弹窗上下各留了一份箭头高
        val placement = with(d) {
            val bounds = area.bounds(Size(windowSize.width.toFloat(), windowSize.height.toFloat()), anchor, T.screenMargin.toPx(), F.marginTop.toPx(), F.marginBottom.toPx(), F.hingeGap.toPx())
            coFloatingPlacement(
                anchor, Size(popupContentSize.width.toFloat(), popupContentSize.height - arrowH * 2), bounds, CoFloatingSide.Top, CoFloatingAlign.Center,
                arrowH, F.keepOverlap.toPx(), T.radius.toPx(), T.arrowWidth.toPx() / 2,
            )
        }
        onPlace(placement)
        // 弹窗上下各留了一份箭头高，气泡本体从 placement.y 开始
        return IntOffset(placement.x.roundToInt(), (placement.y - arrowH).roundToInt())
    }
}

/** 气泡 + 箭头的外形：气泡占中间，箭头伸进上或下的留白，与气泡取并集（阴影也按这个外形）。 */
private class TipShape(private val above: Boolean, private val arrowX: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val h = T.arrowHeight.toPx()
        val bubble = Path().apply {
            addOutline(CoSmoothShape(T.radius, T.cornerWeight).createOutline(Size(size.width, size.height - 2 * h), layoutDirection, density))
            translate(Offset(0f, h))
        }
        val w = T.arrowWidth.toPx()
        val embed = T.arrowEmbed.toPx()
        // 箭头底边压进气泡 0.33dp，避免接缝
        val arrow = arrowPath(w, h, T.arrowTipRadius.toPx()).apply {
            transform(Matrix().apply {
                if (above) { translate(arrowX - w / 2, size.height); scale(y = -1f) } else translate(arrowX - w / 2, 0f)
            })
            translate(Offset(0f, if (above) -embed else embed))
        }
        Outline.Generic(Path.combine(PathOperation.Union, bubble, arrow))
    }
}

/**
 * 尖朝上的箭头：宽 [w]、高 [h]，底边在 y = h；两条侧边与尖端圆（半径 [r]，顶点在 y = 0）相切，
 * 侧边落在底边 0.15w 处，并用二次曲线从底边平滑过渡上去（底边两端不出尖角）。
 */
internal fun arrowPath(w: Float, h: Float, r: Float): Path {
    val bx = 0.15f * w
    val cx = w / 2
    // 过 (bx, h) 与圆 (cx, r) 相切的切线方向：连心线向外转 asin(r/D)
    val dx = cx - bx
    val dy = r - h
    val dist = hypot(dx, dy)
    val a = -asin(r / dist)
    val ux = (dx * cos(a) - dy * sin(a)) / dist
    val uy = (dx * sin(a) + dy * cos(a)) / dist
    val len = sqrt(dist * dist - r * r)
    val tx = bx + ux * len
    val ty = h + uy * len
    val start = Math.toDegrees(atan2((ty - r).toDouble(), (tx - cx).toDouble())).toFloat()
    return Path().apply {
        moveTo(0f, h)
        quadraticTo(bx, h, bx + ux * bx, h + uy * bx)
        lineTo(tx, ty)
        arcTo(Rect(cx - r, 0f, cx + r, 2 * r), start, 2 * (-90f - start), false)
        lineTo(w - bx - ux * bx, h + uy * bx)
        quadraticTo(w - bx, h, w, h)
        close()
    }
}
