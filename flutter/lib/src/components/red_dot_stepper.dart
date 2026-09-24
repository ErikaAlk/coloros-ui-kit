import 'dart:async';

import 'package:flutter/widgets.dart';

import '../native.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../touch_motion.dart';

final _r = CoTokens.redDot;
final _t = CoTokens.stepper;

/// 红点（COUIHintRedDot，spec 05 §12）。[count] 为 null 画 6dp 纯点，否则画数字胶囊（1/2/3 位宽 16/20/26dp，≥ 1000 显示"···"）。
/// [visible] 切换时 scale 0↔1，520ms cubic(0.3,0,0.1,1)。
class CoRedDot extends StatelessWidget {
  const CoRedDot({super.key, this.count, this.visible = true});

  final int? count;
  final bool visible;

  @override
  Widget build(BuildContext context) {
    final n = count;
    final text = n == null ? null : (n >= 1000 ? '···' : '$n');
    final w = text == null ? _r.dot : (text.length <= 1 ? _r.width1 : (text.length == 2 ? _r.width2 : _r.width3));
    return Semantics(
      label: n == null ? '有新通知' : '有 $n 条新通知',
      child: AnimatedScale(
        scale: visible ? 1 : 0,
        duration: _r.duration,
        curve: const Cubic(0.3, 0, 0.1, 1),
        child: Container(
          width: w,
          height: text == null ? _r.dot : _r.height,
          alignment: Alignment.center,
          decoration: ShapeDecoration(color: _r.bg.resolve(context), shape: const StadiumBorder()),
          child: text == null
              ? null
              : Text(text, maxLines: 1, textScaler: TextScaler.noScaling, style: TextStyle(fontSize: _r.textSize, fontWeight: FontWeight.w500, color: _r.text)),
        ),
      ),
    );
  }
}

/// 步进器（COUIStepperView，spec 05 §9）。两个 32dp 圆钮夹着数字；到上 / 下限时对应按钮禁用；
/// 长按每 100ms 走一步（不加速），每步振动 308（OPLUS 常量，非 ColorOS 上不振）。
class CoStepper extends StatelessWidget {
  const CoStepper({super.key, required this.value, required this.onChanged, this.min = -999, this.max = 9999, this.step = 1});

  final int value;
  final ValueChanged<int> onChanged;
  final int min, max, step;

  @override
  Widget build(BuildContext context) {
    return Semantics(
      value: '$value',
      child: Row(mainAxisSize: MainAxisSize.min, children: [
        _StepButton(plus: false, enabled: value > min, onStep: () => _go(-step)),
        Padding(
          padding: EdgeInsets.symmetric(horizontal: _t.numberGap),
          child: ConstrainedBox(
            constraints: BoxConstraints(minWidth: _t.numberMinWidth),
            child: Text('$value', textAlign: TextAlign.center, style: TextStyle(fontSize: _t.numberSize, fontWeight: FontWeight.w500, color: CoTokens.color.label1.resolve(context))),
          ),
        ),
        _StepButton(plus: true, enabled: value < max, onStep: () => _go(step)),
      ]),
    );
  }

  // 走一步；到边界返回 false（长按据此停下）
  bool _go(int d) {
    final next = (value + d).clamp(min, max);
    if (next == value) return false;
    onChanged(next);
    CoNative.haptic(308);
    return true;
  }
}

class _StepButton extends StatefulWidget {
  const _StepButton({required this.plus, required this.enabled, required this.onStep});

  final bool plus, enabled;
  final bool Function() onStep;

  @override
  State<_StepButton> createState() => _StepButtonState();
}

class _StepButtonState extends State<_StepButton> {
  Timer? _hold;

  void _down() {
    widget.onStep();
    _hold = Timer(const Duration(milliseconds: 400), () {
      _hold = Timer.periodic(_t.repeat, (t) {
        if (!mounted || !widget.onStep()) t.cancel();
      });
    });
  }

  void _stop() {
    _hold?.cancel();
    _hold = null;
  }

  @override
  void dispose() {
    _stop();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    return Semantics(
      button: true,
      enabled: widget.enabled,
      label: widget.plus ? '增加' : '减少',
      onTap: widget.enabled ? widget.onStep : null,
      child: CoTouchMotion(
        enabled: widget.enabled,
        child: GestureDetector(
          onTapDown: widget.enabled ? (_) => _down() : null,
          onTapUp: (_) => _stop(),
          onTapCancel: _stop,
          child: DecoratedBox(
            decoration: ShapeDecoration(color: _t.buttonBg.of(dark), shape: const CircleBorder()),
            child: CustomPaint(
              size: Size.square(_t.buttonSize),
              painter: _StepPainter(widget.plus, (widget.enabled ? c.label1 : c.divider).of(dark)),
            ),
          ),
        ),
      ),
    );
  }
}

class _StepPainter extends CustomPainter {
  _StepPainter(this.plus, this.color);

  final bool plus;
  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final c = size.center(Offset.zero), s = _t.iconSize / 2;
    final p = Paint()
      ..color = color
      ..strokeWidth = _t.iconStroke
      ..strokeCap = StrokeCap.round;
    canvas.drawLine(c - Offset(s, 0), c + Offset(s, 0), p);
    if (plus) canvas.drawLine(c - Offset(0, s), c + Offset(0, s), p);
  }

  @override
  bool shouldRepaint(_StepPainter o) => o.color != color || o.plus != plus;
}
