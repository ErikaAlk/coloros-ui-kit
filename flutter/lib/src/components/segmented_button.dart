import 'dart:math' as math;

import 'package:flutter/foundation.dart';
import 'package:flutter/widgets.dart';

import '../native.dart';
import '../runtime.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../touch_motion.dart';

final _s = CoTokens.segment;

/// ColorOS 17 分段按钮（COUISegmentButtonLayout，spec 05 §5）。高 40dp（[tiny] 32dp）。
/// 整个控件带按压跟手（缩放、橡皮筋位移、形变，spec 08），指示器另有自己的按压与橡皮筋。
/// 段宽按文字 + 2×12dp（至少 52dp）；父级给定宽度（如 `SizedBox(width: double.infinity)`）时照 COUI 分配：都窄于均分就等宽，
/// 否则窄段保持自身宽度、宽段平分，余下的再分给除最宽外的各段。
/// 指示器位置弹簧 (0.1, 0.4)；宽度单独弹簧，由短变长会冲过头（最多 7dp，Tiny 5dp），由长变短阻尼随宽度差加大；每次切换高度先压后弹（最低 0.9 倍）。
/// 按住选中段时指示器按尺寸整体缩小；拖到别的段（判定区两侧内缩 5dp）立即选中并振动 302，单击不振动。
/// 在选中段内或拖出两端时指示器走橡皮筋，最远移到按压让出的空间（中间段再多 5dp），松手弹回。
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
  late final _sp = CoSprings(this)..addListener(_onTick);
  late final _cx = _sp.add(0), _cw = _sp.add(0); // 指示器中心、宽度（逻辑像素）
  late final _dip = _sp.add(1), _press = _sp.add(1); // 切换时的高度比例、按住选中段时的整体缩放
  double _maxW = double.infinity; // 由短变长时的宽度上限
  late int _visual = widget.selectedIndex; // 指示器所在段，点选、拖动时先于外部状态更新
  List<double> _lefts = const [], _widths = const [];
  int? _pointer;
  bool _dragging = false;
  bool _posMoving = false, _armed = false; // 位置弹簧在跑；停下后下一次拖动重新取橡皮筋起点
  double _anchor = 0, _lastX = 0; // 橡皮筋原点（按下时的指示器中心，切换后为目标段中心）与起算的手指位置
  CoTouchPhysics? _phys;

  double get _inset => widget.tiny ? _s.indicatorInsetTiny : _s.indicatorInset;
  double get _height => widget.tiny ? _s.heightTiny : _s.height;
  double get _w => math.min(_cw.value, _maxW);

  void _onTick() {
    if (_posMoving && _cx.value == _cx.target && _cx.velocity == 0) {
      _posMoving = false;
      _armed = true;
    }
  }

  // 拖动时各段判定区两侧内缩 [shrink]，落在缝里或两端外返回 −1
  int _indexAt(double dx, double shrink) {
    for (var i = 0; i < _lefts.length; i++) {
      if (dx >= _lefts[i] + shrink && dx <= _lefts[i] + _widths[i] - shrink) return i;
    }
    return -1;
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
    _anchor = c1;
    // 橡皮筋是另一个弹簧：位置弹簧不接它的速度，从首末两段中心之间静止起步（运动中夹住见 build）
    if (!_posMoving) {
      _cx
        ..velocity = 0
        ..value = _cx.value.clamp(_lefts.first + _widths.first / 2, _lefts.last + _widths.last / 2);
    }
    _posMoving = true;
    _cx.animateTo(c1, _s.move);
    _cw.velocity = _s.widthVelocity / dpr;
    _cw.animateTo(w1, CoSpring(bounce, response));
    if (dip) {
      _dip.velocity = _s.heightVelocity / dpr / (_height - 2 * _inset);
      _dip.animateTo(1, _s.dip);
    }
  }

  void _select(int i, {required bool haptic}) {
    setState(() => _visual = i);
    widget.onSelect(i);
    if (haptic) CoNative.haptic(302); // 拖动跨段振动
    _moveTo(i, dip: true);
  }

  // 橡皮筋：最远移到按压让出的空间，中间段再多 5dp
  void _rubber(double x) {
    if (_armed) {
      _lastX = x;
      _armed = false;
    }
    final d = x - _lastX;
    if (d == 0) return;
    final free = (1 - _press.value) * _w / 2;
    final m = _visual == 0 || _visual == _widths.length - 1 ? free : free + _s.switchDistance;
    _cx.animateTo(_anchor + (m > 0 ? _phys!.rubber(d, _s.rubberCoef, m) : 0), _s.rubber);
  }

  void _release() {
    _pointer = null;
    if (!_dragging) return;
    _dragging = false;
    _press.animateTo(1, _phys!.pressOut);
    if (!_posMoving && _visual < _widths.length) _cx.animateTo(_lefts[_visual] + _widths[_visual] / 2, _s.rubber);
  }

  @override
  void didUpdateWidget(CoSegmentedButton old) {
    super.didUpdateWidget(old);
    // 外部改值或无障碍点选；自己选中的已经跟过去了
    if (widget.selectedIndex != _visual) {
      _visual = widget.selectedIndex;
      _moveTo(_visual, dip: true);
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
      } else if (changed && !_dragging) {
        _moveTo(_visual, dip: false); // 段宽变了（换文字、改宽度）：指示器重新对齐
      }
      final dpr = MediaQuery.devicePixelRatioOf(context);
      final lo = lefts.isEmpty ? 0.0 : lefts.first + widths.first / 2, hi = lefts.isEmpty ? 0.0 : lefts.last + widths.last / 2;

      return CoTouchMotion(
        child: Listener(
          onPointerDown: (e) {
            if (_pointer != null || _lefts.isEmpty) return;
            _pointer = e.pointer;
            final x = e.localPosition.dx;
            // 按在选中段或指示器上才进入拖动；按在别的段只在松手时选中
            _dragging = _indexAt(x, 0) == _visual || (x - _cx.value).abs() <= _w * _press.value / 2 + _s.indicatorHitSlopPx / dpr;
            if (!_dragging) return;
            _lastX = x;
            _anchor = _cx.value;
            _phys = CoTouchPhysics(_w, _height - 2 * _inset, dpr);
            _press.animateTo(_phys!.pressTarget, _phys!.pressIn);
          },
          onPointerMove: (e) {
            if (e.pointer != _pointer || !_dragging) return;
            final x = e.localPosition.dx;
            final j = _indexAt(x, _s.switchDistance);
            if (j >= 0 && j != _visual) {
              _select(j, haptic: true);
            } else if (!_posMoving) {
              _rubber(x);
            }
          },
          onPointerUp: (e) {
            if (e.pointer != _pointer) return;
            final j = _indexAt(e.localPosition.dx, _dragging ? _s.switchDistance : 0);
            _release();
            if (j >= 0 && j != _visual) _select(j, haptic: false);
          },
          onPointerCancel: (e) {
            if (e.pointer == _pointer) _release();
          },
          child: SizedBox(
            width: x + _inset,
            height: _height,
            child: DecoratedBox(
              decoration: ShapeDecoration(color: _s.bg.of(dark), shape: coCapsuleShape),
              child: Stack(fit: StackFit.expand, children: [
                AnimatedBuilder(
                  animation: _sp,
                  builder: (context, _) => CustomPaint(
                    painter: _IndicatorPainter(
                      _posMoving ? _cx.value.clamp(lo, hi) : _cx.value, // COUI 的位置弹簧夹在首末两段中心之间
                      _w * _press.value,
                      _inset,
                      math.max(_dip.value, _s.dipMin) * _press.value,
                      _s.indicator.of(dark),
                      _s.shadow.of(dark),
                    ),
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
  _IndicatorPainter(this.cx, this.w, this.inset, this.hk, this.color, this.shadow);

  final double cx, w, inset, hk; // hk：高度比例（切换下压 × 按压缩放）
  final Color color, shadow;

  @override
  void paint(Canvas canvas, Size size) {
    if (w <= 0) return;
    final h = (size.height - 2 * inset) * hk;
    final top = (size.height - h) / 2;
    // 指示器不画出轨道内边距（橡皮筋拉到两端时被截住）
    final left = math.max(cx - w / 2, inset), right = math.min(cx + w / 2, size.width - inset);
    final r = Radius.circular(h / 2);
    // 指示器阴影：从指示器顶部下移 2dp 起画
    canvas.drawRRect(RRect.fromLTRBR(left, top + _s.shadowOffset, right, top + _s.shadowOffset + h, r), Paint()..color = shadow);
    canvas.drawRRect(RRect.fromLTRBR(left, top, right, top + h, r), Paint()..color = color);
  }

  @override
  bool shouldRepaint(_IndicatorPainter o) => true;
}
