package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlin.math.PI
import kotlin.math.sin

private val K = CoTokens.Checkbox

enum class CoCheckState { Off, Partial, On }

/**
 * ColorOS 17 复选框（COUICheckBox，spec 05 §3）。三态；点击时未选 / 半选 → 全选，全选 → 未选（由调用方在 [onClick] 里改状态）。
 * 动效：300ms cubic(0.3,0,0.1,1)；选中时先放大到 1.08 倍，前 150ms 填充淡入，对勾按路径画出。没有振动与材质（与 COUI 一致）。
 */
@Composable
fun CoCheckBox(state: CoCheckState, onClick: (() -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = CoTokens.Color
    val checked = state != CoCheckState.Off
    val progress = remember { Animatable(if (checked) 1f else 0f) }
    val ease = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)
    LaunchedEffect(checked) { progress.animateTo(if (checked) 1f else 0f, tween(K.duration, easing = ease)) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press = remember { Animatable(0f) }
    LaunchedEffect(pressed) { press.animateTo(if (pressed) 1f else 0f, CoTokens.List.pressMask.spec()) }

    val primary = coThemeColor.let { if (enabled) it.primary.current else it.primaryDisabled.current }
    val outline = if (enabled) K.uncheckedColor.current else K.uncheckedDisabled.current
    val mark = if (enabled) coThemeColor.onPrimary.current else K.markDisabled.current
    val pressColor = c.press.current
    val toggle = when (state) { CoCheckState.Off -> ToggleableState.Off; CoCheckState.Partial -> ToggleableState.Indeterminate; CoCheckState.On -> ToggleableState.On }

    Canvas(
        modifier.size(K.iconSize).then(
            if (onClick != null) Modifier.triStateToggleable(toggle, interaction, indication = null, enabled = enabled, role = Role.Checkbox, onClick = onClick)
            // 只显示（行尾，整行接勾选）时不挂可点节点：禁用的 toggleable 也会吃掉落在它上面的点击，行收不到（拾笺多选发现）
            else Modifier.semantics { role = Role.Checkbox; toggleableState = toggle; if (!enabled) disabled() },
        ),
    ) {
        // 状态层：圆形，半径 20dp
        if (press.value > 0f) drawCircle(pressColor.copy(alpha = pressColor.alpha * press.value), 20.dp.toPx())
        val p = progress.value
        val fill = (p * 2f).coerceIn(0f, 1f) // 选中：前半程填充淡入；取消：后半程淡出
        val s = if (checked) 1f + (K.scalePeak - 1f) * sin(PI.toFloat() * p) else 1f
        scale(s) {
            val boxOff = K.boxUnchecked.toPx()
            val boxOn = K.boxChecked.toPx()
            val box = boxOff + (boxOn - boxOff) * fill
            val r = K.radiusUnchecked.toPx() + (K.radiusChecked.toPx() - K.radiusUnchecked.toPx()) * fill
            val tl = Offset((size.width - box) / 2f, (size.height - box) / 2f)
            if (fill < 1f) {
                val sw = K.stroke.toPx()
                drawRoundRect(outline.copy(alpha = outline.alpha * (1f - fill)), tl + Offset(sw / 2, sw / 2), Size(box - sw, box - sw), CornerRadius(r), style = Stroke(sw))
            }
            if (fill > 0f) drawRoundRect(primary.copy(alpha = primary.alpha * fill), tl, Size(box, box), CornerRadius(r))
            val u = size.minDimension / 24f
            if (state == CoCheckState.Partial) {
                val w = K.dashWidth.toPx()
                val h = K.dashHeight.toPx()
                drawRoundRect(mark.copy(alpha = mark.alpha * fill), Offset((size.width - w) / 2, (size.height - h) / 2), Size(w, h), CornerRadius(h / 2))
            } else if (p > 0f) {
                // 对勾按路径长度裁剪（AVD 的 trim）
                val full = Path().apply { moveTo(7.2f * u, 12.4f * u); lineTo(10.6f * u, 15.6f * u); lineTo(16.8f * u, 8.8f * u) }
                val pm = PathMeasure().apply { setPath(full, false) }
                val seg = Path()
                pm.getSegment(0f, pm.length * p, seg, true)
                drawPath(seg, mark, style = Stroke(K.markStroke.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/** 两态便捷写法。 */
@Composable
fun CoCheckBox(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) =
    CoCheckBox(if (checked) CoCheckState.On else CoCheckState.Off, onCheckedChange?.let { { it(!checked) } }, modifier, enabled)
