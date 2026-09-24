import 'package:flutter/widgets.dart';

import '../native.dart';
import '../runtime.dart';
import '../theme.dart';
import '../tokens.g.dart';

final _b = CoTokens.seekBar;

/// ColorOS 17 滑块（COUISeekBar，spec 05 §6）。轨道 20dp 胶囊，按下放大 1.4 倍；白色滑块点嵌在进度胶囊末端，按下 6→8dp。
/// 点击跳转 (0, 0.3)，拖动柔性跟手 (0, 0.15)；拖动振动 305、到端 306（OPLUS 常量，非 ColorOS 上不振），同一进度值只振一次。
/// [value] 取 0..1；进度按 [steps] 份计振动与无障碍步进。
/// ponytail: 没做甩动惯性、纹理滑块的三层高光和按压聚光，需要时按 spec 05 §6 补。
class CoSeekBar extends StatefulWidget {
  const CoSeekBar({super.key, required this.value, required this.onChanged, this.enabled = true, this.steps = 100, this.onChangeEnd});

  final double value;
  final ValueChanged<double>? onChanged;
  final bool enabled;
  final int steps;
  final ValueChanged<double>? onChangeEnd;

  @override
  State<CoSeekBar> createState() => _CoSeekBarState();
}

class _CoSeekBarState extends State<CoSeekBar> with SingleTickerProviderStateMixin {
  late final _s = CoSprings(this);
  late final _shown = _s.add(widget.value), _press = _s.add(0), _thumb = _s.add(0);
  bool _dragging = false;
  late int _lastStep = (widget.value * widget.steps).round();

  bool get _interactive => widget.enabled && widget.onChanged != null;

  @override
  void didUpdateWidget(CoSeekBar old) {
    super.didUpdateWidget(old);
    if (!_dragging && old.value != widget.value) _shown.animateTo(widget.value, _b.jump);
  }

  @override
  void dispose() {
    _s.dispose();
    super.dispose();
  }

  double _valueAt(double dx, double w) => ((dx - _b.paddingH) / (w - 2 * _b.paddingH)).clamp(0.0, 1.0);

  void _emit(double v) {
    widget.onChanged?.call(v);
    final step = (v * widget.steps).round();
    if (step == _lastStep) return;
    _lastStep = step;
    CoNative.haptic(step == 0 || step == widget.steps ? 306 : 305);
  }

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    return LayoutBuilder(builder: (context, box) {
      final w = box.maxWidth;
      return Semantics(
        slider: true,
        enabled: widget.enabled,
        value: '${(widget.value * 100).round()}%',
        increasedValue: '${((widget.value + 1 / widget.steps).clamp(0.0, 1.0) * 100).round()}%',
        decreasedValue: '${((widget.value - 1 / widget.steps).clamp(0.0, 1.0) * 100).round()}%',
        onIncrease: _interactive ? () => widget.onChanged!((widget.value + 1 / widget.steps).clamp(0.0, 1.0)) : null,
        onDecrease: _interactive ? () => widget.onChanged!((widget.value - 1 / widget.steps).clamp(0.0, 1.0)) : null,
        child: Listener(
          onPointerDown: _interactive
              ? (e) {
                  _press.animateTo(1, _b.trackSpring);
                  _thumb.animateTo(1, _b.thumbGrow);
                  final v = _valueAt(e.localPosition.dx, w);
                  _shown.animateTo(v, _b.jump); // 点击跳转
                  _emit(v);
                }
              : null,
          onPointerMove: _interactive
              ? (e) {
                  _dragging = true;
                  final v = _valueAt(e.localPosition.dx, w);
                  _shown.animateTo(v, _b.follow);
                  _emit(v);
                }
              : null,
          onPointerUp: _interactive ? (_) => _end() : null,
          onPointerCancel: _interactive ? (_) => _end() : null,
          child: AnimatedBuilder(
            animation: _s,
            builder: (context, _) => CustomPaint(
              size: Size(w, _b.trackHeight * _b.pressedScale + 8),
              painter: _SeekPainter(
                value: _shown.value.clamp(0.0, 1.0),
                press: _press.value,
                thumbGrow: _thumb.value,
                track: _b.track.of(dark),
                progress: (widget.enabled ? c.primary : c.primaryDisabled).of(dark),
                thumb: widget.enabled ? _b.thumb : _b.thumbDisabled.of(dark),
                shadow: _b.thumbShadow.of(dark),
              ),
            ),
          ),
        ),
      );
    });
  }

  void _end() {
    _dragging = false;
    _press.animateTo(0, _b.trackSpring);
    _thumb.animateTo(0, _b.thumbShrink);
    widget.onChangeEnd?.call(widget.value);
  }
}

class _SeekPainter extends CustomPainter {
  _SeekPainter({required this.value, required this.press, required this.thumbGrow, required this.track, required this.progress, required this.thumb, required this.shadow});

  final double value, press, thumbGrow;
  final Color track, progress, thumb, shadow;

  @override
  void paint(Canvas canvas, Size size) {
    final pad = _b.paddingH;
    final h = _b.trackHeight * (1 + (_b.pressedScale - 1) * press);
    final cy = size.height / 2;
    final x = pad + (size.width - 2 * pad) * value;
    final left = pad - h / 2, right = size.width - pad + h / 2;
    final r = Radius.circular(h / 2);
    canvas.drawRRect(RRect.fromLTRBR(left, cy - h / 2, right, cy + h / 2, r), Paint()..color = track);
    canvas.drawRRect(RRect.fromLTRBR(left, cy - h / 2, x + h / 2, cy + h / 2, r), Paint()..color = progress);
    final tr = _b.thumbRadius + (_b.thumbRadiusPressed - _b.thumbRadius) * thumbGrow;
    // 滑块阴影：半径 4dp、下移 2dp
    canvas.drawCircle(Offset(x, cy + _b.thumbShadowY), tr, Paint()
      ..color = shadow
      ..maskFilter = MaskFilter.blur(BlurStyle.normal, _b.thumbShadowRadius / 2));
    canvas.drawCircle(Offset(x, cy), tr, Paint()..color = thumb);
  }

  @override
  bool shouldRepaint(_SeekPainter o) => true;
}
