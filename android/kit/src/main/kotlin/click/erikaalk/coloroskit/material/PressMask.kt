package click.erikaalk.coloroskit.material

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import click.erikaalk.coloroskit.tokens.CoSpring
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.flow.collectLatest

/**
 * 按压蒙层该动到哪。null 表示不管它（悬停、焦点这类交互）。
 * - 按下：渐显到 1；
 * - 松手（点击成立）：进度不足 [minProgress] 先补到这里再淡出，保证快速点击也看得见；
 * - 取消（手指开始滚动）：直接淡出，**不补**——补的话一滑，手指底下那行就闪一下。
 */
fun pressMaskTargets(interaction: Interaction, current: Float, minProgress: Float): List<Float>? = when (interaction) {
    is PressInteraction.Press -> listOf(1f)
    is PressInteraction.Release -> if (current < minProgress) listOf(minProgress, 0f) else listOf(0f)
    is PressInteraction.Cancel -> listOf(0f)
    else -> null
}

/**
 * COUIMaskEffectDrawable 的按压蒙层（couiColorPress，弹簧）。
 *
 * 只对真实的按下 / 松手 / 取消起反应。以前按「是否按下」这个状态驱动，首次组合时状态是「没按下」，
 * 会走一遍松手逻辑：先补到 70% 再淡出——列表里每一行一进屏幕就闪一下，快速滚动时几十行同时跑动画、
 * 逐帧重组，滚动也跟着卡（2026-09-25 用户反馈）。进度在绘制阶段读，动画只重画这一块。
 */
@Composable
fun CoPressMask(interaction: InteractionSource, shape: Shape, spring: CoSpring, minProgress: Float, modifier: Modifier = Modifier) {
    if (!pageAcceptsPressFeedback()) return
    val a = remember { Animatable(0f) }
    LaunchedEffect(interaction) {
        interaction.interactions.collectLatest { i ->
            pressMaskTargets(i, a.value, minProgress)?.forEach { a.animateTo(it, spring.spec()) }
        }
    }
    val mask = CoTokens.Color.press.current
    Box(
        modifier.drawBehind {
            val p = a.value
            if (p > 0f) drawOutline(shape.createOutline(size, layoutDirection, this), mask.copy(alpha = mask.alpha * p))
        },
    )
}
