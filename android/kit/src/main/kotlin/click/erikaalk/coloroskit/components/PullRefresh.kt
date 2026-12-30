package click.erikaalk.coloroskit.components

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val PR = CoTokens.PullRefresh

/**
 * 下拉刷新（COUI 没有，本库自有规范，spec 06 §13.1）：列表到顶后继续下拉，内容整体下移，阻力与 COUI 越界回弹相同（位移 × 0.4 × (1 − 已拉 / 容器高)）；
 * 顶部露出的空间里画环形进度，拉过 72dp 进度满、振动一次，松手即回调 [onRefresh]，内容停在 64dp 处显示加载圈；
 * [refreshing] 变回 false 后弹回原位（过阻尼，无回冲）。没拉够就松手直接弹回。只能包一个纵向滚动容器（LazyColumn、verticalScroll）。
 * 和顶栏一起用时整页包住列表（内容照常滚到顶栏下面），[indicatorTop] 传 状态栏 + 顶栏高度：拉开的空间和加载圈从顶栏下缘开始算。
 */
@Composable
fun CoPullRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    indicatorTop: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val trigger = with(density) { PR.trigger.toPx() }
    val hold = with(density) { PR.hold.toPx() }
    val refresh by rememberUpdatedState(onRefresh)
    val isRefreshing by rememberUpdatedState(refreshing)
    val on by rememberUpdatedState(enabled)

    LaunchedEffect(refreshing) {
        if (refreshing) { if (offset.value < hold) offset.animateTo(hold, PR.settle.spec()) }
        else offset.animateTo(0f, PR.settle.spec())
    }

    BoxWithConstraints(modifier) {
        val range = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val connection = remember(range) {
            object : NestedScrollConnection {
                var crossed = false
                // 已经拉下来时往上划：先收回下拉距离，再让列表滚
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (source != NestedScrollSource.UserInput || available.y >= 0f || offset.value <= 0f || isRefreshing) return Offset.Zero
                    val take = maxOf(available.y, -offset.value)
                    scope.launch { offset.snapTo(offset.value + take) }
                    return Offset(0f, take)
                }

                // 列表到顶后剩下的下拉量：按越界阻力换成下拉距离
                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (!on || source != NestedScrollSource.UserInput || available.y <= 0f || isRefreshing) return Offset.Zero
                    val gain = CoTokens.List.overscrollGain * (1f - offset.value / range)
                    val next = (offset.value + available.y * gain).coerceAtMost(range)
                    if (!crossed && next >= trigger) { crossed = true; view.performHapticFeedback(308) }
                    if (next < trigger) crossed = false
                    scope.launch { offset.snapTo(next) }
                    return Offset(0f, available.y)
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (isRefreshing || offset.value <= 0f) return Velocity.Zero
                    crossed = false
                    if (offset.value >= trigger) {
                        refresh()
                        offset.animateTo(hold, PR.settle.spec())
                        // 刷新可能在一帧内开始并结束，此时 refreshing 没有变化，由这里弹回
                        if (!isRefreshing) offset.animateTo(0f, PR.settle.spec())
                    } else offset.animateTo(0f, PR.settle.spec())
                    return available
                }
            }
        }
        Box(Modifier.nestedScroll(connection)) {
            Box(Modifier.offset { IntOffset(0, offset.value.roundToInt()) }) { content() }
            val p = offset.value
            if (p > 0f || refreshing) {
                Box(
                    Modifier.fillMaxWidth()
                        .offset { IntOffset(0, (indicatorTop.toPx() + p / 2 - CoTokens.Progress.ringLarge.toPx() / 2).roundToInt()) }
                        .graphicsLayer { alpha = (p / hold).coerceIn(0f, 1f) }
                        .semantics { contentDescription = if (refreshing) "正在刷新" else "下拉刷新" },
                    contentAlignment = Alignment.TopCenter,
                ) {
                    if (refreshing) CoLoading(large = true) else CoCircleProgress((p / trigger).coerceIn(0f, 1f), large = true)
                }
            }
        }
    }
}
