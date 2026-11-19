import 'package:flutter/widgets.dart';

import '../runtime.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import 'button.dart';
import 'indicator.dart';

final _a = CoTokens.ai;

/// 一个字素：在正文里的结束位置，以及开始淡入的时刻（ms，按组件自己的时钟）。
typedef _Letter = ({int end, double start});

/// 流式正文：[text] 传累计的完整正文。追加的部分按字素依次淡入（每字 200ms、错开 20ms，前半段从白色过渡到正文色，
/// 短信 AgentCUIPrinterAnimTextView）；新片段排在还没出完的字后面。替换或截短时直接显示新正文。
/// 历史消息传 `animateInitial: false`，第一次构建不播。系统关闭动画时直接显示。
/// 还没轮到的字先透明占位，所以一段到达时行数一次排好，后面的内容不会随着字一个个出现而抖动。
class CoStreamingText extends StatefulWidget {
  const CoStreamingText(this.text, {super.key, this.style, this.color, this.animateInitial = true});
  final String text;
  final TextStyle? style;
  final Color? color;
  final bool animateInitial;

  @override
  State<CoStreamingText> createState() => _StreamingTextState();
}

class _StreamingTextState extends State<CoStreamingText> with SingleTickerProviderStateMixin {
  late final _clock = AnimationController.unbounded(vsync: this);
  final _letters = <_Letter>[];
  int _settled = 0, _firstOffset = 0;
  String _text = '';
  bool _started = false;

  bool get _animate => !(MediaQuery.maybeDisableAnimationsOf(context) ?? false) && !CoMotion.reduced;

  void _update() {
    final next = widget.text, old = _text, now = _clock.value, fade = _a.fade.inMilliseconds.toDouble(), step = _a.stagger.inMilliseconds;
    final animate = _animate && (widget.animateInitial || _started);
    _started = true;
    if (next == old) return;
    _text = next;
    if (!animate || !next.startsWith(old)) {
      _clock.stop();
      _letters.clear();
      _settled = 0;
      _firstOffset = next.length;
      return;
    }
    int offset;
    double start;
    if (_letters.isEmpty) {
      // 队列空：从旧正文最后一个字素起重新切分（它已经显示完，起点放在过去，不会再闪一次）
      offset = old.isEmpty ? 0 : old.length - old.characters.last.length;
      start = old.isEmpty ? now : now - fade;
      _firstOffset = offset;
      _settled = 0;
    } else {
      final last = _letters.removeLast();
      offset = _letters.isEmpty ? _firstOffset : _letters.last.end;
      start = last.start;
      if (_settled > _letters.length) _settled = _letters.length;
    }
    var first = true;
    for (final g in next.substring(offset).characters) {
      if (!first) start = start + step < now ? now : start + step;
      offset += g.length;
      _letters.add((end: offset, start: start));
      first = false;
    }
    final end = _letters.last.start + fade;
    if (end > now) _clock.animateTo(end, duration: Duration(microseconds: ((end - now) * 1000).ceil()), curve: Curves.linear);
  }

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    if (!_started) {
      _update();
    } else if (!_animate && _letters.isNotEmpty) {
      _clock.stop();
      _letters.clear();
      _firstOffset = _text.length;
    }
  }

  @override
  void didUpdateWidget(CoStreamingText oldWidget) {
    super.didUpdateWidget(oldWidget);
    _update();
  }

  @override
  void dispose() {
    _clock.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final color = widget.color ?? widget.style?.color ?? CoTokens.color.label1.resolve(context);
    final style = (widget.style ?? CoTokens.type.bodyXL.toTextStyle()).copyWith(color: color);
    return Semantics(container: true, label: widget.text, excludeSemantics: true, child: AnimatedBuilder(animation: _clock, builder: (context, _) {
      final now = _clock.value, fade = _a.fade.inMilliseconds;
      while (_settled < _letters.length && _letters[_settled].start + fade <= now) {
        _settled++;
      }
      if (_settled == _letters.length) return Text(_text, style: style);
      var from = _settled == 0 ? _firstOffset : _letters[_settled - 1].end;
      final spans = <InlineSpan>[TextSpan(text: _text.substring(0, from))];
      for (var i = _settled; i < _letters.length && _letters[i].start <= now; i++) {
        final l = _letters[i];
        final p = _a.ease.curve.transform(((now - l.start) / fade).clamp(0.0, 1.0));
        final ink = Color.lerp(const Color(0xFFFFFFFF), color, (p / _a.colorPhase).clamp(0.0, 1.0))!;
        spans.add(TextSpan(text: _text.substring(from, l.end), style: TextStyle(color: ink.withValues(alpha: color.a * p))));
        from = l.end;
      }
      if (from < _text.length) spans.add(TextSpan(text: _text.substring(from), style: const TextStyle(color: Color(0x00000000))));
      return Text.rich(TextSpan(children: spans), style: style);
    }));
  }
}

/// 深度思考折叠（小布记忆 layout_conversation_think_fold）：浅色底卡片，标题行 14sp 状态文字 + 24dp 展开箭头，
/// 展开后标题下 8dp 是左侧 2dp 竖线 + 12sp 思考过程（逐字淡入）。
///
/// - [title]：状态文字。思考中传"深度思考中…"，结束后传结果文案（"已深度思考（用时 12 秒）"、"思考已停止"）。
///   不传时按 [thinking] 在"深度思考中…"与 [completedLabel] 之间选。
/// - [text] 为空时只显示标题行，不画竖线（COUI 同样把正文区设为 gone）。
/// - [expanded] 由调用方保存；点标题行切换，正文高度按 400ms (0.3, 0, 0.1, 1) 展开收起，箭头同时旋转。
/// - 组件不带外边距，放在消息区里由调用方决定左右边距（聊天里与气泡同为 16dp）。
class CoThinkingSection extends StatelessWidget {
  const CoThinkingSection({super.key, required this.text, required this.expanded, required this.onExpandedChange,
    this.title, this.thinking = true, this.completedLabel = '思考完成'});
  final String text, completedLabel;
  final String? title;
  final bool expanded, thinking;
  final ValueChanged<bool> onExpandedChange;

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color, motion = CoTokens.expandableList;
    final label = title ?? (thinking ? '深度思考中…' : completedLabel);
    final open = expanded && text.isNotEmpty;
    final header = Semantics(container: true, button: true, header: true, expanded: expanded, label: label, excludeSemantics: true,
      child: GestureDetector(behavior: HitTestBehavior.opaque, onTap: () => onExpandedChange(!expanded), child: Row(children: [
        Expanded(child: Padding(padding: EdgeInsetsDirectional.fromSTEB(_a.titleStart, _a.titleVertical, _a.titleEnd, _a.titleVertical),
          child: Text(label, maxLines: 1, overflow: TextOverflow.ellipsis, style: CoTokens.type.bodyM.toTextStyle(color: c.label1.resolve(context))))),
        // 按压只在箭头上画 32dp 圆（think_fold_btn_bg：ripple 半径 16dp），整行都能点
        SizedBox.square(dimension: CoTokens.expandArrow.size, child: OverflowBox(maxWidth: _a.pressRadius * 2, maxHeight: _a.pressRadius * 2,
          child: CoPressMask(shape: const CircleBorder(), child: SizedBox.square(dimension: _a.pressRadius * 2,
            child: Center(child: CoExpandArrow(expanded: expanded, color: c.label2.resolve(context))))))),
      ])));
    final body = Padding(padding: EdgeInsets.only(top: _a.bodyGap), child: IntrinsicHeight(child: Row(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      DecoratedBox(decoration: ShapeDecoration(color: _a.rule.resolve(context), shape: const StadiumBorder()), child: SizedBox(width: _a.ruleWidth)),
      SizedBox(width: _a.bodyInset),
      Expanded(child: Padding(padding: EdgeInsetsDirectional.only(end: _a.bodyInset),
        child: CoStreamingText(text, style: CoTokens.type.bodyXS.toTextStyle(color: c.label2.resolve(context))))),
    ])));
    return Container(
      padding: EdgeInsets.symmetric(horizontal: _a.insetH, vertical: _a.insetV),
      clipBehavior: Clip.antiAlias,
      decoration: ShapeDecoration(color: _a.surface.resolve(context), shape: coSmoothShape(CoTokens.radius.s)),
      child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
        header,
        // 高度从当前位置过渡；收起时正文保持挂载，再展开不会重播已经出完的字
        TweenAnimationBuilder<double>(
          tween: Tween(end: open ? 1 : 0),
          duration: CoMotion.reduced ? Duration.zero : motion.duration,
          curve: motion.ease.curve,
          child: body,
          builder: (context, t, child) => Offstage(offstage: t == 0 && !open, child: ClipRect(child: Align(alignment: Alignment.topCenter, heightFactor: t,
              child: Opacity(opacity: t, child: ExcludeSemantics(excluding: !open, child: child))))),
        ),
      ]),
    );
  }
}
