import 'dart:math' as math;

import 'runtime.dart';
import 'tokens.g.dart';

final _m = CoTokens.motion;

/// 各场景的进出场参数（spec 12 §1.4），名称与 Web 的 coMotion、Compose 的 CoMotionSpecs、桌面的 motion.SPECS 相同。
abstract final class CoMotionSpecs {
  static CoSpring get pressIn => CoTokens.touchMotion.candyPress;
  static CoSpring get pressOut => CoTokens.touchMotion.candyRelease;
  static CoSpring get state => _m.effects.medium;
  static CoSpring get menuIn => CoTokens.popupMenu.enterScale;
  static CoSpring get menuOut => CoTokens.popupMenu.exitScale;
  static CoSpring get tipIn => CoTokens.toolTip.enterScale;
  static CoSpring get panelSettle => CoTokens.panel.settle;
  static CoSpring get layout => _m.spatial.medium;
  static CoSpring get list => _m.effects.medium;
  static CoSpring get snackIn => CoTokens.snackBar.enter;
  static CoSpring get snackOut => CoTokens.snackBar.exit;
}

/// 成组进场的延迟：前 limit 项错开，其余与最后一项同时出现。
Duration coStagger(int index) => _m.stagger.step * math.min(index, _m.stagger.limit - 1);

/// 松手落点：按滚动减速推算，用来选吸附目标。速度按每秒。
double coProject(double position, double velocity, {double? decay}) {
  final d = decay ?? _m.gesture.projection;
  return position + velocity / 1000 * d / (1 - d);
}

/// 越界阻力：t(d) = M·(1 − 1/(1 + c·d/M))，与按压跟手的橡皮筋同一公式。
double coRubber(double distance, {double? max, double? coefficient}) {
  final m = max ?? _m.gesture.rubberMax, c = coefficient ?? _m.gesture.rubber;
  return distance.sign * m * (1 - 1 / (1 + c * distance.abs() / m));
}
