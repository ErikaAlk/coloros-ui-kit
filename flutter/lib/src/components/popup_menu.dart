import 'dart:math' as math;

import 'package:flutter/physics.dart';
import 'package:flutter/widgets.dart';

import '../runtime.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../window_material.dart';
import 'floating.dart';

final _p = CoTokens.popupMenu;

class CoMenuItem {
  const CoMenuItem(this.text, {this.checked = false, this.enabled = true, this.onTap});

  final String text;
  final bool checked;
  final bool enabled;
  final VoidCallback? onTap;
}

/// ColorOS 17 弹出菜单（COUIPopupListWindow，spec 04 §3）。在 [anchor]（全局坐标）下方 8dp、右对齐弹出，放不下就翻到上方。
/// 选中项右侧打勾；点项先关闭再回调。
Future<void> showCoMenu(BuildContext context, {required Rect anchor, required List<CoMenuItem> items}) {
  return Navigator.of(context).push(_MenuRoute(anchor: anchor, items: items));
}

/// 包住锚点，点击时弹出菜单。
class CoMenuAnchor extends StatelessWidget {
  const CoMenuAnchor({super.key, required this.items, required this.child});

  final List<CoMenuItem> items;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      behavior: HitTestBehavior.opaque,
      onTap: () {
        final box = context.findRenderObject()! as RenderBox;
        showCoMenu(context, anchor: box.localToGlobal(Offset.zero) & box.size, items: items);
      },
      child: child,
    );
  }
}

/// 弹簧走完 [d] 时长的归一化曲线（从 0 到 1，可以过冲）。
class _SpringCurve extends Curve {
  const _SpringCurve(this.spring, this.d);

  final CoSpring spring;
  final Duration d;

  @override
  double transformInternal(double t) => SpringSimulation(spring.description, 0, 1, 0).x(t * d.inMicroseconds / 1e6);
}

class _MenuRoute extends PopupRoute<void> {
  _MenuRoute({required this.anchor, required this.items});

  final Rect anchor;
  final List<CoMenuItem> items;
  bool _below = true;

  @override
  Color? get barrierColor => null;

  @override
  bool get barrierDismissible => true;

  @override
  String? get barrierLabel => '关闭菜单';

  @override
  Duration get transitionDuration => const Duration(milliseconds: 500);

  @override
  Duration get reverseTransitionDuration => const Duration(milliseconds: 300);

  @override
  Widget buildPage(BuildContext context, Animation<double> animation, Animation<double> secondaryAnimation) {
    // 可用区扣掉系统栏、键盘与 COUI 边缘留白，折叠屏只用锚点所在的一半（spec 12 §2）
    final layout = _MenuLayout(anchor, coFloatingBoundsOf(context, anchor), (below) => _below = below);
    // 没有可用空间时（键盘盖住了锚点所在的分区）关闭菜单：透明遮罩和焦点不能留在看不见的菜单上
    if (layout.bounds.isEmpty || layout.room <= 0) {
      WidgetsBinding.instance.addPostFrameCallback((_) {
        if (isActive) navigator!.removeRoute(this);
      });
      return const SizedBox.shrink();
    }
    return CustomSingleChildLayout(delegate: layout, child: _MenuCard(items: items));
  }

  @override
  Widget buildTransitions(BuildContext context, Animation<double> animation, Animation<double> secondaryAnimation, Widget child) {
    // 进场：路径 (0.13, 0.29)、缩放 (0.2, 0.4)、透明度 (0, 0.27)；出场：(0, 0.26)、(0, 0.21)、(0, 0.23)
    // ponytail: COUI 的路径是从锚点出发的重力贝塞尔，这里近似成朝锚点方向的短位移
    Animation<double> spring(CoSpring enter, CoSpring exit) => CurvedAnimation(
          parent: animation,
          curve: _SpringCurve(enter, transitionDuration),
          reverseCurve: _SpringCurve(exit, reverseTransitionDuration).flipped,
        );
    final path = spring(_p.enterPath, _p.exitPath), scale = spring(_p.enterScale, _p.exitScale), alpha = spring(_p.enterAlpha, _p.exitAlpha);
    return AnimatedBuilder(
      animation: animation,
      builder: (context, child) => Opacity(
        opacity: alpha.value.clamp(0.0, 1.0),
        child: Transform.translate(
          offset: Offset(0, (1 - path.value) * _p.anchorGap * (_below ? -1 : 1)),
          child: Transform.scale(scale: math.max(scale.value, 0), alignment: _below ? Alignment.topRight : Alignment.bottomRight, child: child),
        ),
      ),
      child: child,
    );
  }
}

class _MenuLayout extends SingleChildLayoutDelegate {
  _MenuLayout(this.anchor, this.bounds, this.onSide);

  final Rect anchor;
  final Rect bounds;
  final ValueChanged<bool> onSide;

  /// 上下两侧较大的那一侧能放多高：放不下时翻到这一侧并在菜单里滚动，不越出可用区。
  double get room => math.max(anchor.top - _p.anchorGap - bounds.top, bounds.bottom - anchor.bottom - _p.anchorGap).clamp(0.0, bounds.height);

  @override
  BoxConstraints getConstraintsForChild(BoxConstraints constraints) => BoxConstraints(maxWidth: bounds.width, maxHeight: math.min(constraints.maxHeight, room));

  @override
  Offset getPositionForChild(Size size, Size child) {
    final placed = coFloatingPlacement(anchor: anchor, content: child, bounds: bounds, align: CoFloatingAlign.end, gap: _p.anchorGap);
    onSide(placed.side == CoFloatingSide.bottom);
    return placed.offset;
  }

  @override
  bool shouldRelayout(_MenuLayout old) => old.anchor != anchor || old.bounds != bounds;
}

class _MenuCard extends StatelessWidget {
  const _MenuCard({required this.items});

  final List<CoMenuItem> items;

  @override
  Widget build(BuildContext context) {
    return ConstrainedBox(
      constraints: BoxConstraints(minWidth: _p.minWidth, maxWidth: _p.maxWidth),
      child: IntrinsicWidth(
        child: CoWindowSurface(
          kind: CoWindowKind.popup,
          radius: _p.cornerRadius,
          weight: _p.cornerWeight,
          // 上下都放不下时限高，超出部分在菜单里滚动
          child: SingleChildScrollView(
            padding: EdgeInsets.symmetric(vertical: _p.listPaddingV),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [for (final item in items) _MenuRow(item)],
            ),
          ),
        ),
      ),
    );
  }
}

class _MenuRow extends StatelessWidget {
  const _MenuRow(this.item);

  final CoMenuItem item;

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final color = (item.enabled ? c.label1 : c.label3).resolve(context);
    return Semantics(
      button: true,
      selected: item.checked,
      enabled: item.enabled,
      child: GestureDetector(
        behavior: HitTestBehavior.opaque,
        onTap: item.enabled
            ? () {
                Navigator.of(context).pop();
                item.onTap?.call();
              }
            : null,
        child: ConstrainedBox(
          constraints: BoxConstraints(minHeight: _p.itemMinHeight),
          child: Padding(
            padding: EdgeInsets.symmetric(horizontal: _p.itemPaddingH, vertical: _p.itemPaddingV),
            child: Row(children: [
              Expanded(child: Text(item.text, maxLines: 1, overflow: TextOverflow.ellipsis, style: TextStyle(fontSize: _p.textSize, color: color))),
              if (item.checked) ...[
                const SizedBox(width: 8),
                CustomPaint(size: Size.square(_p.iconSize), painter: _CheckPainter(color)),
              ],
            ]),
          ),
        ),
      ),
    );
  }
}

/// 勾号：24 视口、线宽 1.6、圆头（与 Compose 版相同）。
class _CheckPainter extends CustomPainter {
  _CheckPainter(this.color);

  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final u = size.shortestSide / 24;
    final paint = Paint()
      ..color = color
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1.6 * u
      ..strokeCap = StrokeCap.round
      ..strokeJoin = StrokeJoin.round;
    canvas.drawPath(
      Path()
        ..moveTo(5 * u, 12.5 * u)
        ..lineTo(10 * u, 17.5 * u)
        ..lineTo(19.5 * u, 7 * u),
      paint,
    );
  }

  @override
  bool shouldRepaint(_CheckPainter o) => o.color != color;
}
