import 'package:flutter/gestures.dart';
import 'package:flutter/physics.dart';
import 'package:flutter/widgets.dart';

import '../native.dart';
import '../runtime.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';

final _s = CoTokens.switch_;

/// ColorOS 17 开关（COUISwitch，spec 05 §2）。44×24dp，照 COUI 原样。
/// 音效没做：COUI 用的是 OPPO 自带的 ogg 资产，不能打包。
class CoSwitch extends StatefulWidget {
  const CoSwitch({super.key, required this.value, required this.onChanged, this.enabled = true});

  final bool value;
  final ValueChanged<bool>? onChanged;
  final bool enabled;

  @override
  State<CoSwitch> createState() => _CoSwitchState();
}

class _CoSwitchState extends State<CoSwitch> with TickerProviderStateMixin {
  static final double _travel = _s.width - _s.thumbPadding * 2 - _s.thumbSize;
  late final _pos = AnimationController.unbounded(vsync: this, value: widget.value ? _travel : 0);
  late final _press = AnimationController.unbounded(vsync: this);
  double? _stretchFrom; // 点击切换时的起点（拉伸只在点击时出现）
  bool _dragging = false;
  double _dragStart = 0;

  bool get _interactive => widget.enabled && widget.onChanged != null;

  void _spring(AnimationController c, double to, CoSpring s) =>
      c.animateWith(SpringSimulation(s.description, c.value, to, c.velocity, tolerance: const Tolerance(distance: 0.025)));

  @override
  void didUpdateWidget(CoSwitch old) {
    super.didUpdateWidget(old);
    if (old.value != widget.value && !_dragging) {
      _stretchFrom = _pos.value;
      _pos.animateWith(SpringSimulation(_s.toggle.description, _pos.value, widget.value ? _travel : 0, _pos.velocity)).then((_) {
        if (mounted) setState(() => _stretchFrom = null);
      });
    }
  }

  void _commit(bool v) {
    if (v == widget.value) return;
    CoNative.haptic(302);
    widget.onChanged?.call(v);
  }

  @override
  void dispose() {
    _pos.dispose();
    _press.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    final c = CoTokens.color;
    final off = (widget.enabled ? c.controlTrack : c.hover).of(dark);
    final on = widget.enabled ? c.primary.of(dark) : c.primary.of(dark).withAlpha(_s.disabledOnAlpha);
    final thumb = widget.enabled ? _s.thumb : _s.thumbDisabled.of(dark);
    return Semantics(
      toggled: widget.value,
      enabled: widget.enabled,
      onTap: _interactive ? () => _commit(!widget.value) : null,
      child: GestureDetector(
        onTapDown: _interactive ? (_) => _spring(_press, 1, _s.pressMask) : null,
        onTapCancel: _interactive ? () => _spring(_press, 0, _s.pressMask) : null,
        onTapUp: _interactive ? (_) => _spring(_press, 0, _s.pressMask) : null,
        onTap: _interactive ? () => _commit(!widget.value) : null,
        onHorizontalDragStart: _interactive
            ? (d) {
                _dragging = true;
                _dragStart = _pos.value - d.localPosition.dx * _travel / _s.width;
                _spring(_press, 1, _s.pressMask);
              }
            : null,
        onHorizontalDragUpdate: _interactive
            ? (d) => _spring(_pos, (_dragStart + d.localPosition.dx * _travel / _s.width).clamp(0.0, _travel), _s.dragFollow)
            : null,
        onHorizontalDragEnd: _interactive
            ? (d) {
                final v = d.velocity.pixelsPerSecond.dx;
                final endOn = v.abs() >= _s.flingVelocity ? v > 0 : _pos.value >= _travel / 2;
                _spring(_press, 0, _s.pressMask);
                _pos.animateWith(SpringSimulation(_s.dragSnap.description, _pos.value, endOn ? _travel : 0, _pos.velocity)).then((_) => _dragging = false);
                _commit(endOn);
              }
            : null,
        dragStartBehavior: DragStartBehavior.down,
        child: AnimatedBuilder(
          animation: Listenable.merge([_pos, _press]),
          builder: (context, _) => CustomPaint(
            size: Size(_s.width, _s.height),
            painter: _SwitchPainter(
              progress: (_pos.value / _travel).clamp(0.0, 1.0),
              pos: _pos.value,
              stretchFrom: _stretchFrom,
              off: off,
              on: on,
              thumb: thumb,
              press: _press.value.clamp(0.0, 1.0),
              pressColor: c.press.of(dark),
              shadow: widget.enabled,
            ),
          ),
        ),
      ),
    );
  }
}

class _SwitchPainter extends CustomPainter {
  _SwitchPainter({
    required this.progress,
    required this.pos,
    required this.stretchFrom,
    required this.off,
    required this.on,
    required this.thumb,
    required this.press,
    required this.pressColor,
    required this.shadow,
  });

  final double progress, pos, press;
  final double? stretchFrom;
  final Color off, on, thumb, pressColor;
  final bool shadow;

  @override
  void paint(Canvas canvas, Size size) {
    final track = coCapsuleShape.getOuterPath(Offset.zero & size);
    canvas.drawPath(track, Paint()..color = Color.lerp(off, on, progress)!);
    if (press > 0) canvas.drawPath(track, Paint()..color = pressColor.withValues(alpha: pressColor.a * press));
    // 点击切换时滑块先拉长到 1.3 倍再回落，以左缘为锚点（COUI 原样，往左切换时不对称）
    double stretch = 1;
    final from = stretchFrom;
    if (from != null) {
      final travel = _s.width - _s.thumbPadding * 2 - _s.thumbSize;
      final t = ((pos - from).abs() / travel).clamp(0.0, 1.0);
      stretch = t < _s.stretchPeak
          ? 1 + (_s.stretchMax - 1) * t / _s.stretchPeak
          : 1 + (_s.stretchMax - 1) * (1 - t) / (1 - _s.stretchPeak);
    }
    final left = _s.thumbPadding + pos;
    final r = RRect.fromLTRBR(left, _s.thumbPadding, left + _s.thumbSize * stretch, _s.thumbPadding + _s.thumbSize, Radius.circular(_s.thumbSize / 2));
    if (shadow) {
      canvas.drawRRect(r.shift(Offset(0, _s.thumbShadowDy)),
          Paint()..color = _s.thumbShadowColor..maskFilter = MaskFilter.blur(BlurStyle.normal, _s.thumbShadowRadius / 2));
    }
    canvas.drawRRect(r, Paint()..color = thumb);
  }

  @override
  bool shouldRepaint(_SwitchPainter o) => true;
}
