import 'dart:math' as math;
import 'dart:ui';

import 'package:flutter/foundation.dart';
import 'package:flutter/physics.dart';
import 'package:flutter/scheduler.dart';

/// 分亮暗的 token 值。
final class Themed<T> {
  const Themed(this.light, this.dark);

  final T light;
  final T dark;

  T of(bool dark) => dark ? this.dark : light;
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
