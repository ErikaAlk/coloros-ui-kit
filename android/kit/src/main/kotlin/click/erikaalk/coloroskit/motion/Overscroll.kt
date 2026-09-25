package click.erikaalk.coloroskit.motion

import androidx.compose.animation.core.animate
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * COUI 越界回弹（SpringOverScroller，spec 06 §6）：内容整体平移，拖拽增益 0.4 × (1 − 越界量 / 容器长)，松手过阻尼弹簧回位。
 * 替代 Android 12 起的拉伸越界：拉伸给内容套了离屏层，系统材质在离屏层里采样不到背后内容，会退化成实色。
 * 这里只改布局偏移，不开图层。CoTheme 已通过 LocalOverscrollFactory 全局提供。
 */
object CoOverscrollFactory : OverscrollFactory {
    override fun createOverscrollEffect(): OverscrollEffect = CoBounceOverscroll()
    override fun hashCode() = 0
    override fun equals(other: Any?) = other === this
}

internal class CoBounceOverscroll : OverscrollEffect {
    var offset by mutableStateOf(Offset.Zero)
    var size = IntSize.Zero

    override val isInProgress: Boolean get() = offset != Offset.Zero

    private fun gain(o: Float, len: Int) = CoTokens.List.overscrollGain * (1f - abs(o) / len.coerceAtLeast(1)).coerceAtLeast(0f)

    // 反向拖动先收回已有越界。返回 (新越界量, 消耗的 delta)
    private fun relax(o: Float, d: Float, len: Int): Pair<Float, Float> {
        if (o == 0f || d == 0f || sign(o) == sign(d)) return o to 0f
        val g = gain(o, len).coerceAtLeast(0.01f)
        return if (abs(d * g) >= abs(o)) 0f to -o / g else o + d * g to d
    }

    override fun applyToScroll(delta: Offset, source: NestedScrollSource, performScroll: (Offset) -> Offset): Offset {
        val (ox, cx) = relax(offset.x, delta.x, size.width)
        val (oy, cy) = relax(offset.y, delta.y, size.height)
        val relaxed = Offset(cx, cy)
        val consumed = performScroll(delta - relaxed)
        val leftover = delta - relaxed - consumed
        if (source != NestedScrollSource.UserInput) {
            offset = Offset(ox, oy)
            return relaxed + consumed
        }
        offset = Offset(ox + leftover.x * gain(ox, size.width), oy + leftover.y * gain(oy, size.height))
        return delta
    }

    override suspend fun applyToFling(velocity: Velocity, performFling: suspend (Velocity) -> Velocity) {
        // 越界中松手：直接回位，不再惯性滚动；否则惯性滚到头的剩余速度变成一次越界再回位。
        // performFling 返回的是「消耗了多少」（Compose OverscrollEffect 的约定），剩余 = 总速度 − 消耗。
        // 以前把返回值当成剩余：列表中间每次快速甩完，都拿整个甩动速度再弹一次（2026-09-25 真机录屏确认）
        val left = if (offset != Offset.Zero) velocity else velocity - performFling(velocity)
        if (offset == Offset.Zero && left == Velocity.Zero) return
        val spec = CoTokens.List.overscrollRelease.spec<Float>(0.5f)
        coroutineScope {
            launch { animate(offset.x, 0f, left.x, spec) { v, _ -> offset = offset.copy(x = v) } }
            launch { animate(offset.y, 0f, left.y, spec) { v, _ -> offset = offset.copy(y = v) } }
        }
    }

    override val node: DelegatableNode = BounceNode(this)
}

private class BounceNode(private val effect: CoBounceOverscroll) : Modifier.Node(), LayoutModifierNode {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val p = measurable.measure(constraints)
        effect.size = IntSize(p.width, p.height)
        return layout(p.width, p.height) { p.placeRelative(effect.offset.x.roundToInt(), effect.offset.y.roundToInt()) }
    }
}
