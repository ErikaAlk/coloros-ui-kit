import 'package:flutter/widgets.dart';

import 'tokens.g.dart';

/// COUI 越界回弹（SpringOverScroller，spec 06 §6）：越界拖拽增益 0.4 × (1 − 越界量 / 视口长)，松手过阻尼弹簧回位。
/// ponytail: 范围内的惯性沿用 BouncingScrollSimulation 的 iOS 摩擦；要贴近 Android 手感，改成 Clamping 惯性、触边切弹簧。
class CoScrollPhysics extends BouncingScrollPhysics {
  const CoScrollPhysics({super.parent});

  @override
  CoScrollPhysics applyTo(ScrollPhysics? ancestor) => CoScrollPhysics(parent: buildParent(ancestor));

  @override
  double frictionFactor(double overscrollFraction) => CoTokens.list.overscrollGain * (1 - overscrollFraction).clamp(0.0, 1.0);

  @override
  SpringDescription get spring => CoTokens.list.overscrollRelease.description;
}

/// 全局滚动行为：COUI 回弹，不画 Android 发光。[CoTheme.system] 已自动套上。
class CoScrollBehavior extends ScrollBehavior {
  const CoScrollBehavior();

  @override
  ScrollPhysics getScrollPhysics(BuildContext context) => const CoScrollPhysics(parent: RangeMaintainingScrollPhysics());

  @override
  Widget buildOverscrollIndicator(BuildContext context, Widget child, ScrollableDetails details) => child;
}
