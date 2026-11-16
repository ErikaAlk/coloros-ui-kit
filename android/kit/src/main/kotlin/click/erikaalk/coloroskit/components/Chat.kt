package click.erikaalk.coloroskit.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.bridge.SystemMaterial
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.material.CoCircleShape
import click.erikaalk.coloroskit.material.CoMaterialSurface
import click.erikaalk.coloroskit.motion.coTouchMotion
import click.erikaalk.coloroskit.tokens.CoTokens
import click.erikaalk.coloroskit.tokens.LocalCoDark
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val H = CoTokens.Chat

/** OPLUS GRANULAR_SHORT_VIBRATE（spec 07 §8）；非 ColorOS 上退回 CLOCK_TICK。 */
private const val CHAT_HAPTIC = 302

/** 气泡在同一人连续消息组里的位置（spec 10 §2）：决定靠自己一侧哪几个角收成 6dp、组尾才显示信息行。 */
enum class CoBubbleGroup { Single, First, Middle, Last }

/** 一项回应：表情、数量、自己是否加过。 */
class CoReaction(val emoji: String, val count: Int, val mine: Boolean)

/**
 * 聊天气泡（spec 10 §2–3；布局与交互参考 X 私信，视觉用本库 token）。
 * 自己的消息靠右、主题色底；对方的靠左、fill8 底。最宽行宽 × 0.78。同一人连续消息用 [group] 收拢相邻角。
 * 整体跟手按压；长按振动后回调 [onLongPress]（应用在这里弹 [CoReactionBar] 和 [CoPopupMenu]）。
 * [onReply] 非空时可向右滑动回复：阻力 0.5、最多 80dp，越过 56dp 振动、松手触发，弹簧回位。读屏有「回复」操作。
 * [meta] 是组尾下方的时间 / 状态行；[avatar] 是群聊里对方组尾的头像（32dp）。
 * 圆角用普通圆角：平滑圆角只支持统一半径，分组后四角不同〔推〕。
 */
@Composable
fun CoChatBubble(
    text: String,
    mine: Boolean,
    modifier: Modifier = Modifier,
    group: CoBubbleGroup = CoBubbleGroup.Single,
    meta: String? = null,
    reactions: List<CoReaction> = emptyList(),
    onReactionClick: (CoReaction) -> Unit = {},
    onLongPress: (() -> Unit)? = null,
    onReply: (() -> Unit)? = null,
    avatar: (@Composable () -> Unit)? = null,
) {
    val c = CoTokens.Color
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val drag = remember { Animatable(0f) }
    val replyNow by rememberUpdatedState(onReply)
    val threshold = with(density) { H.replyThreshold.toPx() }
    val maxDrag = with(density) { H.replyMaxDrag.toPx() }
    val bg = if (mine) coThemeColor.primary.current else c.fill8.current
    val fg = if (mine) c.onPrimary.current else c.label1.current
    val big = H.bubbleRadius
    val small = H.bubbleTightRadius
    // 只收靠自己一侧（自己的在右、对方的在左）相邻的角
    val nearTop = group == CoBubbleGroup.Middle || group == CoBubbleGroup.Last
    val nearBottom = group == CoBubbleGroup.First || group == CoBubbleGroup.Middle
    val shape = if (mine) RoundedCornerShape(big, if (nearTop) small else big, if (nearBottom) small else big, big)
    else RoundedCornerShape(if (nearTop) small else big, big, big, if (nearBottom) small else big)
    val last = group == CoBubbleGroup.Single || group == CoBubbleGroup.Last

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val maxBubble = maxWidth * H.bubbleMaxWidth
        Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
            Row(verticalAlignment = Alignment.Bottom) {
                if (!mine && avatar != null) {
                    Box(Modifier.size(H.avatarSize)) { if (last) avatar() }
                    Spacer(Modifier.width(H.avatarGap))
                }
                Box(contentAlignment = Alignment.CenterStart) {
                    // 回复图标：跟着位移从 0 到 1
                    if (onReply != null) ReplyIcon(c.label2.current, Modifier.graphicsLayer {
                        val f = (drag.value / threshold).coerceIn(0f, 1f)
                        alpha = f; scaleX = 0.5f + 0.5f * f; scaleY = scaleX
                        translationX = drag.value / 2 - size.width
                    })
                    Column(
                        Modifier.offset { IntOffset(drag.value.roundToInt(), 0) },
                        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
                    ) {
                        Box(
                            Modifier.widthIn(max = maxBubble)
                                .coTouchMotion(deform = false, rubber = false)
                                .clip(shape).background(bg)
                                .combinedClickable(
                                    remember { MutableInteractionSource() }, indication = null,
                                    onLongClick = onLongPress?.let { cb -> { haptic(view); cb() } }, onClick = {},
                                )
                                .let { m ->
                                    if (onReply == null) m else m.pointerInput(threshold, maxDrag) {
                                        var crossed = false
                                        detectHorizontalDragGestures(
                                            onDragStart = { crossed = false },
                                            onDragEnd = {
                                                if (crossed) replyNow?.invoke()
                                                scope.launch { drag.animateTo(0f, H.replyReturn.spec()) }
                                            },
                                            onDragCancel = { scope.launch { drag.animateTo(0f, H.replyReturn.spec()) } },
                                        ) { change, dx ->
                                            val next = (drag.value + dx * H.replyResistance).coerceIn(0f, maxDrag)
                                            if (next == drag.value && dx < 0) return@detectHorizontalDragGestures
                                            change.consume()
                                            val nowCrossed = next >= threshold
                                            if (nowCrossed && !crossed) haptic(view)
                                            crossed = nowCrossed
                                            scope.launch { drag.snapTo(next) }
                                        }
                                    }
                                }
                                .semantics {
                                    if (onReply != null) customActions = listOf(CustomAccessibilityAction("回复") { replyNow?.invoke(); true })
                                }
                                .padding(horizontal = H.bubblePaddingH, vertical = H.bubblePaddingV),
                        ) {
                            BasicText(text, style = CoTokens.Type.bodyL.toTextStyle().copy(color = fg))
                        }
                        if (reactions.isNotEmpty()) Row(
                            Modifier.offset(y = -H.reactionOverlap).padding(horizontal = H.bubblePaddingH / 2),
                            horizontalArrangement = Arrangement.spacedBy(H.reactionGap),
                        ) { reactions.forEach { ReactionChip(it) { onReactionClick(it) } } }
                    }
                }
            }
            if (last && meta != null) BasicText(
                meta,
                Modifier.padding(top = if (reactions.isEmpty()) H.metaTop else 0.dp)
                    .padding(start = if (!mine && avatar != null) H.avatarSize + H.avatarGap else 0.dp),
                style = CoTokens.Type.caption.toTextStyle().copy(color = c.label2.current),
            )
        }
    }
}

/** 同一人消息之间的竖直间距：组内 2dp，换人 12dp。放在列表项之间。 */
fun coChatGap(sameSender: Boolean): Dp = if (sameSender) H.groupGap else H.senderGap

@Composable
private fun ReactionChip(r: CoReaction, onClick: () -> Unit) {
    val c = CoTokens.Color
    val page = c.bg.current
    Row(
        Modifier.heightIn(min = H.reactionHeight)
            .border(H.reactionRing, page, CoCapsuleShape)
            .padding(H.reactionRing)
            .clip(CoCapsuleShape).background(c.surface.current)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .semantics { role = Role.Button; selected = r.mine; contentDescription = "${r.emoji} ${r.count}" }
            .padding(horizontal = H.reactionPaddingH),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(r.emoji, style = TextStyle(fontSize = H.reactionEmojiSize))
        if (r.count > 1) {
            Spacer(Modifier.width(H.reactionCountGap))
            BasicText("${r.count}", style = TextStyle(fontSize = H.reactionTextSize, color = if (r.mine) coThemeColor.primaryText.current else c.label2.current))
        }
    }
}

/**
 * 回应条（spec 10 §4）：长按气泡后出现在气泡上方的一排表情 + 末尾「更多」。顶栏同款胶囊材质，从 0.8 放大淡入。
 * 应用负责定位（放进 Popup，对齐气泡）和点空白收起。
 */
@Composable
fun CoReactionBar(
    emojis: List<String>,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onMore: (() -> Unit)? = null,
    moreIcon: (@Composable (tint: Color) -> Unit)? = null,
) {
    val c = CoTokens.Color
    val dark = LocalCoDark.current
    val show = remember { Animatable(0f) }
    LaunchedEffect(Unit) { show.animateTo(1f, H.barShow.spec()) }
    CoMaterialSurface(
        material = { ctx, d -> SystemMaterial.Presets.topBarButton(ctx, d, false) },
        fallbackColor = if (dark) c.fillSolid.current else c.bar.current,
        shape = CoCapsuleShape,
        modifier = modifier.height(H.barHeight).graphicsLayer {
            val s = H.barScaleFrom + (1f - H.barScaleFrom) * show.value
            scaleX = s; scaleY = s; alpha = show.value.coerceIn(0f, 1f)
        },
    ) {
        Row(Modifier.align(Alignment.Center).padding(horizontal = H.barPaddingH), verticalAlignment = Alignment.CenterVertically) {
            emojis.forEach { e ->
                Box(
                    Modifier.size(H.barItemSize).coTouchMotion()
                        .clickable(remember { MutableInteractionSource() }, indication = null) { onPick(e) }
                        .semantics { role = Role.Button; contentDescription = e },
                    contentAlignment = Alignment.Center,
                ) { BasicText(e, style = TextStyle(fontSize = H.barEmojiSize)) }
            }
            if (onMore != null) Box(
                Modifier.size(H.barItemSize).coTouchMotion()
                    .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onMore)
                    .semantics { role = Role.Button; contentDescription = "更多" },
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(CoTokens.TopBar.iconSize)) { moreIcon?.invoke(c.label1.current) } }
        }
    }
}

/**
 * 聊天输入栏（spec 10 §5）：左侧附件键 [attach]（顶栏圆钮）→ 材质胶囊输入框（最多 5 行）→ 有文字时出现的发送键。
 * 发送键 40dp 主题色实心圆，从 0.5 放大进来。放在列表上方，应用自己加 imePadding / navigationBarsPadding。
 */
@Composable
fun CoChatComposer(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "发消息",
    attach: CoBarAction? = null,
    sendLabel: String = "发送",
) {
    val c = CoTokens.Color
    val dark = LocalCoDark.current
    val view = LocalView.current
    val show = remember { Animatable(if (text.isNotBlank()) 1f else 0f) }
    LaunchedEffect(text.isNotBlank()) { show.animateTo(if (text.isNotBlank()) 1f else 0f, H.sendShow.spec()) }
    Row(
        modifier.fillMaxWidth().padding(horizontal = H.composerPaddingH, vertical = H.composerPaddingV),
        verticalAlignment = Alignment.Bottom,
    ) {
        attach?.let { CoBarButton(it); Spacer(Modifier.width(H.composerGap)) }
        CoMaterialSurface(
            material = { ctx, d -> SystemMaterial.Presets.topBarButton(ctx, d, false) },
            fallbackColor = if (dark) c.fillSolid.current else c.bar.current,
            shape = RoundedCornerShape(H.composerMinHeight / 2),
            modifier = Modifier.weight(1f).heightIn(min = H.composerMinHeight),
        ) {
            Box(Modifier.align(Alignment.CenterStart).padding(horizontal = H.composerInputPaddingH, vertical = H.bubblePaddingV)) {
                if (text.isEmpty()) BasicText(hint, maxLines = 1, style = CoTokens.Type.bodyL.toTextStyle().copy(color = c.label2.current))
                BasicTextField(
                    text, onTextChange, Modifier.fillMaxWidth(), maxLines = H.composerMaxLines,
                    textStyle = CoTokens.Type.bodyL.toTextStyle().copy(color = c.label1.current),
                    cursorBrush = SolidColor(coThemeColor.primary.current),
                )
            }
        }
        // 发送键：占位宽度和缩放跟着同一个进度，没有文字时不占位
        val primary = coThemeColor.primary.current
        Box(
            Modifier.graphicsLayer {
                val v = show.value
                alpha = v.coerceIn(0f, 1f)
                val s = H.sendScaleFrom + (1f - H.sendScaleFrom) * v.coerceIn(0f, 1.2f); scaleX = s; scaleY = s
            }.width((H.composerGap + H.sendSize) * show.value.coerceAtLeast(0f)),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Box(
                Modifier.size(H.sendSize).coTouchMotion(enabled = text.isNotBlank()).clip(CoCircleShape).background(primary)
                    .clickable(remember { MutableInteractionSource() }, indication = null, enabled = text.isNotBlank()) { haptic(view); onSend() }
                    .semantics { role = Role.Button; contentDescription = sendLabel },
                contentAlignment = Alignment.Center,
            ) { SendIcon(c.onPrimary.current) }
        }
    }
}

/** 正在输入（spec 10 §6）：对方气泡样式里三个圆点依次上浮变亮，周期 1200ms。系统关动画时 Compose 的动画缩放为 0，三点静止。 */
@Composable
fun CoTypingIndicator(modifier: Modifier = Modifier) {
    val c = CoTokens.Color
    val t = rememberInfiniteTransition(label = "typing")
    val phase by t.animateFloat(0f, 1f, infiniteRepeatable(tween(H.typingCycle, easing = LinearEasing), RepeatMode.Restart), label = "phase")
    val dot = c.label2.current
    val lift = with(LocalDensity.current) { H.typingLift.toPx() }
    Box(
        modifier.clip(RoundedCornerShape(H.bubbleRadius)).background(c.fill8.current)
            .padding(horizontal = H.bubblePaddingH, vertical = H.bubblePaddingV + H.typingLift)
            .semantics { contentDescription = "正在输入" },
    ) {
        Canvas(Modifier.width(H.typingDot * 3 + H.typingGap * 2).height(H.typingDot)) {
            val r = H.typingDot.toPx() / 2
            for (i in 0..2) {
                // 每个点错开 1/3 周期：前半周期上浮再落下
                val p = ((phase - i / 3f) % 1f + 1f) % 1f
                val k = if (p < 0.5f) kotlin.math.sin(p * 2 * Math.PI).toFloat() else 0f
                drawCircle(dot.copy(alpha = dot.alpha * (0.5f + 0.5f * k)), r, Offset(r + i * (2 * r + H.typingGap.toPx()), r - lift * k))
            }
        }
    }
}

/** 日期分隔（spec 10 §7）：居中 caption，上下 12dp。 */
@Composable
fun CoChatDivider(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = H.dividerPaddingV), contentAlignment = Alignment.Center) {
        BasicText(text, style = CoTokens.Type.caption.toTextStyle().copy(color = CoTokens.Color.label2.current))
    }
}

private fun haptic(view: android.view.View) {
    if (!view.performHapticFeedback(CHAT_HAPTIC)) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
}

/** 回复箭头（24dp）：按常见形状自绘，不含 OPPO 或 X 的图标资源。 */
@Composable
private fun ReplyIcon(tint: Color, modifier: Modifier) = Canvas(modifier.size(H.replyIconSize)) {
    val u = size.minDimension / 24f
    val p = Path().apply {
        moveTo(9.5f * u, 6f * u); lineTo(4.5f * u, 11f * u); lineTo(9.5f * u, 16f * u)
        moveTo(4.5f * u, 11f * u); lineTo(14f * u, 11f * u); cubicTo(17.5f * u, 11f * u, 19.5f * u, 13.5f * u, 19.5f * u, 18f * u)
    }
    drawPath(p, tint, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** 发送箭头（向上，20dp）：自绘。 */
@Composable
private fun SendIcon(tint: Color) = Canvas(Modifier.size(H.sendIconSize)) {
    val u = size.minDimension / 20f
    val p = Path().apply { moveTo(10f * u, 16f * u); lineTo(10f * u, 4.5f * u); moveTo(5f * u, 9.5f * u); lineTo(10f * u, 4.5f * u); lineTo(15f * u, 9.5f * u) }
    drawPath(p, tint, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}
