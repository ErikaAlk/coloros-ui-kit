package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.zIndex
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay

/** ChipTab 页面联动容器：保留访问过的页面，退场 (0,0.2)，延迟150ms后入场 (0,0.3)。容器需有明确高度。 */
@Composable
fun CoChipTabPages(selectedIndex: Int, pageCount: Int, modifier: Modifier = Modifier, page: @Composable (Int) -> Unit) {
    require(pageCount > 0 && selectedIndex in 0 until pageCount)
    val visited = remember(pageCount) { mutableStateListOf(selectedIndex) }
    val first = remember(pageCount) { selectedIndex }
    LaunchedEffect(selectedIndex, pageCount) { if (selectedIndex !in visited) visited.add(selectedIndex) }
    Box(modifier) {
        visited.forEach { index -> key(index) {
            val active = index == selectedIndex
            val alpha = remember { Animatable(if (index == first) 1f else 0f) }
            LaunchedEffect(active) {
                if (active) {
                    if (alpha.value < 1f) { alpha.snapTo(0f); delay(CoTokens.ChipTab.pageDelay.toLong()) }
                    alpha.animateTo(1f, CoTokens.ChipTab.pageIn.spec())
                } else alpha.animateTo(0f, CoTokens.ChipTab.pageOut.spec())
            }
            Box(Modifier.fillMaxSize().zIndex(if (active) 1f else 0f)
                .layout { measurable, constraints ->
                    val child = measurable.measure(constraints)
                    layout(child.width, child.height) { if (active || alpha.value > 0f) child.place(0, 0) }
                }
                .graphicsLayer { this.alpha = alpha.value.coerceIn(0f, 1f) }
                .then(if (active) Modifier.pointerInput(Unit) { awaitCancellation() } else Modifier.clearAndSetSemantics {})) {
                page(index)
            }
        } }
    }
}
