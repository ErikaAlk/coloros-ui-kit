import 'package:flutter/foundation.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter/scheduler.dart';
import 'package:flutter/widgets.dart';

import 'components/list.dart' show CoCardPosition;
import 'tokens.g.dart';

/// 卡片间距硬约束（全局 DESIGN §6.1「框和框不许贴在一起」）。
///
/// [CoCard]、[CoCardRow]、[CoListItem] 画出的每一张卡片都会登记自己的位置。布局停稳之后逐对检查同一路由里的卡片：
/// - 上下相邻的卡片间距至少 `list.cardGapMin`（12dp）。只有同一组里 head/middle 接 middle/tail 的行可以贴着（这是一张卡）；
///   两张 full、tail 接 head、full 接任意一张都必须留空。
/// - 左右并排的卡片间距至少 `list.cardGapSideMin`（8dp）。
/// - 卡片放进对话框、或没开 `grouped` 的面板里也算违规。
/// 重叠的卡片（转场中的两页、叠在页面上的浮层）不比较。
///
/// 只在 debug 构建里检查：违规的卡片画红框，并通过 [FlutterError.reportError] 报告（widget 测试里会直接让测试失败）。
class CoCardSpacing {
  CoCardSpacing._();

  /// 默认只在 debug 构建开启。
  static bool enabled = kDebugMode;

  /// 违规回调；默认 [FlutterError.reportError]。
  static void Function(String message) onViolation = _report;

  static void _report(String message) => FlutterError.reportError(FlutterErrorDetails(
        exception: FlutterError(message),
        library: 'coloros_ui_kit',
        context: ErrorDescription('检查卡片间距时'),
      ));

  static final _probes = <_RenderCardProbe>{};
  static bool _scheduled = false;
  static Map<_RenderCardProbe, Rect> _last = const {};

  static void _changed() {
    if (_scheduled) return;
    _scheduled = true;
    SchedulerBinding.instance.addPostFrameCallback(_frame);
    SchedulerBinding.instance.ensureVisualUpdate();
  }

  // 每帧末记下所有卡片的位置；和上一帧相同（布局停稳）才检查，否则再等一帧
  static void _frame(Duration _) {
    _scheduled = false;
    final now = <_RenderCardProbe, Rect>{};
    for (final p in _probes) {
      if (!p.attached || !p.hasSize) continue;
      final r = _visibleRect(p);
      if (r != null) now[p] = r;
    }
    final stable = now.length == _last.length && now.entries.every((e) => _last[e.key] == e.value);
    _last = now;
    if (!stable) {
      _changed();
      return;
    }
    final byScope = <Object?, Map<_RenderCardProbe, Rect>>{};
    for (final e in now.entries) {
      (byScope[e.key.scope] ??= {})[e.key] = e.value;
    }
    final flagged = <_RenderCardProbe>{};
    for (final scope in byScope.values) {
      final (bad, messages) = coCardSpacingViolations({for (final e in scope.entries) e.key: (e.key.position, e.value)});
      flagged.addAll(bad.cast<_RenderCardProbe>());
      messages.forEach(onViolation);
    }
    for (final p in _probes) {
      p.flagged = flagged.contains(p);
    }
  }
}

/// 卡片在屏幕上实际露出来的部分：逐级与祖先的绘制裁剪求交（展开分组收起、左滑删除时行被 ClipRect 一点点裁掉，
/// 布局尺寸不变；只看布局会把还在收起中的行当成贴在一起），在 Offstage 里的不算。
Rect? _visibleRect(RenderBox p) {
  var rect = MatrixUtils.transformRect(p.getTransformTo(null), Offset.zero & p.size);
  RenderObject child = p;
  var parent = p.parent;
  while (parent != null) {
    if (parent is RenderOffstage && parent.offstage) return null;
    final clip = parent.describeApproximatePaintClip(child);
    if (clip != null) {
      rect = rect.intersect(MatrixUtils.transformRect(parent.getTransformTo(null), clip));
      if (rect.width < 1 || rect.height < 1) return null;
    }
    child = parent;
    parent = parent.parent;
  }
  return rect;
}

/// 纯函数：给出每张卡片的位置和全局坐标（逻辑像素），返回违规的卡片和描述。测试直接调用。
(Set<Object>, List<String>) coCardSpacingViolations(Map<Object, (CoCardPosition, Rect)> cards) {
  final l = CoTokens.list;
  const slack = 0.5;
  final list = cards.entries.where((e) => e.value.$2.height >= 1 && e.value.$2.width >= 1).toList();
  final bad = <Object>{};
  final messages = <String>[];
  for (var i = 0; i < list.length; i++) {
    for (var j = i + 1; j < list.length; j++) {
      var a = list[i], b = list[j];
      if (a.value.$2.top > b.value.$2.top) (a, b) = (b, a);
      final ra = a.value.$2, rb = b.value.$2, pa = a.value.$1, pb = b.value.$1;
      final gapY = rb.top - ra.bottom;
      final gapX = [rb.left - ra.right, ra.left - rb.right].reduce((x, y) => x > y ? x : y);
      if (gapX < 0 && gapY < -slack) continue; // 重叠：不同层或转场中的两页
      String? msg;
      if (gapX < 0) {
        final sameCard = gapY.abs() <= slack &&
            (pa == CoCardPosition.head || pa == CoCardPosition.middle) &&
            (pb == CoCardPosition.middle || pb == CoCardPosition.tail);
        if (!sameCard && gapY < l.cardGapMin - slack) {
          msg = '卡片贴在一起（DESIGN §6.1）：${pa.name} 卡片下方 ${_fmt(gapY)}dp 处是 ${pb.name} 卡片，独立卡片之间至少留 ${l.cardGapMin.round()}dp；'
              '同一组的行用 CoCardGroup 或 head/middle/tail 拼成一张卡';
        }
      } else if (gapY < 0 && gapX < l.cardGapSideMin - slack) {
        msg = '卡片左右贴在一起（DESIGN §6.1）：并排卡片间距 ${_fmt(gapX)}dp，至少 ${l.cardGapSideMin.round()}dp';
      }
      if (msg != null) {
        bad..add(a.key)..add(b.key);
        messages.add(msg);
      }
    }
  }
  return (bad, messages);
}

String _fmt(double v) => v == v.roundToDouble() ? '${v.round()}' : v.toStringAsFixed(1);

/// 对话框、面板的内容区：里面再出现卡片就报违规。
class CoNoCardZone extends InheritedWidget {
  const CoNoCardZone({super.key, required this.name, required super.child});
  final String name;
  static String? of(BuildContext context) => context.dependOnInheritedWidgetOfExactType<CoNoCardZone>()?.name;
  @override
  bool updateShouldNotify(CoNoCardZone old) => old.name != name;
}

/// 卡片外观外面包一层：登记位置、违规时画红框。release 构建直接返回 child。
class CoCardProbe extends StatelessWidget {
  const CoCardProbe({super.key, required this.position, required this.child});
  final CoCardPosition position;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    if (!CoCardSpacing.enabled) return child;
    final zone = CoNoCardZone.of(context);
    return _CardProbe(position: position, scope: ModalRoute.of(context), zone: zone, child: child);
  }
}

class _CardProbe extends SingleChildRenderObjectWidget {
  const _CardProbe({required this.position, required this.scope, required this.zone, super.child});
  final CoCardPosition position;
  final Object? scope;
  final String? zone;

  @override
  _RenderCardProbe createRenderObject(BuildContext context) => _RenderCardProbe(position, scope, zone);

  @override
  void updateRenderObject(BuildContext context, _RenderCardProbe r) {
    r
      ..position = position
      ..scope = scope
      ..zone = zone;
  }
}

class _RenderCardProbe extends RenderProxyBox {
  _RenderCardProbe(this.position, this.scope, String? zone) : _zone = zone;
  CoCardPosition position;
  Object? scope;
  String? _zone;
  bool _flagged = false;

  set zone(String? v) {
    if (v == _zone) return;
    _zone = v;
    _reportZone();
    markNeedsPaint();
  }

  set flagged(bool v) {
    if (v == _flagged) return;
    _flagged = v;
    markNeedsPaint();
  }

  void _reportZone() {
    final z = _zone;
    if (z == null) return;
    CoCardSpacing.onViolation('卡片放进了$z（DESIGN §6.1、§8.1）：对话框、面板里用无卡片的行（CoChoiceItem、分段按钮、输入框），'
        '不要用 CoCard、CoListItem、CoCardGroup；面板确实要放卡片分组时 showCoBottomSheet 传 grouped: true');
  }

  @override
  void attach(PipelineOwner owner) {
    super.attach(owner);
    CoCardSpacing._probes.add(this);
    _reportZone();
    CoCardSpacing._changed();
  }

  @override
  void detach() {
    CoCardSpacing._probes.remove(this);
    CoCardSpacing._changed();
    super.detach();
  }

  @override
  void performLayout() {
    super.performLayout();
    CoCardSpacing._changed();
  }

  @override
  void paint(PaintingContext context, Offset offset) {
    super.paint(context, offset);
    if (_flagged || _zone != null) {
      context.canvas.drawRect((offset & size).deflate(1), Paint()
        ..color = const Color(0xFFFF2D2D)
        ..style = PaintingStyle.stroke
        ..strokeWidth = 2);
    }
  }
}
