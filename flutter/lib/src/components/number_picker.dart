import 'dart:math' as math;

import 'package:flutter/widgets.dart';

import '../native.dart';
import '../theme.dart';
import '../tokens.g.dart';

final _k = CoTokens.picker;

/// 滚轮选择器（COUINumberPicker，spec 05 §8）。可见 3 行；中心带内 20dp 选中色、带外 16dp 浅色，靠裁剪切成两档（没有逐行渐变和 3D）。
/// 拖动跟手；抬手速度 ×1.6（限 750–5000px/s）按 Android 样条算滑行距离、时长 ×1.5，终点对齐整行；慢速松手 300ms 吸附；点上 / 下行各走一格。
/// 每换一个值振动 308。[wrap] 为 true 时首尾相接。字号用 dp，不随系统字体缩放（与 COUI 一致）。没有宽度约束时宽 64dp。
/// [showDivider] 为 false 时不画中心带两条线：日期、时间这类组合选择器关掉各列的线，由外层统一画通栏线（COUIDatePicker）。
/// [unitText] 固定绘制在中心数字旁；[onScrollStopped] 在点击、拖动或读屏调整结束后返回最终数值。[enabled] 为 false 时停止动画并关闭调整操作。
class CoNumberPicker extends StatefulWidget {
  const CoNumberPicker({super.key, required this.value, required this.onChanged, required this.min, required this.max, this.wrap = false, this.format,
    this.showDivider = true, this.enabled = true, this.unitText, this.semanticLabel, this.onScrollStopped});

  final int value;
  final ValueChanged<int> onChanged;
  final int min, max;
  final bool wrap;
  final String Function(int)? format;
  final bool showDivider;
  final bool enabled;
  final String? unitText, semanticLabel;
  final ValueChanged<int>? onScrollStopped;

  @override
  State<CoNumberPicker> createState() => _CoNumberPickerState();
}

class _CoNumberPickerState extends State<CoNumberPicker> with SingleTickerProviderStateMixin {
  late double _pos = (widget.value - widget.min).toDouble(); // 连续位置，单位：行
  late int _reported = widget.value;
  late final _anim = AnimationController(vsync: this)..addListener(_onAnim)..addStatusListener(_onStatus);
  double _from = 0, _to = 0;
  Curve _curve = Curves.linear;
  bool _moving = false;

  void _onStatus(AnimationStatus status) {
    if (status == AnimationStatus.completed && _moving) {
      _moving = false;
      widget.onScrollStopped?.call(widget.min + _index(_pos));
    }
  }

  int get _count => widget.max - widget.min + 1;
  int _index(double p) => widget.wrap ? p.round() % _count : p.round().clamp(0, _count - 1);
  double _clamp(double p) => widget.wrap ? p : p.clamp(0, _count - 1).toDouble();
  String _text(int v) => widget.format?.call(v) ?? '$v';

  // 位置跨过半行就换值并振动
  void _set(double p) {
    if (!widget.enabled) return;
    setState(() => _pos = p);
    final v = widget.min + _index(p);
    if (v != _reported) {
      _reported = v;
      widget.onChanged(v);
      CoNative.haptic(308);
    }
  }

  void _onAnim() => _set(_from + (_to - _from) * _curve.transform(_anim.value));

  void _settle(double target, Duration d, Curve curve) {
    if (!widget.enabled) return;
    _moving = true;
    _from = _pos;
    _to = _clamp(target);
    _curve = curve;
    _anim.duration = d;
    _anim.forward(from: 0);
  }

  // 离 [v] 最近的位置（首尾相接时不绕远路）
  double _nearest(int v) {
    final k = v.clamp(widget.min, widget.max) - widget.min;
    if (!widget.wrap) return k.toDouble();
    final d = (k - _index(_pos) + _count ~/ 2) % _count - _count ~/ 2;
    return _pos.roundToDouble() + d;
  }

  void _fling(double v) {
    final dpr = MediaQuery.devicePixelRatioOf(context);
    final rowPx = _k.rowHeight * dpr;
    final vPx = v * dpr; // 规格里的速度是物理像素
    if (v.abs() < 50) return _settle(_pos.roundToDouble(), _k.snapDuration, const Cubic(0, 0, 0.4, 1));
    final (dist, ms) = _splineFling((vPx.abs() * _k.flingScale).clamp(_k.flingMin.toDouble(), _k.flingMax.toDouble()), dpr);
    _settle((_pos - vPx.sign * dist / rowPx).roundToDouble(), Duration(milliseconds: (ms * _k.flingDurationScale).round()), const Cubic(0, 0.23, 0.1, 1));
  }

  @override
  void didUpdateWidget(CoNumberPicker old) {
    super.didUpdateWidget(old);
    if (!widget.enabled && old.enabled) {
      _anim.stop();
      _moving = false;
      _reported = widget.value;
      _pos = (widget.value - widget.min).toDouble();
    }
    if (old.min != widget.min || old.max != widget.max || old.wrap != widget.wrap) {
      _anim.stop();
      _moving = false;
      _reported = widget.value;
      _pos = (widget.value - widget.min).toDouble();
    }
    // 外部覆盖优先于手势尚未完成的动画；回传的当前值与 _reported 相同。
    if (widget.value != _reported) {
      _anim.stop();
      _moving = false;
      _reported = widget.value;
      _pos = _nearest(widget.value);
    }
  }

  @override
  void dispose() {
    _anim.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    final height = _k.rowHeight * _k.rows;
    return Semantics(
      enabled: widget.enabled,
      label: widget.semanticLabel,
      value: _text(widget.value),
      increasedValue: _text(math.min(widget.value + 1, widget.max)),
      decreasedValue: _text(math.max(widget.value - 1, widget.min)),
      onIncrease: widget.enabled ? () => _settle(_pos.roundToDouble() + 1, _k.snapDuration, const Cubic(0, 0, 0.4, 1)) : null,
      onDecrease: widget.enabled ? () => _settle(_pos.roundToDouble() - 1, _k.snapDuration, const Cubic(0, 0, 0.4, 1)) : null,
      child: GestureDetector(
        onVerticalDragDown: widget.enabled ? (_) => _anim.stop() : null, // 滑行中按下即停
        onVerticalDragUpdate: widget.enabled ? (d) { _moving = true; _set(_clamp(_pos - d.delta.dy / _k.rowHeight)); } : null,
        onVerticalDragEnd: widget.enabled ? (d) => _fling(d.velocity.pixelsPerSecond.dy) : null,
        onVerticalDragCancel: widget.enabled ? () => _settle(_pos.roundToDouble(), _k.snapDuration, const Cubic(0, 0, 0.4, 1)) : null,
        onTapUp: !widget.enabled ? null : (d) {
          final dy = d.localPosition.dy - height / 2;
          if (dy.abs() > _k.bandHalf) _settle(_pos.roundToDouble() + dy.sign, _k.snapDuration, const Cubic(0, 0, 0.4, 1));
        },
        child: CustomPaint(
          size: Size(_k.minWidth, height),
          painter: _PickerPainter(
            pos: _pos,
            count: _count,
            wrap: widget.wrap,
            text: (i) => _text(widget.min + i),
            color: (widget.enabled ? _k.color : CoTokens.color.label3).of(dark),
            selectedColor: (widget.enabled ? _k.selectedColor : CoTokens.color.label3).of(dark),
            unitText: widget.unitText,
            line: widget.showDivider ? _k.line.of(dark) : null,
            dpr: MediaQuery.devicePixelRatioOf(context),
          ),
        ),
      ),
    );
  }
}

class _PickerPainter extends CustomPainter {
  _PickerPainter({
    required this.pos,
    required this.count,
    required this.wrap,
    required this.text,
    required this.color,
    required this.selectedColor,
    required this.line,
    required this.dpr,
    this.unitText,
  });

  final double pos, dpr;
  final int count;
  final bool wrap;
  final String Function(int) text;
  final Color color, selectedColor;
  final Color? line;
  final String? unitText;

  @override
  void paint(Canvas canvas, Size size) {
    final cy = size.height / 2, band = _k.bandHalf, inset = _k.lineInset;
    if (line != null) {
      final paint = Paint()
        ..color = line!
        ..strokeWidth = 1 / dpr;
      canvas.drawLine(Offset(inset, cy - band), Offset(size.width - inset, cy - band), paint);
      canvas.drawLine(Offset(inset, cy + band), Offset(size.width - inset, cy + band), paint);
    }
    TextPainter layout(String s, double fontSize, Color c, {FontWeight weight = FontWeight.w500}) => TextPainter(
          text: TextSpan(text: s, style: TextStyle(fontSize: fontSize, fontWeight: weight, color: c)),
          textDirection: TextDirection.ltr,
          textScaler: TextScaler.noScaling,
          maxLines: 1,
        )..layout();
    void draw(TextPainter tp, double y, Rect clip) {
      canvas.save();
      canvas.clipRect(clip);
      tp.paint(canvas, Offset((size.width - tp.width) / 2, y - tp.height / 2));
      canvas.restore();
    }

    for (var i = pos.floor() - 2; i <= pos.ceil() + 2; i++) {
      if (!wrap && (i < 0 || i >= count)) continue;
      final s = text(i % count);
      final y = cy + (i - pos) * _k.rowHeight;
      final small = layout(s, _k.textSize, color);
      draw(small, y, Rect.fromLTRB(0, 0, size.width, cy - band));
      draw(small, y, Rect.fromLTRB(0, cy + band, size.width, size.height));
      draw(layout(s, _k.selectedTextSize, selectedColor), y, Rect.fromLTRB(0, cy - band, size.width, cy + band));
    }
    if (unitText != null && unitText!.isNotEmpty) {
      final u = CoTokens.timeLimitPicker;
      final normal = layout('00', _k.textSize, selectedColor);
      final unit = layout(unitText!, u.inlineUnitSize, selectedColor, weight: FontWeight.normal);
      final baseline = cy - normal.height / 2 + normal.computeDistanceToActualBaseline(TextBaseline.alphabetic);
      unit.paint(canvas, Offset(size.width / 2 + u.numberWidth / 2 + u.unitGap,
        baseline - u.unitBottom - unit.computeDistanceToActualBaseline(TextBaseline.alphabetic)));
    }
  }

  @override
  bool shouldRepaint(_PickerPainter o) => o.pos != pos || o.color != color || o.selectedColor != selectedColor || o.count != count || o.wrap != wrap || o.unitText != unitText || o.text != text;
}

/// Android OverScroller 的样条滑行：速度（物理 px/s）→ 距离（物理 px）与时长（ms）。摩擦 0.015、拐点 0.35、减速率 ln0.78/ln0.9。
(double, double) _splineFling(double v, double density) {
  final coef = 9.80665 * 39.37 * density * 160 * 0.84 * 0.015;
  final decel = math.log(0.78) / math.log(0.9);
  final l = math.log(0.35 * v / coef);
  return (coef * math.exp(decel / (decel - 1) * l), 1000 * math.exp(l / (decel - 1)));
}
