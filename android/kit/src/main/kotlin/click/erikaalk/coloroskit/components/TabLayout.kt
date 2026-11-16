package click.erikaalk.coloroskit.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlin.math.abs
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

private val T = CoTokens.TabLayout

/** OPLUS GRANULAR_SHORT_VIBRATE（spec 07 §8，Tab 选中时振动）；非 ColorOS 上退回 CLOCK_TICK。 */
private const val TAB_HAPTIC = 302

/**
 * ColorOS 17 TabLayout（COUITabLayout，spec 03 §8）。40dp 高，可横向滚动，两端 58dp 渐隐；无材质。
 * 选中项 Medium、PrimaryNeutral，其余 Regular、SecondNeutral；底部 2dp 指示条宽同文字（最小 32dp〔推〕）。
 * 切换时指示条在 min(300, 150 + 50 × 跨越项数) ms 内按 COUIEase 移过去，同时把选中项滚到可见区中间，振动一下。
 * [middle] 为 COUIMiddle 预设（间距 24dp），否则 COUISmall（20dp）。文字 16dp 不随系统字号缩放（照 COUI）。
 */
@Composable
fun CoTabLayout(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    middle: Boolean = false,
    enabled: Boolean = true,
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val scroll = rememberScrollState()
    val onSelectNow by rememberUpdatedState(onSelect)
    // 每个 tab 文字在 Row 里的位置和宽度（px），排版后回填
    val lefts = remember(tabs.size) { mutableStateListOf(*Array(tabs.size) { 0f }) }
    val widths = remember(tabs.size) { mutableStateListOf(*Array(tabs.size) { 0f }) }
    val x = remember { Animatable(0f) }
    val w = remember { Animatable(0f) }
    var placed by remember { mutableStateOf(false) }
    var lastIndex by remember { mutableStateOf(selectedIndex) }
    val minIndicator = with(density) { T.indicatorMinWidth.toPx() }
    val fade = with(density) { T.fadeEdge.toPx() }
    val gap = if (middle) T.gapMiddle else T.gapSmall
    val padPx = with(density) { T.paddingH.toPx() }

    fun target(i: Int): Pair<Float, Float> {
        val tw = widths.getOrElse(i) { 0f }
        val iw = maxOf(tw, minIndicator)
        return lefts.getOrElse(i) { 0f } + (tw - iw) / 2 to iw
    }

    LaunchedEffect(selectedIndex) {
        if (selectedIndex !in tabs.indices) return@LaunchedEffect
        val span = abs(selectedIndex - lastIndex)
        lastIndex = selectedIndex
        val ms = minOf(T.indicatorMax, T.indicatorBase + T.indicatorPerItem * span)
        // 选中项换字重后宽度会变：跟着排版结果走，collectLatest 从当前值接着动
        snapshotFlow { if (placed) target(selectedIndex) else null }.filterNotNull().collectLatest { (tx, tw) ->
            if (span == 0 || x.value == 0f && w.value == 0f) {
                x.snapTo(tx); w.snapTo(tw)
            } else coroutineScope {
                launch { x.animateTo(tx, T.ease.tween(ms)) }
                launch { w.animateTo(tw, T.ease.tween(ms)) }
                // 选中项滚到可见区中间（文字位置不含 Row 的左内边距，滚动量含）
                val viewport = scroll.viewportSize.toFloat()
                if (viewport > 0f) {
                    val center = padPx + lefts[selectedIndex] + widths[selectedIndex] / 2
                    val dest = (center - viewport / 2).coerceIn(0f, scroll.maxValue.toFloat())
                    launch { scroll.animateScrollTo(dest.toInt(), T.ease.tween(T.scrollDuration)) }
                }
            }
        }
    }

    val selectedColor = T.selectedText.current
    val normalColor = T.normalText.current
    val disabledColor = T.disabledText.current
    val indicatorColor = T.indicator.current
    val fontSize = with(density) { T.textSize.toSp() }
    Box(
        modifier
            .fillMaxWidth()
            .height(T.height)
            // 两端渐隐：离屏合成后用 DstIn 渐变压掉边缘，只在还能往那边滚时画
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                if (scroll.value > 0) drawRect(
                    Brush.horizontalGradient(0f to Color.Transparent, 1f to Color.Black, startX = 0f, endX = fade),
                    size = Size(fade, size.height), blendMode = BlendMode.DstIn,
                )
                if (scroll.value < scroll.maxValue) drawRect(
                    Brush.horizontalGradient(0f to Color.Black, 1f to Color.Transparent, startX = size.width - fade, endX = size.width),
                    topLeft = Offset(size.width - fade, 0f), size = Size(fade, size.height), blendMode = BlendMode.DstIn,
                )
            },
    ) {
        Row(
            Modifier
                .fillMaxHeight()
                .horizontalScroll(scroll)
                .padding(horizontal = T.paddingH)
                .selectableGroup()
                .drawWithContent {
                    drawContent()
                    if (placed && w.value > 0f) {
                        val h = T.indicatorHeight.toPx()
                        // 这层绘制在内边距之内，与 tab 的 positionInParent 同一坐标系
                        drawRoundRect(
                            indicatorColor, topLeft = Offset(x.value, size.height - h), size = Size(w.value, h),
                            cornerRadius = CornerRadius(h / 2),
                        )
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { i, label ->
                if (i > 0) Spacer(Modifier.width(gap))
                val selected = i == selectedIndex
                val color = when {
                    !enabled -> disabledColor
                    selected -> selectedColor
                    else -> normalColor
                }
                Box(
                    Modifier
                        .fillMaxHeight()
                        .widthIn(max = T.tabMaxWidth)
                        .onPlaced {
                            lefts[i] = it.positionInParent().x
                            widths[i] = it.size.width.toFloat()
                            if (i == tabs.lastIndex) placed = true
                        }
                        .clickable(remember { MutableInteractionSource() }, indication = null, enabled = enabled) {
                            if (i != selectedIndex) {
                                if (!view.performHapticFeedback(TAB_HAPTIC)) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelectNow(i)
                            }
                        }
                        .semantics { role = Role.Tab; this.selected = selected },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        label, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontSize = fontSize, color = color,
                            fontWeight = FontWeight(if (selected) T.selectedWeight else T.normalWeight),
                        ),
                    )
                }
            }
        }
    }
}
