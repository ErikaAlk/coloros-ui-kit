import 'dart:math' as math;

import 'package:flutter/physics.dart';
import 'package:flutter/widgets.dart';

import '../runtime.dart';
import '../theme.dart';
import '../tokens.g.dart';

final _i = CoTokens.pageIndicator;

/// 每个点的大小档：3 大、2 中、1 小、0 隐藏（COUIPageIndicator）。大点窗口最多 maxVisible − 2 个、从 [windowStart] 起；
/// 窗口外第 1 个点为中、第 2 个为小，再往外隐藏；同时显示超过 maxVisible 个时先去掉小点。页数不超过 maxVisible 时全是大点。
List<int> coIndicatorLevels(int count, int windowStart, [int? maxVisible]) {
  final max = maxVisible ?? _i.maxVisible;
  if (count <= max) return List.filled(count, 3);
  final large = max - 2;
  final ws = windowStart.clamp(0, count - large);
  final lv = [
    for (var i = 0; i < count; i++)
      switch (i < ws ? ws - i : (i >= ws + large ? i - (ws + large - 1) : 0)) { 0 => 3, 1 => 2, 2 => 1, _ => 0 },
  ];
  if (lv.where((v) => v > 0).length > max) {
    for (var i = 0; i < lv.length; i++) {
      if (lv[i] == 1) lv[i] = 0;
    }
  }
  return lv;
}

/// 大点窗口跟着选中页移动：选中页走出窗口时把窗口推过去，留在窗口内时不动。
int coIndicatorWindow(int current, int windowStart, int count, [int? maxVisible]) {
  final max = maxVisible ?? _i.maxVisible;
  if (count <= max) return 0;
  final large = max - 2;
  final ws = current < windowStart ? current : (current > windowStart + large - 1 ? current - large + 1 : windowStart);
  return ws.clamp(0, count - large);
}

/// 页面指示点（COUIPageIndicator，spec 05 §15）：6dp 点、间距 3dp；最多显示 6 个，靠边的点逐级缩成 4.5dp、2.5dp。
/// [page] 是当前页（可以带小数：传 PageController.page 时选中点跟手移动），选中点用弹簧（阻尼 1、刚度 1500）跟随。
/// [onPageTap] 不为 null 时点点跳页。读屏朗读"第 x 页，共 n 页"。
class CoPageIndicator extends StatefulWidget {
  const CoPageIndicator({super.key, required this.count, required this.page, this.onPageTap, this.description});

  final int count;
  final double page;
  final ValueChanged<int>? onPageTap;
  final String Function(int page, int count)? description;

  @override
  State<CoPageIndicator> createState() => _CoPageIndicatorState();
}

class _CoPageIndicatorState extends State<CoPageIndicator> with TickerProviderStateMixin {
  int _ws = 0;
  late final _sel = AnimationController.unbounded(vsync: this, value: widget.page);
  late final _size = AnimationController(vsync: this, duration: _i.sizeDuration, value: 1);
  List<double> _from = [], _to = [];

  List<double> _target() {
    _ws = coIndicatorWindow(widget.page.round(), _ws, widget.count);
    return [for (final l in coIndicatorLevels(widget.count, _ws)) switch (l) { 3 => _i.dot, 2 => _i.dotMedium, 1 => _i.dotSmall, _ => 0.0 }];
  }

  List<double> get _sizes {
    final t = _i.ease.curve.transform(_size.value);
    return [for (var k = 0; k < _to.length; k++) (k < _from.length ? _from[k] : _to[k]) + (_to[k] - (k < _from.length ? _from[k] : _to[k])) * t];
  }

  @override
  void initState() {
    super.initState();
    _from = _to = _target();
  }

  @override
  void didUpdateWidget(CoPageIndicator old) {
    super.didUpdateWidget(old);
    if (old.page != widget.page) {
      if (CoMotion.reduced) {
        _sel.value = widget.page;
      } else {
        _sel.animateWith(SpringSimulation(_i.follow.description, _sel.value, widget.page, _sel.velocity));
      }
    }
    final next = _target();
    if (next.length != _to.length || [for (var k = 0; k < next.length; k++) next[k] != _to[k]].any((x) => x)) {
      _from = next.length == _to.length ? _sizes : next;
      _to = next;
      _size.forward(from: 0);
    }
  }

  @override
  void dispose() {
    _sel.dispose();
    _size.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final n = widget.count;
    if (n <= 0) return const SizedBox.shrink();
    final p = widget.page.round().clamp(0, n - 1);
    final desc = widget.description?.call(p, n) ?? '第 ${p + 1} 页，共 $n 页';
    return Semantics(
      label: desc,
      child: AnimatedBuilder(
        animation: Listenable.merge([_sel, _size]),
        builder: (context, _) {
          final sizes = _sizes;
          final visible = sizes.where((s) => s > 0).length;
          final width = sizes.fold<double>(0, (a, b) => a + b) + _i.gap * math.max(0, visible - 1);
          return GestureDetector(
            behavior: HitTestBehavior.opaque,
            onTapUp: widget.onPageTap == null
                ? null
                : (d) {
                    var x = 0.0;
                    for (var k = 0; k < n; k++) {
                      if (sizes[k] <= 0) continue;
                      if (d.localPosition.dx < x + sizes[k] + _i.gap / 2) return widget.onPageTap!(k);
                      x += sizes[k] + _i.gap;
                    }
                  },
            child: CustomPaint(
              size: Size(width, _i.dot),
              painter: _DotsPainter(sizes, _sel.value.clamp(0, n - 1).toDouble(), _i.color.resolve(context), _i.selected.resolve(context)),
            ),
          );
        },
      ),
    );
  }
}

class _DotsPainter extends CustomPainter {
  _DotsPainter(this.sizes, this.sel, this.color, this.selected);

  final List<double> sizes;
  final double sel;
  final Color color, selected;

  @override
  void paint(Canvas canvas, Size size) {
    final centers = List.filled(sizes.length, 0.0);
    var x = 0.0;
    final cy = size.height / 2;
    for (var k = 0; k < sizes.length; k++) {
      centers[k] = x + sizes[k] / 2;
      if (sizes[k] > 0) {
        canvas.drawCircle(Offset(x + sizes[k] / 2, cy), sizes[k] / 2, Paint()..color = color);
        x += sizes[k] + _i.gap;
      }
    }
    final a = sel.floor().clamp(0, sizes.length - 1), b = math.min(a + 1, sizes.length - 1);
    final f = sel - a;
    canvas.drawCircle(Offset(centers[a] + (centers[b] - centers[a]) * f, cy), (sizes[a] * (1 - f) + sizes[b] * f) / 2, Paint()..color = selected);
  }

  @override
  bool shouldRepaint(_DotsPainter o) => true;
}

/// 展开箭头（COUIRotateView，spec 05 §16）：朝下的箭头在展开 / 收起时旋转 180°，400ms Path(0.133, 0, 0.3, 1)。
/// 放在可折叠标题行的行尾；整行负责点击与"已展开 / 已收起"的读屏状态，箭头本身不进无障碍树。
class CoExpandArrow extends StatelessWidget {
  const CoExpandArrow({super.key, required this.expanded, this.color});

  final bool expanded;
  final Color? color;

  @override
  Widget build(BuildContext context) {
    final e = CoTokens.expandArrow;
    return ExcludeSemantics(
      child: AnimatedRotation(
        turns: expanded ? 0.5 : 0,
        duration: e.duration,
        curve: e.ease.curve,
        child: CustomPaint(size: Size.square(e.size), painter: _ChevronPainter(color ?? CoTokens.color.label3.resolve(context), e.stroke)),
      ),
    );
  }
}

class _ChevronPainter extends CustomPainter {
  _ChevronPainter(this.color, this.stroke);

  final Color color;
  final double stroke;

  @override
  void paint(Canvas canvas, Size size) {
    final k = size.shortestSide / 24;
    canvas.drawPath(
        Path()
          ..moveTo(7 * k, 10 * k)
          ..lineTo(12 * k, 15 * k)
          ..lineTo(17 * k, 10 * k),
        Paint()
          ..color = color
          ..style = PaintingStyle.stroke
          ..strokeWidth = stroke
          ..strokeCap = StrokeCap.round
          ..strokeJoin = StrokeJoin.round);
  }

  @override
  bool shouldRepaint(_ChevronPainter o) => o.color != color || o.stroke != stroke;
}

/// 可折叠标题行的读屏状态文案（COUIRotateView 在"展开"与"收起"之间切换）。
String coExpandState(bool expanded) => expanded ? '已展开' : '已收起';
