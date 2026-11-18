package click.erikaalk.coloroskit.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.bridge.MaterialState
import click.erikaalk.coloroskit.material.CoPressMask
import click.erikaalk.coloroskit.motion.TouchPhysics
import click.erikaalk.coloroskit.motion.coTouchMotion
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlin.math.roundToInt

private val N = CoTokens.NumericKeyboard

internal fun numericKeyEntryOrder(index: Int, hasLeftAction: Boolean): Int =
    if (!hasLeftAction && index >= N.columns * (N.rows - 1)) index - 1 else index

internal fun numericKeyEntry(elapsedMs: Float, order: Int): Pair<Float, Float> {
    val delay = N.entryStagger * order
    val alpha = ((elapsedMs - delay - N.entryAlphaDelay) / N.entryAlphaDuration).coerceIn(0f, 1f)
    val translate = ((elapsedMs - delay) / N.entryTranslateDuration).coerceIn(0f, 1f)
    return N.entryAlphaEase.easing.transform(alpha) to (1f - N.entryTranslateEase.easing.transform(translate))
}

private class NumericKeyLight(val inner: State<Float>, val outer: State<Float>, val scale: State<Float>)

/** 三列四行数字键盘。lightEffect 启用 COUI 径向光和内阴影；animateEntry 在进入组合或 false→true 时逐键显示。 */
@Composable
fun CoNumericKeyboard(
    onDigit: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leftAction: (@Composable () -> Unit)? = null,
    onLeftAction: (() -> Unit)? = null,
    rightAction: (@Composable () -> Unit)? = null,
    onRightAction: (() -> Unit)? = null,
    lightEffect: Boolean = false,
    animateEntry: Boolean = false,
) {
    require((leftAction == null) == (onLeftAction == null) && (rightAction == null) == (onRightAction == null))
    val view = LocalView.current
    val context = LocalContext.current
    var settingsVersion by remember { mutableIntStateOf(0) }
    DisposableEffect(context) {
        val stop = MaterialState.observe(context) { settingsVersion++ }
        onDispose(stop)
    }
    val effects = remember(context, lightEffect, settingsVersion) {
        val light = lightEffect && (!MaterialState.viewMaterialSupported || MaterialState.blurEnabled(context))
        light to (light && (!MaterialState.viewMaterialSupported || MaterialState.strokeEnabled(context)))
    }
    val showLight = effects.first
    val density = LocalDensity.current
    val fontSize = with(density) { N.numberSize.toSp() }
    val total = N.entryTranslateDuration + N.entryStagger * (N.rows * N.columns - 1)
    val entry = remember { Animatable(if (animateEntry) 0f else total.toFloat()) }
    val lights = remember { arrayOfNulls<NumericKeyLight>(N.rows * N.columns) }
    val keyPx = with(density) { N.keySize.toPx() }
    val shadowImage = if (effects.second) remember(keyPx) { numericShadowBitmap(keyPx) } else null
    val physics = remember(density, keyPx) { TouchPhysics(keyPx, keyPx, density) }
    LaunchedEffect(animateEntry) {
        if (animateEntry) {
            entry.snapTo(0f)
            entry.animateTo(total.toFloat(), tween(total, easing = LinearEasing))
        } else entry.snapTo(total.toFloat())
    }
    Layout(modifier = modifier, content = {
        Column(Modifier.width(N.width).height(N.height).drawWithContent {
            drawContent()
            if (showLight && enabled) drawNumericLights(lights)
        }, verticalArrangement = Arrangement.SpaceBetween) {
            repeat(N.rows) { row ->
                Row(Modifier.width(N.width), horizontalArrangement = Arrangement.SpaceBetween) {
                    repeat(N.columns) { col ->
                        val index = row * N.columns + col
                        val digit = if (row < N.rows - 1) index + 1 else if (col == 1) 0 else null
                        val side = if (col == 0) leftAction else rightAction
                        val action = if (digit != null) ({ onDigit(digit) }) else if (col == 0) onLeftAction else onRightAction
                        val (alpha, shift) = numericKeyEntry(entry.value, numericKeyEntryOrder(index, leftAction != null))
                        val active = enabled && action != null && alpha >= 1f
                        val interaction = remember { MutableInteractionSource() }
                        val pressed by interaction.collectIsPressedAsState()
                        val down = active && pressed
                        val inner = key(enabled, showLight) { animateFloatAsState(if (down && showLight) 1f else 0f, N.innerLight.spec(), label = "keyboardInner") }
                        val outer = key(enabled, showLight) { animateFloatAsState(if (down && showLight) 1f else 0f,
                            (if (down) N.outerLightIn else N.outerLightOut).spec(), label = "keyboardOuter") }
                        val scale = key(enabled, showLight) { animateFloatAsState(if (down && showLight) physics.pressTarget else 1f,
                            (if (down) physics.pressIn else physics.pressOut).spec(), label = "keyboardScale") }
                        lights[index] = NumericKeyLight(inner, outer, scale)
                        val click = if (action == null) Modifier else Modifier.clickable(interaction, indication = null, enabled = active, role = Role.Button) {
                            view.performHapticFeedback(N.haptic)
                            action()
                        }
                        Box(Modifier.size(N.keySize).graphicsLayer {
                            this.alpha = alpha
                            translationY = N.entryOffset.toPx() * shift
                            if (showLight) { scaleX = if (enabled) scale.value else 1f; scaleY = scaleX }
                        }.then(if (shadowImage != null && digit != null) Modifier.numericInnerShadow(shadowImage) else if (showLight) Modifier else Modifier.coTouchMotion(enabled = active))
                            .clip(CoCapsuleShape).then(click), contentAlignment = Alignment.Center) {
                            if (digit != null) BasicText(digit.toString(), Modifier.offset(y = -N.numberOffsetY),
                                style = TextStyle(fontSize = fontSize, color = if (enabled) CoTokens.Color.label1.current else CoTokens.Color.label3.current))
                            else side?.invoke()
                            if (!showLight) CoPressMask(interaction, CoCapsuleShape, CoTokens.Button.pressMask, CoTokens.Button.pressMaskMinProgress, Modifier.matchParentSize())
                        }
                    }
                }
            }
        }
    }) { measurables, constraints ->
        val naturalWidth = N.width.roundToPx()
        val naturalHeight = N.height.roundToPx()
        val scale = minOf(1f, constraints.maxWidth.toFloat() / naturalWidth, constraints.maxHeight.toFloat() / naturalHeight)
        val child = measurables.single().measure(Constraints.fixed(naturalWidth, naturalHeight))
        val width = constraints.constrainWidth((naturalWidth * scale).roundToInt())
        val height = constraints.constrainHeight((naturalHeight * scale).roundToInt())
        layout(width, height) {
            child.placeWithLayer(((width - naturalWidth * scale) / 2).roundToInt(), ((height - naturalHeight * scale) / 2).roundToInt()) {
                scaleX = scale; scaleY = scale; transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }
}

private fun numericShadowBitmap(side: Float): ImageBitmap {
    val bitmap = Bitmap.createBitmap(side.roundToInt(), side.roundToInt(), Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val radius = side / 2f
    val path = android.graphics.Path().apply { addCircle(radius, radius, radius, android.graphics.Path.Direction.CCW) }
    canvas.clipPath(path)
    fun shadow(blur: Float, y: Float, stroke: Float, color: Color) {
        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            this.color = android.graphics.Color.TRANSPARENT
            style = AndroidPaint.Style.STROKE
            strokeWidth = stroke
            setShadowLayer(blur, 0f, y, color.toArgb())
        }
        canvas.drawPath(path, paint)
    }
    shadow(N.upperShadowRadius, N.upperShadowY, N.upperShadowStroke, N.upperShadowColor)
    shadow(N.lowerShadowRadius, N.lowerShadowY, N.lowerShadowStroke, N.lowerShadowColor)
    return bitmap.asImageBitmap()
}

private fun Modifier.numericInnerShadow(image: ImageBitmap) = drawWithCache {
    val radius = size.minDimension / 2f
    val clip = Path().apply { addOval(Rect(Offset.Zero, size)) }
    onDrawWithContent {
        clipPath(clip) {
            drawImage(image)
            drawCircle(N.borderColor, radius, style = Stroke(N.borderWidth.toPx() * 2))
        }
        drawContent()
    }
}

private fun DrawScope.drawNumericLights(lights: Array<NumericKeyLight?>) {
    val radius = N.keySize.toPx() / 2f
    val stepX = (size.width - radius * 2) / (N.columns - 1)
    val stepY = (size.height - radius * 2) / (N.rows - 1)
    fun center(index: Int) = Offset(radius + index % N.columns * stepX, radius + index / N.columns * stepY)
    lights.forEachIndexed { index, state ->
        if (state == null) return@forEachIndexed
        val inner = state.inner.value.coerceIn(0f, 1f)
        val outer = state.outer.value.coerceIn(0f, 1f)
        if (inner <= 0f) return@forEachIndexed
        val origin = center(index)
        if (outer > 0f) {
            val neighbor = Path()
            lights.forEachIndexed { other, target ->
                if (other != index && other != (N.rows - 1) * N.columns && other != N.rows * N.columns - 1 && target != null) {
                    val r = radius * target.scale.value
                    neighbor.addOval(Rect(center(other) - Offset(r, r), center(other) + Offset(r, r)))
                }
            }
            val r = N.lightRadius.toPx() * (N.lightStartRatio + (1f - N.lightStartRatio) * outer)
            clipPath(neighbor) {
                drawCircle(Brush.radialGradient(colorStops = arrayOf(0f to Color.Transparent, N.outerStop1 to N.outerColor1,
                    N.outerStop2 to N.outerColor2, N.outerStop3 to N.outerColor3, 1f to Color.Transparent), center = origin, radius = r),
                    r, origin, alpha = outer)
            }
        }
        if (inner > 0f) {
            val r = radius * state.scale.value
            drawCircle(Brush.radialGradient(colorStops = arrayOf(0f to Color.Transparent, N.innerStop to N.innerColor1, 1f to N.innerColor2),
                center = origin, radius = r), r, origin, alpha = inner)
        }
    }
}
