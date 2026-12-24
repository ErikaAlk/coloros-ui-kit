import 'dart:math' as math;

import 'package:flutter/semantics.dart';
import 'package:flutter/widgets.dart';

import '../focus.dart';
import '../material_surface.dart';
import '../native.dart';
import '../runtime.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../touch_motion.dart';
import 'button.dart' show CoPressMask;
import 'red_dot_stepper.dart' show CoRedDot;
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
/// 自己的靠右、主题色底；对方的靠左、fill8 底；最宽行宽 × 0.78；只有 1–3 个表情时不画气泡、放大到 36sp；
/// 整体跟手按压；长按振动后回调 [onLongPress]（应用在这里弹 `showCoBottomSheet` + [CoMessageActionPanel]）；
/// [onReply] 非空时可向内侧滑动回复。越过阈值振动，松手触发，读屏有「回复」操作。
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

  double get _direction => widget.mine == (Directionality.of(context) == TextDirection.ltr) ? -1 : 1;

  void _update(DragUpdateDetails d) {
    final next = (_drag.value + d.delta.dx * _direction * _h.replyResistance).clamp(0.0, _h.replyMaxDrag);
    _drag.snap(next);
    final crossed = next >= _h.replyThreshold;
    if (crossed && !_crossed) CoNative.haptic(302);
    _crossed = crossed;
  }

  void _end(DragEndDetails _) {
    if (_crossed) widget.onReply?.call();
    _reset();
  }

  void _reset() {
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
    final fg = mine ? CoThemeColor.of(context).onPrimary.of(dark) : c.label1.of(dark);
    final hasAvatar = !mine && widget.avatar != null;
    final n = coJumboEmojiCount(widget.text);
    final jumbo = n >= 1 && n <= _h.jumboEmojiMax;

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
            onHorizontalDragCancel: widget.onReply == null ? null : _reset,
            // 只有 1–3 个表情的消息不画气泡，直接放大显示（X 私信的做法）
            child: jumbo
                ? Text(widget.text, style: TextStyle(fontSize: _h.jumboEmojiSize))
                : DecoratedBox(
                    decoration: BoxDecoration(color: bg, borderRadius: radius),
                    child: Padding(
                      padding: EdgeInsets.symmetric(horizontal: _h.bubblePaddingH, vertical: _h.bubblePaddingV),
                      child: Text(widget.text, style: CoTokens.type.bodyXL.toTextStyle(color: fg)),
                    ),
                  ),
          ),
        ),
      );
      bubble = Listener(
        onPointerCancel: widget.onReply == null ? null : (_) => _reset(),
        child: bubble,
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
              PositionedDirectional(
                start: mine ? null : (_drag.value - _h.replyIconSize) / 2,
                end: mine ? (_drag.value - _h.replyIconSize) / 2 : null,
                child: Opacity(
                  opacity: f,
                  child: Transform.scale(scale: 0.5 + 0.5 * f, child: CustomPaint(size: Size.square(_h.replyIconSize), painter: _ReplyPainter(c.label2.of(dark)))),
                ),
              ),
            Transform.translate(offset: Offset(_direction * _drag.value, 0), child: child),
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

/// 长按面板里的一项操作（回复、转发、置顶、复制、删除……）。[danger] 用错误色（删除、举报）。
class CoMessageAction {
  const CoMessageAction(this.label, this.icon, this.onTap, {this.danger = false});

  final String label;
  final Widget Function(Color tint) icon;
  final VoidCallback onTap;
  final bool danger;
}

/// 消息长按面板的内容（spec 10 §4；布局参考 X：上面一格格圆底表情，下面一列操作）。放进 `showCoBottomSheet(blur: true)`：
/// 容器是 COUI 面板，内容按 X 排。表情每行 6 个，[onMoreEmoji] 非空时最后一格是「+」。
class CoMessageActionPanel extends StatelessWidget {
  const CoMessageActionPanel({super.key, required this.emojis, required this.onReact, required this.actions, this.onMoreEmoji, this.moreIcon});

  final List<String> emojis;
  final ValueChanged<String> onReact;
  final List<CoMessageAction> actions;
  final VoidCallback? onMoreEmoji;
  final Widget Function(Color tint)? moreIcon;

  Widget _cell(BuildContext context, String label, VoidCallback onTap, Widget child) => Semantics(
        button: true,
        label: label,
        excludeSemantics: true,
        child: CoTouchMotion(
          child: GestureDetector(
            onTap: onTap,
            child: Container(
              width: _h.sheetEmojiCell,
              height: _h.sheetEmojiCell,
              decoration: BoxDecoration(color: CoTokens.color.fill8.of(CoTheme.darkOf(context)), shape: BoxShape.circle),
              child: Center(child: child),
            ),
          ),
        ),
      );

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    final cells = <Widget>[
      for (final e in emojis) _cell(context, e, () => onReact(e), Text(e, style: TextStyle(fontSize: _h.sheetEmojiSize))),
      if (onMoreEmoji != null)
        _cell(context, '更多表情', onMoreEmoji!, SizedBox.square(dimension: _h.sheetActionIconSize, child: moreIcon?.call(c.label1.of(dark)))),
    ];
    final rows = <Widget>[];
    for (var i = 0; i < cells.length; i += _h.sheetEmojiColumns) {
      final row = cells.sublist(i, math.min(i + _h.sheetEmojiColumns, cells.length));
      while (row.length < _h.sheetEmojiColumns) {
        row.add(SizedBox.square(dimension: _h.sheetEmojiCell));
      }
      rows.add(Padding(padding: EdgeInsets.symmetric(vertical: _h.sheetEmojiGap / 2), child: Row(mainAxisAlignment: MainAxisAlignment.spaceBetween, children: row)));
    }
    return Padding(
      padding: EdgeInsets.fromLTRB(_h.sheetPaddingH, _h.sheetPaddingTop, _h.sheetPaddingH, 0),
      child: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.stretch, children: [
        ...rows,
        SizedBox(height: _h.sheetEmojiGapToActions),
        for (final a in actions)
          Semantics(
            button: true,
            child: GestureDetector(
              onTap: a.onTap,
              behavior: HitTestBehavior.opaque,
              child: SizedBox(
                height: _h.sheetActionHeight,
                child: Row(children: [
                  SizedBox.square(dimension: _h.sheetActionIconSize, child: a.icon((a.danger ? c.error : c.label1).of(dark))),
                  SizedBox(width: _h.sheetActionIconGap),
                  Text(a.label, style: CoTokens.type.bodyXL.toTextStyle(color: (a.danger ? c.error : c.label1).of(dark))),
                ]),
              ),
            ),
          ),
      ]),
    );
  }
}

/// 图片 / 视频 / GIF 消息（spec 10 §2.2）：整张图就是气泡，20dp 圆角、没有内边距；自己的靠右，最宽行宽 × 0.78。长按同文字气泡。
class CoChatMedia extends StatelessWidget {
  const CoChatMedia({super.key, required this.mine, required this.child, this.onTap, this.onLongPress});

  final bool mine;
  final Widget child;
  final VoidCallback? onTap;
  final VoidCallback? onLongPress;

  @override
  Widget build(BuildContext context) => LayoutBuilder(
        builder: (context, box) => Align(
          alignment: mine ? Alignment.centerRight : Alignment.centerLeft,
          child: ConstrainedBox(
            constraints: BoxConstraints(maxWidth: box.maxWidth * _h.bubbleMaxWidth),
            child: CoTouchMotion(
              deform: false,
              rubber: false,
              child: GestureDetector(
                onTap: onTap,
                onLongPress: onLongPress == null
                    ? null
                    : () {
                        CoNative.haptic(302);
                        onLongPress!();
                      },
                child: ClipRRect(borderRadius: BorderRadius.circular(_h.mediaRadius), child: child),
              ),
            ),
          ),
        ),
      );
}

/// 会话页顶部（spec 10 §1；布局参考 X）：没有标题栏底板，左边悬浮返回圆钮、右边 [actions]，中间对方头像，名字在头像下方的材质胶囊里。
/// 背景是顶栏同款渐变模糊；内容顶部要留 状态栏 + `CoTokens.topBar.height` + `CoTokens.chat.headerNameHeight`。
class CoChatHeader extends StatelessWidget {
  const CoChatHeader({super.key, required this.name, required this.avatar, required this.navigation, this.actions = const [], this.onProfileTap, this.fraction = 1});

  final String name;
  final Widget avatar;
  final CoBarAction navigation;
  final List<CoBarAction> actions;
  final VoidCallback? onProfileTap;
  final double fraction;

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    final t = CoTokens.topBar;
    final top = MediaQuery.paddingOf(context).top;
    final h = top + t.height + _h.headerNameHeight;
    return SizedBox(
      height: h + CoTokens.material.topBarBlur.extraHeight,
      child: Stack(children: [
        Positioned.fill(child: CoBarBackdrop(fraction, h)),
        // 返回键、名字胶囊、右侧按钮互不重叠：共用一次背景快照
        BackdropGroup(
          child: Stack(children: [
            Positioned(
              left: t.paddingH,
              right: t.paddingH,
              top: top,
              height: t.height,
              child: Row(children: [
                CoBarButton(navigation),
                const Spacer(),
                for (var i = 0; i < actions.length; i++) ...[if (i > 0) SizedBox(width: t.buttonGap), CoBarButton(actions[i])],
              ]),
            ),
            Positioned(
              left: 0,
              right: 0,
              top: top + (t.height - _h.headerAvatarSize) / 2,
              child: Semantics(
                button: onProfileTap != null,
                label: name,
                excludeSemantics: true,
                child: GestureDetector(
                  onTap: onProfileTap,
                  child: Column(mainAxisSize: MainAxisSize.min, children: [
                    ClipOval(child: SizedBox.square(dimension: _h.headerAvatarSize, child: avatar)),
                    Transform.translate(
                      offset: Offset(0, -_h.headerNameOverlap),
                      child: CoMaterialSurface(
                        preset: CoMaterialPreset.topBarCapsule,
                        fallbackColor: (dark ? c.fillSolid : c.bar).of(dark),
                        shape: coCapsuleShape,
                        child: SizedBox(
                          height: _h.headerNameHeight,
                          child: Padding(
                            padding: EdgeInsets.symmetric(horizontal: _h.headerNamePaddingH),
                            child: Center(widthFactor: 1, child: Text(name, maxLines: 1, style: CoTokens.type.bodyL.toTextStyle(color: c.label1.of(dark)))),
                          ),
                        ),
                      ),
                    ),
                  ]),
                ),
              ),
            ),
          ]),
        ),
      ]),
    );
  }
}

/// 聊天输入栏（spec 10 §5；布局参考 X）：左侧附件圆钮 [attach] → 材质输入胶囊（最多 5 行）。
/// 胶囊右端：没有文字时是 [voice]（语音键），有文字时换成 32dp 主题色实心圆的发送键，从 0.5 放大进来。
/// 贴底放，它自己让出导航条和键盘（`MediaQuery.viewInsets` + `padding`，键盘弹起时逐帧跟随）；外层用 Scaffold 或
/// `MediaQuery.removeViewInsets` 让过的不会重复让。底下不托渐变模糊（用户 2026-11-17 定），消息从输入栏后面露出；
/// 附件钮、输入胶囊用悬浮底栏材质（自带模糊）。点输入栏以外的地方失焦收键盘。
class CoChatComposer extends StatefulWidget {
  const CoChatComposer({super.key, required this.controller, required this.onSend, this.hint = '私信', this.attach, this.voice, this.sendLabel = '发送', this.reply});

  final TextEditingController controller;
  final VoidCallback onSend;
  final String hint;
  final CoBarAction? attach;
  final CoBarAction? voice;
  final String sendLabel;
  final CoChatReply? reply;

  @override
  State<CoChatComposer> createState() => _CoChatComposerState();
}

class _CoChatComposerState extends State<CoChatComposer> with SingleTickerProviderStateMixin {
  final _focus = FocusNode();
  final _outside = CoTapOutside();
  late final _springs = CoSprings(this);
  late final _show = _springs.add(_has ? 1 : 0);

  bool get _has => widget.controller.text.trim().isNotEmpty;

  @override
  void initState() {
    super.initState();
    widget.controller.addListener(_onText);
  }

  @override
  void didUpdateWidget(CoChatComposer oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.controller != widget.controller) {
      oldWidget.controller.removeListener(_onText);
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
    final has = _has;
    final trailing = AnimatedBuilder(
      animation: _springs,
      builder: (context, _) {
        final v = _show.value;
        return SizedBox.square(
          dimension: _h.composerTrailingSize,
          child: Stack(alignment: Alignment.center, children: [
            if (widget.voice != null)
              Opacity(
                opacity: (1 - v).clamp(0.0, 1.0),
                child: Builder(builder: (anchor) => Semantics(
                  button: true,
                  label: widget.voice!.semanticLabel,
                  enabled: !has && widget.voice!.enabled,
                  onTap: has ? null : widget.voice!.callbackFor(anchor),
                  excludeSemantics: true,
                  child: GestureDetector(
                    onTap: has ? null : widget.voice!.callbackFor(anchor),
                    child: SizedBox.square(dimension: CoTokens.topBar.iconSize, child: widget.voice!.icon?.call((widget.voice!.enabled ? c.label1 : c.label3).of(dark))),
                  ),
                )),
              ),
            Opacity(
              opacity: v.clamp(0.0, 1.0),
              child: Transform.scale(
                scale: _h.sendScaleFrom + (1 - _h.sendScaleFrom) * v.clamp(0.0, 1.2),
                child: Semantics(
                  button: true,
                  label: widget.sendLabel,
                  enabled: has,
                  excludeSemantics: true,
                  child: GestureDetector(
                    onTap: has
                        ? () {
                            CoNative.haptic(302);
                            widget.onSend();
                          }
                        : null,
                    child: Container(
                      decoration: BoxDecoration(color: accent, shape: BoxShape.circle),
                      child: Center(child: CustomPaint(size: Size.square(_h.sendIconSize), painter: _SendPainter(CoThemeColor.of(context).onPrimary.of(dark)))),
                    ),
                  ),
                ),
              ),
            ),
          ]),
        );
      },
    );
    // 悬浮底栏材质（BOTTOM_BAR，自带模糊）：底下没有托底，顶栏按钮那种不模糊、只叠色的材质会透出后面的消息
    final input = CoMaterialSurface(
      preset: CoMaterialPreset.floatingBar,
      fallbackColor: c.bar.of(dark),
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(_h.composerMinHeight / 2)),
      child: Column(mainAxisSize: MainAxisSize.min, children: [
        _AnimatedReplyPreview(widget.reply),
        ConstrainedBox(
        constraints: BoxConstraints(minHeight: _h.composerMinHeight),
        child: Padding(
          padding: EdgeInsets.only(left: _h.composerInputPaddingH, right: _h.composerTrailingGap),
          child: Row(crossAxisAlignment: CrossAxisAlignment.end, children: [
            Expanded(
              child: Padding(
                padding: EdgeInsets.symmetric(vertical: _h.bubblePaddingV + 2),
                child: Stack(alignment: Alignment.centerLeft, children: [
                  if (widget.controller.text.isEmpty)
                    IgnorePointer(child: Text(widget.hint, maxLines: 1, style: CoTokens.type.bodyXL.toTextStyle(color: c.label2.of(dark)))),
                  EditableText(
                    controller: widget.controller,
                    focusNode: _focus,
                    minLines: 1,
                    maxLines: _h.composerMaxLines,
                    style: CoTokens.type.bodyXL.toTextStyle(color: c.label1.of(dark)),
                    cursorColor: accent,
                    backgroundCursorColor: c.label3.of(dark),
                    selectionColor: accent.withValues(alpha: 0.3),
                    onTapOutside: _outside.down,
                    onTapUpOutside: (e) => _outside.up(e, _focus),
                  ),
                ]),
              ),
            ),
            SizedBox(width: _h.composerTrailingGap),
            SizedBox(height: _h.composerMinHeight, child: Center(child: trailing)),
          ]),
        ),
        ),
      ]),
    );
    // 键盘弹起时 viewInsets 是键盘高度、padding 底部归零；收起时反过来，所以两者相加就是要让出的高度
    final bottom = MediaQuery.viewInsetsOf(context).bottom + MediaQuery.paddingOf(context).bottom;
    // 整个输入栏是一个点按区域：点附件、发送不算"点外部"
    return TextFieldTapRegion(
      child: Padding(
        padding: EdgeInsets.only(bottom: bottom),
        child: Padding(
        padding: EdgeInsets.symmetric(horizontal: _h.composerPaddingH, vertical: _h.composerPaddingV),
        // 附件键、输入框互不重叠，背景在它们之前画好：共用一次背景快照
        child: BackdropGroup(
          child: Row(crossAxisAlignment: CrossAxisAlignment.end, children: [
            if (widget.attach != null) ...[
              SizedBox(height: _h.composerMinHeight, child: Center(child: CoChatRoundButton(widget.attach!))),
              SizedBox(width: _h.composerGap),
            ],
            Expanded(child: input),
          ]),
        ),
        ),
      ),
    );
  }
}

class CoChatReply {
  const CoChatReply({required this.sender, required this.summary, required this.onCancel});

  final String sender;
  final String summary;
  final VoidCallback onCancel;
}

class _AnimatedReplyPreview extends StatelessWidget {
  const _AnimatedReplyPreview(this.reply);
  final CoChatReply? reply;

  @override
  Widget build(BuildContext context) {
    final current = reply;
    final duration = CoMotion.reduced ? Duration.zero : _h.replyPreviewDuration;
    final curve = _h.replyPreviewEase.curve;
    final height = current == null ? 0.0 : 1.0;
    return TweenAnimationBuilder<double>(
      tween: Tween(begin: height, end: height), duration: duration, curve: curve,
      builder: (context, value, child) => ClipRect(child: Align(
        alignment: Alignment.topCenter, heightFactor: value, child: child,
      )),
      child: AnimatedSwitcher(
        duration: duration, switchInCurve: curve, switchOutCurve: curve,
        layoutBuilder: (child, previous) => Stack(clipBehavior: Clip.none, children: [
          for (final old in previous)
            ExcludeSemantics(child: IgnorePointer(child: old)),
          ?child,
        ]),
        child: current == null ? const SizedBox(width: double.infinity) :
            _ReplyPreview(current, key: ValueKey((current.sender, current.summary))),
      ),
    );
  }
}

class _ReplyPreview extends StatelessWidget {
  const _ReplyPreview(this.reply, {super.key});
  final CoChatReply reply;

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    final c = CoTokens.color;
    final secondary = c.label2.of(dark);
    return Padding(
      padding: EdgeInsetsDirectional.only(start: _h.composerGap, end: _h.composerTrailingGap, top: _h.composerGap),
      child: Row(children: [
        Container(width: CoTokens.topBar.buttonSize, height: CoTokens.topBar.buttonSize, alignment: Alignment.center,
          decoration: BoxDecoration(color: c.fill8.of(dark), borderRadius: BorderRadius.circular(_h.composerGap)),
          child: CustomPaint(size: Size.square(_h.replyIconSize), painter: _ReplyPainter(secondary))),
        SizedBox(width: _h.composerGap),
        Expanded(child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
          Text('回复给 ${reply.sender}', maxLines: 1, overflow: TextOverflow.ellipsis, style: CoTokens.type.headlineS.toTextStyle(color: c.label1.of(dark))),
          Text(reply.summary, maxLines: 1, overflow: TextOverflow.ellipsis, style: CoTokens.type.bodyL.toTextStyle(color: secondary)),
        ])),
        SizedBox(width: _h.composerGap),
        Semantics(button: true, label: '取消回复', child: GestureDetector(onTap: reply.onCancel, behavior: HitTestBehavior.opaque,
          child: SizedBox.square(dimension: _h.composerMinHeight, child: Center(child: Container(
            width: _h.replyIconSize, height: _h.replyIconSize, alignment: Alignment.center,
            decoration: BoxDecoration(color: c.fill8.of(dark), shape: BoxShape.circle),
            child: ExcludeSemantics(child: Text('×', style: CoTokens.type.bodyXL.toTextStyle(color: secondary))),
          ))))),
      ]),
    );
  }
}

/// 聊天页底部的圆钮（附件、回到底部）：顶栏圆钮的尺寸，材质用悬浮底栏的附属圆钮（自带模糊）。
/// 不用 [CoBarButton]：顶栏按钮的材质按 COUI 不模糊，靠顶栏下面的渐变模糊托底；聊天输入区不托底，用它会透出后面的消息。
class CoChatRoundButton extends StatelessWidget {
  const CoChatRoundButton(this.action, {super.key});

  final CoBarAction action;

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    return Semantics(
      button: true,
      label: action.semanticLabel,
      excludeSemantics: true,
      enabled: action.enabled,
      onTap: action.callbackFor(context),
      child: CoTouchMotion(
        enabled: action.enabled,
        child: GestureDetector(
          onTap: action.callbackFor(context),
          child: SizedBox.square(
            dimension: CoTokens.topBar.buttonSize,
            child: CoMaterialSurface(
              preset: CoMaterialPreset.accessory,
              fallbackColor: c.bar.of(dark),
              shape: const CircleBorder(),
              spotlight: action.enabled ? CoSpotlightSpec.opaqueMedium2 : null,
              child: Center(child: SizedBox.square(dimension: CoTokens.topBar.iconSize, child: action.icon?.call((action.enabled ? c.label1 : c.label3).of(dark)))),
            ),
          ),
        ),
      ),
    );
  }
}

/// 回到底部键的向下箭头（24dp）：给 `CoChatRoundButton(CoBarAction(…, icon: (t) => CoDownIcon(t)))` 用。自绘。
class CoDownIcon extends StatelessWidget {
  const CoDownIcon(this.tint, {super.key});

  final Color tint;

  @override
  Widget build(BuildContext context) => CustomPaint(size: Size.square(CoTokens.topBar.iconSize), painter: _DownPainter(tint));
}

class _DownPainter extends CustomPainter {
  _DownPainter(this.color);

  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final u = size.shortestSide / 24;
    canvas.drawPath(
      Path()
        ..moveTo(12 * u, 4.5 * u)
        ..lineTo(12 * u, 19 * u)
        ..moveTo(5.5 * u, 12.5 * u)
        ..lineTo(12 * u, 19 * u)
        ..lineTo(18.5 * u, 12.5 * u),
      Paint()
        ..color = color
        ..style = PaintingStyle.stroke
        ..strokeWidth = 1.8
        ..strokeCap = StrokeCap.round
        ..strokeJoin = StrokeJoin.round,
    );
  }

  @override
  bool shouldRepaint(_DownPainter o) => o.color != color;
}

/// 只由表情组成时返回字素个数，否则 0。用来判断要不要画成大表情。
int coJumboEmojiCount(String text) {
  final t = text.trim();
  if (t.isEmpty) return 0;
  for (final r in t.runes) {
    if (!_isEmojiPart(r)) return 0;
  }
  return t.characters.length;
}

bool _isEmojiPart(int cp) =>
    (cp >= 0x1F000 && cp <= 0x1FAFF) || (cp >= 0x2600 && cp <= 0x27BF) || (cp >= 0x2300 && cp <= 0x23FF) || (cp >= 0x2B00 && cp <= 0x2BFF) ||
    cp == 0x200D || cp == 0xFE0F || cp == 0x20E3 || (cp >= 0xE0020 && cp <= 0xE007F) || cp == 0x3030 || cp == 0x303D || cp == 0x3297 || cp == 0x3299 ||
    cp == 0x00A9 || cp == 0x00AE || cp == 0x203C || cp == 0x2049 || cp == 0x2122;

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
/// 会话列表行（spec 10 §8）。头像由应用提供，未读状态同时提供给读屏。
class CoConversationRow extends StatelessWidget {
  const CoConversationRow({super.key, required this.title, required this.preview, required this.time, required this.avatar,
    required this.onTap, this.note, this.unread = false});
  final String title, preview, time;
  final String? note;
  final Widget avatar;
  final VoidCallback onTap;
  final bool unread;

  @override
  Widget build(BuildContext context) {
    final row = CoTokens.chat.conversation, c = CoTokens.color, type = CoTokens.type;
    final titleStyle = type.bodyXL.toTextStyle(color: c.label1.resolve(context)).copyWith(fontWeight: unread ? FontWeight.bold : FontWeight.w500);
    final secondary = type.bodyL.toTextStyle(color: c.label2.resolve(context));
    return MergeSemantics(child: Semantics(button: true, value: unread ? '未读' : null,
      child: GestureDetector(onTap: onTap, behavior: HitTestBehavior.opaque, child: CoPressMask(shape: const RoundedRectangleBorder(),
        child: ConstrainedBox(constraints: BoxConstraints(minHeight: row.minHeight), child: Padding(
          padding: EdgeInsets.symmetric(horizontal: row.paddingH, vertical: row.paddingV),
          child: Row(children: [
            ExcludeSemantics(child: ClipOval(child: SizedBox.square(dimension: row.avatar, child: avatar))),
            SizedBox(width: row.avatarGap),
            Expanded(child: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.start, children: [
              LayoutBuilder(builder: (_, box) => Row(children: [
                Expanded(child: Text.rich(TextSpan(text: title, style: titleStyle, children: [
                  if (note != null && note!.isNotEmpty) TextSpan(text: '  ${note!}', style: secondary),
                ]), maxLines: 1, overflow: TextOverflow.ellipsis)),
                ConstrainedBox(constraints: BoxConstraints(maxWidth: math.min(box.maxWidth / 2, CoTokens.list.statusMaxWidth)),
                  child: Text(time, maxLines: 1, overflow: TextOverflow.ellipsis, style: type.caption.toTextStyle(color: c.label2.resolve(context)))),
              ])),
              SizedBox(height: row.previewGap),
              Row(children: [
                Expanded(child: Text(preview, maxLines: 1, overflow: TextOverflow.ellipsis, style: secondary)),
                if (unread) const ExcludeSemantics(child: CoRedDot()),
              ]),
            ])),
          ]),
        ))))));
  }
}
