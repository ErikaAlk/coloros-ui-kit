import 'dart:ui' as ui;

import 'package:flutter/widgets.dart';

import '../native.dart';
import '../runtime.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../touch_motion.dart';
import 'button.dart' show CoPressMask;

final _n = CoTokens.numericKeyboard;

/// 三列四行数字键盘。lightEffect 启用 COUI 径向光和内阴影；animateEntry 在进入组件或 false→true 时逐键显示。
class CoNumericKeyboard extends StatefulWidget {
  const CoNumericKeyboard({super.key, required this.onDigit, this.enabled = true, this.leftAction, this.onLeftAction, this.rightAction, this.onRightAction,
    this.lightEffect = false, this.animateEntry = false, this.leftActionLabel, this.rightActionLabel});
  final ValueChanged<int> onDigit;
  final bool enabled, lightEffect, animateEntry;
  final Widget? leftAction, rightAction;
  final VoidCallback? onLeftAction, onRightAction;
  /// 侧边操作给读屏的名称（侧边内容是图标时必须传，例如"删除"）。
  final String? leftActionLabel, rightActionLabel;
  @override
  State<CoNumericKeyboard> createState() => _CoNumericKeyboardState();
}

class _CoNumericKeyboardState extends State<CoNumericKeyboard> with TickerProviderStateMixin {
  late final _s = CoSprings(this);
  late final _inner = List.generate(_n.rows * _n.columns, (_) => _s.add(0));
  late final _outer = List.generate(_n.rows * _n.columns, (_) => _s.add(0));
  late final _scale = List.generate(_n.rows * _n.columns, (_) => _s.add(1));
  late final _total = _n.entryTranslateDuration + _n.entryStagger * (_n.rows * _n.columns - 1);
  late final _entry = AnimationController(vsync: this, duration: _total, value: widget.animateEntry && !CoMotion.reduced ? 0 : 1);
  final _pointers = <int, int>{};
  final _held = <int>{};

  @override
  void initState() {
    super.initState();
    CoNative.ensureStarted();
    CoNative.materialState.addListener(_materialChanged);
    if (widget.animateEntry && !CoMotion.reduced) _entry.forward();
  }

  @override
  void didUpdateWidget(CoNumericKeyboard old) {
    super.didUpdateWidget(old);
    if (!widget.enabled || old.lightEffect != widget.lightEffect) {
      _clearPress();
    }
    if (old.animateEntry != widget.animateEntry) {
      _clearPress();
      if (widget.animateEntry && !CoMotion.reduced) {
        _entry.forward(from: 0);
      } else { _entry.stop(); _entry.value = 1; }
    }
  }

  void _clearPress() {
    _pointers.clear();
    _held.clear();
    for (var i = 0; i < _inner.length; i++) { _inner[i].snap(0); _outer[i].snap(0); _scale[i].snap(1); }
  }

  void _materialChanged() { if (CoNative.materialState.value.materialOff) _clearPress(); }

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    if ((MediaQuery.disableAnimationsOf(context) || CoMotion.reduced) && _entry.value != 1) { _entry.stop(); _entry.value = 1; }
  }

  void _press(int index, bool down) {
    if (down) { _held.add(index); } else { _held.remove(index); }
    final physics = CoTouchPhysics(_n.keySize, _n.keySize, MediaQuery.devicePixelRatioOf(context));
    _inner[index].animateTo(down ? 1 : 0, _n.innerLight);
    _outer[index].animateTo(down ? 1 : 0, down ? _n.outerLightIn : _n.outerLightOut);
    _scale[index].animateTo(down ? physics.pressTarget : 1, down ? physics.pressIn : physics.pressOut);
  }

  void _release(int pointer) {
    final index = _pointers.remove(pointer);
    if (index != null) _press(index, false);
  }

  @override
  void dispose() { CoNative.materialState.removeListener(_materialChanged); _entry.dispose(); _s.dispose(); super.dispose(); }

  @override
  Widget build(BuildContext context) {
    if ((widget.leftAction == null) != (widget.onLeftAction == null) || (widget.rightAction == null) != (widget.onRightAction == null)) {
      throw ArgumentError('侧边操作与回调必须同时提供');
    }
    return ValueListenableBuilder(valueListenable: CoNative.materialState, builder: (context, material, _) {
      final showLight = widget.lightEffect && !material.materialOff;
      final showShadow = showLight && (!material.viewMaterial || material.stroke);
      return SizedBox(width: _n.width, height: _n.height, child: FittedBox(fit: BoxFit.scaleDown,
      child: AnimatedBuilder(animation: Listenable.merge([_s, _entry]), builder: (context, _) =>
        CustomPaint(foregroundPainter: showLight && widget.enabled ? _NumericLightPainter(_inner, _outer, _scale) : null,
          child: SizedBox(width: _n.width, height: _n.height, child: Column(mainAxisAlignment: MainAxisAlignment.spaceBetween, children: [
            for (var row = 0; row < _n.rows; row++) Row(mainAxisAlignment: MainAxisAlignment.spaceBetween, children: [
              for (var col = 0; col < _n.columns; col++) _key(context, row, col, showLight, showShadow),
            ]),
          ]))))));
    });
  }

  Widget _key(BuildContext context, int row, int col, bool showLight, bool showShadow) {
    final index = row * _n.columns + col;
    final digit = row < _n.rows - 1 ? index + 1 : col == 1 ? 0 : null;
    final action = digit != null ? () => widget.onDigit(digit) : col == 0 ? widget.onLeftAction : widget.onRightAction;
    final order = widget.leftAction == null && row == _n.rows - 1 ? index - 1 : index;
    final elapsed = _entry.value * _total.inMicroseconds;
    final delay = _n.entryStagger.inMicroseconds * order;
    final alpha = _n.entryAlphaEase.curve.transform(((elapsed - delay - _n.entryAlphaDelay.inMicroseconds) / _n.entryAlphaDuration.inMicroseconds).clamp(0.0, 1.0));
    final translation = _n.entryTranslateEase.curve.transform(((elapsed - delay) / _n.entryTranslateDuration.inMicroseconds).clamp(0.0, 1.0));
    final active = widget.enabled && action != null && alpha >= 1;
    final child = digit != null ? Transform.translate(offset: Offset(0, -_n.numberOffsetY), child: Text('$digit', textScaler: TextScaler.noScaling,
      style: TextStyle(fontSize: _n.numberSize, color: (widget.enabled ? CoTokens.color.label1 : CoTokens.color.label3).resolve(context))))
      : col == 0 ? widget.leftAction : widget.rightAction;
    Widget key = SizedBox(width: _n.keySize, height: _n.keySize, child: Center(child: child));
    if (showShadow && digit != null) {
      key = RepaintBoundary(child: CustomPaint(painter: _NumericShadowPainter(MediaQuery.devicePixelRatioOf(context)), child: key));
    } else if (active && !showLight) { key = CoPressMask(shape: coCapsuleShape, child: key); }
    key = GestureDetector(onTap: active ? () { CoNative.haptic(_n.haptic); action(); } : null, behavior: HitTestBehavior.opaque, child: key);
    if (showLight) {
      key = Listener(behavior: HitTestBehavior.opaque,
        onPointerDown: active ? (event) {
          if (_held.contains(index)) return;
          _pointers[event.pointer] = index;
          _press(index, true);
        } : null,
        onPointerUp: (event) => _release(event.pointer), onPointerCancel: (event) => _release(event.pointer),
        onPointerMove: (event) {
          if (_pointers[event.pointer] == index && !(Offset.zero & Size.square(_n.keySize)).contains(event.localPosition)) _release(event.pointer);
        }, child: Transform.scale(scale: widget.enabled ? _scale[index].value : 1, child: key));
    } else { key = CoTouchMotion(enabled: active, child: key); }
    return Transform.translate(offset: Offset(0, _n.entryOffset * (1 - translation)), child: Opacity(opacity: alpha,
      child: Semantics(button: action != null, enabled: active, label: digit == null ? (col == 0 ? widget.leftActionLabel : widget.rightActionLabel) : null, child: key)));
  }
}

class _NumericShadowPainter extends CustomPainter {
  const _NumericShadowPainter(this.dpr);
  final double dpr;
  @override
  void paint(Canvas canvas, Size size) {
    final center = size.center(Offset.zero), radius = size.shortestSide / 2;
    canvas.save();
    canvas.clipPath(Path()..addOval(Offset.zero & size));
    void shadow(double blur, double y, double stroke, Color color) => canvas.drawCircle(center + Offset(0, y / dpr), radius,
      Paint()..color = color..style = PaintingStyle.stroke..strokeWidth = stroke / dpr
        ..maskFilter = ui.MaskFilter.blur(ui.BlurStyle.normal, (blur * _n.shadowSigmaScale + _n.shadowSigmaOffset) / dpr));
    shadow(_n.upperShadowRadius, _n.upperShadowY, _n.upperShadowStroke, _n.upperShadowColor);
    shadow(_n.lowerShadowRadius, _n.lowerShadowY, _n.lowerShadowStroke, _n.lowerShadowColor);
    canvas.drawCircle(center, radius, Paint()..color = _n.borderColor..style = PaintingStyle.stroke..strokeWidth = _n.borderWidth * 2);
    canvas.restore();
  }
  @override
  bool shouldRepaint(_NumericShadowPainter old) => old.dpr != dpr;
}

class _NumericLightPainter extends CustomPainter {
  _NumericLightPainter(this.inner, this.outer, this.scale);
  final List<CoSpringValue> inner, outer, scale;
  @override
  void paint(Canvas canvas, Size size) {
    final radius = _n.keySize / 2;
    final stepX = (size.width - _n.keySize) / (_n.columns - 1), stepY = (size.height - _n.keySize) / (_n.rows - 1);
    Offset center(int index) => Offset(radius + index % _n.columns * stepX, radius + index ~/ _n.columns * stepY);
    for (var index = 0; index < inner.length; index++) {
      final a = inner[index].value.clamp(0.0, 1.0), b = outer[index].value.clamp(0.0, 1.0), origin = center(index);
      if (a <= 0) continue;
      if (b > 0) {
        final neighbors = Path();
        for (var other = 0; other < inner.length; other++) {
          if (other != index && other != (_n.rows - 1) * _n.columns && other != _n.rows * _n.columns - 1) {
            neighbors.addOval(Rect.fromCircle(center: center(other), radius: radius * scale[other].value));
          }
        }
        final r = _n.lightRadius * (_n.lightStartRatio + (1 - _n.lightStartRatio) * b);
        canvas.save(); canvas.clipPath(neighbors);
        canvas.drawCircle(origin, r, Paint()..color = Color.fromRGBO(255, 255, 255, b)..shader = ui.Gradient.radial(origin, r,
          [const Color(0x00FFFFFF), _n.outerColor1, _n.outerColor2, _n.outerColor3, const Color(0x00FFFFFF)],
          [0, _n.outerStop1, _n.outerStop2, _n.outerStop3, 1]));
        canvas.restore();
      }
      if (a > 0) {
        final r = radius * scale[index].value;
        canvas.drawCircle(origin, r, Paint()..color = Color.fromRGBO(255, 255, 255, a)..shader = ui.Gradient.radial(origin, r,
          [const Color(0x00FFFFFF), _n.innerColor1, _n.innerColor2], [0, _n.innerStop, 1]));
      }
    }
  }
  @override
  bool shouldRepaint(_NumericLightPainter old) => true;
}
