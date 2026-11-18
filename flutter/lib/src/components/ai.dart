import 'package:flutter/widgets.dart';

import '../runtime.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import 'button.dart';
import 'indicator.dart';

/// 接收完整的累计正文。追加内容依次淡入；替换和截短直接显示新正文。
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
  final _letters = <({int end, double start})>[];
  int _settled = 0;
  String? _previous;
  bool _reduced = false;

  void _update() {
    final text = widget.text, old = _previous, t = CoTokens.ai;
    final fade = t.fade.inMilliseconds, step = t.stagger.inMilliseconds;
    if (_reduced || (old == null && !widget.animateInitial) || (old != null && !text.startsWith(old))) {
      _clock.stop();
      _letters.clear();
      _settled = 0;
      _previous = text;
      return;
    }
    if (text == old) return;
    // 从旧文本的最后一个字素重新分段，处理跨数据块收到的组合音标和表情。
    var offset = old?.length ?? 0;
    double? inherited;
    if (old != null && old.isNotEmpty) {
      if (_letters.isEmpty) {
        offset -= old.characters.last.length;
        inherited = _clock.value - fade;
      } else {
        final last = _letters.removeLast();
        offset = _letters.isEmpty ? _firstOffset : _letters.last.end;
        inherited = last.start;
        if (_settled > _letters.length) _settled = _letters.length;
      }
    }
    if (_letters.isEmpty) _firstOffset = offset;
    var start = inherited ?? _clock.value;
    for (final letter in text.substring(offset).characters) {
      offset += letter.length;
      _letters.add((end: offset, start: start));
      start = (start + step).clamp(_clock.value, double.infinity);
    }
    _previous = text;
    if (_letters.isEmpty) return;
    final end = _letters.last.start + fade;
    if (end > _clock.value) {
      _clock.animateTo(end, duration: Duration(microseconds: ((end - _clock.value) * 1000).ceil()), curve: Curves.linear);
    }
  }

  int _firstOffset = 0;
  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    _reduced = MediaQuery.disableAnimationsOf(context) || CoMotion.reduced;
    _update();
  }
  @override
  void didUpdateWidget(CoStreamingText oldWidget) { super.didUpdateWidget(oldWidget); _update(); }
  @override
  void dispose() { _clock.dispose(); super.dispose(); }

  @override
  Widget build(BuildContext context) {
    final color = widget.color ?? widget.style?.color ?? CoTokens.color.label1.resolve(context);
    final style = (widget.style ?? CoTokens.type.bodyXL.toTextStyle()).copyWith(color: color);
    final t = CoTokens.ai;
    return Semantics(container: true, liveRegion: true, label: widget.text, excludeSemantics: true, child: AnimatedBuilder(animation: _clock, builder: (context, _) {
      final now = _clock.value, fade = t.fade.inMilliseconds;
      while (_settled < _letters.length && _letters[_settled].start + fade <= now) { _settled++; }
      if (_settled == _letters.length) return Text(widget.text, style: style);
      var offset = _settled == 0 ? _firstOffset : _letters[_settled - 1].end;
      final spans = <InlineSpan>[TextSpan(text: widget.text.substring(0, offset))];
      for (var i = _settled; i < _letters.length && _letters[i].start <= now; i++) {
        final letter = _letters[i];
        final progress = t.ease.curve.transform(((now - letter.start) / fade).clamp(0, 1));
        final ink = Color.lerp(const Color(0xffffffff), color, (progress / t.colorPhase).clamp(0, 1))!;
        spans.add(TextSpan(text: widget.text.substring(offset, letter.end), style: TextStyle(color: ink.withValues(alpha: color.a * progress))));
        offset = letter.end;
      }
      if (offset < widget.text.length) spans.add(TextSpan(text: widget.text.substring(offset), style: const TextStyle(color: Color(0x00000000))));
      return Text.rich(TextSpan(children: spans), style: style);
    }));
  }
}

/// 展开状态由调用方保存；完成文案可以包含生成耗时。
class CoThinkingSection extends StatelessWidget {
  const CoThinkingSection({super.key, required this.text, required this.expanded, required this.onExpandedChange,
    this.thinking = true, this.completedLabel = '思考完成'});
  final String text, completedLabel;
  final bool expanded, thinking;
  final ValueChanged<bool> onExpandedChange;

  @override
  Widget build(BuildContext context) {
    final t = CoTokens.ai, c = CoTokens.color;
    return Container(padding: EdgeInsets.symmetric(horizontal: t.insetH, vertical: t.insetV), clipBehavior: Clip.antiAlias,
      decoration: ShapeDecoration(color: t.surface.resolve(context), shape: coSmoothShape(CoTokens.radius.s)),
      child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
        Semantics(container: true, button: true, expanded: expanded, child: GestureDetector(behavior: HitTestBehavior.opaque, onTap: () => onExpandedChange(!expanded),
          child: CoPressMask(shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(t.pressRadius)), child: Row(children: [
            Expanded(child: Padding(padding: EdgeInsetsDirectional.fromSTEB(t.titleStart, t.titleVertical, t.titleEnd, t.titleVertical),
              child: Text(thinking ? '深度思考中…' : completedLabel, maxLines: 1, overflow: TextOverflow.ellipsis,
                style: CoTokens.type.bodyM.toTextStyle(color: c.label1.resolve(context))))),
            CoExpandArrow(expanded: expanded),
          ])))),
        if (expanded) Padding(padding: EdgeInsets.only(top: t.bodyGap), child: DecoratedBox(
          decoration: BoxDecoration(border: BorderDirectional(start: BorderSide(color: t.rule.resolve(context), width: t.ruleWidth))),
          child: Padding(padding: EdgeInsetsDirectional.only(start: t.bodyInset + t.ruleWidth, end: t.bodyInset), child: CoStreamingText(text, animateInitial: false,
            style: CoTokens.type.bodyXS.toTextStyle(color: c.label2.resolve(context)))))),
      ]));
  }
}
