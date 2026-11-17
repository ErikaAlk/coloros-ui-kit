import 'dart:async';
import 'dart:math' as math;

import 'package:flutter/physics.dart';
import 'package:flutter/widgets.dart';

import '../theme.dart';
import '../tokens.g.dart';

final _r = CoTokens.scrollBar;

/// 可拖动滚动条（COUIScrollBar，spec 06 §6）：包住一个纵向滚动视图，叠在它右缘（RTL 左缘）。
/// 触控宽 14dp，常态可见 3dp、按住 6dp，全圆角，上内缩 8dp、下 16dp、最短 48dp；停止滚动 2000ms 后淡出（唤起后至少显示 750ms）。
/// 按住滑块拖动按比例跳转；内容不足一屏时不显示。[controller] 必须同时传给被包住的滚动视图。
class CoScrollbar extends StatefulWidget {
  const CoScrollbar({super.key, required this.controller, required this.child});

  final ScrollController controller;
  final Widget child;

  @override
  State<CoScrollbar> createState() => _CoScrollbarState();
}

class _CoScrollbarState extends State<CoScrollbar> with TickerProviderStateMixin {
  late final _alpha = AnimationController(vsync: this, duration: _r.fade);
  late final _width = AnimationController.unbounded(vsync: this, value: _r.inset);
  Timer? _hide;
  bool _pressed = false;
  double _grab = 0;

  ScrollPosition? get _pos => widget.controller.hasClients ? widget.controller.position : null;

  bool _onScroll(ScrollNotification n) {
    if (n.depth != 0) return false;
    if (n is ScrollStartNotification || n is ScrollUpdateNotification) {
      final p = n.metrics;
      if (p.maxScrollExtent > 0) {
        _hide?.cancel();
        _alpha.value = 1;
      }
    } else if (n is ScrollEndNotification && !_pressed) {
      _scheduleHide();
    }
    setState(() {});
    return false;
  }

  void _scheduleHide() {
    _hide?.cancel();
    _hide = Timer(Duration(milliseconds: math.max(_r.hideDelay.inMilliseconds, _r.minShow.inMilliseconds)), () => _alpha.reverse());
  }

  void _press(bool v) {
    _pressed = v;
    _width.animateWith(SpringSimulation(_r.widthSpring.description, _width.value, v ? _r.insetPressed : _r.inset, 0));
    if (!v) _scheduleHide();
  }

  (double, double) _thumb(double h, ScrollMetrics m) {
    final track = math.max(0.0, h - _r.insetTop - _r.insetBottom);
    final frac = m.viewportDimension / (m.viewportDimension + m.maxScrollExtent - m.minScrollExtent);
    final len = (track * frac).clamp(math.min(_r.minLength, track), track).toDouble();
    final p = m.maxScrollExtent <= m.minScrollExtent ? 0.0 : ((m.pixels - m.minScrollExtent) / (m.maxScrollExtent - m.minScrollExtent)).clamp(0.0, 1.0);
    return (_r.insetTop + (track - len) * p, len);
  }

  @override
  void dispose() {
    _hide?.cancel();
    _alpha.dispose();
    _width.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final color = _r.thumb.resolve(context);
    final rtl = Directionality.of(context) == TextDirection.rtl;
    return NotificationListener<ScrollNotification>(
      onNotification: _onScroll,
      child: Stack(children: [
        widget.child,
        Positioned(
          top: 0,
          bottom: 0,
          right: rtl ? null : 0,
          left: rtl ? 0 : null,
          width: _r.touchWidth,
          child: LayoutBuilder(builder: (context, box) {
            return GestureDetector(
              behavior: HitTestBehavior.translucent,
              onVerticalDragStart: (d) {
                final p = _pos;
                if (p == null || _alpha.value == 0 || p.maxScrollExtent <= 0) return;
                final (y, len) = _thumb(box.maxHeight, p);
                if (d.localPosition.dy < y || d.localPosition.dy > y + len) return;
                _grab = d.localPosition.dy - y;
                _hide?.cancel();
                _press(true);
              },
              onVerticalDragUpdate: (d) {
                final p = _pos;
                if (!_pressed || p == null) return;
                final (_, len) = _thumb(box.maxHeight, p);
                final track = math.max(1.0, box.maxHeight - _r.insetTop - _r.insetBottom - len);
                final f = ((d.localPosition.dy - _grab - _r.insetTop) / track).clamp(0.0, 1.0);
                p.jumpTo(p.minScrollExtent + f * (p.maxScrollExtent - p.minScrollExtent));
              },
              onVerticalDragEnd: (_) => _pressed ? _press(false) : null,
              onVerticalDragCancel: () => _pressed ? _press(false) : null,
              child: AnimatedBuilder(
                animation: Listenable.merge([_alpha, _width, widget.controller]),
                builder: (context, _) {
                  final p = _pos;
                  if (p == null || !p.hasContentDimensions || p.maxScrollExtent <= p.minScrollExtent || _alpha.value == 0) return const SizedBox.expand();
                  final (y, len) = _thumb(box.maxHeight, p);
                  final i = _width.value;
                  return CustomPaint(
                    size: Size(_r.touchWidth, box.maxHeight),
                    painter: _ThumbPainter(Rect.fromLTWH(i, y, _r.touchWidth - 2 * i, len), color.withValues(alpha: color.a * _alpha.value)),
                  );
                },
              ),
            );
          }),
        ),
      ]),
    );
  }
}

class _ThumbPainter extends CustomPainter {
  _ThumbPainter(this.rect, this.color);

  final Rect rect;
  final Color color;

  @override
  void paint(Canvas canvas, Size size) => canvas.drawRRect(RRect.fromRectAndRadius(rect, Radius.circular(rect.width / 2)), Paint()..color = color);

  @override
  bool shouldRepaint(_ThumbPainter o) => o.rect != rect || o.color != color;
}
