import 'dart:async';
import 'dart:math' as math;

import 'package:flutter/gestures.dart';
import 'package:flutter/semantics.dart';
import 'package:flutter/widgets.dart';

import '../runtime.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import 'progress.dart';

final _t = CoTokens.toast;
final _n = CoTokens.snackBar;

enum CoToastKind { message, success, error, loading }

class CoToastAction {
  const CoToastAction(this.text, this.onPressed);

  final String text;
  final VoidCallback onPressed;
}

class CoToast {
  CoToast._(this.id, this.text, this.description, this.kind, this.action, this.duration);

  final int id;
  String text;
  String? description;
  CoToastKind kind;
  CoToastAction? action;

  /// 停留时长，null 表示不自动关闭（进行中）。
  Duration? duration;
  Duration _left = Duration.zero;
  bool _leaving = false;
  double _height = 0;
}

/// 轻提示队列（spec 12 §3）：新的在最前，同屏最多 visible 条；停留时间只在可见时计算，悬停、按住或展开时暂停。
class CoToastController extends ChangeNotifier {
  final _items = <CoToast>[];
  int _next = 0;

  List<CoToast> get items => List.unmodifiable(_items);

  static Duration? defaultDuration(CoToastKind kind, CoToastAction? action) => kind == CoToastKind.loading
      ? null
      : action != null
          ? _t.durationAction
          : kind == CoToastKind.error
              ? _t.durationError
              : _n.duration;

  CoToast show(String text, {String? description, CoToastKind kind = CoToastKind.message, CoToastAction? action, Duration? duration, bool sticky = false}) {
    final toast = CoToast._(_next++, text, description, kind, action, sticky ? null : duration ?? defaultDuration(kind, action));
    toast._left = toast.duration ?? Duration.zero;
    _items.insert(0, toast);
    notifyListeners();
    return toast;
  }

  /// 原位换内容：进行中换成成功或失败时用，停留时间重新计算。
  void update(CoToast toast, String text, {String? description, CoToastKind kind = CoToastKind.message, CoToastAction? action}) {
    toast
      ..text = text
      ..description = description
      ..kind = kind
      ..action = action
      ..duration = defaultDuration(kind, action);
    toast._left = toast.duration ?? Duration.zero;
    notifyListeners();
  }

  void dismiss(CoToast toast) {
    toast._leaving = true;
    notifyListeners();
  }

  /// 进行中到成功或失败：进行中至少显示 loadingMin；失败时先换成错误提示，再把异常抛给调用方。
  Future<R> track<R>(Future<R> work, {required String loading, required String Function(R) success, required String Function(Object) error}) async {
    final toast = show(loading, kind: CoToastKind.loading);
    final floor = Future<void>.delayed(_t.loadingMin);
    unawaited(work.then<void>((_) {}, onError: (Object _) {}));
    await floor;
    await work.then<void>(
      (value) => update(toast, success(value), kind: CoToastKind.success),
      onError: (Object e) => update(toast, error(e), kind: CoToastKind.error),
    );
    return work;
  }

  void _remove(CoToast toast) {
    _items.remove(toast);
    notifyListeners();
  }
}

/// 堆叠里一条的位置：向上的位移、缩放、不透明度。
typedef CoToastSlot = ({double offset, double scale, double alpha});

/// 堆叠布局（四端同一规则）。[heights] 从最前一条排起。
List<CoToastSlot> coToastSlots(List<double> heights, {required bool expanded}) {
  final out = <CoToastSlot>[];
  var sum = 0.0;
  for (var i = 0; i < heights.length; i++) {
    final depth = math.min(i, _t.visible - 1);
    if (i > 0 && i <= depth) sum += heights[i - 1];
    final alpha = i < _t.visible ? 1.0 : 0.0;
    out.add(expanded ? (offset: -(sum + _t.gap * depth), scale: 1.0, alpha: alpha) : (offset: -_t.peek * depth, scale: 1 - _t.scaleStep * depth, alpha: alpha));
  }
  return out;
}

/// 松手是否关闭：滑过距离，或朝滑动方向的速度达到阈值。
bool coToastDismisses(double offset, double velocity) => offset.abs() >= _t.swipeDistance || velocity * offset > 0 && velocity.abs() >= _t.swipeVelocity;

/// 轻提示容器，包在页面内容外面，整个界面一个。[bottomBar] 为悬浮底栏等底部浮层占的高度，键盘弹起时改为停在键盘上方。
/// 点一下堆叠展开，再点收起；左右或向下滑关闭；无障碍操作里有“关闭”。
class CoToastHost extends StatefulWidget {
  const CoToastHost({super.key, required this.controller, required this.child, this.bottomBar = 0});

  final CoToastController controller;
  final Widget child;
  final double bottomBar;

  @override
  State<CoToastHost> createState() => _CoToastHostState();
}

class _CoToastHostState extends State<CoToastHost> {
  static const _tick = Duration(milliseconds: 50);
  Timer? _timer;
  bool _hovered = false, _opened = false, _held = false;

  @override
  void initState() {
    super.initState();
    widget.controller.addListener(_changed);
    _changed();
  }

  @override
  void didUpdateWidget(CoToastHost old) {
    super.didUpdateWidget(old);
    if (old.controller != widget.controller) {
      old.controller.removeListener(_changed);
      widget.controller.addListener(_changed);
    }
  }

  @override
  void dispose() {
    widget.controller.removeListener(_changed);
    _timer?.cancel();
    super.dispose();
  }

  void _changed() {
    final items = widget.controller._items;
    if (items.length < 2) _opened = false;
    if (items.isEmpty) {
      _timer?.cancel();
      _timer = null;
      _hovered = _held = false;
    } else {
      _timer ??= Timer.periodic(_tick, (_) => _count());
    }
    setState(() {});
  }

  void _count() {
    if (_hovered || _opened || _held) return;
    // 停留时间只在可见时计算：排在第 visible 条之后的，等前面的关闭补位后才开始走
    for (final toast in widget.controller._items.take(_t.visible).toList()) {
      if (toast.duration == null || toast._leaving) continue;
      toast._left -= _tick;
      if (toast._left <= Duration.zero) widget.controller.dismiss(toast);
    }
  }

  @override
  Widget build(BuildContext context) {
    final items = widget.controller._items;
    final mq = MediaQuery.of(context);
    final keyboard = mq.viewInsets.bottom;
    final bottom = keyboard > mq.viewPadding.bottom ? keyboard + _t.keyboardGap : mq.viewPadding.bottom + math.max(_t.marginH, widget.bottomBar + _t.marginH);
    final expanded = (_opened || _hovered) && items.length > 1;
    final slots = coToastSlots([for (final t in items) t._height], expanded: expanded);
    return Stack(children: [
      Positioned.fill(child: widget.child),
      if (items.isNotEmpty)
        Positioned(
          left: _t.marginH,
          right: _t.marginH,
          bottom: bottom,
          child: MouseRegion(
            opaque: false,
            onEnter: (_) => setState(() => _hovered = true),
            onExit: (_) => setState(() => _hovered = false),
            child: Stack(alignment: Alignment.bottomCenter, clipBehavior: Clip.none, children: [
              // 后面的先画，最前一条压在上面
              for (var i = items.length - 1; i >= 0; i--)
                _ToastCard(
                  key: ValueKey(items[i].id),
                  toast: items[i],
                  slot: slots[i],
                  front: i == 0,
                  onHold: (v) => _held = v,
                  onTap: () => setState(() => _opened = items.length > 1 && !_opened),
                  onDismiss: () => widget.controller.dismiss(items[i]),
                  onGone: () => widget.controller._remove(items[i]),
                  onHeight: (h) {
                    if (items[i]._height == h) return;
                    items[i]._height = h;
                    WidgetsBinding.instance.addPostFrameCallback((_) => mounted ? setState(() {}) : null);
                  },
                ),
            ]),
          ),
        ),
    ]);
  }
}

class _ToastCard extends StatefulWidget {
  const _ToastCard({super.key, required this.toast, required this.slot, required this.front, required this.onHold, required this.onTap, required this.onDismiss, required this.onGone, required this.onHeight});

  final CoToast toast;
  final CoToastSlot slot;
  final bool front;
  final ValueChanged<bool> onHold;
  final VoidCallback onTap, onDismiss, onGone;
  final ValueChanged<double> onHeight;

  @override
  State<_ToastCard> createState() => _ToastCardState();
}

class _ToastCardState extends State<_ToastCard> with SingleTickerProviderStateMixin {
  late final _s = CoSprings(this)..addListener(_check);
  late final _appear = _s.add(0), _x = _s.add(0), _y = _s.add(0);
  late final _offset = _s.add(widget.slot.offset), _scale = _s.add(widget.slot.scale), _alpha = _s.add(widget.slot.alpha);
  bool _gone = false;

  @override
  void initState() {
    super.initState();
    _appear.animateTo(1, _n.enter);
  }

  @override
  void didUpdateWidget(_ToastCard old) {
    super.didUpdateWidget(old);
    _offset.animateTo(widget.slot.offset, _t.stack);
    _scale.animateTo(widget.slot.scale, _t.stack);
    _alpha.animateTo(widget.slot.alpha, CoTokens.motion.effects.medium);
    if (widget.toast._leaving && _appear.target != 0) _appear.animateTo(0, _n.exit);
    _check();
  }

  void _check() {
    if (!_gone && widget.toast._leaving && _appear.value <= 0.001) {
      _gone = true;
      scheduleMicrotask(widget.onGone);
    }
  }

  @override
  void dispose() {
    _s.dispose();
    super.dispose();
  }

  void _drag(DragUpdateDetails d, {required bool horizontal}) {
    if (horizontal) {
      _x.snap(_x.value + d.delta.dx);
    } else {
      _y.snap(math.max(0, _y.value + d.delta.dy));
    }
  }

  void _end(DragEndDetails d, {required bool horizontal}) {
    widget.onHold(false);
    final axis = horizontal ? _x : _y;
    final v = horizontal ? d.velocity.pixelsPerSecond.dx : d.velocity.pixelsPerSecond.dy;
    axis.velocity = v;
    if (widget.toast.kind != CoToastKind.loading && coToastDismisses(axis.value, v)) {
      axis.animateTo(axis.value + (axis.value < 0 ? -_t.swipeFade : _t.swipeFade), _n.exit);
      widget.onDismiss();
    } else {
      axis.animateTo(0, _t.settle);
    }
  }

  @override
  Widget build(BuildContext context) {
    final toast = widget.toast;
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    final style = TextStyle(fontSize: _n.textSize, fontWeight: FontWeight.w500, color: c.label1.of(dark));
    final multi = toast.description != null;
    final shape = multi ? RoundedSuperellipseBorder(borderRadius: BorderRadius.circular(_n.multiLineRadius)) : coCapsuleShape;
    Widget card = DecoratedBox(
      decoration: ShapeDecoration(
        color: _n.bg.of(dark),
        shape: shape,
        shadows: [BoxShadow(color: _n.shadowColor.withValues(alpha: CoTokens.floating.shadowAlpha.of(dark)), blurRadius: CoTokens.floating.shadowBlur, offset: Offset(0, CoTokens.floating.shadowY))],
      ),
      child: Padding(
        padding: EdgeInsets.symmetric(horizontal: _n.paddingH, vertical: _n.paddingV),
        child: Row(mainAxisSize: MainAxisSize.min, children: [
          if (toast.kind != CoToastKind.message)
            Padding(
              padding: EdgeInsets.only(right: _t.iconGap),
              child: SizedBox.square(
                dimension: _t.icon,
                child: toast.kind == CoToastKind.loading
                    ? const Center(child: CoLoading())
                    : CustomPaint(painter: _Glyph(success: toast.kind == CoToastKind.success, color: (toast.kind == CoToastKind.success ? c.success : c.error).of(dark))),
              ),
            ),
          Flexible(
            child: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.start, children: [
              Text(toast.text, style: style),
              if (toast.description case final d?)
                Padding(
                  padding: EdgeInsets.only(top: _t.descriptionGap),
                  child: Text(d, style: TextStyle(fontSize: CoTokens.type.bodyXS.size, color: c.label2.of(dark))),
                ),
            ]),
          ),
          if (toast.action case final a?)
            Padding(
              padding: EdgeInsets.only(left: _t.actionGap),
              child: ConstrainedBox(
                constraints: BoxConstraints(maxWidth: _n.actionMaxWidth),
                child: Semantics(
                  button: true,
                  child: GestureDetector(
                    behavior: HitTestBehavior.opaque,
                    onTap: toast._leaving
                        ? null
                        : () {
                            widget.onDismiss();
                            a.onPressed();
                          },
                    child: Text(a.text, maxLines: 1, overflow: TextOverflow.ellipsis, style: style.copyWith(color: CoThemeColor.of(context).primaryText.of(dark))),
                  ),
                ),
              ),
            ),
        ]),
      ),
    );
    card = Semantics(
      container: true,
      liveRegion: widget.front,
      customSemanticsActions: toast.kind == CoToastKind.loading ? null : {const CustomSemanticsAction(label: '关闭'): widget.onDismiss},
      child: GestureDetector(
        behavior: HitTestBehavior.opaque,
        dragStartBehavior: DragStartBehavior.down,
        onTapDown: (_) => widget.onHold(true),
        onTapUp: (_) => widget.onHold(false),
        onTapCancel: () => widget.onHold(false),
        onTap: widget.onTap,
        onHorizontalDragStart: (_) => widget.onHold(true),
        onHorizontalDragUpdate: (d) => _drag(d, horizontal: true),
        onHorizontalDragEnd: (d) => _end(d, horizontal: true),
        onHorizontalDragCancel: () => widget.onHold(false),
        onVerticalDragStart: (_) => widget.onHold(true),
        onVerticalDragUpdate: (d) => _drag(d, horizontal: false),
        onVerticalDragEnd: (d) => _end(d, horizontal: false),
        onVerticalDragCancel: () => widget.onHold(false),
        child: _Measure(onHeight: widget.onHeight, child: card),
      ),
    );
    return ConstrainedBox(
      constraints: BoxConstraints(maxWidth: _t.maxWidth),
      child: AnimatedBuilder(
        animation: _s,
        child: card,
        builder: (context, child) {
          final fade = 1 - math.max(_x.value.abs(), _y.value) / _t.swipeFade;
          return Opacity(
            opacity: (_alpha.value * _appear.value * fade).clamp(0.0, 1.0),
            child: Transform.translate(
              offset: Offset(_x.value, _offset.value + _y.value),
              child: Transform.scale(scale: _scale.value * (_n.scaleFrom + (1 - _n.scaleFrom) * _appear.value), child: child),
            ),
          );
        },
      ),
    );
  }
}

class _Measure extends StatefulWidget {
  const _Measure({required this.onHeight, required this.child});

  final ValueChanged<double> onHeight;
  final Widget child;

  @override
  State<_Measure> createState() => _MeasureState();
}

class _MeasureState extends State<_Measure> {
  @override
  Widget build(BuildContext context) {
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (mounted) widget.onHeight(context.size!.height);
    });
    return widget.child;
  }
}

/// 成功画勾，失败画圈里的竖线；圆头，与菜单勾号同一视口。
class _Glyph extends CustomPainter {
  _Glyph({required this.success, required this.color});

  final bool success;
  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final u = size.shortestSide / 24;
    final paint = Paint()
      ..color = color
      ..style = PaintingStyle.stroke
      ..strokeWidth = _t.iconStroke
      ..strokeCap = StrokeCap.round
      ..strokeJoin = StrokeJoin.round;
    if (success) {
      canvas.drawPath(
        Path()
          ..moveTo(5 * u, 12.5 * u)
          ..lineTo(10 * u, 17.5 * u)
          ..lineTo(19.5 * u, 7 * u),
        paint,
      );
    } else {
      canvas
        ..drawCircle(Offset(12 * u, 12 * u), 9 * u, paint)
        ..drawLine(Offset(12 * u, 8 * u), Offset(12 * u, 12.5 * u), paint)
        ..drawLine(Offset(12 * u, 16 * u), Offset(12 * u, 16.01 * u), paint);
    }
  }

  @override
  bool shouldRepaint(_Glyph o) => o.color != color || o.success != success;
}
