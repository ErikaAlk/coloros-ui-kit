import 'package:flutter/widgets.dart';

import '../tokens.g.dart';

final _p = CoTokens.pageTransition;

/// ColorOS 17 页面转场（Theme.COUI 的 Animation.COUI.Activity，spec 07 §7）：
/// 新页从右侧整页滑入，旧页向左让出 30%；返回反过来。四段都是 350ms 曲线，不是弹簧。
/// 默认旧页变暗（Theme.COUI 原版，淡到 0.5）：2026-11-17 在 PJZ110 上逐帧看过设置进二级页，系统转场里旧页同样变暗（spec 07 §7.1）。
///
/// ```
/// Navigator.of(context).push(CoPageRoute(builder: (_) => const DetailPage()));
/// ```
///
/// [dim] = false 是 NoAlpha 变体（本页被盖住时不变暗）。透明度与位移用同一条曲线〔推：COUI 写的是 ease〕。
/// 反向播放时 Flutter 的 CurvedAnimation 直接拿 reverseCurve 算进度，所以返回段用 `flipped` 换算成按时间走的曲线。
class CoPageRoute<T> extends PageRoute<T> {
  CoPageRoute({required this.builder, this.dim = true, super.settings, this.maintainState = true, super.fullscreenDialog});

  final WidgetBuilder builder;
  final bool dim;

  @override
  final bool maintainState;

  @override
  Duration get transitionDuration => _p.duration;

  @override
  Duration get reverseTransitionDuration => _p.duration;

  @override
  Color? get barrierColor => null;

  @override
  String? get barrierLabel => null;

  @override
  bool get opaque => true;

  @override
  Widget buildPage(BuildContext context, Animation<double> animation, Animation<double> secondaryAnimation) => builder(context);

  @override
  Widget buildTransitions(BuildContext context, Animation<double> animation, Animation<double> secondaryAnimation, Widget child) =>
      coPageTransition(animation, secondaryAnimation, child, dim: dim);
}

/// [CoPageRoute] 的转场本身，给自定义路由（go_router 的 CustomTransitionPage 等）复用。
Widget coPageTransition(Animation<double> animation, Animation<double> secondaryAnimation, Widget child, {bool dim = true}) {
  // 本页进入（100% → 0）/ 本页离开（0 → 100%）
  final self = CurvedAnimation(parent: animation, curve: _p.enter.curve, reverseCurve: _p.popExit.curve.flipped);
  // 被新页盖住（0 → −30%、1 → 0.5）/ 新页返回后回位
  final cover = CurvedAnimation(parent: secondaryAnimation, curve: _p.exit.curve, reverseCurve: _p.popEnter.curve.flipped);
  return AnimatedBuilder(
    animation: Listenable.merge([self, cover]),
    child: child,
    builder: (context, child) {
      final dx = (1 - self.value) * _p.enterFrom + cover.value * _p.exitTo;
      final body = FractionalTranslation(translation: Offset(dx, 0), child: child);
      if (!dim || cover.value == 0) return body;
      // 变暗是叠黑（系统转场的做法，spec 07 §7.1），不是降透明度：降透明度会透出后面浅色的窗口背景，整屏发灰闪一下（2026-11-17 Compose 版录屏）
      return DecoratedBox(
        position: DecorationPosition.foreground,
        decoration: BoxDecoration(color: Color.fromRGBO(0, 0, 0, (1 - _p.dimAlpha) * cover.value)),
        child: body,
      );
    },
  );
}
