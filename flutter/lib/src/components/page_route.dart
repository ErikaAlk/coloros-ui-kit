import 'dart:math' as math;

import 'package:flutter/gestures.dart';
import 'package:flutter/physics.dart';
import 'package:flutter/scheduler.dart';
import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';

import '../tokens.g.dart';
import '../runtime.dart';

final _p = CoTokens.pageTransition;

/// ColorOS 17 页面转场（Theme.COUI 的 Animation.COUI.Activity，spec 07 §7）：
/// 点按导航采用系统滑动弹簧。新页从右侧整页滑入，旧页向左让出 30%。
/// 默认旧页变暗（Theme.COUI 原版，淡到 0.5）：2026-11-17 在 PJZ110 上逐帧看过设置进二级页，系统转场里旧页同样变暗（spec 07 §7.1）。
///
/// ```
/// Navigator.of(context).push(CoPageRoute(builder: (_) => const DetailPage()));
/// ```
///
/// [dim] = false 是 NoAlpha 变体（本页被盖住时不变暗）。透明度与位移用同一条曲线〔推：COUI 写的是 ease〕。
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

  double? _releaseSpeed;

  @override
  Simulation? createSimulation({required bool forward}) {
    final drive = controller!;
    final target = forward ? 1.0 : 0.0;
    if (CoMotion.reduced || drive.value == target) return null;
    final speed = _releaseSpeed;
    if (speed != null) return _spring(_p.predictive.commitStiffness, target, -speed);
    if (drive.value == 0 || drive.value == 1) _parallax[navigator!] = -_p.exitTo;
    return _spring(_p.slideStiffness, target, drive.velocity, ratio: _p.slideDampingRatio);
  }

  Simulation _spring(double stiffness, double target, double velocity, {double? ratio}) {
    final view = View.of(navigator!.context);
    final distance = _p.slideThreshold / view.physicalSize.width;
    final spring = SpringDescription.withDampingRatio(mass: 1, stiffness: stiffness, ratio: ratio ?? _p.predictive.dampingRatio);
    return SpringSimulation(spring, controller!.value, target, velocity,
        tolerance: Tolerance(distance: distance, velocity: distance * view.display.refreshRate), snapToEnd: true);
  }

  /// 页面移动途中也能接住，条件与 [popGestureEnabled] 相同，只去掉“动画已结束”。
  bool get _canGrab =>
      isCurrent && !isFirst && !willHandlePopInternally && popDisposition != RoutePopDisposition.doNotPop &&
      // ignore: deprecated_member_use
      !hasScopedWillPopCallback;

  double _grab() {
    final value = controller!.value;
    if (value == 1) _parallax[navigator!] = _p.predictive.parallax;
    handleStartBackGesture(progress: value);
    return 1 - value;
  }

  void _restore() {
    if (CoMotion.reduced) {
      controller!.value = 1;
    } else if (controller!.value < 1) {
      controller!.animateWith(_spring(_p.predictive.cancelStiffness, 1, 0));
    }
  }

  void _commit(double speed) {
    _releaseSpeed = speed;
    navigator!.pop();
    _releaseSpeed = null;
  }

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
      _CoBackGesture(route: this, child: coPageTransition(animation, secondaryAnimation, child, dim: dim, navigator: navigator, springDriven: true));
}

/// 每个导航器当前下层页面让出的比例。只在下层完全被盖住时更换，避免跳动。
final _parallax = Expando<double>();

class _CoBackGesture extends StatefulWidget {
  const _CoBackGesture({required this.route, required this.child});
  final CoPageRoute<dynamic> route;
  final Widget child;

  @override
  State<_CoBackGesture> createState() => _CoBackGestureState();
}

class _CoBackGestureState extends State<_CoBackGesture> with WidgetsBindingObserver, SingleTickerProviderStateMixin {
  static final _motion = _p.predictive;
  static final _follow = CoSpring(1 - _motion.dampingRatio, 2 * math.pi / math.sqrt(_motion.followStiffness));
  late final _springs = CoSprings(this)..addListener(_frame);
  late final _position = _springs.add(0);
  NavigatorState? _owner;
  VelocityTracker? _velocity;
  double _width = 0;

  /// 手指与页面左边缘之差。接住移动中的页面时，页面从当前位置跟随。
  double _grip = 0;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    _springs.dispose();
    _endGesture();
    super.dispose();
  }

  void _endGesture() {
    final owner = _owner;
    _owner = null;
    if (owner != null && owner.mounted) owner.didStopUserGesture();
  }

  void _frame() {
    if (_owner == null) return;
    if (!widget.route.isCurrent) { _endGesture(); return; }
    widget.route.handleUpdateBackGestureProgress(progress: 1 - _position.value.clamp(0.0, 1.0));
  }

  double _distance(PredictiveBackEvent event) {
    final x = event.touchOffset!.dx;
    return event.swipeEdge == SwipeEdge.left ? x : View.of(context).physicalSize.width - x;
  }

  void _followEvent(PredictiveBackEvent event) {
    final target = (_distance(event) + _grip).clamp(0.0, _width);
    _velocity!.addPosition(SchedulerBinding.instance.currentSystemFrameTimeStamp, Offset(target, 0));
    _position.animateTo(target / _width, _follow);
  }

  @override
  bool handleStartBackGesture(PredictiveBackEvent event) {
    final route = widget.route;
    if (_owner != null || event.isButtonEvent || !route._canGrab) return false;
    _width = context.size!.width * View.of(context).devicePixelRatio;
    if (_width <= 0) return false;
    _owner = route.navigator!;
    _velocity = VelocityTracker.withKind(PointerDeviceKind.touch);
    final shift = route._grab();
    _position.snap(shift);
    _grip = shift > 0 ? shift * _width - _distance(event) : 0;
    _followEvent(event);
    return true;
  }

  @override
  void handleUpdateBackGestureProgress(PredictiveBackEvent event) {
    if (_owner != null) _followEvent(event);
  }

  @override
  void handleCancelBackGesture() {
    if (_owner == null) return;
    if (widget.route.isCurrent) widget.route._restore();
    _endGesture();
  }

  @override
  void handleCommitBackGesture() {
    if (_owner == null) return;
    final speed = _velocity!.getVelocity().pixelsPerSecond.dx.clamp(_motion.minVelocity, _motion.maxVelocity) / _width;
    if (widget.route.isCurrent) widget.route._commit(speed);
    _endGesture();
  }

  @override
  Widget build(BuildContext context) => widget.child;
}

/// [CoPageRoute] 的转场本身，给自定义路由（go_router 的 CustomTransitionPage 等）复用。
Widget coPageTransition(Animation<double> animation, Animation<double> secondaryAnimation, Widget child, {bool dim = true, NavigatorState? navigator, bool springDriven = false}) {
  return AnimatedBuilder(
    animation: Listenable.merge([animation, secondaryAnimation, navigator?.userGestureInProgressNotifier]),
    child: child,
    builder: (context, child) {
      final dragging = navigator?.userGestureInProgress ?? false;
      final self = dragging || springDriven ? animation.value : (animation.status == AnimationStatus.reverse ? _p.popExit.curve.flipped : _p.enter.curve).transform(animation.value);
      final cover = dragging || springDriven ? secondaryAnimation.value : (secondaryAnimation.status == AnimationStatus.reverse ? _p.popEnter.curve.flipped : _p.exit.curve).transform(secondaryAnimation.value);
      return FractionalTranslation(
        translation: Offset((1 - self) * _p.enterFrom + cover * -(navigator == null ? -_p.exitTo : _parallax[navigator] ?? -_p.exitTo), 0),
        child: DecoratedBox(
          position: DecorationPosition.foreground,
          decoration: BoxDecoration(color: Color.fromRGBO(0, 0, 0, dim ? (1 - _p.dimAlpha) * cover : 0)),
          child: child,
        ),
      );
    },
  );
}
