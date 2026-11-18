import 'dart:math' as math;

import 'package:flutter/physics.dart';
import 'package:flutter/semantics.dart';
import 'package:flutter/widgets.dart';

import '../runtime.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';

final _s = CoTokens.slideView;

/// 左滑露出的一个操作（COUISlideMenuItem）。[destructive] 为 true 时底色是错误色，点了先播删除动画再回调。
class CoSwipeAction {
  const CoSwipeAction({required this.label, required this.onTap, this.destructive = false, this.background, this.icon});

  final String label;
  final VoidCallback onTap;
  final bool destructive;
  final Color? background;
  final Widget Function(Color tint)? icon;
}

/// 左滑行的控制器：[open] / [close] 由应用调用（比如同一列表只允许一行展开时，展开新行前收起旧行）。
class CoSwipeController extends ChangeNotifier {
  _CoSwipeActionsState? _state;

  bool get isOpen => _state?._isOpen ?? false;
  void open() => _state?._open();
  void close() => _state?._close();
}

/// 左滑操作（COUISlideView，spec 06 §11）：行内容左滑露出右侧操作（RTL 镜像）。
/// 横向拖动在手势竞争里先过阈值才接管；拉过菜单宽后按回弹阻尼衰减。松手：速度 < −1000px/s 展开、> 1000px/s 收起，否则看是否过菜单宽一半；
/// 吸附弹簧阻尼 1、刚度 200。[fastDelete] 为 true 时拉过"菜单宽 + 48dp"（或快甩且过"菜单宽 + 30dp"）直接删除：
/// 行内容滑出 330ms、行高收起 400ms，结束后回调 [onDelete]。点 destructive 操作播同一段删除动画再回调它的 onTap。
/// [rounded] 为 true 时是卡片列表样式：每个操作是独立的 12dp 圆角块，块间 4dp、左 8dp、右 12dp；否则贴满行高的矩形。
class CoSwipeActions extends StatefulWidget {
  const CoSwipeActions({
    super.key,
    required this.actions,
    required this.child,
    this.controller,
    this.rounded = true,
    this.fastDelete = false,
    this.onDelete,
  });

  final List<CoSwipeAction> actions;
  final Widget child;
  final CoSwipeController? controller;
  final bool rounded, fastDelete;
  final VoidCallback? onDelete;

  @override
  State<CoSwipeActions> createState() => _CoSwipeActionsState();
}

class _CoSwipeActionsState extends State<CoSwipeActions> with TickerProviderStateMixin {
  late final _offset = AnimationController.unbounded(vsync: this); // ≥ 0，露出的宽度（逻辑像素）
  late final _height = AnimationController(vsync: this, value: 1);
  double _rowWidth = 0;
  double _raw = 0; // 这次拖动的手指距离（未加越界阻尼）
  bool _deleting = false;
  double _deleteStart = 0;

  double get _menuWidth {
    final n = widget.actions.length;
    if (n == 0) return 0;
    return widget.rounded ? n * _s.itemWidth + (n - 1) * _s.roundGap + _s.roundStart + _s.roundEnd : n * _s.itemWidth;
  }

  bool get _isOpen => _offset.value > 0 && !_deleting;
  double get _range => math.max(1, _rowWidth - _menuWidth);

  @override
  void initState() {
    super.initState();
    widget.controller?._state = this;
  }

  @override
  void didUpdateWidget(CoSwipeActions old) {
    super.didUpdateWidget(old);
    if (old.controller != widget.controller) {
      old.controller?._state = null;
      widget.controller?._state = this;
    }
  }

  @override
  void dispose() {
    if (widget.controller?._state == this) widget.controller?._state = null;
    _offset.dispose();
    _height.dispose();
    super.dispose();
  }

  void _open() {
    if (_deleting) return;
    if (CoMotion.reduced) {
      _offset.value = _menuWidth;
      return;
    }
    _offset.animateWith(SpringSimulation(_s.snap.description, _offset.value, _menuWidth, _offset.velocity));
  }

  void _close() {
    if (!_deleting) _offset.animateTo(0, duration: _s.collapse, curve: _s.collapseEase.curve);
  }

  Future<void> _delete(VoidCallback? then) async {
    if (_deleting) return;
    _deleteStart = _offset.value;
    setState(() => _deleting = true);
    await _offset.animateTo(_deleteStart + _rowWidth, duration: _s.deleteSlide, curve: _s.deleteEase.curve);
    await _height.animateTo(0, duration: _s.deleteCollapse, curve: _s.deleteEase.curve);
    then?.call();
  }

  void _run(CoSwipeAction a) {
    if (_deleting) return;
    if (a.destructive) {
      _delete(a.onTap);
    } else {
      a.onTap();
      _close();
    }
  }

  // 越界衰减（spec 06 §6 的形状）与其反函数：越拉越重
  double _rubber(double x) => _range * (1 - math.exp(-CoTokens.list.overscrollGain * x / _range));
  double _unRubber(double y) => -_range / CoTokens.list.overscrollGain * math.log(math.max(1e-4, 1 - y / _range));

  void _drag(double dx, bool rtl) {
    final w = _menuWidth, cur = _offset.value;
    final raw = cur <= w ? cur : w + _unRubber(cur - w);
    final next = math.max(0.0, raw - (rtl ? -dx : dx));
    _raw = next;
    _offset.value = next <= w ? next : w + _rubber(next - w);
  }

  void _release(double vx, bool rtl) {
    final v = rtl ? -vx : vx;
    final off = _offset.value, w = _menuWidth;
    final dpr = MediaQuery.devicePixelRatioOf(context);
    final vPx = v * dpr; // 阈值是物理像素
    // 快速删除按手指实际拖过的距离判断（越界阻尼后的显示位移很难再多走 48dp）〔推〕
    if (widget.fastDelete && widget.onDelete != null && (_raw > w + _s.fastDeleteExtra || (vPx < -_s.flingVelocity && _raw > w + _s.fastDeleteFlingExtra))) {
      _delete(widget.onDelete);
    } else if (vPx < -_s.flingVelocity) {
      _open();
    } else if (vPx > _s.flingVelocity) {
      _close();
    } else if (off > w / 2) {
      _open();
    } else {
      _close();
    }
  }

  @override
  Widget build(BuildContext context) {
    final rtl = Directionality.of(context) == TextDirection.rtl;
    final error = CoTokens.color.error.resolve(context);
    final fallback = CoTokens.color.label3.resolve(context);
    final n = widget.actions.length;
    return Semantics(
      customSemanticsActions: {for (final a in widget.actions) CustomSemanticsAction(label: a.label): () => _run(a)},
      child: AnimatedBuilder(
        animation: _height,
        builder: (context, child) => ClipRect(child: Align(alignment: Alignment.topCenter, heightFactor: _height.value, child: child)),
        child: LayoutBuilder(builder: (context, box) {
          _rowWidth = box.maxWidth;
          return GestureDetector(
            behavior: HitTestBehavior.translucent,
            onHorizontalDragStart: _deleting ? null : (_) => _offset.stop(),
            onHorizontalDragUpdate: _deleting ? null : (d) => _drag(d.delta.dx, rtl),
            onHorizontalDragEnd: _deleting ? null : (d) => _release(d.velocity.pixelsPerSecond.dx, rtl),
            child: AnimatedBuilder(
              animation: _offset,
              builder: (context, child) {
                final revealed = _deleting ? _deleteStart : _offset.value, w = _menuWidth;
                final slide = _offset.value - revealed;
                final frac = w > 0 ? math.min(1.0, revealed / w) : 0.0;
                return Stack(children: [
                  if (revealed > 0 && n > 0)
                    for (var i = 0; i < n; i++)
                      () {
                        final a = widget.actions[i];
                        final k = n - 1 - i;
                        final right = (widget.rounded ? _s.roundEnd + k * (_s.itemWidth + _s.roundGap) : k * _s.itemWidth) * frac;
                        final extra = i == 0 && revealed > w ? revealed - w : 0.0;
                        final width = math.max(0.0, _s.itemWidth * frac + extra);
                        return Positioned(
                          top: widget.rounded ? _s.roundGap : 0,
                          bottom: widget.rounded ? _s.roundGap : 0,
                          right: rtl ? null : right + slide,
                          left: rtl ? right + slide : null,
                          width: width,
                          child: GestureDetector(
                            onTap: () => _run(a),
                            child: ClipPath(
                              clipper: ShapeBorderClipper(shape: widget.rounded ? coSmoothShape(CoTokens.radius.m) : const RoundedRectangleBorder()),
                              child: ColoredBox(
                                color: a.background ?? (a.destructive ? error : fallback),
                                child: Center(
                                  child: a.icon?.call(_s.text) ??
                                      Padding(
                                        padding: EdgeInsets.symmetric(horizontal: _s.textPaddingH),
                                        child: Text(a.label, maxLines: 1, softWrap: false, overflow: TextOverflow.clip, style: TextStyle(fontSize: _s.textSize, color: _s.text)),
                                      ),
                                ),
                              ),
                            ),
                          ),
                        );
                      }(),
                  Transform.translate(offset: Offset(rtl ? _offset.value : -_offset.value, 0), child: child),
                ]);
              },
              child: _AbsorbWhenOpen(state: this, child: widget.child),
            ),
          );
        }),
      ),
    );
  }
}

/// 展开时吃掉行内容上的点按并收起（COUISlideView：点内容区先收起菜单，不触发行点击）。
class _AbsorbWhenOpen extends StatelessWidget {
  const _AbsorbWhenOpen({required this.state, required this.child});

  final _CoSwipeActionsState state;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    return AnimatedBuilder(
      animation: state._offset,
      builder: (context, child) {
        final open = state._isOpen;
        return Stack(children: [
          AbsorbPointer(absorbing: open, child: child),
          if (open) Positioned.fill(child: GestureDetector(behavior: HitTestBehavior.opaque, onTap: state._close)),
        ]);
      },
      child: child,
    );
  }
}
