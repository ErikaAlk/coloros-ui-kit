import 'dart:math' as math;
import 'dart:ui' as ui;

import 'package:flutter/widgets.dart';

import '../runtime.dart';
import '../theme.dart';
import '../tokens.g.dart';

final _k = CoTokens.checkbox;

enum CoCheckState { off, partial, on }

/// ColorOS 17 复选框（COUICheckBox，spec 05 §3）。三态；点击时未选 / 半选 → 全选，全选 → 未选（由调用方在 [onTap] 里改状态）。
/// 动效：300ms cubic(0.3,0,0.1,1)；选中时先放大到 1.08 倍，前 150ms 填充淡入，对勾按路径画出。没有振动与材质。
class CoCheckBox extends StatefulWidget {
  const CoCheckBox({super.key, required this.state, required this.onTap, this.enabled = true});

  /// 两态便捷写法。
  CoCheckBox.checked({super.key, required bool checked, required ValueChanged<bool>? onChanged, this.enabled = true})
      : state = checked ? CoCheckState.on : CoCheckState.off,
        onTap = onChanged == null ? null : (() => onChanged(!checked));

  final CoCheckState state;
  final VoidCallback? onTap;
  final bool enabled;

  @override
  State<CoCheckBox> createState() => _CoCheckBoxState();
}

class _CoCheckBoxState extends State<CoCheckBox> with TickerProviderStateMixin {
  late final _p = AnimationController(vsync: this, duration: _k.duration, value: widget.state == CoCheckState.off ? 0 : 1);
  late final _s = CoSprings(this);
  late final _press = _s.add(0);

  @override
  void didUpdateWidget(CoCheckBox old) {
    super.didUpdateWidget(old);
    final on = widget.state != CoCheckState.off;
    if ((old.state != CoCheckState.off) != on) on ? _p.forward() : _p.reverse();
  }

  @override
  void dispose() {
    _p.dispose();
    _s.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final t = CoThemeColor.of(context);
    final dark = CoTheme.darkOf(context);
    final interactive = widget.enabled && widget.onTap != null;
    final curve = CurvedAnimation(parent: _p, curve: const Cubic(0.3, 0, 0.1, 1));
    return Semantics(
      checked: widget.state == CoCheckState.on,
      mixed: widget.state == CoCheckState.partial,
      enabled: widget.enabled,
      onTap: interactive ? widget.onTap : null,
      child: GestureDetector(
        onTapDown: interactive ? (_) => _press.animateTo(1, CoTokens.list.pressMask) : null,
        onTapUp: interactive ? (_) => _press.animateTo(0, CoTokens.list.pressMask) : null,
        onTapCancel: interactive ? () => _press.animateTo(0, CoTokens.list.pressMask) : null,
        onTap: interactive ? widget.onTap : null,
        child: AnimatedBuilder(
          animation: Listenable.merge([curve, _s]),
          builder: (context, _) => CustomPaint(
            size: Size.square(_k.iconSize),
            painter: _CheckPainter(
              p: curve.value,
              checking: widget.state != CoCheckState.off,
              partial: widget.state == CoCheckState.partial,
              press: _press.value.clamp(0.0, 1.0),
              primary: (widget.enabled ? t.primary : t.primaryDisabled).of(dark),
              outline: (widget.enabled ? _k.uncheckedColor : _k.uncheckedDisabled).of(dark),
              mark: widget.enabled ? t.onPrimary.of(dark) :_k.markDisabled.of(dark),
              pressColor: c.press.of(dark),
            ),
          ),
        ),
      ),
    );
  }
}

class _CheckPainter extends CustomPainter {
  _CheckPainter({required this.p, required this.checking, required this.partial, required this.press, required this.primary, required this.outline, required this.mark, required this.pressColor});

  final double p, press;
  final bool checking, partial;
  final Color primary, outline, mark, pressColor;

  @override
  void paint(Canvas canvas, Size size) {
    final center = size.center(Offset.zero);
    // 状态层：圆形，半径 20dp
    if (press > 0) canvas.drawCircle(center, 20, Paint()..color = pressColor.withValues(alpha: pressColor.a * press));
    final fill = (p * 2).clamp(0.0, 1.0); // 选中：前半程填充淡入；取消：后半程淡出
    final s = checking ? 1 + (_k.scalePeak - 1) * math.sin(math.pi * p) : 1.0;
    canvas.save();
    canvas.translate(center.dx, center.dy);
    canvas.scale(s);
    canvas.translate(-center.dx, -center.dy);
    final box = ui.lerpDouble(_k.boxUnchecked, _k.boxChecked, fill)!;
    final r = Radius.circular(ui.lerpDouble(_k.radiusUnchecked, _k.radiusChecked, fill)!);
    final rect = Rect.fromCenter(center: center, width: box, height: box);
    if (fill < 1) {
      canvas.drawRRect(RRect.fromRectAndRadius(rect.deflate(_k.stroke / 2), r),
          Paint()
            ..style = PaintingStyle.stroke
            ..strokeWidth = _k.stroke
            ..color = outline.withValues(alpha: outline.a * (1 - fill)));
    }
    if (fill > 0) canvas.drawRRect(RRect.fromRectAndRadius(rect, r), Paint()..color = primary.withValues(alpha: primary.a * fill));
    final u = size.shortestSide / 24;
    if (partial) {
      canvas.drawRRect(
        RRect.fromRectAndRadius(Rect.fromCenter(center: center, width: _k.dashWidth, height: _k.dashHeight), Radius.circular(_k.dashHeight / 2)),
        Paint()..color = mark.withValues(alpha: mark.a * fill),
      );
    } else if (p > 0) {
      // 对勾按路径长度裁剪（AVD 的 trim）
      final full = Path()
        ..moveTo(7.2 * u, 12.4 * u)
        ..lineTo(10.6 * u, 15.6 * u)
        ..lineTo(16.8 * u, 8.8 * u);
      final metrics = full.computeMetrics().toList();
      final total = metrics.fold<double>(0, (a, m) => a + m.length);
      var left = total * p;
      final seg = Path();
      for (final m in metrics) {
        if (left <= 0) break;
        seg.addPath(m.extractPath(0, math.min(left, m.length)), Offset.zero);
        left -= m.length;
      }
      canvas.drawPath(seg, Paint()
        ..style = PaintingStyle.stroke
        ..strokeWidth = _k.markStroke
        ..strokeCap = StrokeCap.round
        ..strokeJoin = StrokeJoin.round
        ..color = mark);
    }
    canvas.restore();
  }

  @override
  bool shouldRepaint(_CheckPainter o) => true;
}
