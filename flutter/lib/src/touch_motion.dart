import 'dart:math' as math;

import 'package:flutter/physics.dart';
import 'package:flutter/widgets.dart';

import 'runtime.dart';
import 'tokens.g.dart';

final _t = CoTokens.touchMotion;

/// 由控件尺寸算出的跟手参数（spec 08 §2、§4、§5）。w、h 为逻辑像素，dpr 用于换算 COUI 按 px 定义的量。
class CoTouchPhysics {
  CoTouchPhysics(double w, double h, this.dpr)
      : _areaPx = w * h * dpr * dpr,
        _aspect = (w > 0 && h > 0) ? math.max(w / h, h / w) : 1;

  final double dpr;
  final double _areaPx;
  final double _aspect;

  bool get candy => _aspect > 2;
  double get rubberMax => (_t.rubberMax * dpr).roundToDouble() / dpr;
  double get deformDist => _t.deformDist;

  /// 贝塞尔 (0,0,0,1) 的闭式解：y = 3·x^(2/3) − 2x。
  static double _ease(double x) => 3 * math.pow(x, 2 / 3) - 2 * x;

  double get pressTarget {
    final minA = math.pow((_t.pressAreaMin * dpr).roundToDouble(), 2);
    final maxA = math.pow((_t.pressAreaMax * dpr).roundToDouble(), 2);
    final areaS = _t.pressScaleMin + (_t.pressScaleMax - _t.pressScaleMin) * _ease(((_areaPx - minA) / (maxA - minA)).clamp(0.0, 1.0));
    double s = areaS;
    if (_aspect > _t.pressAspectMin) {
      final x = ((_aspect - _t.pressAspectMin) / (_t.pressAspectMax - _t.pressAspectMin)).clamp(0.0, 1.0);
      s = (areaS + _t.pressScaleMin + (_t.pressAspectScaleMax - _t.pressScaleMin) * _ease(x)) / 2;
    }
    return s.clamp(0.4, 1.0);
  }

  /// 形变上限：面积用原始 px²（与 COUI 一致）。
  double get deformMax {
    final a = _areaPx.truncateToDouble();
    if (a <= _t.deformMinArea) return _t.deformMax;
    final decay = math.min((_t.deformK2 / 1000) * (_aspect - 1) + (_t.deformK1 / 1e6) * math.log(a / _t.deformMinArea), 1.0);
    return math.max(1.03 + 0.17 * (1 - decay), 1.03);
  }

  CoSpring get pressIn => candy ? _t.candyPress : _t.jellyPress;
  CoSpring get pressOut => candy ? _t.candyRelease : _t.jellyRelease;

  CoSpring get handUp {
    final small = math.pow(_t.handUpAreaSmall * dpr, 2);
    final large = math.pow(_t.handUpAreaLarge * dpr, 2);
    final x = ((_areaPx - small) / (large - small)).clamp(0.0, 1.0);
    final t = const Cubic(0.55026454, 0, 0.8915344, 0.18783069).transform(x);
    return CoSpring(_t.handUpBounce, _t.handUpResponseSmall + (_t.handUpResponseLarge - _t.handUpResponseSmall) * t);
  }

  /// 橡皮筋：t(d) = sign(d)·M·(1 − 1/(1 + c|d|/M))。
  double rubber(double x, [double? c, double? m]) {
    final cc = c ?? _t.rubberCoef, mm = m ?? rubberMax;
    return x.sign * mm * (1 - 1 / (1 + cc * x.abs() / mm));
  }

  double rubberInverse(double t) {
    final m = rubberMax, c = _t.rubberCoef;
    if (t.abs() >= m) return t.sign * 1e6;
    return t.sign * m * t.abs() / (c * (m - t.abs()));
  }

  double _stretch(double x) => 1 + (deformMax - 1) * rubber(x.abs(), _t.deformCoef, deformDist) / deformDist;

  /// 双轴对数域混合，满足 sx·sy = 1。
  (double, double) deform(double dx, double dy) {
    final sum = dx.abs() + dy.abs();
    if (sum == 0) return (1, 1);
    final wx = dx.abs() / sum;
    final sx = math.pow(_stretch(dx), wx) * math.pow(1 / _stretch(dy), 1 - wx);
    return (sx.toDouble(), 1 / sx);
  }
}

/// ColorOS 17 按压跟手：按压缩放 + 橡皮筋位移 + 面积守恒形变，松手回弹（spec 08）。
/// 不消费事件，子组件照常可点。
class CoTouchMotion extends StatefulWidget {
  const CoTouchMotion({super.key, required this.child, this.enabled = true, this.deform = true, this.rubber = true, this.press = true});

  final Widget child;
  final bool enabled, deform, rubber, press;

  @override
  State<CoTouchMotion> createState() => _CoTouchMotionState();
}

class _CoTouchMotionState extends State<CoTouchMotion> with TickerProviderStateMixin {
  late final _press = AnimationController.unbounded(vsync: this, value: 1);
  late final _defX = AnimationController.unbounded(vsync: this, value: 1);
  late final _defY = AnimationController.unbounded(vsync: this, value: 1);
  late final _tx = AnimationController.unbounded(vsync: this);
  late final _ty = AnimationController.unbounded(vsync: this);
  CoTouchPhysics? _p;
  Offset _start = Offset.zero;
  int? _pointer;

  void _spring(AnimationController c, double target, CoSpring s, {bool fromRest = false}) {
    c.animateWith(SpringSimulation(s.description, c.value, target, fromRest ? 0 : c.velocity, tolerance: const Tolerance(distance: 0.0005, velocity: 0.01)));
  }

  void _down(PointerDownEvent e) {
    if (!widget.enabled || _pointer != null) return;
    final box = context.findRenderObject() as RenderBox?;
    if (box == null) return;
    _pointer = e.pointer;
    final p = _p = CoTouchPhysics(box.size.width, box.size.height, MediaQuery.devicePixelRatioOf(context));
    // 动画中途再次按下：用反函数反推起点，衔接不跳变
    _start = e.localPosition - Offset(p.rubberInverse(_tx.value), p.rubberInverse(_ty.value));
    if (widget.press) _spring(_press, p.pressTarget, p.pressIn, fromRest: true);
  }

  void _move(PointerMoveEvent e) {
    final p = _p;
    if (e.pointer != _pointer || p == null) return;
    final d = e.localPosition - _start;
    final dead = _t.deadZone / p.dpr;
    if (d.dx.abs() < dead && d.dy.abs() < dead) return;
    if (widget.rubber) {
      _spring(_tx, p.rubber(d.dx), _t.follow);
      _spring(_ty, p.rubber(d.dy), _t.follow);
    }
    if (widget.deform) {
      final (sx, sy) = p.deform(d.dx, d.dy);
      _spring(_defX, sx, _t.follow);
      _spring(_defY, sy, _t.follow);
    }
  }

  void _up(PointerEvent e) {
    final p = _p;
    if (e.pointer != _pointer || p == null) return;
    _pointer = null;
    // 松手：COUI 的回弹初速度实际为 0，从静止开始（spec 08 §5）
    _spring(_tx, 0, p.handUp, fromRest: true);
    _spring(_ty, 0, p.handUp, fromRest: true);
    for (final c in [_defX, _defY]) {
      if ((c.value - 1).abs() < _t.deformSnap) {
        c.value = 1;
      } else {
        _spring(c, 1, p.handUp, fromRest: true);
      }
    }
    _spring(_press, 1, p.pressOut, fromRest: true);
  }

  @override
  void dispose() {
    for (final c in [_press, _defX, _defY, _tx, _ty]) {
      c.dispose();
    }
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Listener(
      behavior: HitTestBehavior.translucent,
      onPointerDown: _down,
      onPointerMove: _move,
      onPointerUp: _up,
      onPointerCancel: _up,
      child: AnimatedBuilder(
        animation: Listenable.merge([_press, _defX, _defY, _tx, _ty]),
        builder: (context, child) => Transform(
          alignment: Alignment.center,
          transform: Matrix4.identity()
            ..translateByDouble(_tx.value, _ty.value, 0, 1)
            ..scaleByDouble(_press.value + _defX.value - 1, _press.value + _defY.value - 1, 1, 1),
          child: child,
        ),
        child: widget.child,
      ),
    );
  }
}
