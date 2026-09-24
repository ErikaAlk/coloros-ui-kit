package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.tokens.CoTokens
import kotlinx.coroutines.launch

private val S = CoTokens.Segment

/**
 * ColorOS 17 分段按钮（COUISegmentButtonLayout，spec 05 §5）。高 40dp（[tiny] 32dp），各段等宽、至少 52dp。
 * 指示器位置弹簧 (0.1, 0.4)；按下时高度压到 0.9 倍 (0.5, 0.6)。按住拖动可跨段选中并振动 302，单击不振动。
 * ponytail: 指示器宽度的伸缩过冲（由短变长允许超出 7dp）和 4dp 橡皮筋没有做，段宽相等时看不出。
 */
@Composable
fun CoSegmentedButton(items: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, tiny: Boolean = false) {
    val c = CoTokens.Color
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val inset = if (tiny) S.indicatorInsetTiny else S.indicatorInset
    val onSelectState by rememberUpdatedState(onSelect)
    var visual by remember { mutableIntStateOf(selectedIndex) } // 拖动时指示器先跟手，松手才回调
    val x = remember { Animatable(selectedIndex.toFloat()) } // 指示器位置（段序号）
    val pressY = remember { Animatable(1f) }
    LaunchedEffect(selectedIndex) { visual = selectedIndex; x.animateTo(selectedIndex.toFloat(), S.move.spec()) }
    val indicator = S.indicator.current
    val shadow = S.shadow.current

    Box(
        modifier.fillMaxWidth().height(if (tiny) S.heightTiny else S.height).clip(CoCapsuleShape).background(S.bg.current)
            .pointerInput(items.size) {
                val n = items.size
                val segW = (size.width - 2 * inset.toPx()) / n
                fun indexAt(px: Float) = ((px - inset.toPx()) / segW).toInt().coerceIn(0, n - 1)
                awaitEachGesture {
                    val down = awaitFirstDown()
                    scope.launch { pressY.animateTo(S.pressScale, S.press.spec()) }
                    var i = indexAt(down.position.x)
                    var moved = false
                    while (true) {
                        val ch = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        val j = indexAt(ch.position.x)
                        if (j != i) {
                            i = j; moved = true; visual = j
                            view.performHapticFeedback(302) // 拖动跨段：OPLUS 振动，非 ColorOS 上无效果
                            scope.launch { x.animateTo(j.toFloat(), S.move.spec()) }
                        }
                    }
                    scope.launch { pressY.animateTo(1f, S.press.spec()) }
                    if (i != selectedIndex) onSelectState(i)
                    else if (moved) scope.launch { x.animateTo(i.toFloat(), S.move.spec()) }
                }
            },
    ) {
        val n = items.size
        Canvas(Modifier.matchParentSize()) {
            val ins = inset.toPx()
            val segW = (size.width - 2 * ins) / n
            val h = (size.height - 2 * ins) * pressY.value
            val top = (size.height - h) / 2
            val left = ins + x.value * segW
            val r = CornerRadius(h / 2)
            // 指示器阴影：从指示器顶部下移 2dp 起画
            drawRoundRect(shadow, Offset(left, top + S.shadowOffset.toPx()), Size(segW, h), r)
            drawRoundRect(indicator, Offset(left, top), Size(segW, h), r)
        }
        Row(Modifier.matchParentSize().padding(horizontal = inset), verticalAlignment = Alignment.CenterVertically) {
            items.forEachIndexed { i, label ->
                Box(
                    Modifier.weight(1f).widthIn(min = S.minSegmentWidth)
                        .semantics { role = Role.Button; selected = i == visual; if (i != selectedIndex) onClick { onSelectState(i); true } },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        label, Modifier.padding(horizontal = S.paddingH), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = TextStyle(fontSize = S.textSize, fontWeight = FontWeight(S.textWeight), color = c.label1.current),
                    )
                }
            }
        }
    }
}
