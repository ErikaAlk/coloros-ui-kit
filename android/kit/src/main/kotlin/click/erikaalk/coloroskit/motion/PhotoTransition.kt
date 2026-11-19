package click.erikaalk.coloroskit.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val T = CoTokens.PhotoTransition

/** 照片转场某一时刻的几何：[image] 是整张图的绘制矩形，[clip] 是可见区域，[cornerRadius] 是屏幕上的圆角（px）。 */
data class CoPhotoTransitionFrame(val image: Rect, val clip: Rect, val cornerRadius: Float)

/**
 * 相册照片转场的几何（research/candidates/004，spec 07 §10）。
 *
 * 来源是缩略图（整图按 centerCrop 铺满 [source]），终点是整图按 fit 居中放进 [container]。
 * 整图矩形与裁剪区域按同一进度 [position] 插值，屏幕上的圆角从 [sourceCornerRadius] 收到 0。
 * [source] 为 null 时没有可用的来源矩形，整段停在终点，只做背景过渡（相册缺少有效矩形时同样结束位置过渡）。
 */
fun coPhotoTransitionFrame(position: Float, source: Rect?, imageSize: Size, container: Size, sourceCornerRadius: Float): CoPhotoTransitionFrame {
    val fit = fitRect(imageSize, container)
    if (source == null || source.isEmpty || imageSize.isEmpty()) return CoPhotoTransitionFrame(fit, fit, 0f)
    val cover = max(source.width / imageSize.width, source.height / imageSize.height)
    val start = Rect(source.center.x - imageSize.width * cover / 2, source.center.y - imageSize.height * cover / 2,
        source.center.x + imageSize.width * cover / 2, source.center.y + imageSize.height * cover / 2)
    return CoPhotoTransitionFrame(lerp(start, fit, position), lerp(source, fit, position), sourceCornerRadius * (1f - position))
}

private fun fitRect(image: Size, container: Size): Rect {
    if (image.isEmpty()) return Rect(Offset0, container)
    val s = min(container.width / image.width, container.height / image.height)
    val w = image.width * s
    val h = image.height * s
    return Rect((container.width - w) / 2, (container.height - h) / 2, (container.width + w) / 2, (container.height + h) / 2)
}

private val Offset0 = androidx.compose.ui.geometry.Offset.Zero

/**
 * 照片从缩略图放大到全屏、再缩回缩略图的转场（相册 17.9.24 `PhotoClipBoundTransitionView`）。
 *
 * 放在全屏的最上层（例如 Box 末尾或单独的 Dialog 内容里），[sourceBounds] 用这个组件自己的坐标系，
 * 通常从缩略图的 `onGloballyPositioned { it.boundsInRoot() }` 取得，并保证本组件也铺满根布局。
 * 关闭时读取当时的 [sourceBounds]：左右翻到别的照片后，应用应传入那张照片缩略图的边界；滚出屏幕时传 null，
 * 位置不再变化，只淡出背景与照片。
 *
 * 位置和背景是两段独立的定时动画（token `photoTransition`）：打开 288 / 300ms，关闭 210 / 300ms；
 * [light] 对应相册在 is_product_light 机型上的 250ms。系统「移除动画」时 Compose 按动画缩放直接结束。
 *
 * [content] 画整张图：按 fit 尺寸以固定约束测量，再缩放、平移到当前的整图矩形，图片用 `ContentScale.FillBounds` 即可。
 * 首次组合时 [expanded] 为 true 会直接播放打开。
 * 收起且动画结束后不再绘制内容，并回调 [onSettled]。
 *
 * 转场期间（从打开到 [onSettled] 报告收起）应用要把来源缩略图藏起来（alpha 0），否则放大的照片底下还留着一张；
 * 相册同样如此（PJZ110 17.0.1.202 录屏）。相册照片网格的缩略图是直角，[sourceCornerRadius] 默认 0。
 */
@Composable
fun CoPhotoTransition(
    expanded: Boolean,
    sourceBounds: Rect?,
    imageSize: Size,
    modifier: Modifier = Modifier,
    sourceCornerRadius: Dp = 0.dp,
    backgroundColor: Color = Color.Black,
    light: Boolean = false,
    onSettled: (expanded: Boolean) -> Unit = {},
    content: @Composable () -> Unit,
) {
    // 从 0 起步：首次组合就是 expanded = true 时（点缩略图后才放进界面）直接播放打开
    val position = remember { Animatable(0f) }
    val background = remember { Animatable(0f) }
    // 没有来源矩形时，照片自身随背景淡入淡出
    var fadeOnly by remember { mutableStateOf(sourceBounds == null) }
    var visible by remember { mutableStateOf(expanded) }
    val currentSource by rememberUpdatedState(sourceBounds)
    val settled by rememberUpdatedState(onSettled)
    var frozenSource by remember { mutableStateOf(sourceBounds) }

    LaunchedEffect(expanded) {
        val src = currentSource
        frozenSource = src
        fadeOnly = src == null
        if (expanded) visible = true
        val target = if (expanded) 1f else 0f
        val posMs = if (expanded) (if (light) T.lightDuration else T.enterPosition) else T.exitPosition
        val bgMs = if (light) T.lightDuration else if (expanded) T.enterBackground else T.exitBackground
        val curve = if (expanded) T.enterCurve else T.exitCurve
        coroutineScope {
            if (src == null) launch { position.snapTo(1f) }
            else launch { position.animateTo(target, curve.tween(posMs)) }
            launch { background.animateTo(target, T.backgroundCurve.tween(bgMs)) }
        }
        if (!expanded) visible = false
        settled(expanded)
    }

    if (!visible) return
    val radiusPx = with(LocalDensity.current) { sourceCornerRadius.toPx() }
    BoxWithConstraints(modifier.fillMaxSize().drawBehind { drawRect(backgroundColor, alpha = background.value) }) {
        val container = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val path = remember { Path() }
        Box(
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    val f = coPhotoTransitionFrame(position.value, frozenSource, imageSize, container, radiusPx)
                    path.reset()
                    path.addRoundRect(RoundRect(f.clip, CornerRadius(f.cornerRadius)))
                    clipPath(path) { this@drawWithContent.drawContent() }
                }
                .layout { measurable, _ ->
                    val fit = coPhotoTransitionFrame(1f, null, imageSize, container, 0f).image
                    val w = fit.width.roundToInt().coerceAtLeast(0)
                    val h = fit.height.roundToInt().coerceAtLeast(0)
                    val placeable = measurable.measure(Constraints.fixed(w, h))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.placeWithLayer(0, 0) {
                            val f = coPhotoTransitionFrame(position.value, frozenSource, imageSize, container, radiusPx)
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                            scaleX = if (w == 0) 1f else f.image.width / w
                            scaleY = if (h == 0) 1f else f.image.height / h
                            translationX = f.image.left
                            translationY = f.image.top
                            alpha = if (fadeOnly) background.value else 1f
                        }
                    }
                },
            propagateMinConstraints = true,
        ) { content() }
    }
}
