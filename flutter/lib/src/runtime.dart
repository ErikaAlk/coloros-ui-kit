import 'dart:math' as math;
import 'dart:ui';

import 'package:flutter/animation.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter/scheduler.dart';
import 'package:flutter/semantics.dart';

/// 分亮暗的 token 值。
final class Themed<T> {
  const Themed(this.light, this.dark);

  final T light;
  final T dark;

  T of(bool dark) => dark ? this.dark : light;
}

/// 三次贝塞尔缓动 (x1, y1, x2, y2)，同 CSS cubic-bezier 与 DTCG cubicBezier。
final class CoCurve {
  const CoCurve(this.x1, this.y1, this.x2, this.y2);

  final double x1, y1, x2, y2;

  Curve get curve => Cubic(x1, y1, x2, y2);
}

/// 十次多项式缓动（相册 `Polynomial10Interpolator`）：y = Σ aᵢ·t^(i+1) / Σaᵢ，结果截到 0–1。
final class CoPolynomialCurve {
  const CoPolynomialCurve(this.factors);

  final List<double> factors;

  Curve get curve => _PolynomialCurve(factors);
}

final class _PolynomialCurve extends Curve {
  _PolynomialCurve(this.factors)
      : assert(factors.length == 10),
        _scale = 1 / factors.fold<double>(0, (a, b) => a + b) {
    assert(_scale > 0, '多项式缓动的系数和必须大于 0');
  }

  final List<double> factors;
  final double _scale;

  @override
  double transformInternal(double t) {
    var p = t, y = 0.0;
    for (final c in factors) {
      y += c * p;
      p *= t;
    }
    return (y * _scale).clamp(0.0, 1.0);
  }
}

/// COUI 弹簧：阻尼比 = 1 − bounce，刚度 = (2π / response)²，质量 1。
final class CoSpring {
  const CoSpring(this.bounce, this.response);

  final double bounce;
  final double response;

  double get dampingRatio => 1 - bounce;
  double get stiffness => math.pow(2 * math.pi / (response == 0 ? 1 : response), 2).toDouble();

  SpringDescription get description =>
      SpringDescription(mass: 1, stiffness: stiffness, damping: 2 * dampingRatio * math.sqrt(stiffness));
}

/// 字体档位（逻辑像素）。
final class CoTypeStyle {
  const CoTypeStyle(this.size, this.lineHeight, this.weight);

  final double size;
  final double lineHeight;
  final int weight;

  FontWeight get fontWeight => FontWeight.values.firstWhere((w) => w.value >= weight, orElse: () => FontWeight.w900);
}

/// 系统「移除动画」（Android 无障碍 / 开发者选项把动画关掉时 Flutter 报告 disableAnimations）。
/// 打开时 [CoSpringValue.animateTo] 直接跳到目标值，与 Compose 一致：Compose 的 Recomposer 按 ANIMATOR_DURATION_SCALE
/// 缩放所有动画，缩放为 0 时动画直接结束。AnimationController 默认（AnimationBehavior.normal）自己会缩短时长，不用另外处理。
/// 拖动跟手是手势直接改值（snap），不受影响。
abstract final class CoMotion {
  /// 测试用：非 null 时覆盖系统设置。
  static bool? debugReduced;

  static bool get reduced => debugReduced ?? SemanticsBinding.instance.disableAnimations;
}

/// 一组共用一个 Ticker 的弹簧，逐帧积分；改目标不重启时间轴，保留当前速度。
/// 跟手类动画不要用 AnimationController.animateWith：它每次调用都从 t=0 重启，触摸事件和帧一样密时值会卡住不动。
class CoSprings extends ChangeNotifier {
  CoSprings(TickerProvider vsync) {
    _ticker = vsync.createTicker(_tick);
  }

  late final Ticker _ticker;
  final _values = <CoSpringValue>[];
  Duration? _last;

  CoSpringValue add(double value) {
    final v = CoSpringValue._(this, value);
    _values.add(v);
    return v;
  }

  void _kick() {
    if (_ticker.isActive) return;
    _last = null;
    _ticker.start();
  }

  void _tick(Duration elapsed) {
    final dt = _last == null ? 0.0 : (elapsed - _last!).inMicroseconds / 1e6;
    _last = elapsed;
    var moving = false;
    for (final v in _values) {
      if (v._step(dt)) moving = true;
    }
    notifyListeners();
    if (!moving) _ticker.stop();
  }

  @override
  void dispose() {
    _ticker.dispose();
    super.dispose();
  }
}

/// [CoSprings] 里的一个值。
class CoSpringValue {
  CoSpringValue._(this._group, this.value) : target = value;

  final CoSprings _group;
  double value;
  double target;
  double velocity = 0;
  CoSpring _spring = const CoSpring(0, 0.3);

  /// 朝 [to] 运动；[fromRest] 先把速度清零。
  void animateTo(double to, CoSpring spring, {bool fromRest = false}) {
    if (CoMotion.reduced) return snap(to);
    target = to;
    _spring = spring;
    if (fromRest) velocity = 0;
    _group._kick();
  }

  void snap(double v) {
    value = target = v;
    velocity = 0;
    _group._kick();
  }

  bool _step(double dt) {
    if (value == target && velocity == 0) return false;
    final w = 2 * math.pi / (_spring.response == 0 ? 1 : _spring.response);
    final z = _spring.dampingRatio;
    for (var t = dt; t > 0; t -= 1 / 480) {
      final h = math.min(t, 1 / 480);
      velocity += (-w * w * (value - target) - 2 * z * w * velocity) * h;
      value += velocity * h;
    }
    if ((value - target).abs() < 1e-3 && velocity.abs() < 1e-2) {
      value = target;
      velocity = 0;
    }
    return true;
  }
}
