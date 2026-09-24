import 'dart:math' as math;
import 'dart:ui';

import 'package:flutter/physics.dart';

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
