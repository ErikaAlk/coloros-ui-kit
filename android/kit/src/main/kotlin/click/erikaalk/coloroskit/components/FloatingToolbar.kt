package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import click.erikaalk.coloroskit.bridge.SystemMaterial
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.material.CoMaterialSurface
import click.erikaalk.coloroskit.material.SpotlightSpec
import click.erikaalk.coloroskit.material.coSpotlight
import click.erikaalk.coloroskit.motion.coTouchMotion
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val F = CoTokens.FloatingToolbar

/** 浮动工具栏的一项：给 [icon] 是图标项（44×40dp，[label] 作读屏描述），不给就是文字项（16sp medium，宽 52–200dp）。
 * [key] 标识增删动画中的同一项，组内唯一，默认取 [label]；标签会变化时传入稳定标识。
 */
class CoToolbarAction(
    val label: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val icon: (@Composable (tint: Color) -> Unit)? = null,
    val key: Any = label,
)

enum class CoToolbarArrangement { Spread, Packed }

/**
 * 浮动工具栏（COUIBottomFloatingToolbar，spec 03 §3）：非导航的底部操作栏，比如阅读器的上一章 / 目录 / 下一章、相机的模式切换。
 * [groups] 每组是一颗材质胶囊（最多 3 组，每组最多 7 项），胶囊高 44dp，项间距 4dp；组之间至少 16dp，[arrangement] 为 Spread 时两端对齐。
 * 胶囊材质、跟手、光斑与悬浮底栏相同；整栏从底下缩放出现 (0.4, 0.5)、消失 (0, 0.25)，要一直放在组合里用 [visible] 切换。
 * 导航用 [CoFloatingNavigationBar]，多选操作用 [CoFloatingEditToolbar]。
 */
@Composable
fun CoFloatingToolbar(
    groups: List<List<CoToolbarAction>>,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    arrangement: CoToolbarArrangement = CoToolbarArrangement.Spread,
) {
    val shown by animateFloatAsState(if (visible) 1f else 0f, (if (visible) F.show else F.hide).spec(), label = "toolbar")
    if (!visible && shown <= 0.001f) return
    val c = CoTokens.Color
    Row(
        modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .heightIn(min = F.minHeight)
            .padding(horizontal = F.marginH),
        horizontalArrangement = if (arrangement == CoToolbarArrangement.Spread && groups.size > 1) Arrangement.SpaceBetween
        else Arrangement.spacedBy(F.groupGap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        groups.take(3).forEach { group ->
            ToolbarGroup(group.take(7), visible, shown)
        }
    }
}

@Composable
private fun ToolbarGroup(items: List<CoToolbarAction>, visible: Boolean, shown: Float) {
    val keys = items.map { it.key }
    require(keys.distinct().size == keys.size) { "工具栏项的 key 必须唯一" }
    var entries by remember { mutableStateOf(items) }
    var targets by remember { mutableStateOf(keys.toSet()) }
    var starts by remember { mutableStateOf(keys.associateWith { 1f }) }
    val progress = remember { Animatable(1f) }
    val gap = remember { Animatable(0f) }
    var direction by remember { mutableStateOf(1f) }
    var insetFrom by remember { mutableStateOf(if (items.size <= 1) 0f else 1f) }
    var insetTo by remember { mutableStateOf(insetFrom) }
    fun fraction(key: Any): Float {
        val from = starts[key] ?: 0f
        return (from + ((if (key in targets) 1f else 0f) - from) * progress.value).coerceAtLeast(0f)
    }
    LaunchedEffect(keys) {
        if (entries.map { it.key } == keys && progress.value == 1f) return@LaunchedEffect
        val previous = entries.associate { it.key to fraction(it.key) }
        insetFrom += (insetTo - insetFrom) * progress.value.coerceIn(0f, 1f)
        insetTo = if (items.size <= 1) 0f else 1f
        val removed = entries.filter { it.key !in keys }
        val merged = items.toMutableList()
        removed.forEach { old ->
            val oldIndex = entries.indexOf(old)
            merged.add(oldIndex.coerceAtMost(merged.size), old)
        }
        direction = if (items.size < targets.size) 1f else -1f
        starts = merged.associate { it.key to (previous[it.key] ?: 0f) }
        targets = keys.toSet()
        entries = merged
        progress.snapTo(0f)
        gap.animateTo(F.itemGapExtra, tween(F.itemPendingDuration, easing = LinearEasing))
        coroutineScope {
            launch { gap.animateTo(0f, tween(F.itemPendingDuration, easing = LinearEasing)) }
            launch { progress.animateTo(1f, F.itemTransition.spec()) }
        }
        entries = items
    }
    val c = CoTokens.Color
    val anyEnabled = items.any { it.enabled }
    val animating = progress.value != 1f || gap.value != 0f
            CoMaterialSurface(
                material = { ctx, dark -> SystemMaterial.Presets.floatingBar(ctx, dark) },
                fallbackColor = c.bar.current,
                shape = CoCapsuleShape,
                fallbackElevation = CoTokens.Shadow.FallbackLevel2.elevation,
                fallbackShadowColor = CoTokens.Shadow.FallbackLevel2.color,
                modifier = Modifier.height(F.height)
                    .graphicsLayer { scaleX = shown; scaleY = shown; alpha = shown.coerceIn(0f, 1f) }
                    .coTouchMotion(enabled = anyEnabled && visible && !animating)
                    .coSpotlight(SpotlightSpec.OpaqueMedium2, CoCapsuleShape, enabled = anyEnabled && visible),
            ) {
                Row(
                    Modifier.align(Alignment.Center).padding(horizontal = F.backgroundInset * (insetFrom + (insetTo - insetFrom) * progress.value.coerceIn(0f, 1f))),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    entries.forEachIndexed { index, old ->
                        val item = items.firstOrNull { it.key == old.key } ?: old
                        val amount = fraction(old.key)
                        val preceding = entries.take(index).sumOf { fraction(it.key).toDouble() }.toFloat().coerceAtMost(1f)
                        Spacer(Modifier.width(F.itemGap * (1f + direction * gap.value) * amount.coerceAtMost(1f) * preceding))
                        Box(Modifier.layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints.copy(minWidth = 0))
                            val width = (placeable.width * amount).roundToInt().coerceAtLeast(0)
                            layout(width, placeable.height) { placeable.placeRelative((width - placeable.width) / 2, 0) }
                        }.graphicsLayer { scaleX = amount; scaleY = amount; alpha = amount.coerceIn(0f, 1f) }) {
                            ToolbarItem(item, visible && old.key in keys && amount > 0f)
                        }
                    }
                }
            }
}

@Composable
private fun ToolbarItem(a: CoToolbarAction, active: Boolean) {
    val c = CoTokens.Color
    val tint = if (a.enabled) c.label1.current else c.label3.current
    val click = Modifier.clickable(remember { MutableInteractionSource() }, indication = null, enabled = a.enabled && active, role = Role.Button, onClick = a.onClick)
    if (a.icon != null) {
        Box(Modifier.widthIn(min = F.itemMinWidth).height(F.itemHeight).then(click).semantics { contentDescription = a.label }, contentAlignment = Alignment.Center) {
            Box(Modifier.size(F.iconSize)) { a.icon.invoke(tint) }
        }
    } else {
        Box(Modifier.widthIn(min = F.textMinWidth, max = F.textMaxWidth).height(F.itemHeight).then(click), contentAlignment = Alignment.Center) {
            BasicText(a.label, Modifier.padding(horizontal = F.textPaddingH), maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = F.text.toTextStyle().copy(color = tint))
        }
    }
}
