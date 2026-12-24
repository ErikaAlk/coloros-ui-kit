import 'dart:math' as math;

import 'package:flutter/foundation.dart';
import 'package:flutter/gestures.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter/scheduler.dart';
import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';

import '../runtime.dart';
import '../theme.dart';
import '../tokens.g.dart';
import 'list.dart';

final _d = CoTokens.drag;

/// 把 [from] 处的项移到 [to]。
List<T> coMoved<T>(List<T> items, int from, int to) {
  final out = [...items];
  out.insert(to, out.removeAt(from));
  return out;
}

/// 拖到边缘时的滚动速度（每秒）：离边 edge 以内按距离线性加快，到边缘及以外为最大值。
double coAutoScrollSpeed(double position, double extent) {
  final edge = _d.edge;
  if (position < edge) return -_d.scrollMax * math.min(1, (edge - position) / edge);
  if (position > extent - edge) return _d.scrollMax * math.min(1, (position - extent + edge) / edge);
  return 0;
}

/// 拖动项移到了第几位：它的中线越过某一项的中线就换到那一位。
int coReorderTarget(List<double> heights, int from, double offset) {
  final tops = <double>[0];
  for (final h in heights) {
    tops.add(tops.last + h);
  }
  final center = tops[from] + heights[from] / 2 + offset;
  var target = from;
  if (offset > 0) {
    while (target < heights.length - 1 && center > tops[target + 1] + heights[target + 1] / 2) {
      target++;
    }
  } else {
    while (target > 0 && center < tops[target - 1] + heights[target - 1] / 2) {
      target--;
    }
  }
  return target;
}

/// 一行的拖拽状态。
class CoReorderItem {
  const CoReorderItem({required this.position, required this.dragging, required this.handle});

  /// 卡片分组里的位置；拖动中为 full。
  final CoCardPosition position;
  final bool dragging;

  /// 把手柄内容包起来：按下移动即拖，键盘空格提起、上下键移动、空格放下、Esc 取消。
  final Widget Function(Widget child) handle;
}

/// 可拖拽排序的列表（spec 12 §4）。整行触控长按起拖（鼠标移动起拖），手柄按下即拖；靠近上下边缘自动滚动；
/// 每一行带“上移、下移、移到最前、移到最后”的无障碍操作。松手才调用 [onReorder]。行数到几十行为止，更长的列表先分组。
class CoReorderableList<T> extends StatefulWidget {
  const CoReorderableList({
    super.key,
    required this.items,
    required this.itemKey,
    required this.label,
    required this.onReorder,
    required this.itemBuilder,
    this.controller,
    this.padding = EdgeInsets.zero,
    this.enabled = true,
  });

  final List<T> items;
  final Object Function(T) itemKey;
  final String Function(T) label;
  final ValueChanged<List<T>> onReorder;
  final Widget Function(BuildContext context, T item, CoReorderItem reorder) itemBuilder;
  final ScrollController? controller;
  final EdgeInsets padding;
  final bool enabled;

  @override
  State<CoReorderableList<T>> createState() => _CoReorderableListState<T>();
}

class _CoReorderableListState<T> extends State<CoReorderableList<T>> with TickerProviderStateMixin {
  late final _springs = CoSprings(this)..addListener(_onTick);
  late final _offset = _springs.add(0), _lift = _springs.add(0);
  late final Ticker _scroll = createTicker(_autoScroll);
  final _own = ScrollController();
  final _shifts = <Object, CoSpringValue>{};
  final _rowKeys = <Object, GlobalKey>{};
  List<double> _heights = const [];
  List<Object> _baseKeys = const [];
  String _dragLabel = '';
  Object? _drag;
  int _from = 0, _to = 0;
  bool _keyboard = false, _settling = false;

  /// 发起这次触摸拖动的手势识别器。另一根手指按在别的手柄或行上时，它的移动、松手和取消都不碰这次拖动。
  GestureRecognizer? _owner;
  double _speed = 0;
  Duration _last = Duration.zero;

  ScrollController get _controller => widget.controller ?? _own;
  List<Object> get _keys => [for (final i in widget.items) widget.itemKey(i)];
  String _place(int index) => '第 ${index + 1} 项，共 ${widget.items.length} 项';

  CoSpringValue _shift(Object k) => _shifts.putIfAbsent(k, () => _springs.add(0));
  GlobalKey _rowKey(Object k) => _rowKeys.putIfAbsent(k, GlobalKey.new);

  @override
  void didUpdateWidget(CoReorderableList<T> oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (_drag != null && !listEquals(_keys, _baseKeys)) _abort();
  }

  /// 宿主在拖动中改了列表（增删或重排）：放弃这次拖动，按最新列表显示，不写回旧快照。
  void _abort() {
    _scroll.stop();
    _speed = 0;
    _settling = _keyboard = false;
    _drag = _owner = null;
    _offset.snap(0);
    _lift.snap(0);
    for (final s in _shifts.values) {
      s.snap(0);
    }
    _announce('列表已更新，已取消移动$_dragLabel');
  }

  @override
  void dispose() {
    _scroll.dispose();
    _springs.dispose();
    _own.dispose();
    super.dispose();
  }

  void _announce(String text) => SemanticsService.sendAnnouncement(View.of(context), text, Directionality.of(context));

  void _onTick() {
    // 归位走完才交出新顺序：此时各行的位移正好等于新布局，换过去不跳
    if (_settling && (_offset.value - _offset.target).abs() < 0.5) _commit();
    setState(() {});
  }

  /// 键盘提起时 [owner] 为空。
  void _begin(Object k, {GestureRecognizer? owner}) {
    if (_drag != null || !widget.enabled) return;
    final keys = _keys;
    setState(() {
      _drag = k;
      _owner = owner;
      _keyboard = owner == null;
      _from = _to = keys.indexOf(k);
      _baseKeys = keys;
      _dragLabel = widget.label(widget.items[_from]);
      _heights = [for (final key in keys) (_rowKey(key).currentContext!.findRenderObject()! as RenderBox).size.height];
    });
    _offset.snap(0);
    _lift.animateTo(1, _d.lift);
    HapticFeedback.mediumImpact();
    _announce('已提起${widget.label(widget.items[_from])}');
  }

  double _slot(int to) {
    var sum = 0.0;
    if (to > _from) {
      for (var i = _from + 1; i <= to; i++) {
        sum += _heights[i];
      }
    } else {
      for (var i = to; i < _from; i++) {
        sum -= _heights[i];
      }
    }
    return sum;
  }

  void _target(int to) {
    if (to == _to) return;
    _to = to;
    HapticFeedback.selectionClick();
    final keys = _keys;
    for (var i = 0; i < keys.length; i++) {
      if (i == _from) continue;
      final moved = i > _from && i <= to ? -_heights[_from] : i < _from && i >= to ? _heights[_from] : 0.0;
      _shift(keys[i]).animateTo(moved, _d.shift);
    }
  }

  void _move(double dy) {
    if (_drag == null || _settling) return;
    _offset.snap(_offset.value + dy);
    _target(coReorderTarget(_heights, _from, _offset.value));
    final viewport = context.findRenderObject()! as RenderBox;
    final row = _rowKey(_drag!).currentContext!.findRenderObject()! as RenderBox;
    final center = row.localToGlobal(Offset(0, row.size.height / 2), ancestor: viewport).dy + _offset.value;
    _speed = coAutoScrollSpeed(center, viewport.size.height);
    if (_speed != 0 && !_scroll.isActive) {
      _last = Duration.zero;
      _scroll.start();
    } else if (_speed == 0) {
      _scroll.stop();
    }
  }

  void _autoScroll(Duration elapsed) {
    final dt = _last == Duration.zero ? 0.0 : (elapsed - _last).inMicroseconds / 1e6;
    _last = elapsed;
    final p = _controller.position;
    final next = (p.pixels + _speed * dt).clamp(p.minScrollExtent, p.maxScrollExtent);
    final moved = next - p.pixels;
    if (moved == 0) return;
    p.jumpTo(next);
    _offset.snap(_offset.value + moved);
    _target(coReorderTarget(_heights, _from, _offset.value));
  }

  void _step(int by) {
    final to = (_to + by).clamp(0, widget.items.length - 1);
    if (to == _to) return;
    _target(to);
    _offset.animateTo(_slot(to), _d.settle);
    _announce('${widget.label(widget.items[_from])}，${_place(to)}');
  }

  void _end({required bool cancelled}) {
    if (_drag == null || _settling) return;
    _scroll.stop();
    _speed = 0;
    if (cancelled) _target(_from);
    _announce(cancelled ? '已取消移动${widget.label(widget.items[_from])}' : '${widget.label(widget.items[_from])}已放到${_place(_to)}');
    _settling = true;
    _lift.animateTo(0, _d.lift);
    _offset.animateTo(_slot(_to), _d.settle);
    if (_offset.value == _offset.target) _commit();
  }

  void _commit() {
    if (!_settling) return;
    final from = _from, to = _to;
    _settling = _keyboard = false;
    _drag = _owner = null;
    _offset.snap(0);
    for (final s in _shifts.values) {
      s.snap(0);
    }
    if (from != to) widget.onReorder(coMoved(widget.items, from, to));
  }

  void _jump(int from, int to) {
    if (from == to || to < 0 || to >= widget.items.length) return;
    _announce('${widget.label(widget.items[from])}已移到${_place(to)}');
    widget.onReorder(coMoved(widget.items, from, to));
  }

  KeyEventResult _key(Object k, KeyEvent event) {
    if (event is! KeyDownEvent && event is! KeyRepeatEvent) return KeyEventResult.ignored;
    final mine = _drag == k && _keyboard && !_settling;
    switch (event.logicalKey) {
      case LogicalKeyboardKey.space || LogicalKeyboardKey.enter:
        mine ? _end(cancelled: false) : _begin(k);
      case LogicalKeyboardKey.arrowUp when mine:
        _step(-1);
      case LogicalKeyboardKey.arrowDown when mine:
        _step(1);
      case LogicalKeyboardKey.escape when mine:
        _end(cancelled: true);
      default:
        return KeyEventResult.ignored;
    }
    return KeyEventResult.handled;
  }

  Widget _handle(Object k, int index, Widget child) => Semantics(
        button: true,
        label: '拖动排序：${widget.label(widget.items[index])}',
        value: _place(index),
        child: Focus(
          canRequestFocus: widget.enabled,
          onKeyEvent: (_, event) => _key(k, event),
          child: RawGestureDetector(
            behavior: HitTestBehavior.opaque,
            gestures: {
              _HandleDrag: GestureRecognizerFactoryWithHandlers<_HandleDrag>(
                _HandleDrag.new,
                (r) => r
                  ..onStart = ((_) => _begin(k, owner: r))
                  ..onUpdate = ((d) => _owner == r ? _move(d.delta.dy) : null)
                  ..onEnd = ((_) => _owner == r ? _end(cancelled: false) : null)
                  ..onCancel = (() => _owner == r ? _end(cancelled: true) : null),
              ),
            },
            child: Builder(builder: (context) {
              // 键盘焦点环（spec 13 §5）：触控聚焦时不画
              final ring = Focus.of(context).hasPrimaryFocus && FocusManager.instance.highlightMode == FocusHighlightMode.traditional;
              return DecoratedBox(
                position: DecorationPosition.foreground,
                decoration: ShapeDecoration(
                  shape: CircleBorder(side: ring ? BorderSide(width: CoTokens.desktop.focusWidth, color: CoTokens.color.label1.resolve(context)) : BorderSide.none),
                ),
                child: child,
              );
            }),
          ),
        ),
      );

  Widget _row(BuildContext context, int index) {
    final item = widget.items[index];
    final k = widget.itemKey(item);
    final dragging = _drag == k;
    final last = widget.items.length - 1;
    final position = dragging || last == 0
        ? CoCardPosition.full
        : index == 0
            ? CoCardPosition.head
            : index == last
                ? CoCardPosition.tail
                : CoCardPosition.middle;
    final content = widget.itemBuilder(context, item, CoReorderItem(position: position, dragging: dragging, handle: (child) => _handle(k, index, child)));
    final lift = dragging ? _lift.value : 0.0;
    var row = Transform.translate(
      offset: Offset(0, dragging ? _offset.value : _shift(k).value),
      child: Transform.scale(
        scale: 1 + (_d.liftScale - 1) * lift,
        child: DecoratedBox(
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(CoTokens.list.cardRadiusNoSmooth),
            boxShadow: lift <= 0
                ? null
                : [BoxShadow(color: _d.shadowColor.withValues(alpha: CoTokens.floating.shadowAlpha.light * lift), blurRadius: _d.elevation * lift, offset: Offset(0, CoTokens.floating.shadowY))],
          ),
          child: content,
        ),
      ),
    );
    return Semantics(
      key: _rowKey(k),
      container: true,
      customSemanticsActions: !widget.enabled
          ? null
          : {
              if (index > 0) const CustomSemanticsAction(label: '上移'): () => _jump(index, index - 1),
              if (index > 0) const CustomSemanticsAction(label: '移到最前'): () => _jump(index, 0),
              if (index < last) const CustomSemanticsAction(label: '下移'): () => _jump(index, index + 1),
              if (index < last) const CustomSemanticsAction(label: '移到最后'): () => _jump(index, last),
            },
      child: RawGestureDetector(
        gestures: !widget.enabled
            ? const {}
            : {
                _LongPressDrag: GestureRecognizerFactoryWithHandlers<_LongPressDrag>(
                  _LongPressDrag.new,
                  (r) => r
                    ..onLongPressStart = ((_) => _begin(k, owner: r))
                    ..onMove = ((dy) => _owner == r ? _move(dy) : null)
                    ..onLongPressEnd = ((_) => _owner == r ? _end(cancelled: false) : null)
                    ..onLongPressCancel = (() => _owner == r ? _end(cancelled: true) : null),
                ),
              },
        child: row,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final rows = [for (var i = 0; i < widget.items.length; i++) _row(context, i)];
    return RawGestureDetector(
      gestures: {
        _Hold: GestureRecognizerFactoryWithHandlers<_Hold>(_Hold.new, (r) => r..busy = (() => _owner != null && !_settling)),
      },
      child: SingleChildScrollView(
        controller: _controller,
        padding: widget.padding,
        clipBehavior: Clip.none,
        // 拖动中的一行压在其他行上面
        child: _drag == null ? Column(children: rows) : _Raised(index: _from, children: rows),
      ),
    );
  }
}

/// 手柄按下就拿下这根手指并起拖，整行的长按和列表的滚动都不再参与。列表的滚动按系统触摸 slop 判断（真机约 8），
/// 比这里的默认值 18 小，等到移动越过阈值再竞争，手指会先被滚动抢走。
/// 只跟踪起拖的那根手指：识别器收下多根手指时会改跟最后按下的那根，并等全部抬起才结束；同一手柄上的其他手指交给 [_Hold]。
class _HandleDrag extends VerticalDragGestureRecognizer {
  _HandleDrag() {
    dragStartBehavior = DragStartBehavior.down;
  }

  int? _pointer;

  @override
  bool isPointerAllowed(PointerEvent event) => _pointer == null && super.isPointerAllowed(event);

  @override
  void addAllowedPointer(PointerDownEvent event) {
    _pointer = event.pointer;
    super.addAllowedPointer(event);
    resolvePointer(event.pointer, GestureDisposition.accepted);
  }

  @override
  void didStopTrackingLastPointer(int pointer) {
    _pointer = null;
    super.didStopTrackingLastPointer(pointer);
  }
}

/// 触摸拖动进行中（归位前）按下的其他手指：在列表这一层按下就拿下，一直拿到它抬起，拖动结束后也不交给列表滚动或整行长按。
/// 归属在按下时就定好：拖动结束后才按下的手指照常滚动。另一个手柄上的手指由那个手柄的 [_HandleDrag] 更早拿下，同样碰不到拖动。
class _Hold extends OneSequenceGestureRecognizer {
  bool Function() busy = () => false;

  @override
  bool isPointerAllowed(PointerDownEvent event) => busy() && super.isPointerAllowed(event);

  @override
  void addAllowedPointer(PointerDownEvent event) {
    startTrackingPointer(event.pointer, event.transform);
    resolvePointer(event.pointer, GestureDisposition.accepted);
  }

  @override
  void handleEvent(PointerEvent event) {
    if (event is PointerUpEvent || event is PointerCancelEvent) stopTrackingPointer(event.pointer);
  }

  @override
  void acceptGesture(int pointer) {}

  @override
  void rejectGesture(int pointer) => stopTrackingPointer(pointer);

  @override
  void didStopTrackingLastPointer(int pointer) {}

  @override
  String get debugDescription => 'reorder extra finger';
}

/// 触控长按 longPress 起拖，鼠标移动 startDistance 起拖。
class _LongPressDrag extends LongPressGestureRecognizer {
  _LongPressDrag() : super(duration: _d.longPress, postAcceptSlopTolerance: null) {
    onLongPressMoveUpdate = (details) {
      onMove?.call(details.offsetFromOrigin.dy - _sent);
      _sent = details.offsetFromOrigin.dy;
    };
  }

  ValueChanged<double>? onMove;
  double _sent = 0;

  @override
  void addAllowedPointer(PointerDownEvent event) {
    _sent = 0;
    super.addAllowedPointer(event);
  }
}

/// 竖排，最后画 [index] 那一项。
class _Raised extends MultiChildRenderObjectWidget {
  const _Raised({required this.index, required super.children});

  final int index;

  @override
  RenderObject createRenderObject(BuildContext context) => _RenderRaised(index);

  @override
  void updateRenderObject(BuildContext context, _RenderRaised renderObject) => renderObject.index = index;
}

class _RaisedData extends ContainerBoxParentData<RenderBox> {}

class _RenderRaised extends RenderBox with ContainerRenderObjectMixin<RenderBox, _RaisedData>, RenderBoxContainerDefaultsMixin<RenderBox, _RaisedData> {
  _RenderRaised(this._index);

  int _index;
  set index(int v) {
    if (v == _index) return;
    _index = v;
    markNeedsPaint();
  }

  @override
  void setupParentData(RenderBox child) {
    if (child.parentData is! _RaisedData) child.parentData = _RaisedData();
  }

  @override
  void performLayout() {
    var y = 0.0;
    for (var child = firstChild; child != null; child = childAfter(child)) {
      child.layout(BoxConstraints.tightFor(width: constraints.maxWidth), parentUsesSize: true);
      (child.parentData! as _RaisedData).offset = Offset(0, y);
      y += child.size.height;
    }
    size = constraints.constrain(Size(constraints.maxWidth, y));
  }

  @override
  void paint(PaintingContext context, Offset offset) {
    RenderBox? raised;
    var i = 0;
    for (var child = firstChild; child != null; child = childAfter(child), i++) {
      if (i == _index) {
        raised = child;
      } else {
        context.paintChild(child, offset + (child.parentData! as _RaisedData).offset);
      }
    }
    if (raised != null) context.paintChild(raised, offset + (raised.parentData! as _RaisedData).offset);
  }

  @override
  bool hitTestChildren(BoxHitTestResult result, {required Offset position}) => defaultHitTestChildren(result, position: position);
}
