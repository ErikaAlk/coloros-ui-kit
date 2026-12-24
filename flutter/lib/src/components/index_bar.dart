import 'dart:math' as math;

import 'package:flutter/widgets.dart';

import '../native.dart';
import '../theme.dart';
import '../tokens.g.dart';

final _x = CoTokens.indexBar;

/// COUI 默认的键：* A … Z #。
final List<String> coIndexKeys = ['*', for (var c = 65; c <= 90; c++) String.fromCharCode(c), '#'];

/// 高度放不下全部键时显示的条目（COUITouchSearchView 的折叠）：能放 [fit] 格就显示 fit 格，首尾保留，奇数位用圆点代替。返回键下标，-1 为圆点。
List<int> coIndexSlots(int count, int fit) {
  if (fit >= count) return [for (var i = 0; i < count; i++) i];
  final m = math.max(1, fit.isEven ? fit - 1 : fit);
  if (m == 1) return const [0];
  final letters = (m + 1) ~/ 2;
  return [for (var i = 0; i < m; i++) i.isOdd ? -1 : ((i ~/ 2) * (count - 1) / (letters - 1)).round()];
}

double _used(int count, double height) {
  final n = coIndexSlots(count, ((height - 2 * _x.paddingV + _x.cellGap) / (_x.cell + _x.cellGap)).floor()).length;
  return n * _x.cell + (n - 1) * _x.cellGap;
}

/// 字母索引条（COUITouchSearchView，spec 06 §12）：贴在列表右缘，宽 39dp、右距 5dp；每格 14dp、间距 2dp，字 12dp（不随系统字号）。
/// 按住拖动时在左侧 8dp 弹出 48dp 圆形气泡显示当前键（出现 350ms、消失 300ms，缩放 0.8↔1），每换一个键振动一次并回调 [onSelect]。
/// 高度不够时把部分键折叠成圆点，触摸仍按全部键均分。放在 Stack 里贴右缘、高度撑满。[enabledKeys] 之外的键画成 label3 且不回调。
class CoIndexBar extends StatefulWidget {
  CoIndexBar({super.key, required this.onSelect, List<String>? keys, this.enabledKeys}) : keys = keys ?? coIndexKeys;

  final ValueChanged<String> onSelect;
  final List<String> keys;
  final Set<String>? enabledKeys;

  @override
  State<CoIndexBar> createState() => _CoIndexBarState();
}

class _CoIndexBarState extends State<CoIndexBar> with SingleTickerProviderStateMixin {
  int _active = -1;
  double _y = 0;
  String _key = '';
  late final _popup = AnimationController(vsync: this, duration: _x.popupEnter, reverseDuration: _x.popupExit);

  void _hit(double y, double height) {
    final used = _used(widget.keys.length, height);
    final top = (height - used) / 2;
    final i = ((y - top) / math.max(1, used) * widget.keys.length).floor().clamp(0, widget.keys.length - 1);
    setState(() => _y = y.clamp(top, top + used));
    if (i == _active) return;
    final first = _active < 0;
    setState(() {
      _active = i;
      _key = widget.keys[i];
    });
    if (first) _popup.forward();
    CoNative.haptic(308);
    if (widget.enabledKeys?.contains(_key) ?? true) widget.onSelect(_key);
  }

  void _end() {
    setState(() => _active = -1);
    _popup.reverse();
  }

  @override
  void dispose() {
    _popup.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    return Semantics(
      label: '字母索引',
      child: Padding(
        padding: EdgeInsets.only(right: _x.marginEnd),
        child: SizedBox(
          width: _x.width,
          child: LayoutBuilder(builder: (context, box) {
            final h = box.maxHeight;
            return GestureDetector(
              behavior: HitTestBehavior.opaque,
              onVerticalDragDown: (d) => _hit(d.localPosition.dy, h),
              onVerticalDragUpdate: (d) => _hit(d.localPosition.dy, h),
              onVerticalDragEnd: (_) => _end(),
              onVerticalDragCancel: _end,
              child: Stack(clipBehavior: Clip.none, children: [
                Positioned.fill(
                  child: CustomPaint(
                    painter: _KeysPainter(widget.keys, widget.enabledKeys, _active, _x.text.of(dark), CoTokens.color.label3.of(dark), CoThemeColor.of(context).primaryText.of(dark)),
                  ),
                ),
                AnimatedBuilder(
                  animation: _popup,
                  builder: (context, _) {
                    final t = _x.ease.curve.transform(_popup.value);
                    if (t <= 0) return const SizedBox.shrink();
                    final s = _x.popupSize;
                    final top = math.max(_x.popupTopMin - s / 2, _y - s / 2);
                    return Positioned(
                      left: -(_x.popupGap + s),
                      top: top,
                      child: Opacity(
                        opacity: t,
                        child: Transform.scale(
                          scale: _x.popupScaleFrom + (1 - _x.popupScaleFrom) * t,
                          child: PhysicalModel(
                            shape: BoxShape.circle,
                            color: CoTokens.color.surfaceTop.of(dark),
                            elevation: CoTokens.shadow.fallbackLevel2.elevation,
                            shadowColor: CoTokens.shadow.fallbackLevel2.color,
                            child: SizedBox.square(
                              dimension: s,
                              child: Center(child: Text(_key, style: TextStyle(fontSize: _x.popupTextSize, fontWeight: FontWeight.w500, color: _x.popupText.of(dark)))),
                            ),
                          ),
                        ),
                      ),
                    );
                  },
                ),
              ]),
            );
          }),
        ),
      ),
    );
  }
}

class _KeysPainter extends CustomPainter {
  _KeysPainter(this.keys, this.enabled, this.active, this.color, this.disabled, this.highlight);

  final List<String> keys;
  final Set<String>? enabled;
  final int active;
  final Color color, disabled, highlight;

  @override
  void paint(Canvas canvas, Size size) {
    final slots = coIndexSlots(keys.length, ((size.height - 2 * _x.paddingV + _x.cellGap) / (_x.cell + _x.cellGap)).floor());
    var y = (size.height - _used(keys.length, size.height)) / 2;
    for (final k in slots) {
      if (k < 0) {
        canvas.drawCircle(Offset(size.width / 2, y + _x.cell / 2), _x.dotSize / 2, Paint()..color = color);
      } else {
        final c = k == active ? highlight : (enabled != null && !enabled!.contains(keys[k]) ? disabled : color);
        final tp = TextPainter(
          text: TextSpan(text: keys[k], style: TextStyle(fontSize: _x.textSize, fontWeight: FontWeight.w500, color: c)),
          textDirection: TextDirection.ltr,
          textScaler: TextScaler.noScaling,
        )..layout();
        tp.paint(canvas, Offset((size.width - tp.width) / 2, y + (_x.cell - tp.height) / 2));
      }
      y += _x.cell + _x.cellGap;
    }
  }

  @override
  bool shouldRepaint(_KeysPainter o) =>
      o.active != active || o.color != color || o.disabled != disabled || o.highlight != highlight || o.keys != keys || o.enabled != enabled;
}
