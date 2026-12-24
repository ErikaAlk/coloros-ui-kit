package click.erikaalk.coloroskit.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.bridge.MaterialState
import click.erikaalk.coloroskit.bridge.SystemMaterial
import click.erikaalk.coloroskit.material.CoCircleShape
import click.erikaalk.coloroskit.material.CoMaterialSurface
import click.erikaalk.coloroskit.material.CoPressMask
import click.erikaalk.coloroskit.motion.coTouchMotion
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val F = CoTokens.Fab
private val EaseA = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)
private val EaseM = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)

/** 悬浮按钮的子项：标签 + 56dp 圆钮，整行可点。 */
class CoFabItem(val label: String, val icon: @Composable (tint: Color) -> Unit, val onClick: () -> Unit)

/**
 * 悬浮按钮（COUIFloatingButton，spec 05 §11）。56dp 主题色圆钮：材质开启时 TYPE_FRAMEWORK_FAB 模糊 + CIRCLE_2 描边，关闭时实色；都带 12dp 阴影。按下振动 302。
 * 有 [items] 时由调用方在 [onClick] 里切换 [expanded]：主图标转 45°（300ms），子项从主按钮处向上弹出（位移弹簧 (0.2, 0.28)、
 * scale 0.6→1、alpha 300ms，最上面的先出，错开 50ms），收起时靠近主按钮的先收。[visible] 切换时 alpha 与 scale 1↔0.6（350ms）。
 * 由调用方摆在页面右下角；子项向上展开。
 */
@Composable
fun CoFloatingButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    items: List<CoFabItem> = emptyList(),
    expanded: Boolean = false,
    enabled: Boolean = true,
    visible: Boolean = true,
    contentDescription: String = "添加",
    icon: @Composable (tint: Color) -> Unit = { FabPlus(it) },
) {
    val view = LocalView.current
    val show by animateFloatAsState(if (visible) 1f else 0f, tween(F.showDuration, easing = EaseM), label = "fabShow")
    val rotation by animateFloatAsState(if (expanded) F.rotation else 0f, tween(F.rotateDuration, easing = EaseA), label = "fabRotate")
    val tint = if (enabled) coThemeColor.onPrimary.current else CoTokens.Button.onPrimaryDisabled.current
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier.graphicsLayer {
            alpha = show
            scaleX = 0.6f + 0.4f * show; scaleY = scaleX
            transformOrigin = TransformOrigin(0.5f, 1f)
        },
        horizontalAlignment = Alignment.End,
    ) {
        for (i in items.indices.reversed()) FabItemRow(items[i], i, items.size, expanded)
        FabSurface(
            label = false, enabled = enabled, interaction = interaction,
            modifier = Modifier.size(F.size).coTouchMotion(enabled = enabled)
                .clickable(interaction, indication = coFocusIndication(), enabled = enabled && visible) {
                    if (!view.performHapticFeedback(302)) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onClick()
                }
                .semantics { role = Role.Button; this.contentDescription = contentDescription },
        ) {
            Box(Modifier.align(Alignment.Center).graphicsLayer { rotationZ = rotation }) { icon(tint) }
        }
    }
}

@Composable
private fun FabItemRow(item: CoFabItem, index: Int, count: Int, expanded: Boolean) {
    val move = remember { Animatable(if (expanded) 0f else 1f) } // 1 = 叠在主按钮处，0 = 到位
    val appear = remember { Animatable(if (expanded) 1f else 0f) }
    LaunchedEffect(expanded) {
        if (expanded) {
            delay(F.itemStagger * (count - 1 - index).toLong())
            launch { move.animateTo(0f, F.itemSpring.spec()) }
            appear.animateTo(1f, tween(F.itemDuration, easing = EaseA))
        } else {
            delay(F.itemStagger * index.toLong())
            launch { move.animateTo(1f, tween(F.itemDuration, easing = EaseM)) }
            appear.animateTo(0f, tween(F.itemDuration, easing = EaseM))
        }
    }
    if (!expanded && appear.value == 0f) return
    // 起点在主按钮处：离主按钮 (56 + 32) + (56 + 16) × index dp
    val start: Dp = F.size + F.itemFirstGap + (F.size + F.itemGap) * index
    fun Modifier.pop(originX: Float) = graphicsLayer {
        alpha = appear.value
        scaleX = F.itemScaleFrom + (1f - F.itemScaleFrom) * appear.value; scaleY = scaleX
        transformOrigin = TransformOrigin(originX, 0.5f)
    }
    Row(
        Modifier.padding(bottom = if (index == 0) F.itemFirstGap else F.itemGap)
            .graphicsLayer { translationY = move.value * start.toPx() }
            .clickable(remember { MutableInteractionSource() }, indication = null, enabled = expanded, onClick = item.onClick)
            .semantics(mergeDescendants = true) { role = Role.Button; contentDescription = item.label },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FabSurface(label = true, enabled = true, modifier = Modifier.pop(1f)) {
            BasicText(
                item.label,
                Modifier.padding(horizontal = F.labelPaddingH, vertical = F.labelPaddingV).widthIn(max = F.labelMaxWidth),
                style = TextStyle(fontSize = F.labelTextSize, color = coThemeColor.onPrimary.current),
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(F.labelGap))
        FabSurface(label = false, enabled = true, modifier = Modifier.pop(0.5f).size(F.size)) {
            Box(Modifier.align(Alignment.Center)) { item.icon(coThemeColor.onPrimary.current) }
        }
    }
}

/** FAB 材质底：主按钮、子项圆钮与标签共用（标签描边换 CONTENT_CAPSULE_1）。材质关闭时画实色 + 按压遮罩。 */
@Composable
private fun FabSurface(
    label: Boolean,
    enabled: Boolean,
    modifier: Modifier,
    interaction: MutableInteractionSource? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val primary = coThemeColor.primary.current
    val s = CoTokens.Shadow.FallbackLevel2
    CoMaterialSurface(
        material = { ctx, dark -> SystemMaterial.Presets.fab(ctx, dark, primary.toArgb(), enabled, label) },
        fallbackColor = if (enabled) primary else F.disabledBg.current,
        shape = CoCircleShape,
        modifier = modifier.shadow(s.elevation, CoCircleShape, ambientColor = s.color, spotColor = s.color),
    ) {
        if (interaction != null && !MaterialState.blurEnabled(LocalContext.current)) {
            CoPressMask(interaction, CoCircleShape, CoTokens.Button.pressMask, CoTokens.Button.pressMaskMinProgress, Modifier.matchParentSize())
        }
        content()
    }
}

/** 默认图标：加号，24dp、线宽 2dp、圆头（自绘）。 */
@Composable
private fun FabPlus(tint: Color) = Canvas(Modifier.size(F.iconSize)) {
    val w = F.iconStroke.toPx()
    val c = center
    val r = size.minDimension / 2 - w
    drawLine(tint, Offset(c.x - r, c.y), Offset(c.x + r, c.y), w, StrokeCap.Round)
    drawLine(tint, Offset(c.x, c.y - r), Offset(c.x, c.y + r), w, StrokeCap.Round)
}
