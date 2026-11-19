import 'dart:math' as math;

import 'package:flutter/widgets.dart';

import '../tokens.g.dart';

final _t = CoTokens.photoTransition;

/// 照片转场某一时刻的几何：[image] 是整张图的绘制矩形，[clip] 是可见区域，[cornerRadius] 是屏幕上的圆角。
@immutable
class CoPhotoTransitionFrame {
  const CoPhotoTransitionFrame(this.image, this.clip, this.cornerRadius);

  final Rect image;
  final Rect clip;
  final double cornerRadius;
}

/// 相册照片转场的几何（research/candidates/004，spec 07 §10），与 Compose `coPhotoTransitionFrame` 相同。
///
/// 来源是缩略图（整图按 centerCrop 铺满 [source]），终点是整图按 fit 居中放进 [container]。整图矩形与裁剪区域按同一进度插值，
/// 屏幕上的圆角从 [sourceCornerRadius] 收到 0。[source] 为 null 时停在终点，只做背景过渡。
CoPhotoTransitionFrame coPhotoTransitionFrame(double position, Rect? source, Size imageSize, Size container, double sourceCornerRadius) {
  final fit = _fitRect(imageSize, container);
  if (source == null || source.isEmpty || imageSize.isEmpty) return CoPhotoTransitionFrame(fit, fit, 0);
  final cover = math.max(source.width / imageSize.width, source.height / imageSize.height);
  final start = Rect.fromCenter(center: source.center, width: imageSize.width * cover, height: imageSize.height * cover);
  return CoPhotoTransitionFrame(Rect.lerp(start, fit, position)!, Rect.lerp(source, fit, position)!, sourceCornerRadius * (1 - position));
}

Rect _fitRect(Size image, Size container) {
  if (image.isEmpty) return Offset.zero & container;
  final s = math.min(container.width / image.width, container.height / image.height);
  return Rect.fromCenter(center: container.center(Offset.zero), width: image.width * s, height: image.height * s);
}

/// 照片从缩略图放大到全屏、再缩回缩略图的转场（相册 17.9.24 `PhotoClipBoundTransitionView`）。
///
/// 放在全屏的最上层（例如 Stack 末尾或 Overlay），[sourceBounds] 用这个组件自己的坐标系，通常取缩略图 RenderBox 的
/// `localToGlobal`，并让本组件铺满屏幕。关闭时读取当时的 [sourceBounds]：翻到别的照片后应传入那张照片缩略图的边界；
/// 滚出屏幕时传 null，位置不再变化，只淡出背景与照片。
///
/// 位置和背景是两段独立的定时动画（token `photoTransition`）：打开 288 / 300ms，关闭 210 / 300ms；[light] 对应相册在
/// is_product_light 机型上的 250ms。系统「移除动画」时 AnimationController 自己缩短时长。
///
/// [child] 画整张图：按 fit 尺寸布局，再缩放、平移到当前的整图矩形，图片用 `BoxFit.fill` 即可。首次构建时 [expanded] 为 true
/// 会直接播放打开；收起且动画结束后不再绘制，并回调 [onSettled]。
///
/// 转场期间（从打开到 [onSettled] 报告收起）应用要把来源缩略图藏起来，否则放大的照片底下还留着一张；相册同样如此
/// （PJZ110 17.0.1.202 录屏）。相册照片网格的缩略图是直角，[sourceCornerRadius] 默认 0。
class CoPhotoTransition extends StatefulWidget {
  const CoPhotoTransition({
    super.key,
    required this.expanded,
    required this.sourceBounds,
    required this.imageSize,
    required this.child,
    this.sourceCornerRadius = 0,
    this.backgroundColor = const Color(0xFF000000),
    this.light = false,
    this.onSettled,
  });

  final bool expanded;
  final Rect? sourceBounds;
  final Size imageSize;
  final double sourceCornerRadius;
  final Color backgroundColor;
  final bool light;
  final ValueChanged<bool>? onSettled;
  final Widget child;

  @override
  State<CoPhotoTransition> createState() => _CoPhotoTransitionState();
}

class _CoPhotoTransitionState extends State<CoPhotoTransition> with TickerProviderStateMixin {
  late final _position = AnimationController(vsync: this);
  late final _background = AnimationController(vsync: this);
  Rect? _source;
  bool _visible = false;
  int _run = 0;

  @override
  void initState() {
    super.initState();
    _start();
  }

  @override
  void didUpdateWidget(CoPhotoTransition old) {
    super.didUpdateWidget(old);
    if (old.expanded != widget.expanded) _start();
  }

  Future<void> _start() async {
    final run = ++_run;
    final expanded = widget.expanded;
    _source = widget.sourceBounds;
    if (expanded) _visible = true;
    final target = expanded ? 1.0 : 0.0;
    final light = widget.light;
    final posMs = expanded ? (light ? _t.lightDuration : _t.enterPosition) : _t.exitPosition;
    final bgMs = light ? _t.lightDuration : (expanded ? _t.enterBackground : _t.exitBackground);
    final curve = (expanded ? _t.enterCurve : _t.exitCurve).curve;
    if (_source == null) _position.value = 1;
    final futures = <Future<void>>[
      if (_source != null) _position.animateTo(target, duration: posMs, curve: curve).orCancel.catchError((_) {}),
      _background.animateTo(target, duration: bgMs, curve: _t.backgroundCurve.curve).orCancel.catchError((_) {}),
    ];
    await Future.wait(futures);
    if (!mounted || run != _run) return;
    if (!expanded) setState(() => _visible = false);
    widget.onSettled?.call(expanded);
  }

  @override
  void dispose() {
    _position.dispose();
    _background.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    if (!_visible) return const SizedBox.shrink();
    return LayoutBuilder(builder: (context, constraints) {
      final container = constraints.biggest;
      final fit = _fitRect(widget.imageSize, container);
      return AnimatedBuilder(
        animation: Listenable.merge([_position, _background]),
        child: SizedBox.fromSize(size: fit.size, child: widget.child),
        builder: (context, child) {
          final f = coPhotoTransitionFrame(_position.value, _source, widget.imageSize, container, widget.sourceCornerRadius);
          final sx = fit.width == 0 ? 1.0 : f.image.width / fit.width;
          final sy = fit.height == 0 ? 1.0 : f.image.height / fit.height;
          Widget photo = Transform(
            transform: Matrix4.diagonal3Values(sx, sy, 1)..setTranslationRaw(f.image.left, f.image.top, 0),
            child: Align(alignment: Alignment.topLeft, child: child),
          );
          if (_source == null) photo = Opacity(opacity: _background.value, child: photo);
          return Stack(fit: StackFit.expand, children: [
            ColoredBox(color: widget.backgroundColor.withValues(alpha: widget.backgroundColor.a * _background.value)),
            ClipRRect(clipper: _RRectClipper(f.clip, f.cornerRadius), child: photo),
          ]);
        },
      );
    });
  }
}

class _RRectClipper extends CustomClipper<RRect> {
  _RRectClipper(this.rect, this.radius);

  final Rect rect;
  final double radius;

  @override
  RRect getClip(Size size) => RRect.fromRectAndRadius(rect, Radius.circular(radius));

  @override
  bool shouldReclip(_RRectClipper old) => old.rect != rect || old.radius != radius;
}
