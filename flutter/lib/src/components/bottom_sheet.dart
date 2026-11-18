import 'dart:math' as math;

import 'package:flutter/widgets.dart';

import '../runtime.dart';
import '../shapes.dart';
import '../card_spacing.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../window_material.dart';

final _p = CoTokens.panel;

/// ColorOS 17 面板（COUIBottomSheetDialog，spec 04 §2）。全宽贴底、只圆上两角，按内容高度直接展开（顶部至少留 40dp）。
/// 默认实色 surface（相册里只有 1 处面板开模糊）；[blur] 为 true 时用窗口类材质 + 软件边缘光，里面的按钮走软件材质模式。
/// 拖动下滑关闭：向下速度 > 500px/s，或顶边低于展开位置与屏幕底部的中点；否则弹回。
/// ponytail: 内容自己能滚动时没有和面板拖动衔接（嵌套滚动），需要时再接。
Future<T?> showCoBottomSheet<T>(BuildContext context, {required WidgetBuilder builder, bool blur = false, bool grouped = false}) {
  return Navigator.of(context).push<T>(_SheetRoute<T>(builder: builder, blur: blur, grouped: grouped));
}

class _SheetRoute<T> extends PopupRoute<T> {
  _SheetRoute({required this.builder, required this.blur, this.grouped = false});

  final WidgetBuilder builder;
  final bool blur, grouped;

  @override
  Color? get barrierColor => null; // 遮罩由面板自己画，alpha 跟进出场进度走

  @override
  bool get barrierDismissible => false;

  @override
  String? get barrierLabel => null;

  @override
  Duration get transitionDuration => Duration.zero;

  @override
  Widget buildPage(BuildContext context, Animation<double> animation, Animation<double> secondaryAnimation) => _Sheet(builder: builder, blur: blur, grouped: grouped);
}

class _Sheet extends StatefulWidget {
  const _Sheet({required this.builder, required this.blur, this.grouped = false});

  final WidgetBuilder builder;
  final bool blur, grouped;

  @override
  State<_Sheet> createState() => _SheetState();
}

class _SheetState extends State<_Sheet> with SingleTickerProviderStateMixin {
  late final _s = CoSprings(this)..addListener(_onTick);
  late final _offset = _s.add(100000); // 面板下移量；0 为展开，测量前放在屏幕外
  final _key = GlobalKey();
  double _h = 0, _parentH = 1;
  bool _closing = false, _popped = false;

  // 进出场弹簧的 response 按面板高度占比插值（bounce 0）
  CoSpring _spring(bool enter) {
    final r = (_h / _parentH).clamp(0.0, 1.0);
    final (lo, hi) = enter ? (_p.enterResponseMin, _p.enterResponseMax) : (_p.exitResponseMin, _p.exitResponseMax);
    return CoSpring(0, lo + (hi - lo) * r);
  }

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      final box = _key.currentContext?.findRenderObject() as RenderBox?;
      if (box == null) return;
      _h = box.size.height;
      _offset.snap(_h);
      _offset.animateTo(0, _spring(true));
    });
  }

  void _onTick() {
    if (_closing && !_popped && _offset.value >= _h - 0.5) {
      _popped = true;
      Navigator.of(context).pop();
    }
  }

  void _close() {
    if (_closing) return;
    _closing = true;
    _offset.animateTo(_h, _spring(false));
  }

  @override
  void dispose() {
    _s.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    final mq = MediaQuery.of(context);
    final dpr = mq.devicePixelRatio;
    final scrim = CoTokens.color.scrim.of(dark);
    final shape = coSmoothShape(_p.cornerRadius, bottom: false);
    final handle = SizedBox(
      height: _p.handleAreaHeight,
      child: Align(
        alignment: Alignment.topCenter,
        child: Padding(
          padding: EdgeInsets.only(top: _p.handleTop),
          child: Container(
            width: _p.handleWidth,
            height: _p.handleHeight,
            decoration: ShapeDecoration(color: CoTokens.color.controlTrack.of(dark), shape: const StadiumBorder()),
          ),
        ),
      ),
    );
    final content = Padding(
      // 键盘弹起时面板内容整体上移，输入框不被盖住
      padding: EdgeInsets.only(bottom: math.max(mq.viewPadding.bottom, mq.viewInsets.bottom)),
      child: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.stretch, children: [handle, widget.grouped ? widget.builder(context) : CoNoCardZone(name: '面板', child: Builder(builder: widget.builder))]),
    );
    final Widget surface = widget.blur
        ? CoWindowSurface(kind: CoWindowKind.panel, radius: _p.cornerRadius, weight: _p.cornerWeight, topCornersOnly: true, child: content)
        : DecoratedBox(decoration: ShapeDecoration(color: (widget.grouped ? CoTokens.color.surfaceGrouped : CoTokens.color.surface).of(dark), shape: shape), child: content);

    return PopScope(
      canPop: false,
      onPopInvokedWithResult: (didPop, _) {
        if (!didPop) _close();
      },
      child: LayoutBuilder(builder: (context, box) {
        _parentH = box.maxHeight;
        return AnimatedBuilder(
          animation: _s,
          builder: (context, child) {
            final progress = _h > 0 ? (1 - _offset.value / _h).clamp(0.0, 1.0) : 0.0;
            return Stack(children: [
              Positioned.fill(
                child: GestureDetector(
                  onTap: _close,
                  child: ColoredBox(color: scrim.withValues(alpha: scrim.a * progress)),
                ),
              ),
              Align(alignment: Alignment.bottomCenter, child: Transform.translate(offset: Offset(0, _offset.value), child: child)),
            ]);
          },
          child: GestureDetector(
            onVerticalDragUpdate: _closing
                ? null
                : (d) {
                    // 越过顶部后位移乘 0.2，最多 28dp
                    final next = _offset.value + d.delta.dy;
                    _offset.snap(next < 0 ? math.max(-_p.dragMax, _offset.value + d.delta.dy * _p.dragDamping) : next);
                  },
            onVerticalDragEnd: _closing
                ? null
                : (d) {
                    final v = d.velocity.pixelsPerSecond.dy;
                    if (v > _p.dismissVelocity / dpr || _offset.value > _h / 2) {
                      _close();
                    } else {
                      _offset.animateTo(0, _p.settle);
                    }
                  },
            child: ConstrainedBox(
              key: _key,
              constraints: BoxConstraints(maxHeight: math.max(_p.handleAreaHeight, box.maxHeight - mq.viewPadding.top - _p.topMin)),
              child: ClipPath(clipper: ShapeBorderClipper(shape: shape), child: surface),
            ),
          ),
        );
      }),
    );
  }
}
