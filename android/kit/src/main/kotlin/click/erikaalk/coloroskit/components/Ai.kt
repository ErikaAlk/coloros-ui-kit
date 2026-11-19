package click.erikaalk.coloroskit.components

import android.animation.ValueAnimator
import android.icu.text.BreakIterator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import click.erikaalk.coloroskit.material.CoPressMask
import click.erikaalk.coloroskit.material.CoSmoothShape
import click.erikaalk.coloroskit.tokens.CoTokens
import click.erikaalk.coloroskit.tokens.CoTypeStyle
import kotlin.math.ceil

private val A = CoTokens.Ai

/** 一个字素：在正文里的结束位置，以及开始淡入的时刻（ms，按组件自己的时钟）。 */
private class Letter(val end: Int, val start: Float)

/**
 * 流式正文的时间线（短信 AgentCUIPrinterAnimTextView）：每个字素 200ms 淡入，相邻字素错开 20ms；
 * 新到的片段排在还没出完的字后面，不会和前一段同时冒出来。片段从上一段的最后一个字素重新切分，跨片段的表情、组合字符不会拆开。
 */
private class StreamTimeline {
    var text: String = ""
        private set
    var started = false
    private val letters = ArrayList<Letter>()
    private var firstOffset = 0 // letters[0] 之前的部分已经完整显示
    private var settled = 0     // letters[0 until settled] 已经淡入完毕

    /** 换成新正文，返回队列走完的时刻。追加时排队；替换、截短时直接整段显示。 */
    fun update(next: String, now: Float, animate: Boolean): Float {
        val old = text
        if (next == old) return end(now)
        text = next
        if (!animate || !next.startsWith(old)) { letters.clear(); settled = 0; firstOffset = next.length; return now }
        var offset: Int
        var start: Float
        if (letters.isEmpty()) {
            // 队列空：从旧正文最后一个字素起重新切分（它已经显示完，起点放在过去，不会再闪一次）
            offset = if (old.isEmpty()) 0 else BreakIterator.getCharacterInstance().run { setText(old); preceding(old.length) }.coerceAtLeast(0)
            start = if (old.isEmpty()) now else now - A.fade
            firstOffset = offset
            settled = 0
        } else {
            val last = letters.removeAt(letters.lastIndex)
            offset = letters.lastOrNull()?.end ?: firstOffset
            start = last.start
            settled = minOf(settled, letters.size)
        }
        val it = BreakIterator.getCharacterInstance().apply { setText(next.substring(offset)) }
        var e = it.next()
        var first = true
        while (e != BreakIterator.DONE) {
            if (!first) start = maxOf(now, start + A.stagger)
            letters += Letter(offset + e, start)
            first = false
            e = it.next()
        }
        return end(now)
    }

    private fun end(now: Float) = maxOf(now, (letters.lastOrNull()?.start ?: Float.NEGATIVE_INFINITY) + A.fade)

    /** 当前时刻的着色：已淡入的照常，正在淡入的按进度从白色过渡到正文色，还没轮到的透明（占着排版位置，行高不跳）。 */
    fun frame(now: Float, ink: Color): AnnotatedString {
        while (settled < letters.size && letters[settled].start + A.fade <= now) settled++
        if (settled == letters.size) return AnnotatedString(text)
        return buildAnnotatedString {
            append(text)
            var from = if (settled == 0) firstOffset else letters[settled - 1].end
            var i = settled
            while (i < letters.size && letters[i].start <= now) {
                val l = letters[i++]
                val p = A.ease.easing.transform(((now - l.start) / A.fade).coerceIn(0f, 1f))
                val c = lerp(Color.White, ink, (p / A.colorPhase).coerceAtMost(1f))
                addStyle(SpanStyle(color = c.copy(alpha = ink.alpha * p)), from, l.end)
                from = l.end
            }
            if (from < text.length) addStyle(SpanStyle(color = Color.Transparent), from, text.length)
        }
    }
}

/**
 * 流式正文：[text] 传累计的完整正文。追加的部分按字素依次淡入（每字 200ms、错开 20ms，前半段从白色过渡到正文色）；
 * 替换或截短时直接显示新正文。历史消息传 `animateInitial = false`，第一次组合不播。系统关闭动画时直接显示。
 * 还没轮到的字先透明占位，所以一段到达时行数一次排好，后面的内容不会随着字一个个出现而抖动。
 */
@Composable
fun CoStreamingText(
    text: String,
    modifier: Modifier = Modifier,
    style: CoTypeStyle = CoTokens.Type.bodyXL,
    color: Color = CoTokens.Color.label1.current,
    animateInitial: Boolean = true,
) {
    val animate = ValueAnimator.areAnimatorsEnabled()
    val clock = remember { Animatable(0f) }
    val timeline = remember { StreamTimeline() }
    // 在组合阶段同步换正文：新字在这一帧就以透明占位出现，不会先整段闪一下
    val end = remember(text) {
        timeline.update(text, clock.value, animate && (animateInitial || timeline.started)).also { timeline.started = true }
    }
    LaunchedEffect(end) {
        val now = clock.value
        if (end > now) clock.animateTo(end, tween(ceil(end - now).toInt(), easing = LinearEasing))
    }
    BasicText(
        timeline.frame(clock.value, color),
        modifier.clearAndSetSemantics { this.text = AnnotatedString(text) },
        style = style.toTextStyle().copy(color = color),
    )
}

/**
 * 深度思考折叠（小布记忆 layout_conversation_think_fold）：浅色底卡片，标题行 14sp 状态文字 + 24dp 展开箭头，
 * 展开后标题下 8dp 是左侧 2dp 竖线 + 12sp 思考过程（逐字淡入）。
 *
 * - [title]：状态文字。思考中传"深度思考中…"，结束后传结果文案（"已深度思考（用时 12 秒）"、"思考已停止"）。
 * - [text] 为空时只显示标题行，不画竖线（COUI 同样把正文区设为 gone）。
 * - [expanded] 由调用方保存；点标题行切换，正文高度按 400ms (0.3, 0, 0.1, 1) 展开收起，箭头同时旋转。
 * - 组件不带外边距，放在消息区里由调用方决定左右边距（聊天里与气泡同为 16dp）。
 */
@Composable
fun CoThinkingSection(
    text: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "深度思考中…",
) {
    val shape = remember { CoSmoothShape(CoTokens.Radius.s, A.cornerWeight) }
    val interaction = remember { MutableInteractionSource() }
    val motion = CoTokens.ExpandableList
    Column(modifier.fillMaxWidth().clip(shape).background(A.surface.current).padding(horizontal = A.insetH, vertical = A.insetV)) {
        Row(
            Modifier.fillMaxWidth()
                .clickable(interaction, indication = null, role = Role.Button) { onExpandedChange(!expanded) }
                .semantics { stateDescription = coExpandState(expanded); heading() },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                title, Modifier.weight(1f).padding(start = A.titleStart, end = A.titleEnd, top = A.titleVertical, bottom = A.titleVertical),
                style = CoTokens.Type.bodyM.toTextStyle().copy(color = CoTokens.Color.label1.current), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            // 按压只在箭头上画 32dp 圆（think_fold_btn_bg：ripple 半径 16dp），整行都能点
            Box(Modifier.size(CoTokens.ExpandArrow.size), contentAlignment = Alignment.Center) {
                CoPressMask(interaction, CircleShape, CoTokens.List.pressMask, CoTokens.List.pressMaskMinProgress, Modifier.requiredSize(A.pressRadius * 2))
                CoExpandArrow(expanded, tint = CoTokens.Color.label2.current)
            }
        }
        AnimatedVisibility(
            expanded && text.isNotEmpty(),
            enter = expandVertically(motion.ease.tween(motion.duration), Alignment.Top) + fadeIn(motion.ease.tween(motion.duration)),
            exit = shrinkVertically(motion.ease.tween(motion.duration), Alignment.Top) + fadeOut(motion.ease.tween(motion.duration)),
        ) {
            Row(Modifier.fillMaxWidth().padding(top = A.bodyGap).height(IntrinsicSize.Min)) {
                Box(Modifier.width(A.ruleWidth).fillMaxHeight().clip(RoundedCornerShape(A.ruleWidth / 2)).background(A.rule.current))
                Spacer(Modifier.width(A.bodyInset))
                CoStreamingText(text, Modifier.weight(1f).padding(end = A.bodyInset), CoTokens.Type.bodyXS, CoTokens.Color.label2.current)
            }
        }
    }
}

/** 兼容旧调用：[thinking] 为 true 时标题是"深度思考中…"，否则是 [completedLabel]。 */
@Composable
fun CoThinkingSection(
    text: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    thinking: Boolean,
    completedLabel: String = "思考完成",
) = CoThinkingSection(text, expanded, onExpandedChange, modifier, title = if (thinking) "深度思考中…" else completedLabel)
