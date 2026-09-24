package click.erikaalk.coloroskit.material

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import click.erikaalk.coloroskit.tokens.CoSpring
import click.erikaalk.coloroskit.tokens.CoTokens

/**
 * COUIMaskEffectDrawable 的按压蒙层：按下时 couiColorPress 渐显（弹簧），松手时若进度不足 [minProgress]，
 * 先补到这里再淡出，保证快速点击也看得见。
 */
@Composable
fun CoPressMask(interaction: InteractionSource, shape: Shape, spring: CoSpring, minProgress: Float, modifier: Modifier = Modifier) {
    val pressed by interaction.collectIsPressedAsState()
    val a = remember { Animatable(0f) }
    LaunchedEffect(pressed) {
        if (pressed) a.animateTo(1f, spring.spec())
        else {
            if (a.value < minProgress) a.animateTo(minProgress, spring.spec())
            a.animateTo(0f, spring.spec())
        }
    }
    val mask = CoTokens.Color.press.current
    Box(modifier.background(mask.copy(alpha = mask.alpha * a.value), shape))
}
