package click.erikaalk.coloroskit.components

import click.erikaalk.coloroskit.material.coSpotlight
import click.erikaalk.coloroskit.material.SpotlightSpec
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.union
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.bridge.SystemMaterial
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.material.CoCircleShape
import click.erikaalk.coloroskit.material.CoMaterialSurface
import click.erikaalk.coloroskit.motion.coTouchMotion
import click.erikaalk.coloroskit.tokens.CoTokens
import click.erikaalk.coloroskit.tokens.LocalCoDark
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
 * 只有 1–3 个表情的消息不画气泡、放大到 36sp（X 的做法）。
 * 整体跟手按压；长按振动后回调 [onLongPress]（应用在这里弹 [CoBottomSheet] + [CoMessageActionPanel]，同 X 的长按面板）。
 * [onReply] 非空时可向内侧滑动回复。越过阈值振动，松手触发，读屏有「回复」操作。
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
    val direction = if (mine == (LocalLayoutDirection.current == LayoutDirection.Ltr)) -1f else 1f
    val drag = remember(direction, onReply != null) { Animatable(0f) }
    val replyNow by rememberUpdatedState(onReply)
    val threshold = with(density) { H.replyThreshold.toPx() }
    val maxDrag = with(density) { H.replyMaxDrag.toPx() }
    val bg = if (mine) coThemeColor.primary.current else c.fill8.current
    val fg = if (mine) coThemeColor.onPrimary.current else c.label1.current
    val big = H.bubbleRadius
    val small = H.bubbleTightRadius
    // 只收靠自己一侧（自己的在右、对方的在左）相邻的角
    val nearTop = group == CoBubbleGroup.Middle || group == CoBubbleGroup.Last
    val nearBottom = group == CoBubbleGroup.First || group == CoBubbleGroup.Middle
    val shape = if (mine) RoundedCornerShape(big, if (nearTop) small else big, if (nearBottom) small else big, big)
    else RoundedCornerShape(if (nearTop) small else big, big, big, if (nearBottom) small else big)
    val last = group == CoBubbleGroup.Single || group == CoBubbleGroup.Last
    // 只有 1–3 个表情的消息不画气泡，直接放大显示（X 私信的做法）
    val jumbo = remember(text) { jumboEmojiCount(text) in 1..H.jumboEmojiMax }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val maxBubble = maxWidth * H.bubbleMaxWidth
        Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
            Row(verticalAlignment = Alignment.Bottom) {
                if (!mine && avatar != null) {
                    Box(Modifier.size(H.avatarSize)) { if (last) avatar() }
                    Spacer(Modifier.width(H.avatarGap))
                }
                Box(contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
                    // 回复图标：跟着位移从 0 到 1
                    if (onReply != null) ReplyIcon(c.label2.current, Modifier.graphicsLayer {
                        val f = (drag.value / threshold).coerceIn(0f, 1f)
                        alpha = f; scaleX = 0.5f + 0.5f * f; scaleY = scaleX
                        translationX = direction * (drag.value - size.width) / 2
                    })
                    Column(
                        Modifier.graphicsLayer { translationX = direction * drag.value },
                        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
                    ) {
                        Box(
                            Modifier.widthIn(max = maxBubble)
                                .coTouchMotion(deform = false, rubber = false)
                                .let { if (jumbo) it else it.clip(shape).background(bg) }
                                .combinedClickable(
                                    remember { MutableInteractionSource() }, indication = null,
                                    onLongClick = onLongPress?.let { cb -> { haptic(view); cb() } }, onClick = {},
                                )
                                .let { m ->
                                    if (onReply == null) m else m.pointerInput(threshold, maxDrag, direction) {
                                        var crossed = false
                                        detectHorizontalDragGestures(
                                            onDragStart = { crossed = false },
                                            onDragEnd = {
                                                if (crossed) replyNow?.invoke()
                                                scope.launch { drag.animateTo(0f, H.replyReturn.spec()) }
                                            },
                                            onDragCancel = { scope.launch { drag.animateTo(0f, H.replyReturn.spec()) } },
                                        ) { change, dx ->
                                            val next = (drag.value + dx * direction * H.replyResistance).coerceIn(0f, maxDrag)
                                            if (next == drag.value && dx * direction < 0) return@detectHorizontalDragGestures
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
                                .let { if (jumbo) it else it.padding(horizontal = H.bubblePaddingH, vertical = H.bubblePaddingV) },
                        ) {
                            if (jumbo) BasicText(text, style = TextStyle(fontSize = H.jumboEmojiSize))
                            else BasicText(text, style = CoTokens.Type.bodyXL.toTextStyle().copy(color = fg))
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

/** 长按面板里的一项操作（回复、转发、置顶、复制、删除……）。[danger] 用错误色（删除、举报）。 */
class CoMessageAction(val label: String, val icon: @Composable (tint: Color) -> Unit, val danger: Boolean = false, val onClick: () -> Unit)

/**
 * 消息长按面板的内容（spec 10 §4；布局参考 X：上面一格格圆底表情，下面一列操作）。放进 `CoBottomSheet(blur = true)`：
 * 容器是 COUI 面板（窗口模糊、拖动关闭），内容按 X 排。表情每行 6 个，[onMoreEmoji] 非空时最后一格是「+」。
 */
@Composable
fun CoMessageActionPanel(
    emojis: List<String>,
    onReact: (String) -> Unit,
    actions: List<CoMessageAction>,
    onMoreEmoji: (() -> Unit)? = null,
    moreIcon: (@Composable (tint: Color) -> Unit)? = null,
) {
    val c = CoTokens.Color
    val cells: List<(@Composable () -> Unit)?> = emojis.map { e ->
        @Composable { EmojiCell(e, { onReact(e) }) { BasicText(e, style = TextStyle(fontSize = H.sheetEmojiSize)) } }
    } + listOfNotNull(onMoreEmoji?.let { more -> @Composable { EmojiCell("更多表情", more) { Box(Modifier.size(H.sheetActionIconSize)) { moreIcon?.invoke(c.label1.current) } } } })
    Column(Modifier.fillMaxWidth().padding(horizontal = H.sheetPaddingH).padding(top = H.sheetPaddingTop)) {
        cells.chunked(H.sheetEmojiColumns).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = H.sheetEmojiGap / 2), horizontalArrangement = Arrangement.SpaceBetween) {
                row.forEach { it?.invoke() }
                repeat(H.sheetEmojiColumns - row.size) { Spacer(Modifier.size(H.sheetEmojiCell)) }
            }
        }
        Spacer(Modifier.height(H.sheetEmojiGapToActions))
        actions.forEach { a ->
            val tint = if (a.danger) c.error.current else c.label1.current
            Row(
                Modifier.fillMaxWidth().height(H.sheetActionHeight)
                    .clickable(remember { MutableInteractionSource() }, indication = null, onClick = a.onClick)
                    .semantics { role = Role.Button },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(H.sheetActionIconSize)) { a.icon(tint) }
                Spacer(Modifier.width(H.sheetActionIconGap))
                BasicText(a.label, style = CoTokens.Type.bodyXL.toTextStyle().copy(color = tint))
            }
        }
    }
}

@Composable
private fun EmojiCell(label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(H.sheetEmojiCell).coTouchMotion().clip(CoCircleShape).background(CoTokens.Color.fill8.current)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .semantics { role = Role.Button; contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/**
 * 图片 / 视频 / GIF 消息（spec 10 §2.2）：整张图就是气泡，20dp 圆角、没有内边距；自己的靠右。最宽行宽 × 0.78。
 * [content] 里放应用自己的图片（填满、裁切）。长按同文字气泡。
 */
@Composable
fun CoChatMedia(
    mine: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onLongPress: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    BoxWithConstraints(modifier.fillMaxWidth()) {
        Box(
            Modifier.align(if (mine) Alignment.CenterEnd else Alignment.CenterStart).widthIn(max = maxWidth * H.bubbleMaxWidth)
                .coTouchMotion(deform = false, rubber = false).clip(RoundedCornerShape(H.mediaRadius))
                .combinedClickable(remember { MutableInteractionSource() }, indication = null,
                    onLongClick = onLongPress?.let { cb -> { haptic(view); cb() } }, onClick = onClick),
        ) { content() }
    }
}

/**
 * 会话页顶部（spec 10 §1；布局参考 X）：没有标题栏底板，左边悬浮返回圆钮、右边 [actions]，中间对方头像，名字放在头像下方的材质胶囊里。
 * 背景是顶栏同款渐变模糊（内容滚到它下面时托住按钮），[fraction] 为 0–1 的显现程度，默认一直显示。
 * 内容顶部要留 状态栏 + [CoTokens.TopBar.height] + [CoTokens.Chat.headerNameHeight]。
 */
@Composable
fun CoChatHeader(
    name: String,
    avatar: @Composable () -> Unit,
    navigation: CoBarAction,
    modifier: Modifier = Modifier,
    actions: List<CoBarAction> = emptyList(),
    onProfileClick: (() -> Unit)? = null,
    fraction: () -> Float = { 1f },
) {
    val c = CoTokens.Color
    val dark = LocalCoDark.current
    val T = CoTokens.TopBar
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(modifier.fillMaxWidth()) {
        TopBarBackground(fraction(), statusTop + T.height + H.headerNameHeight)
        Row(
            Modifier.windowInsetsPadding(WindowInsets.statusBars).fillMaxWidth().height(T.height).padding(horizontal = T.paddingH),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoBarButton(navigation)
            Spacer(Modifier.weight(1f))
            actions.forEachIndexed { i, a -> if (i > 0) Spacer(Modifier.width(T.buttonGap)); CoBarButton(a) }
        }
        Column(
            Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.statusBars).padding(top = (T.height - H.headerAvatarSize) / 2)
                .let { m -> onProfileClick?.let { m.clickable(remember { MutableInteractionSource() }, indication = null, onClick = it) } ?: m }
                .semantics(mergeDescendants = true) { role = Role.Button },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(H.headerAvatarSize).clip(CoCircleShape)) { avatar() }
            CoMaterialSurface(
                material = { ctx, d -> SystemMaterial.Presets.topBarButton(ctx, d, false) },
                fallbackColor = if (dark) c.fillSolid.current else c.bar.current,
                shape = CoCapsuleShape,
                modifier = Modifier.offset(y = -H.headerNameOverlap).height(H.headerNameHeight),
            ) {
                BasicText(
                    name, Modifier.align(Alignment.Center).padding(horizontal = H.headerNamePaddingH), maxLines = 1,
                    style = CoTokens.Type.bodyL.toTextStyle().copy(color = c.label1.current),
                )
            }
        }
    }
}

class CoChatReply(val sender: String, val summary: String, val onCancel: () -> Unit)

@Composable
private fun ReplyPreview(reply: CoChatReply?) {
    val current = reply?.let { it.sender to it.summary }
    AnimatedContent(
        targetState = current, modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopStart,
        transitionSpec = {
            val fade = H.replyPreviewEase.tween<Float>(H.replyPreviewDuration)
            val height = H.replyPreviewEase.tween<androidx.compose.ui.unit.IntSize>(H.replyPreviewDuration)
            val enter = if (initialState == null) fadeIn(fade) + expandVertically(height, Alignment.Top) else fadeIn(fade)
            val exit = if (targetState == null) fadeOut(fade) + shrinkVertically(height, Alignment.Top) else fadeOut(fade)
            (enter togetherWith exit).using(null)
        }, label = "回复预览",
    ) { target ->
        if (target != null) ReplyPreviewRow(target.first, target.second, reply?.onCancel.takeIf { target == current })
    }
}

@Composable
private fun ReplyPreviewRow(sender: String, summary: String, onCancel: (() -> Unit)?) {
    val c = CoTokens.Color
    Row(Modifier.fillMaxWidth().padding(start = H.composerGap, end = H.composerTrailingGap, top = H.composerGap),
        horizontalArrangement = Arrangement.spacedBy(H.composerGap), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(CoTokens.TopBar.buttonSize).background(c.fill8.current, RoundedCornerShape(H.composerGap)), contentAlignment = Alignment.Center) {
            ReplyIcon(c.label2.current, Modifier)
        }
        Column(Modifier.weight(1f)) {
            BasicText("回复给 $sender", maxLines = 1, overflow = TextOverflow.Ellipsis, style = CoTokens.Type.headlineS.toTextStyle().copy(color = c.label1.current))
            BasicText(summary, maxLines = 1, overflow = TextOverflow.Ellipsis, style = CoTokens.Type.bodyL.toTextStyle().copy(color = c.label2.current))
        }
        Box(Modifier.size(H.composerMinHeight).clip(CoCircleShape).clickable(enabled = onCancel != null, role = Role.Button) { onCancel?.invoke() }
            .semantics { contentDescription = "取消回复" }, contentAlignment = Alignment.Center) {
            Box(Modifier.size(H.replyIconSize).background(c.fill8.current, CoCircleShape), contentAlignment = Alignment.Center) {
                BasicText("×", style = CoTokens.Type.bodyXL.toTextStyle().copy(color = c.label2.current))
            }
        }
    }
}

/**
 * 聊天输入栏（spec 10 §5；布局参考 X）：左侧附件圆钮 [attach] → 材质输入胶囊（最多 5 行）。
 * 胶囊右端：没有文字时是 [voice]（语音键，应用给图标），有文字时换成 32dp 主题色实心圆的发送键，从 0.5 放大进来。
 * 放在列表上方、贴底。它自己让出导航条和键盘（navigationBars ∪ ime，键盘弹起时逐帧跟随）；外层已经让过的部分会被扣掉，不会让两次。
 * 底下不托渐变模糊（用户 2026-11-17 定）：消息直接从输入栏后面露出，附件钮、输入胶囊、发送钮各自保留材质。
 */
@Composable
fun CoChatComposer(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "私信",
    attach: CoBarAction? = null,
    voice: CoBarAction? = null,
    sendLabel: String = "发送",
    reply: CoChatReply? = null,
) {
    val c = CoTokens.Color
    val dark = LocalCoDark.current
    val view = LocalView.current
    val has = text.isNotBlank()
    val show = remember { Animatable(if (has) 1f else 0f) }
    LaunchedEffect(has) { show.animateTo(if (has) 1f else 0f, H.sendShow.spec()) }
    val primary = coThemeColor.primary.current
    Box(modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = H.composerPaddingH, vertical = H.composerPaddingV),
        verticalAlignment = Alignment.Bottom,
    ) {
        attach?.let { Box(Modifier.height(H.composerMinHeight), contentAlignment = Alignment.Center) { CoChatRoundButton(it) }; Spacer(Modifier.width(H.composerGap)) }
        CoMaterialSurface(
            // 固定圆角 = 单行高度的一半：单行是胶囊，多行时四角不再跟着高度变圆（X 的做法）。
            // 平滑权重用 2.0（正圆弧、不平滑）：胶囊的 1.0 是强平滑，曲线过渡拉得很长，多行时看起来仍像胶囊（2026-11-16 真机）
            // 悬浮底栏材质（BOTTOM_BAR，自带 25px 模糊）：底下没有托底，顶栏按钮那种不模糊、只叠色的材质会透出后面的消息（2026-11-17）
            material = { ctx, d ->
                SystemMaterial.Presets.floatingBar(ctx, d)
                    .copy(cornerRadiusPx = H.composerMinHeight.value / 2 * ctx.resources.displayMetrics.density, cornerWeight = CoTokens.Radius.weightCircle)
            },
            fallbackColor = c.bar.current,
            fallbackElevation = CoTokens.Shadow.FallbackLevel2.elevation,
            fallbackShadowColor = CoTokens.Shadow.FallbackLevel2.color,
            shape = RoundedCornerShape(H.composerMinHeight / 2),
            modifier = Modifier.weight(1f).heightIn(min = H.composerMinHeight),
        ) {
            Column {
            ReplyPreview(reply)
            Row(Modifier.fillMaxWidth().padding(start = H.composerInputPaddingH, end = H.composerTrailingGap), verticalAlignment = Alignment.Bottom) {
                Box(Modifier.weight(1f).heightIn(min = H.composerMinHeight).padding(vertical = H.bubblePaddingV), contentAlignment = Alignment.CenterStart) {
                    if (text.isEmpty()) BasicText(hint, maxLines = 1, style = CoTokens.Type.bodyXL.toTextStyle().copy(color = c.label2.current))
                    BasicTextField(
                        text, onTextChange, Modifier.fillMaxWidth(), maxLines = H.composerMaxLines,
                        textStyle = CoTokens.Type.bodyXL.toTextStyle().copy(color = c.label1.current),
                        cursorBrush = SolidColor(primary),
                    )
                }
                // 右端：语音键与发送键在同一位置交替
                Box(Modifier.height(H.composerMinHeight).width(H.composerTrailingSize + H.composerTrailingGap), contentAlignment = Alignment.CenterEnd) {
                    if (voice != null) Box(
                        Modifier.size(H.composerTrailingSize).graphicsLayer { alpha = (1f - show.value).coerceIn(0f, 1f) }
                            .clickable(remember { MutableInteractionSource() }, indication = null, enabled = !has, onClick = voice.onClick)
                            .semantics { role = Role.Button; contentDescription = voice.contentDescription },
                        contentAlignment = Alignment.Center,
                    ) { Box(Modifier.size(CoTokens.TopBar.iconSize)) { voice.icon?.invoke(c.label1.current) } }
                    Box(
                        Modifier.size(H.composerTrailingSize).graphicsLayer {
                            val v = show.value
                            alpha = v.coerceIn(0f, 1f)
                            val s = H.sendScaleFrom + (1f - H.sendScaleFrom) * v.coerceIn(0f, 1.2f); scaleX = s; scaleY = s
                        }.coTouchMotion(enabled = has).clip(CoCircleShape).background(primary)
                            .clickable(remember { MutableInteractionSource() }, indication = null, enabled = has) { haptic(view); onSend() }
                            .semantics { role = Role.Button; contentDescription = sendLabel },
                        contentAlignment = Alignment.Center,
                    ) { SendIcon(coThemeColor.onPrimary.current) }
                }
            }
            }
        }
    }
}
}

/**
 * 聊天页底部的圆钮（附件、回到底部）：顶栏圆钮的尺寸，材质用悬浮底栏的附属圆钮（BOTTOM_BAR，自带模糊）。
 * 不用 [CoBarButton]：顶栏按钮的材质按 COUI 不模糊（半径 0），靠顶栏下面的渐变模糊托底；聊天输入区不托底，用它会透出后面的消息。
 */
@Composable
fun CoChatRoundButton(action: CoBarAction, modifier: Modifier = Modifier) {
    CoMaterialSurface(
        material = { ctx, d -> SystemMaterial.Presets.accessory(ctx, d) },
        fallbackColor = CoTokens.Color.bar.current,
        shape = CoCircleShape,
        fallbackElevation = CoTokens.Shadow.FallbackLevel2.elevation,
        fallbackShadowColor = CoTokens.Shadow.FallbackLevel2.color,
        modifier = modifier.size(CoTokens.TopBar.buttonSize)
            .coTouchMotion(enabled = action.enabled)
            .coSpotlight(SpotlightSpec.OpaqueMedium2, CoCircleShape, enabled = action.enabled)
            .clickable(remember { MutableInteractionSource() }, indication = null, enabled = action.enabled, onClick = action.onClick)
            .semantics { contentDescription = action.contentDescription; role = Role.Button },
    ) {
        Box(Modifier.align(Alignment.Center).size(CoTokens.TopBar.iconSize)) {
            action.icon?.invoke(if (action.enabled) CoTokens.Color.label1.current else CoTokens.Color.label3.current)
        }
    }
}

/** 回到底部键的向下箭头（24dp）：给 `CoChatRoundButton(CoBarAction("回到底部", …, icon = { CoDownIcon(it) }))` 用。自绘。 */
@Composable
fun CoDownIcon(tint: Color) = Canvas(Modifier.size(CoTokens.TopBar.iconSize)) {
    val u = size.minDimension / 24f
    val p = Path().apply { moveTo(12f * u, 4.5f * u); lineTo(12f * u, 19f * u); moveTo(5.5f * u, 12.5f * u); lineTo(12f * u, 19f * u); lineTo(18.5f * u, 12.5f * u) }
    drawPath(p, tint, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** 只由表情组成时返回字素个数，否则 0。用来判断要不要画成大表情。 */
internal fun jumboEmojiCount(text: String): Int {
    val t = text.trim()
    if (t.isEmpty()) return 0
    var i = 0
    while (i < t.length) {
        val cp = t.codePointAt(i)
        if (!isEmojiPart(cp)) return 0
        i += Character.charCount(cp)
    }
    val it = java.text.BreakIterator.getCharacterInstance()
    it.setText(t)
    var n = 0
    while (it.next() != java.text.BreakIterator.DONE) n++
    return n
}

private fun isEmojiPart(cp: Int) = cp in 0x1F000..0x1FAFF || cp in 0x2600..0x27BF || cp in 0x2300..0x23FF || cp in 0x2B00..0x2BFF ||
    cp == 0x200D || cp == 0xFE0F || cp == 0x20E3 || cp in 0xE0020..0xE007F || cp == 0x3030 || cp == 0x303D || cp == 0x3297 || cp == 0x3299 ||
    cp == 0x00A9 || cp == 0x00AE || cp == 0x203C || cp == 0x2049 || cp == 0x2122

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
