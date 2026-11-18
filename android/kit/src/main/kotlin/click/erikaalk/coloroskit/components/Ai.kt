package click.erikaalk.coloroskit.components

import android.icu.text.BreakIterator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import click.erikaalk.coloroskit.material.CoSmoothShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.LayoutDirection
import click.erikaalk.coloroskit.CoText
import click.erikaalk.coloroskit.tokens.CoTokens
import click.erikaalk.coloroskit.tokens.CoTypeStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import kotlin.math.ceil

private data class Letter(val end: Int, val start: Float)

private class StreamTimeline {
    var text by mutableStateOf<String?>(null)
    private val letters = mutableListOf<Letter>()
    private var firstOffset = 0
    private var settled = 0
    private val t = CoTokens.Ai
    private val ease = t.ease.easing

    fun update(next: String, now: Float, animateInitial: Boolean): Float {
        val old = text
        if (next == old) return maxOf(now, (letters.lastOrNull()?.start ?: now - t.fade) + t.fade)
        text = next
        if (old == null && !animateInitial || old != null && !next.startsWith(old)) {
            letters.clear()
            settled = 0
            return now
        }
        var offset = old?.length ?: 0
        var start = now
        val boundaries = BreakIterator.getCharacterInstance()
        if (!old.isNullOrEmpty()) {
            if (letters.isEmpty()) {
                boundaries.setText(old)
                offset = boundaries.preceding(old.length)
                start = now - t.fade
            } else {
                start = letters.removeAt(letters.lastIndex).start
                offset = letters.lastOrNull()?.end ?: firstOffset
                settled = minOf(settled, letters.size)
            }
        }
        if (letters.isEmpty()) firstOffset = offset
        boundaries.setText(next.substring(offset))
        var end = boundaries.next()
        while (end != BreakIterator.DONE) {
            letters.add(Letter(offset + end, start))
            start = maxOf(now, start + t.stagger)
            end = boundaries.next()
        }
        return maxOf(now, (letters.lastOrNull()?.start ?: now - t.fade) + t.fade)
    }

    fun frame(now: Float, ink: Color) = buildAnnotatedString {
        append(text.orEmpty())
        while (settled < letters.size && letters[settled].start + t.fade <= now) settled++
        if (settled == letters.size) return@buildAnnotatedString
        var offset = if (settled == 0) firstOffset else letters[settled - 1].end
        var i = settled
        while (i < letters.size && letters[i].start <= now) {
            val letter = letters[i++]
            val progress = ease.transform(((now - letter.start) / t.fade).coerceIn(0f, 1f))
            val color = lerp(Color.White, ink, (progress / t.colorPhase).coerceAtMost(1f)).copy(alpha = ink.alpha * progress)
            addStyle(SpanStyle(color = color), offset, letter.end)
            offset = letter.end
        }
        if (offset < length) addStyle(SpanStyle(color = Color.Transparent), offset, length)
    }
}

/** 接收累计正文。追加内容按字素淡入；替换和截短后直接显示新正文。 */
@Composable
fun CoStreamingText(text: String, modifier: Modifier = Modifier, style: CoTypeStyle = CoTokens.Type.bodyXL,
    color: Color = CoTokens.Color.label1.current, animateInitial: Boolean = true) {
    val timeline = remember { StreamTimeline().apply { update(text, 0f, animateInitial) } }
    val clock = remember { Animatable(0f) }
    LaunchedEffect(text) {
        val now = clock.value
        val end = timeline.update(text, now, animateInitial)
        if (end > now) clock.animateTo(end, tween(ceil(end - now).toInt(), easing = LinearEasing))
    }
    BasicText(timeline.frame(clock.value, color), modifier.clearAndSetSemantics {
        this.text = androidx.compose.ui.text.AnnotatedString(text)
        liveRegion = LiveRegionMode.Polite
    }, style = style.toTextStyle().copy(color = color))
}

@Composable
fun CoThinkingSection(text: String, expanded: Boolean, onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier, thinking: Boolean = true, completedLabel: String = "思考完成") {
    val t = CoTokens.Ai
    val shape = remember { CoSmoothShape(CoTokens.Radius.s, t.cornerWeight) }
    Column(modifier.fillMaxWidth().clip(shape).background(t.surface.current).padding(horizontal = t.insetH, vertical = t.insetV)) {
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { onExpandedChange(!expanded) }
            .semantics { stateDescription = coExpandState(expanded) }, verticalAlignment = Alignment.CenterVertically) {
            CoText(if (thinking) "深度思考中…" else completedLabel, Modifier.weight(1f)
                .padding(start = t.titleStart, end = t.titleEnd, top = t.titleVertical, bottom = t.titleVertical), style = CoTokens.Type.bodyM, maxLines = 1)
            CoExpandArrow(expanded)
        }
        if (expanded) {
            Spacer(Modifier.height(t.bodyGap))
            val line = t.rule.current
            CoStreamingText(text, Modifier.fillMaxWidth().drawBehind {
                val width = t.ruleWidth.toPx()
                val x = if (layoutDirection == LayoutDirection.Ltr) width / 2 else size.width - width / 2
                drawLine(line, Offset(x, 0f), Offset(x, size.height), width)
            }.padding(start = t.bodyInset + t.ruleWidth, end = t.bodyInset), CoTokens.Type.bodyXS, CoTokens.Color.label2.current, animateInitial = false)
        }
    }
}
