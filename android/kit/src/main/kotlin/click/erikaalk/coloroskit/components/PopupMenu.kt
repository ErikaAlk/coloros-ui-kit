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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import click.erikaalk.coloroskit.bridge.MaterialState
import click.erikaalk.coloroskit.bridge.ShadowEdge
import click.erikaalk.coloroskit.bridge.SystemMaterial
import click.erikaalk.coloroskit.material.CoSmoothShape
import click.erikaalk.coloroskit.material.CoWindowBlurBackground
import click.erikaalk.coloroskit.material.coShadowEdge
import click.erikaalk.coloroskit.tokens.CoTokens
import click.erikaalk.coloroskit.tokens.LocalCoDark
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private val P = CoTokens.PopupMenu

/** [divided] 为 true 时在这一项上方画分割线，用来隔开两组选项。 */
class CoMenuItem(val text: String, val checked: Boolean = false, val enabled: Boolean = true, val divided: Boolean = false, val onClick: () -> Unit)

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
    var maxHeight by remember { mutableStateOf(Dp.Infinity) }
    var maxWidth by remember { mutableStateOf(Dp.Infinity) }
    var hidden by remember { mutableStateOf(false) }
    // 统一定位规则（spec 12 §2）：下方右对齐，放不下翻到上方，两侧都不够就限高滚动；宽度不超过可用区（折叠屏上为锚点所在的一半）；四周透明边按阴影留
    val area = rememberCoFloatingArea()
    val provider = remember(density, area) {
        CoFloatingPositionProvider(density, CoFloatingSide.Bottom, CoFloatingAlign.End, P.anchorGap, outset = P.fallbackElevation, area = area) {
            below = it.side == CoFloatingSide.Bottom
            maxHeight = with(density) { it.maxHeight.toDp() }
            maxWidth = with(density) { it.maxWidth.toDp() }
            hidden = it.hidden
        }
    }
    // 没有可用空间时（键盘盖住了锚点所在的分区）立即移除弹窗并请求关闭：可聚焦的弹窗不能留着接走点击和键盘焦点
    LaunchedEffect(hidden) {
        if (hidden) {
            showing = false
            onDismissRequest()
        }
    }
    if (hidden) return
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
                .testTag("co-popup-menu")
                .widthIn(min = minOf(P.minWidth, maxWidth), max = minOf(P.maxWidth, maxWidth))
                .heightIn(max = maxHeight)
                .width(IntrinsicSize.Max),
        ) {
            CoWindowBlurBackground(SystemMaterial.Presets.popupWindow(dark), with(density) { P.cornerRadius.toPx() }) { blurred = it }
            if (!blurred) Box(Modifier.matchParentSize().shadow(P.fallbackElevation, shape).background(CoTokens.Color.surfaceTop.current, shape))
            // 开模糊时 COUI 在列表下方画软件边缘光（EDGE_2 + SHADOW_2）
            val stroke = MaterialState.strokeEnabled(LocalContext.current)
            Column(
                Modifier.fillMaxWidth()
                    .coShadowEdge(ShadowEdge.WINDOW, ShadowEdge.popupStroke(dark), P.cornerWeight, P.cornerRadius, enabled = blurred && stroke)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = P.listPaddingV),
            ) {
                items.forEach { item ->
                    if (item.divided) Box(Modifier.fillMaxWidth().padding(horizontal = P.itemPaddingH).height(P.divider).background(CoTokens.Color.divider.current))
                    MenuRow(item) { item.onClick(); onDismissRequest() }
                }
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
            .clickable(remember { MutableInteractionSource() }, indication = coFocusIndication(RoundedCornerShape(P.cornerRadius)), enabled = item.enabled, onClick = onClick)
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
