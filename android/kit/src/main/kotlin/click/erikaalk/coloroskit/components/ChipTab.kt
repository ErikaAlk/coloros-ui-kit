package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.material.CoMaterialSurface
import click.erikaalk.coloroskit.bridge.MaterialState
import click.erikaalk.coloroskit.bridge.chipTabMaterial
import click.erikaalk.coloroskit.motion.coTouchMotion
import click.erikaalk.coloroskit.tokens.CoTokens

/** COUIChipTab 的材质关闭外观。选中项随父级状态更新，并自动滚入可见区域。 */
@Composable
fun CoChipTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    require(tabs.isNotEmpty() && selectedIndex in tabs.indices)
    Row(modifier.selectableGroup().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(CoTokens.ChipTab.gap)) {
        tabs.forEachIndexed { index, text ->
            val requester = remember { BringIntoViewRequester() }
            LaunchedEffect(selectedIndex) { if (index == selectedIndex) requester.bringIntoView() }
            CoChipTab(text, index == selectedIndex, { onSelected(index) }, Modifier.bringIntoViewRequester(requester), enabled)
        }
    }
}

@Composable
fun CoChipTab(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val t = CoTokens.ChipTab
    val c = CoTokens.Color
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
        modifier = modifier.heightIn(min = t.height).widthIn(min = CoTokens.Chip.minWidth, max = CoTokens.Chip.maxWidth)
        .coTouchMotion(enabled = enabled).clip(CoCapsuleShape)
        .then(if (nativeStroke) Modifier else Modifier.border(t.strokeWidth, stroke, CoCapsuleShape))
        .selectable(selected, remember { MutableInteractionSource() }, indication = null, enabled = enabled, role = Role.Tab, onClick = onClick)
        ) {
        BasicText(text, Modifier.align(Alignment.Center).padding(horizontal = CoTokens.Chip.paddingH), maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = TextStyle(fontSize = t.textSize, fontWeight = FontWeight.Medium, color = if (enabled) c.label1.current else c.label3.current))
    }
}
