package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.material.CoMaterialSurface
import click.erikaalk.coloroskit.material.SpotlightSpec
import click.erikaalk.coloroskit.material.coSpotlight
import click.erikaalk.coloroskit.bridge.MaterialState
import click.erikaalk.coloroskit.bridge.chipTabMaterial
import click.erikaalk.coloroskit.motion.coTouchMotion
import click.erikaalk.coloroskit.tokens.CoTokens

/** COUIChipTab 标签栏。选中项随父级状态更新，并自动滚入可见区域。 */
@Composable
fun CoChipTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icons: List<(@Composable (Color) -> Unit)?> = emptyList(),
    counts: List<String?> = emptyList(),
    redDots: Set<Int> = emptySet(),
    contentPadding: androidx.compose.ui.unit.Dp = CoTokens.List.cardMarginH,
) {
    require(tabs.isNotEmpty() && selectedIndex in tabs.indices)
    require((icons.isEmpty() || icons.size == tabs.size) && (counts.isEmpty() || counts.size == tabs.size) && redDots.all { it in tabs.indices })
    Row(modifier.selectableGroup().horizontalScroll(rememberScrollState()).padding(horizontal = contentPadding), horizontalArrangement = Arrangement.spacedBy(CoTokens.ChipTab.gap)) {
        tabs.forEachIndexed { index, text ->
            val requester = remember { BringIntoViewRequester() }
            LaunchedEffect(selectedIndex) { if (index == selectedIndex) requester.bringIntoView() }
            CoChipTab(text, index == selectedIndex, { onSelected(index) }, Modifier.bringIntoViewRequester(requester), enabled,
                icon = icons.getOrNull(index), count = counts.getOrNull(index), showRedDot = index in redDots)
        }
    }
}

@Composable
fun CoChipTab(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    icon: (@Composable (Color) -> Unit)? = null, count: String? = null, showRedDot: Boolean = false, iconOnly: Boolean = false) {
    require(!iconOnly || icon != null)
    val t = CoTokens.ChipTab
    val c = CoTokens.Color
    val foreground = if (enabled) c.label1.current else c.label3.current
    val spot = remember { CoTokens.ChipTab.Spotlight.let { SpotlightSpec(it.blend, it.intensity, it.radiusStart, it.radiusEnd, it.lightHeight, it.ambient, it.diffuse) } }
    val alpha by animateFloatAsState(if (selected) 1f else 0f, t.selection.spec(), label = "chipTab")
    val base = lerp(Color.Transparent, c.surfaceTop.current, alpha)
    val unchecked = t.uncheckedOverlay.current.let { it.copy(alpha = it.alpha * (1f - alpha)) }
    val checked = t.checkedOverlay.let { it.copy(alpha = it.alpha * alpha) }
    val stroke = t.stroke.current.let { it.copy(alpha = it.alpha * alpha) }
    val context = LocalContext.current
    var nativeStroke by remember(context) { mutableStateOf(MaterialState.strokeEnabled(context)) }
    DisposableEffect(context) {
        val stop = MaterialState.observe(context) { nativeStroke = MaterialState.strokeEnabled(context) }
        onDispose { stop() }
    }
    CoMaterialSurface(material = { context, dark -> chipTabMaterial(context, dark, alpha) },
        fallbackColor = checked.compositeOver(unchecked.compositeOver(base)), shape = CoCapsuleShape, keepFallbackWithoutBlur = true,
        modifier = modifier.heightIn(min = t.height).widthIn(min = if (iconOnly) t.height else CoTokens.Chip.minWidth, max = if (iconOnly) t.height else CoTokens.Chip.maxWidth)
        .coTouchMotion(enabled = enabled).coSpotlight(spot, CoCapsuleShape, enabled)
        .then(if (nativeStroke) Modifier else Modifier.border(t.strokeWidth, stroke, CoCapsuleShape))
        .selectable(selected, remember { MutableInteractionSource() }, indication = coFocusIndication(CoCapsuleShape), enabled = enabled, role = Role.Tab, onClick = onClick)
        .semantics { contentDescription = listOfNotNull(text, count?.takeUnless { iconOnly }, if (showRedDot && !iconOnly) "有新通知" else null).joinToString("，") }
        ) {
        Row(Modifier.align(Alignment.Center).padding(start = if (iconOnly) t.dotEndPadding else CoTokens.Chip.paddingH,
            end = if (showRedDot || iconOnly) t.dotEndPadding else CoTokens.Chip.paddingH).clearAndSetSemantics {}, verticalAlignment = Alignment.CenterVertically) {
            icon?.let { Box(Modifier.size(t.iconSize)) { it(foreground) }; if (!iconOnly) Spacer(Modifier.width(t.iconGap)) }
            if (!iconOnly) {
                BasicText(text, Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = TextStyle(fontSize = t.textSize, fontWeight = FontWeight.Medium, color = foreground))
                count?.let { Spacer(Modifier.width(t.countGap)); BasicText(it, Modifier.weight(1f, fill = false), maxLines = 1,
                    overflow = TextOverflow.Ellipsis, style = TextStyle(fontSize = t.countSize, color = c.label2.current)) }
                if (showRedDot) {
                    Spacer(Modifier.width(t.dotGap))
                    Box(Modifier.width(CoTokens.RedDot.dot).heightIn(min = t.height)) {
                        Box(Modifier.offset(y = t.dotTop).size(CoTokens.RedDot.dot).background(CoTokens.RedDot.bg.current, CoCapsuleShape))
                    }
                }
            }
        }
    }
}
