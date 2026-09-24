import 'dart:math' as math;

import 'package:flutter/foundation.dart';
import 'package:flutter/widgets.dart';

import '../native.dart';
import '../runtime.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';

final _s = CoTokens.segment;

/// ColorOS 17 分段按钮（COUISegmentButtonLayout，spec 05 §5）。高 40dp（[tiny] 32dp）。
/// 段宽按文字 + 2×12dp（至少 52dp）；父级给定宽度（如 `SizedBox(width: double.infinity)`）时照 COUI 分配：都窄于均分就等宽，
/// 否则窄段保持自身宽度、宽段平分，余下的再分给除最宽外的各段。
/// 指示器位置弹簧 (0.1, 0.4)；宽度单独弹簧，由短变长会冲过头（最多 7dp，Tiny 5dp），由长变短阻尼随宽度差加大；切换时高度先压后弹（最低 0.9 倍）。
/// 按下时高度压到 0.9 倍 (0.5, 0.6)。按住拖动可跨段选中并振动 302，单击不振动。
/// ponytail: 两端的 4dp 橡皮筋没有做。
class CoSegmentedButton extends StatefulWidget {
  const CoSegmentedButton({super.key, required this.items, required this.selectedIndex, required this.onSelect, this.tiny = false});

  final List<String> items;
  final int selectedIndex;
  final ValueChanged<int> onSelect;
  final bool tiny;

  @override
  State<CoSegmentedButton> createState() => _CoSegmentedButtonState();
}

class _CoSegmentedButtonState extends State<CoSegmentedButton> with SingleTickerProviderStateMixin {
  late final _sp = CoSprings(this);
  late final _cx = _sp.add(0), _cw = _sp.add(0), _press = _sp.add(1); // 指示器中心、宽度（逻辑像素）
  double _maxW = double.infinity; // 由短变长时的宽度上限
  late int _visual = widget.selectedIndex;
  List<double> _lefts = const [], _widths = const [];
  int? _dragIndex;
  bool _moved = false;

  double get _inset => widget.tiny ? _s.indicatorInsetTiny : _s.indicatorInset;
  double get _height => widget.tiny ? _s.heightTiny : _s.height;

  int _indexAt(double dx) {
    for (var i = 0; i < _lefts.length; i++) {
      if (dx < _lefts[i] + _widths[i]) return i;
    }
    return _lefts.length - 1;
  }

  // 移到第 i 段：位置、宽度两个弹簧；[dip] 时高度按 COUI 切换时的起始速度压一下再弹回。速度规格是物理像素。
  void _moveTo(int i, {required bool dip}) {
    if (i >= _widths.length) return;
    final w1 = _widths[i], c1 = _lefts[i] + w1 / 2, w0 = _cw.value;
    final dpr = MediaQuery.devicePixelRatioOf(context);
    final grow = w1 > w0;
    final k = math.pow((w0 - w1).abs() / math.max(w0, w1), 2).toDouble();
    final response = _s.widthResponse - (_s.widthResponse - _s.widthResponseMin) * k;
    final bounce = grow ? _s.widthBounce : _s.widthBounce - (_s.widthBounce - _s.widthBounceMin) * k;
    _maxW = grow ? w1 + (widget.tiny ? _s.extraWidthTiny : _s.extraWidth) : double.infinity;
    _cx.animateTo(c1, _s.move);
    _cw.velocity = _s.widthVelocity / dpr;
    _cw.animateTo(w1, CoSpring(bounce, response));
    if (dip) {
      _press.velocity = _s.heightVelocity / dpr / (_height - 2 * _inset);
      _press.animateTo(1, _s.press);
    }
  }

  @override
  void didUpdateWidget(CoSegmentedButton old) {
    super.didUpdateWidget(old);
    if (old.selectedIndex != widget.selectedIndex) {
      // 点选或外部改值时指示器还没过去，按 COUI 的切换动画走（含高度下压）；拖动选中时已经跟过去了
      final dip = _visual != widget.selectedIndex;
      _visual = widget.selectedIndex;
      _moveTo(widget.selectedIndex, dip: dip);
    }
  }

  @override
  void dispose() {
    _sp.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    final style = TextStyle(fontSize: _s.textSize, fontWeight: FontWeight.w500, color: c.label1.of(dark));
    final scaler = MediaQuery.textScalerOf(context);
    return LayoutBuilder(builder: (context, box) {
      final natural = [
        for (final t in widget.items)
          math.max(
            (TextPainter(text: TextSpan(text: t, style: style), textDirection: TextDirection.ltr, textScaler: scaler, maxLines: 1)..layout()).width.ceilToDouble() +
                2 * _s.paddingH,
            _s.minSegmentWidth,
          ),
      ];
      final avail = box.maxWidth - 2 * _inset;
      final widths = box.hasTightWidth || natural.fold(0.0, (a, b) => a + b) > avail ? coDistribute(natural, avail) : natural;
      final lefts = <double>[];
      var x = _inset;
      for (final w in widths) {
        lefts.add(x);
        x += w;
      }
      final changed = !listEquals(widths, _widths) || !listEquals(lefts, _lefts);
      _lefts = lefts;
      _widths = widths;
      if (_cw.value <= 0 && widths.isNotEmpty) {
        // 第一次布局：直接放到选中段
        _cw.snap(widths[widget.selectedIndex]);
        _cx.snap(lefts[widget.selectedIndex] + widths[widget.selectedIndex] / 2);
      } else if (changed && _dragIndex == null) {
        _moveTo(_visual, dip: false); // 段宽变了（换文字、改宽度）：指示器重新对齐
      }

      void up() {
        final i = _dragIndex;
        _dragIndex = null;
        if (i == null) return;
        if (i != widget.selectedIndex) {
          widget.onSelect(i);
          if (_moved) _press.animateTo(1, _s.press);
        } else {
          _press.animateTo(1, _s.press);
          if (_moved) _moveTo(i, dip: false);
        }
      }

      return Listener(
        onPointerDown: (e) {
          _dragIndex = _indexAt(e.localPosition.dx);
          _moved = false;
          _press.animateTo(_s.pressScale, _s.press);
        },
        onPointerMove: (e) {
          final j = _indexAt(e.localPosition.dx);
          if (_dragIndex == null || j == _dragIndex) return;
          setState(() {
            _dragIndex = j;
            _moved = true;
            _visual = j;
          });
          CoNative.haptic(302); // 拖动跨段振动
          _moveTo(j, dip: false);
        },
        onPointerUp: (_) => up(),
        onPointerCancel: (_) => up(),
        child: SizedBox(
          width: x + _inset,
          height: _height,
          child: DecoratedBox(
            decoration: ShapeDecoration(color: _s.bg.of(dark), shape: coCapsuleShape),
            child: Stack(fit: StackFit.expand, children: [
              AnimatedBuilder(
                animation: _sp,
                builder: (context, _) => CustomPaint(
                  painter: _IndicatorPainter(_cx.value, math.min(_cw.value, _maxW), _inset, math.max(_press.value, _s.pressScale), _s.indicator.of(dark), _s.shadow.of(dark)),
                ),
              ),
              for (var i = 0; i < widths.length; i++)
                Positioned(
                  left: lefts[i],
                  width: widths[i],
                  top: 0,
                  bottom: 0,
                  child: Semantics(
                    button: true,
                    selected: i == _visual,
                    onTap: i == widget.selectedIndex ? null : () => widget.onSelect(i),
                    child: Center(
                      child: Padding(
                        padding: EdgeInsets.symmetric(horizontal: _s.paddingH),
                        child: Text(widget.items[i], maxLines: 1, overflow: TextOverflow.ellipsis, style: style),
                      ),
                    ),
                  ),
                ),
            ]),
          ),
        ),
      );
    });
  }
}

/// COUI 的段宽分配（calculateChildrenWidths）：按自身宽度从小到大，窄于当前均分的保持自身宽度，其余平分剩下的空间；
/// 全都窄于最初的均分就全部等宽；分完还有剩余，平分给除最宽外的各段。与 Compose 版 distribute 同一算法。
@visibleForTesting
List<double> coDistribute(List<double> natural, double total) {
  final n = natural.length;
  if (n == 0) return const [];
  final order = List.generate(n, (i) => i)..sort((a, b) => natural[a].compareTo(natural[b]));
  final out = List.filled(n, 0.0);
  var rest = total, share = total / n;
  var i = 0, retried = -1;
  while (i < n) {
    final w = natural[order[i]];
    if (w < share) {
      out[order[i]] = w;
      rest -= w;
      i++;
    } else if (retried == i) {
      for (; i < n; i++) {
        out[order[i]] = share;
      }
      rest = 0;
    } else {
      share = rest / (n - i);
      retried = i;
    }
  }
  if (retried == -1) return List.filled(n, total / n);
  if (rest > 0 && n > 1) {
    for (var k = 0; k < n - 1; k++) {
      out[order[k]] += rest / (n - 1);
    }
  }
  return out;
}

class _IndicatorPainter extends CustomPainter {
  _IndicatorPainter(this.cx, this.w, this.inset, this.press, this.color, this.shadow);

  final double cx, w, inset, press;
  final Color color, shadow;

  @override
  void paint(Canvas canvas, Size size) {
    if (w <= 0) return;
    final h = (size.height - 2 * inset) * press;
    final top = (size.height - h) / 2;
    final left = cx - w / 2;
    final r = Radius.circular(h / 2);
    // 指示器阴影：从指示器顶部下移 2dp 起画
    canvas.drawRRect(RRect.fromLTRBR(left, top + _s.shadowOffset, left + w, top + _s.shadowOffset + h, r), Paint()..color = shadow);
    canvas.drawRRect(RRect.fromLTRBR(left, top, left + w, top + h, r), Paint()..color = color);
  }

  @override
  bool shouldRepaint(_IndicatorPainter o) => true;
}
