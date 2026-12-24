package click.erikaalk.coloroskit.components

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import click.erikaalk.coloroskit.tokens.CoTokens
import click.erikaalk.coloroskit.LocalEnhancedReadability
import kotlinx.coroutines.launch

/**
 * 键盘焦点环（spec 13 §5）：外接键盘聚焦时在控件内侧画 2dp 的 label1 实线，触控和鼠标点击不出现
 * （触控模式下 clickable 不进入焦点）。画在内侧是因为多数控件会被自身的 clip 或所在卡片裁掉外圈。
 */
@Composable
fun coFocusIndication(shape: Shape = CircleShape): IndicationNodeFactory? {
    if (!LocalEnhancedReadability.current) return null
    val color = CoTokens.Color.label1.current
    return remember(shape, color) { CoFocusIndication(shape, color) }
}

private data class CoFocusIndication(val shape: Shape, val color: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = FocusRingNode(interactionSource, shape, color)
}

private class FocusRingNode(private val source: InteractionSource, private val shape: Shape, private val color: Color) : Modifier.Node(), DrawModifierNode {
    private var focused = false
    private var outline: Outline? = null
    private var outlineSize = Size.Unspecified

    override fun onAttach() {
        coroutineScope.launch {
            val active = mutableListOf<FocusInteraction.Focus>()
            source.interactions.collect { i ->
                when (i) {
                    is FocusInteraction.Focus -> active.add(i)
                    is FocusInteraction.Unfocus -> active.remove(i.focus)
                }
                if (focused != active.isNotEmpty()) {
                    focused = active.isNotEmpty()
                    invalidateDraw()
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (!focused) return
        val width = CoTokens.Desktop.focusWidth.toPx()
        val inner = Size(size.width - width, size.height - width)
        if (outline == null || outlineSize != inner) {
            outline = shape.createOutline(inner, layoutDirection, this)
            outlineSize = inner
        }
        translate(width / 2, width / 2) { drawOutline(outline!!, color, style = Stroke(width)) }
    }
}
