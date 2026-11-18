package click.erikaalk.coloroskit.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.material.CoPressMask
import click.erikaalk.coloroskit.motion.coTouchMotion
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlin.math.roundToInt

/** COUINumericKeyboard 的三列四行数字布局。两侧操作由应用提供文字或图标，回调在有效点击抬手时触发。 */
@Composable
fun CoNumericKeyboard(
    onDigit: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leftAction: (@Composable () -> Unit)? = null,
    onLeftAction: (() -> Unit)? = null,
    rightAction: (@Composable () -> Unit)? = null,
    onRightAction: (() -> Unit)? = null,
) {
    require((leftAction == null) == (onLeftAction == null) && (rightAction == null) == (onRightAction == null))
    val t = CoTokens.NumericKeyboard
    val view = LocalView.current
    val fontSize = with(LocalDensity.current) { t.numberSize.toSp() }
    Layout(modifier = modifier, content = {
    Column(Modifier.width(t.width).height(t.height), verticalArrangement = Arrangement.SpaceBetween) {
        repeat(t.rows) { row ->
            Row(Modifier.width(t.width), horizontalArrangement = Arrangement.SpaceBetween) {
                repeat(t.columns) { col ->
                    val digit = if (row < t.rows - 1) row * t.columns + col + 1 else if (col == 1) 0 else null
                    val side = if (col == 0) leftAction else rightAction
                    val action = if (digit != null) ({ onDigit(digit) }) else if (col == 0) onLeftAction else onRightAction
                    val interaction = remember { MutableInteractionSource() }
                    val click = if (action == null) Modifier else Modifier.clickable(interaction, indication = null, enabled = enabled, role = Role.Button) {
                            view.performHapticFeedback(t.haptic)
                            action()
                        }
                    Box(Modifier.size(t.keySize).coTouchMotion(enabled = enabled && action != null).clip(CoCapsuleShape)
                        .then(click), contentAlignment = Alignment.Center) {
                        if (digit != null) BasicText(digit.toString(), Modifier.offset(y = -t.numberOffsetY),
                            style = TextStyle(fontSize = fontSize, color = if (enabled) CoTokens.Color.label1.current else CoTokens.Color.label3.current))
                        else side?.invoke()
                        CoPressMask(interaction, CoCapsuleShape, CoTokens.Button.pressMask, CoTokens.Button.pressMaskMinProgress, Modifier.matchParentSize())
                    }
                }
            }
        }
    }
    }) { measurables, constraints ->
        val naturalWidth = t.width.roundToPx()
        val naturalHeight = t.height.roundToPx()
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
