package click.erikaalk.coloroskit.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.MotionDurationScale
import click.erikaalk.coloroskit.tokens.CoSpring
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sign

/** 各场景的进出场参数（spec 12 §1.4），名称与 Web 的 coMotion、Dart 的 CoMotionSpecs、桌面的 motion.SPECS 相同。 */
object CoMotionSpecs {
    val pressIn: CoSpring = CoTokens.TouchMotion.candyPress
    val pressOut: CoSpring = CoTokens.TouchMotion.candyRelease
    val state: CoSpring = CoTokens.Motion.Effects.medium
    val menuIn: CoSpring = CoTokens.PopupMenu.enterScale
    val menuOut: CoSpring = CoTokens.PopupMenu.exitScale
    val tipIn: CoSpring = CoTokens.ToolTip.enterScale
    val panelSettle: CoSpring = CoTokens.Panel.settle
    val layout: CoSpring = CoTokens.Motion.Spatial.medium
    val list: CoSpring = CoTokens.Motion.Effects.medium
    val snackIn: CoSpring = CoTokens.SnackBar.enter
    val snackOut: CoSpring = CoTokens.SnackBar.exit
}

/** 成组进场的延迟（毫秒）：前 limit 项错开，其余与最后一项同时出现。 */
fun coStagger(index: Int): Int = min(index, CoTokens.Motion.Stagger.limit - 1) * CoTokens.Motion.Stagger.step

/** 松手落点：按滚动减速推算，用来选吸附目标。[velocity] 与 [position] 同一长度单位，速度按每秒。 */
fun coProject(position: Float, velocity: Float, decay: Float = CoTokens.Motion.Gesture.projection): Float = position + velocity / 1000f * decay / (1f - decay)

/** 越界阻力：t(d) = M·(1 − 1/(1 + c·d/M))，与按压跟手的橡皮筋同一公式。 */
fun coRubber(distance: Float, max: Float, coefficient: Float = CoTokens.Motion.Gesture.rubber): Float =
    sign(distance) * max * (1f - 1f / (1f + coefficient * abs(distance) / max))

/** 系统关掉动画（动画时长缩放为 0）。 */
@Composable
fun coReducedMotion(): Boolean = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor == 0f
