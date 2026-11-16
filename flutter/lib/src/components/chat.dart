import 'dart:math' as math;

import 'package:flutter/semantics.dart';
import 'package:flutter/widgets.dart';

import '../material_surface.dart';
import '../native.dart';
import '../runtime.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../touch_motion.dart';
import 'top_bar.dart';

final _h = CoTokens.chat;

/// 气泡在同一人连续消息组里的位置（spec 10 §2）：决定靠自己一侧哪几个角收成 6dp、组尾才显示信息行。
enum CoBubbleGroup { single, first, middle, last }

/// 一项回应：表情、数量、自己是否加过。
class CoReaction {
  const CoReaction(this.emoji, this.count, {this.mine = false});

  final String emoji;
  final int count;
  final bool mine;
}

/// 同一人消息之间的竖直间距：组内 2dp，换人 12dp。
double coChatGap(bool sameSender) => sameSender ? _h.groupGap : _h.senderGap;

/// 聊天气泡（spec 10 §2–3；布局与交互参考 X 私信，视觉用本库 token）。与 Compose `CoChatBubble` 同规则：
/// 自己的靠右、主题色底；对方的靠左、fill8 底；最宽行宽 × 0.78；整体跟手按压；长按振动后回调 [onLongPress]；
/// [onReply] 非空时可向右滑动回复（阻力 0.5、最多 80dp，越过 56dp 振动、松手触发，弹簧回位），读屏有「回复」操作。
class CoChatBubble extends StatefulWidget {
  const CoChatBubble({
    super.key,
    required this.text,
    required this.mine,
    this.group = CoBubbleGroup.single,
    this.meta,
    this.reactions = const [],
    this.onReactionTap,
    this.onLongPress,
    this.onReply,
    this.avatar,
  });

  final String text;
  final bool mine;
  final CoBubbleGroup group;
  final String? meta;
  final List<CoReaction> reactions;
  final ValueChanged<CoReaction>? onReactionTap;
  final VoidCallback? onLongPress;
  final VoidCallback? onReply;
  final Widget? avatar;

  @override
  State<CoChatBubble> createState() => _CoChatBubbleState();
}

class _CoChatBubbleState extends State<CoChatBubble> with SingleTickerProviderStateMixin {
  late final _springs = CoSprings(this);
  late final _drag = _springs.add(0);
  bool _crossed = false;

  @override
  void dispose() {
    _springs.dispose();
    super.dispose();
  }

  void _update(DragUpdateDetails d) {
    final next = (_drag.value + d.delta.dx * _h.replyResistance).clamp(0.0, _h.replyMaxDrag);
    _drag.snap(next);
    final crossed = next >= _h.replyThreshold;
    if (crossed && !_crossed) CoNative.haptic(302);
    _crossed = crossed;
  }

  void _end([DragEndDetails? _]) {
    if (_crossed) widget.onReply?.call();
    _crossed = false;
    _drag.animateTo(0, _h.replyReturn);
  }

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    final mine = widget.mine;
    final g = widget.group;
    final big = Radius.circular(_h.bubbleRadius), small = Radius.circular(_h.bubbleTightRadius);
    final nearTop = g == CoBubbleGroup.middle || g == CoBubbleGroup.last;
    final nearBottom = g == CoBubbleGroup.first || g == CoBubbleGroup.middle;
    // 只收靠自己一侧（自己的在右、对方的在左）相邻的角；分组后四角不同，用普通圆角〔推〕
    final radius = mine
        ? BorderRadius.only(topLeft: big, bottomLeft: big, topRight: nearTop ? small : big, bottomRight: nearBottom ? small : big)
        : BorderRadius.only(topRight: big, bottomRight: big, topLeft: nearTop ? small : big, bottomLeft: nearBottom ? small : big);
    final last = g == CoBubbleGroup.single || g == CoBubbleGroup.last;
    final bg = mine ? CoThemeColor.of(context).primary.of(dark) : c.fill8.of(dark);
    final fg = mine ? c.onPrimary.of(dark) : c.label1.of(dark);
    final hasAvatar = !mine && widget.avatar != null;

    return LayoutBuilder(builder: (context, box) {
      Widget bubble = ConstrainedBox(
        constraints: BoxConstraints(maxWidth: box.maxWidth * _h.bubbleMaxWidth),
        child: CoTouchMotion(
          deform: false,
          rubber: false,
          child: GestureDetector(
            onLongPress: widget.onLongPress == null
                ? null
                : () {
                    CoNative.haptic(302);
                    widget.onLongPress!();
                  },
            onHorizontalDragUpdate: widget.onReply == null ? null : _update,
            onHorizontalDragEnd: widget.onReply == null ? null : _end,
            onHorizontalDragCancel: widget.onReply == null ? null : _end,
            child: DecoratedBox(
              decoration: BoxDecoration(color: bg, borderRadius: radius),
              child: Padding(
                padding: EdgeInsets.symmetric(horizontal: _h.bubblePaddingH, vertical: _h.bubblePaddingV),
                child: Text(widget.text, style: CoTokens.type.bodyL.toTextStyle(color: fg)),
              ),
            ),
          ),
        ),
      );
      bubble = Semantics(
        customSemanticsActions: widget.onReply == null ? null : {const CustomSemanticsAction(label: '回复'): widget.onReply!},
        child: bubble,
      );
      final column = Column(crossAxisAlignment: mine ? CrossAxisAlignment.end : CrossAxisAlignment.start, mainAxisSize: MainAxisSize.min, children: [
        bubble,
        if (widget.reactions.isNotEmpty)
          Transform.translate(
            offset: Offset(0, -_h.reactionOverlap),
            child: Padding(
              padding: EdgeInsets.symmetric(horizontal: _h.bubblePaddingH / 2),
              child: Wrap(spacing: _h.reactionGap, children: [
                for (final r in widget.reactions) _ReactionChip(r, onTap: () => widget.onReactionTap?.call(r)),
              ]),
            ),
          ),
      ]);
      final moving = AnimatedBuilder(
        animation: _springs,
        builder: (context, child) {
          final f = (_drag.value / _h.replyThreshold).clamp(0.0, 1.0);
          return Stack(clipBehavior: Clip.none, alignment: AlignmentDirectional.centerStart, children: [
            if (widget.onReply != null)
              Positioned(
                left: _drag.value / 2 - _h.replyIconSize,
                child: Opacity(
                  opacity: f,
                  child: Transform.scale(scale: 0.5 + 0.5 * f, child: CustomPaint(size: Size.square(_h.replyIconSize), painter: _ReplyPainter(c.label2.of(dark)))),
                ),
              ),
            Transform.translate(offset: Offset(_drag.value, 0), child: child),
          ]);
        },
        child: column,
      );
      return Column(crossAxisAlignment: mine ? CrossAxisAlignment.end : CrossAxisAlignment.start, mainAxisSize: MainAxisSize.min, children: [
        Row(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.end, children: [
          if (hasAvatar) ...[SizedBox.square(dimension: _h.avatarSize, child: last ? widget.avatar : null), SizedBox(width: _h.avatarGap)],
          Flexible(child: moving),
        ]),
        if (last && widget.meta != null)
          Padding(
            padding: EdgeInsets.only(top: widget.reactions.isEmpty ? _h.metaTop : 0, left: hasAvatar ? _h.avatarSize + _h.avatarGap : 0),
            child: Text(widget.meta!, style: CoTokens.type.caption.toTextStyle(color: c.label2.of(dark))),
          ),
      ]);
    });
  }
}

class _ReactionChip extends StatelessWidget {
  const _ReactionChip(this.r, {required this.onTap});

  final CoReaction r;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    return Semantics(
      button: true,
      selected: r.mine,
      label: '${r.emoji} ${r.count}',
      excludeSemantics: true,
      child: GestureDetector(
        onTap: onTap,
        child: Container(
          constraints: BoxConstraints(minHeight: _h.reactionHeight),
          padding: EdgeInsets.symmetric(horizontal: _h.reactionPaddingH),
          decoration: ShapeDecoration(
            color: c.surface.of(dark),
            shape: StadiumBorder(side: BorderSide(color: c.bg.of(dark), width: _h.reactionRing, strokeAlign: BorderSide.strokeAlignOutside)),
          ),
          child: Row(mainAxisSize: MainAxisSize.min, children: [
            Text(r.emoji, style: TextStyle(fontSize: _h.reactionEmojiSize)),
            if (r.count > 1) ...[
              SizedBox(width: _h.reactionCountGap),
              Text('${r.count}',
                  style: TextStyle(fontSize: _h.reactionTextSize, color: r.mine ? CoThemeColor.of(context).primaryText.of(dark) : c.label2.of(dark))),
            ],
          ]),
        ),
      ),
    );
  }
}

/// 回应条（spec 10 §4）：长按气泡后出现在气泡上方的一排表情 + 末尾「更多」。顶栏同款胶囊材质，从 0.8 放大淡入。
/// 应用负责定位（OverlayEntry 对齐气泡）和点空白收起。
class CoReactionBar extends StatefulWidget {
  const CoReactionBar({super.key, required this.emojis, required this.onPick, this.onMore, this.moreIcon});

  final List<String> emojis;
  final ValueChanged<String> onPick;
  final VoidCallback? onMore;
  final Widget Function(Color tint)? moreIcon;

  @override
  State<CoReactionBar> createState() => _CoReactionBarState();
}

class _CoReactionBarState extends State<CoReactionBar> with SingleTickerProviderStateMixin {
  late final _springs = CoSprings(this);
  late final _show = _springs.add(0)..animateTo(1, _h.barShow);

  @override
  void dispose() {
    _springs.dispose();
    super.dispose();
  }

  Widget _item(Widget child, String label, VoidCallback onTap) => Semantics(
        button: true,
        label: label,
        excludeSemantics: true,
        child: CoTouchMotion(
          child: GestureDetector(onTap: onTap, behavior: HitTestBehavior.opaque, child: SizedBox.square(dimension: _h.barItemSize, child: Center(child: child))),
        ),
      );

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    return AnimatedBuilder(
      animation: _springs,
      builder: (context, child) => Opacity(
        opacity: _show.value.clamp(0.0, 1.0),
        child: Transform.scale(scale: _h.barScaleFrom + (1 - _h.barScaleFrom) * _show.value, child: child),
      ),
      child: CoMaterialSurface(
        preset: CoMaterialPreset.topBarCapsule,
        fallbackColor: (dark ? c.fillSolid : c.bar).of(dark),
        shape: coCapsuleShape,
        child: SizedBox(
          height: _h.barHeight,
          child: Padding(
            padding: EdgeInsets.symmetric(horizontal: _h.barPaddingH),
            child: Row(mainAxisSize: MainAxisSize.min, children: [
              for (final e in widget.emojis) _item(Text(e, style: TextStyle(fontSize: _h.barEmojiSize)), e, () => widget.onPick(e)),
              if (widget.onMore != null)
                _item(SizedBox.square(dimension: CoTokens.topBar.iconSize, child: widget.moreIcon?.call(c.label1.of(dark))), '更多', widget.onMore!),
            ]),
          ),
        ),
      ),
    );
  }
}

/// 聊天输入栏（spec 10 §5）：左侧附件键 [attach] → 材质胶囊输入框（最多 5 行）→ 有文字时出现的发送键（40dp 主题色实心圆，从 0.5 放大）。
/// 放在列表上方，应用自己处理输入法和导航栏的避让（`MediaQuery.viewInsetsOf`）。
class CoChatComposer extends StatefulWidget {
  const CoChatComposer({super.key, required this.controller, required this.onSend, this.hint = '发消息', this.attach, this.sendLabel = '发送'});

  final TextEditingController controller;
  final VoidCallback onSend;
  final String hint;
  final CoBarAction? attach;
  final String sendLabel;

  @override
  State<CoChatComposer> createState() => _CoChatComposerState();
}

class _CoChatComposerState extends State<CoChatComposer> with SingleTickerProviderStateMixin {
  final _focus = FocusNode();
  late final _springs = CoSprings(this);
  late final _show = _springs.add(_has ? 1 : 0);

  bool get _has => widget.controller.text.trim().isNotEmpty;

  @override
  void initState() {
    super.initState();
    widget.controller.addListener(_onText);
  }

  @override
  void didUpdateWidget(CoChatComposer old) {
    super.didUpdateWidget(old);
    if (old.controller != widget.controller) {
      old.controller.removeListener(_onText);
      widget.controller.addListener(_onText);
    }
  }

  void _onText() {
    _show.animateTo(_has ? 1 : 0, _h.sendShow);
    setState(() {});
  }

  @override
  void dispose() {
    widget.controller.removeListener(_onText);
    _focus.dispose();
    _springs.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    final accent = CoThemeColor.of(context).primary.of(dark);
    final input = CoMaterialSurface(
      preset: CoMaterialPreset.topBarCapsule,
      fallbackColor: (dark ? c.fillSolid : c.bar).of(dark),
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(_h.composerMinHeight / 2)),
      child: ConstrainedBox(
        constraints: BoxConstraints(minHeight: _h.composerMinHeight),
        child: Padding(
          padding: EdgeInsets.symmetric(horizontal: _h.composerInputPaddingH, vertical: _h.bubblePaddingV),
          child: Stack(alignment: Alignment.centerLeft, children: [
            if (widget.controller.text.isEmpty)
              IgnorePointer(child: Text(widget.hint, maxLines: 1, style: CoTokens.type.bodyL.toTextStyle(color: c.label2.of(dark)))),
            EditableText(
              controller: widget.controller,
              focusNode: _focus,
              minLines: 1,
              maxLines: _h.composerMaxLines,
              style: CoTokens.type.bodyL.toTextStyle(color: c.label1.of(dark)),
              cursorColor: accent,
              backgroundCursorColor: c.label3.of(dark),
              selectionColor: accent.withValues(alpha: 0.3),
            ),
          ]),
        ),
      ),
    );
    final send = Semantics(
      button: true,
      label: widget.sendLabel,
      enabled: _has,
      excludeSemantics: true,
      child: CoTouchMotion(
        enabled: _has,
        child: GestureDetector(
          onTap: _has
              ? () {
                  CoNative.haptic(302);
                  widget.onSend();
                }
              : null,
          child: Container(
            width: _h.sendSize,
            height: _h.sendSize,
            decoration: BoxDecoration(color: accent, shape: BoxShape.circle),
            child: Center(child: CustomPaint(size: Size.square(_h.sendIconSize), painter: _SendPainter(c.onPrimary.of(dark)))),
          ),
        ),
      ),
    );
    return Padding(
      padding: EdgeInsets.symmetric(horizontal: _h.composerPaddingH, vertical: _h.composerPaddingV),
      // 附件键、输入框互不重叠，背景在它们之前画好：共用一次背景快照
      child: BackdropGroup(
        child: Row(crossAxisAlignment: CrossAxisAlignment.end, children: [
          if (widget.attach != null) ...[CoBarButton(widget.attach!), SizedBox(width: _h.composerGap)],
          Expanded(child: input),
          // 发送键：占位宽度和缩放跟着同一个进度，没有文字时不占位
          AnimatedBuilder(
            animation: _springs,
            builder: (context, child) {
              final v = _show.value;
              return Align(
                alignment: Alignment.centerRight,
                widthFactor: math.max(0, v),
                child: Opacity(
                  opacity: v.clamp(0.0, 1.0),
                  child: Transform.scale(scale: _h.sendScaleFrom + (1 - _h.sendScaleFrom) * v.clamp(0.0, 1.2), child: child),
                ),
              );
            },
            child: Padding(padding: EdgeInsets.only(left: _h.composerGap), child: send),
          ),
        ]),
      ),
    );
  }
}

/// 正在输入（spec 10 §6）：对方气泡样式里三个圆点依次上浮变亮，周期 1200ms。系统关动画时（[CoMotion.reduced]）三点静止。
class CoTypingIndicator extends StatefulWidget {
  const CoTypingIndicator({super.key});

  @override
  State<CoTypingIndicator> createState() => _CoTypingIndicatorState();
}

class _CoTypingIndicatorState extends State<CoTypingIndicator> with SingleTickerProviderStateMixin {
  late final _c = AnimationController(vsync: this, duration: _h.typingCycle);

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    // 登记对 MediaQuery 的依赖：系统动画开关变化时重新判断
    MediaQuery.maybeDisableAnimationsOf(context);
    CoMotion.reduced ? _c.stop() : _c.repeat();
  }

  @override
  void dispose() {
    _c.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    return Semantics(
      label: '正在输入',
      child: Container(
        padding: EdgeInsets.symmetric(horizontal: _h.bubblePaddingH, vertical: _h.bubblePaddingV + _h.typingLift),
        decoration: BoxDecoration(color: c.fill8.of(dark), borderRadius: BorderRadius.circular(_h.bubbleRadius)),
        child: AnimatedBuilder(
          animation: _c,
          builder: (context, _) => CustomPaint(
            size: Size(_h.typingDot * 3 + _h.typingGap * 2, _h.typingDot),
            painter: _TypingPainter(_c.value, c.label2.of(dark)),
          ),
        ),
      ),
    );
  }
}

class _TypingPainter extends CustomPainter {
  _TypingPainter(this.phase, this.color);

  final double phase;
  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final r = _h.typingDot / 2;
    for (var i = 0; i < 3; i++) {
      // 每个点错开 1/3 周期：前半周期上浮再落下
      final p = ((phase - i / 3) % 1 + 1) % 1;
      final k = p < 0.5 ? math.sin(p * 2 * math.pi) : 0.0;
      canvas.drawCircle(Offset(r + i * (2 * r + _h.typingGap), r - _h.typingLift * k), r, Paint()..color = color.withValues(alpha: color.a * (0.5 + 0.5 * k)));
    }
  }

  @override
  bool shouldRepaint(_TypingPainter o) => o.phase != phase || o.color != color;
}

/// 日期分隔（spec 10 §7）：居中 caption，上下 12dp。
class CoChatDivider extends StatelessWidget {
  const CoChatDivider(this.text, {super.key});

  final String text;

  @override
  Widget build(BuildContext context) => Padding(
        padding: EdgeInsets.symmetric(vertical: _h.dividerPaddingV),
        child: Center(child: Text(text, style: CoTokens.type.caption.toTextStyle(color: CoTokens.color.label2.of(CoTheme.darkOf(context))))),
      );
}

/// 回复箭头（24dp）：按常见形状自绘，不含 OPPO 或 X 的图标资源。
class _ReplyPainter extends CustomPainter {
  _ReplyPainter(this.color);

  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final u = size.shortestSide / 24;
    canvas.drawPath(
      Path()
        ..moveTo(9.5 * u, 6 * u)
        ..lineTo(4.5 * u, 11 * u)
        ..lineTo(9.5 * u, 16 * u)
        ..moveTo(4.5 * u, 11 * u)
        ..lineTo(14 * u, 11 * u)
        ..cubicTo(17.5 * u, 11 * u, 19.5 * u, 13.5 * u, 19.5 * u, 18 * u),
      Paint()
        ..color = color
        ..style = PaintingStyle.stroke
        ..strokeWidth = 1.8
        ..strokeCap = StrokeCap.round
        ..strokeJoin = StrokeJoin.round,
    );
  }

  @override
  bool shouldRepaint(_ReplyPainter o) => o.color != color;
}

/// 发送箭头（向上，20dp）：自绘。
class _SendPainter extends CustomPainter {
  _SendPainter(this.color);

  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final u = size.shortestSide / 20;
    canvas.drawPath(
      Path()
        ..moveTo(10 * u, 16 * u)
        ..lineTo(10 * u, 4.5 * u)
        ..moveTo(5 * u, 9.5 * u)
        ..lineTo(10 * u, 4.5 * u)
        ..lineTo(15 * u, 9.5 * u),
      Paint()
        ..color = color
        ..style = PaintingStyle.stroke
        ..strokeWidth = 2
        ..strokeCap = StrokeCap.round
        ..strokeJoin = StrokeJoin.round,
    );
  }

  @override
  bool shouldRepaint(_SendPainter o) => o.color != color;
}
