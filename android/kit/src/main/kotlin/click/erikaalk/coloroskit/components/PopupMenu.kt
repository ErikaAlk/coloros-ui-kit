package click.erikaalk.coloroskit.components

import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import click.erikaalk.coloroskit.bridge.MaterialState
import click.erikaalk.coloroskit.bridge.ShadowEdge
import click.erikaalk.coloroskit.bridge.SystemMaterial
import click.erikaalk.coloroskit.material.CoSmoothShape
import click.erikaalk.coloroskit.material.coShadowEdge
import click.erikaalk.coloroskit.tokens.CoTokens
import click.erikaalk.coloroskit.tokens.LocalCoDark
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private val P = CoTokens.PopupMenu

class CoMenuItem(val text: String, val checked: Boolean = false, val enabled: Boolean = true, val onClick: () -> Unit)

/**
 * ColorOS 17 弹出菜单（COUIPopupListWindow，spec 04 §3）。放在锚点所在的布局里（和 Material DropdownMenu 同样用法）。
 * 背景用窗口级模糊；不可用时画 surfaceTop 实色 + 阴影。选中项右侧打勾（系统单选列表的做法）。
 * ponytail: 进场是缩放+淡入+从锚点的短位移，近似 COUI 的重力贝塞尔路径。
 */
@Composable
fun CoPopupMenu(expanded: Boolean, onDismissRequest: () -> Unit, items: List<CoMenuItem>) {
    var showing by remember { mutableStateOf(expanded) }
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0f) }
    val path = remember { Animatable(0f) }
    LaunchedEffect(expanded) {
        if (expanded) {
            showing = true
            coroutineScope {
                launch { path.animateTo(1f, P.enterPath.spec()) }
                launch { scale.animateTo(1f, P.enterScale.spec()) }
                launch { alpha.animateTo(1f, P.enterAlpha.spec()) }
            }
        } else if (showing) {
            coroutineScope {
                launch { path.animateTo(0f, P.exitPath.spec()) }
                launch { scale.animateTo(0f, P.exitScale.spec()) }
                launch { alpha.animateTo(0f, P.exitAlpha.spec()) }
            }
            showing = false
        }
    }
    if (!showing) return

    val density = LocalDensity.current
    val dark = LocalCoDark.current
    var below by remember { mutableStateOf(true) }
    val provider = remember(density) { MenuPosition(density) { below = it } }
    Popup(popupPositionProvider = provider, onDismissRequest = onDismissRequest, properties = PopupProperties(focusable = true, clippingEnabled = false)) {
        val shape = CoSmoothShape(P.cornerRadius, P.cornerWeight)
        var blurred by remember { mutableStateOf(false) }
        val gapPx = with(density) { P.anchorGap.toPx() }
        // 外面留出阴影的位置：回退实色时的阴影（elevation 30dp）画在窗口外会被裁成一块方的灰（2026-09-24 模拟器上看到）
        Box(Modifier.padding(P.fallbackElevation)) {
        Box(
            Modifier
                .graphicsLayer {
                    transformOrigin = TransformOrigin(1f, if (below) 0f else 1f)
                    scaleX = scale.value; scaleY = scale.value; this.alpha = alpha.value
                    translationY = (1f - path.value) * gapPx * (if (below) -1f else 1f)
                }
                .widthIn(min = P.minWidth, max = P.maxWidth)
                .width(IntrinsicSize.Max),
        ) {
            AndroidView(
                factory = { View(it) },
                modifier = Modifier.matchParentSize(),
                update = { v -> v.post { blurred = SystemMaterial.windowBlur(v, with(density) { P.cornerRadius.toPx() }, SystemMaterial.Presets.popupWindow(dark)) } },
            )
            if (!blurred) Box(Modifier.matchParentSize().shadow(P.fallbackElevation, shape).background(CoTokens.Color.surfaceTop.current, shape))
            // 开模糊时 COUI 在列表下方画软件边缘光（EDGE_2 + SHADOW_2）
            val stroke = MaterialState.strokeEnabled(LocalContext.current)
            Column(
                Modifier.fillMaxWidth()
                    .coShadowEdge(ShadowEdge.WINDOW, ShadowEdge.popupStroke(dark), P.cornerWeight, P.cornerRadius, enabled = blurred && stroke)
                    .padding(vertical = P.listPaddingV),
            ) {
                items.forEach { item -> MenuRow(item) { item.onClick(); onDismissRequest() } }
            }
        }
        }
    }
}

@Composable
private fun MenuRow(item: CoMenuItem, onClick: () -> Unit) {
    val c = CoTokens.Color
    val color = if (item.enabled) c.label1.current else c.label3.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = P.itemMinHeight)
            .clickable(remember { MutableInteractionSource() }, indication = null, enabled = item.enabled, onClick = onClick)
            .semantics { role = Role.Button; selected = item.checked }
            .padding(horizontal = P.itemPaddingH, vertical = P.itemPaddingV),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(item.text, Modifier.weight(1f), style = TextStyle(fontSize = P.textSize, color = color), maxLines = 1)
        if (item.checked) {
            Spacer(Modifier.width(8.dp))
            Check(color, Modifier.size(P.iconSize))
        }
    }
}

/** 勾号：线宽 1.4/24 视口，圆头（spec 01 §6 的图标线宽规律）。 */
@Composable
private fun Check(color: Color, modifier: Modifier) = Canvas(modifier) {
    val u = size.minDimension / 24f
    val stroke = 1.6f * u
    drawLine(color, Offset(5f * u, 12.5f * u), Offset(10f * u, 17.5f * u), stroke, StrokeCap.Round)
    drawLine(color, Offset(10f * u, 17.5f * u), Offset(19.5f * u, 7f * u), stroke, StrokeCap.Round)
}

/**
 * 在锚点下方 8dp、右对齐；下方放不下就翻到上方（避开状态栏 16dp、导航栏 32dp）。
 * 弹窗四周多了一圈给阴影用的透明边（[P.fallbackElevation]），定位按里面那张卡算。
 */
private class MenuPosition(private val d: Density, private val onSide: (Boolean) -> Unit) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val gap = with(d) { P.anchorGap.roundToPx() }
        val top = with(d) { P.screenMarginTop.roundToPx() }
        val bottom = with(d) { P.screenMarginBottom.roundToPx() }
        val room = with(d) { P.fallbackElevation.roundToPx() }
        val w = popupContentSize.width - room * 2
        val h = popupContentSize.height - room * 2
        val x = (anchorBounds.right - w).coerceIn(0, (windowSize.width - w).coerceAtLeast(0))
        val fitsBelow = anchorBounds.bottom + gap + h <= windowSize.height - bottom
        onSide(fitsBelow)
        val y = if (fitsBelow) anchorBounds.bottom + gap else (anchorBounds.top - gap - h).coerceAtLeast(top)
        return IntOffset(x - room, y - room)
    }
}
