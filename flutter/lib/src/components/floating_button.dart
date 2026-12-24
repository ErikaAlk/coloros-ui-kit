import 'dart:async';

import 'package:flutter/physics.dart';
import 'package:flutter/widgets.dart';

import '../material_surface.dart';
import '../native.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../touch_motion.dart';

final _f = CoTokens.fab;
const _easeA = Cubic(0.25, 0.1, 0.25, 1);
const _easeM = Cubic(0.3, 0, 0.1, 1);

/// 悬浮按钮的子项：标签 + 56dp 圆钮，整行可点。
class CoFabItem {
  const CoFabItem({required this.label, required this.icon, required this.onTap});

  final String label;
  final Widget Function(Color tint) icon;
  final VoidCallback onTap;
}

/// 悬浮按钮（COUIFloatingButton，spec 05 §11）。56dp 主题色圆钮：材质开启时 TYPE_FRAMEWORK_FAB 模糊 + 描边，关闭时实色；都带 12dp 阴影。按下振动 302。
/// 有 [items] 时由调用方在 [onPressed] 里切换 [expanded]：主图标转 45°（300ms），子项从主按钮处向上弹出（位移弹簧 (0.2, 0.28)、
/// scale 0.6→1、alpha 300ms，最上面的先出，错开 50ms），收起时靠近主按钮的先收。[visible] 切换时 alpha 与 scale 1↔0.6（350ms）。
/// 由调用方摆在页面右下角；子项向上展开。
class CoFloatingButton extends StatelessWidget {
  const CoFloatingButton({
    super.key,
    required this.onPressed,
    this.items = const [],
    this.expanded = false,
    this.enabled = true,
    this.visible = true,
    this.semanticLabel = '添加',
    this.icon,
  });

  final VoidCallback onPressed;
  final List<CoFabItem> items;
  final bool expanded, enabled, visible;
  final String semanticLabel;

  /// 主图标，默认加号。
  final Widget Function(Color tint)? icon;

  @override
  Widget build(BuildContext context) {
    final tint = enabled ? CoThemeColor.of(context).onPrimary.resolve(context) : CoTokens.button.onPrimaryDisabled.resolve(context);
    // 主按钮、子项、标签共用一次背景快照（展开途中子项压在主按钮上时透明度接近 0，看不出差别）
    return BackdropGroup(
      child: AnimatedOpacity(
        opacity: visible ? 1 : 0,
        duration: _f.showDuration,
        curve: _easeM,
        child: AnimatedScale(
          scale: visible ? 1 : 0.6,
          duration: _f.showDuration,
          curve: _easeM,
          alignment: Alignment.bottomCenter,
          child: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.end, children: [
            for (var i = items.length - 1; i >= 0; i--) _FabItemRow(key: ValueKey(i), item: items[i], index: i, count: items.length, expanded: expanded),
            Semantics(
              button: true,
              enabled: enabled,
              label: semanticLabel,
              child: CoTouchMotion(
                enabled: enabled,
                child: GestureDetector(
                  onTap: enabled && visible
                      ? () {
                          CoNative.haptic(302);
                          onPressed();
                        }
                      : null,
                  child: _FabSurface(
                    label: false,
                    enabled: enabled,
                    child: SizedBox.square(
                      dimension: _f.size,
                      child: Center(
                        child: AnimatedRotation(
                          turns: expanded ? _f.rotation / 360 : 0,
                          duration: _f.rotateDuration,
                          curve: _easeA,
                          child: icon?.call(tint) ?? CustomPaint(size: Size.square(_f.iconSize), painter: _PlusPainter(tint)),
                        ),
                      ),
                    ),
                  ),
                ),
              ),
            ),
          ]),
        ),
      ),
    );
  }
}

class _FabItemRow extends StatefulWidget {
  const _FabItemRow({super.key, required this.item, required this.index, required this.count, required this.expanded});

  final CoFabItem item;
  final int index, count;
  final bool expanded;

  @override
  State<_FabItemRow> createState() => _FabItemRowState();
}

class _FabItemRowState extends State<_FabItemRow> with TickerProviderStateMixin {
  // move：1 = 叠在主按钮处，0 = 到位；appear：alpha 与 scale 的进度
  late final _move = AnimationController.unbounded(vsync: this, value: widget.expanded ? 0 : 1);
  late final _appear = AnimationController(vsync: this, duration: _f.itemDuration, value: widget.expanded ? 1 : 0);
  Timer? _stagger;

  @override
  void didUpdateWidget(_FabItemRow old) {
    super.didUpdateWidget(old);
    if (old.expanded == widget.expanded) return;
    _stagger?.cancel();
    final expand = widget.expanded;
    // 展开时最上面的先出，收起时靠近主按钮的先收
    final order = expand ? widget.count - 1 - widget.index : widget.index;
    _stagger = Timer(_f.itemStagger * order, () {
      if (!mounted) return;
      if (expand) {
        _move.animateWith(SpringSimulation(_f.itemSpring.description, _move.value, 0, 0));
        _appear.animateTo(1, curve: _easeA);
      } else {
        _move.animateTo(1, duration: _f.itemDuration, curve: _easeM);
        _appear.animateTo(0, curve: _easeM);
      }
    });
    setState(() {});
  }

  @override
  void dispose() {
    _stagger?.cancel();
    _move.dispose();
    _appear.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return AnimatedBuilder(
      animation: Listenable.merge([_move, _appear]),
      builder: (context, _) {
        if (!widget.expanded && _appear.value == 0) return const SizedBox.shrink();
        // 起点在主按钮处：离主按钮 (56 + 32) + (56 + 16) × index dp
        final start = _f.size + _f.itemFirstGap + (_f.size + _f.itemGap) * widget.index;
        final a = _appear.value, scale = _f.itemScaleFrom + (1 - _f.itemScaleFrom) * a;
        Widget pop(Widget child, Alignment origin) =>
            Opacity(opacity: a.clamp(0.0, 1.0), child: Transform.scale(scale: scale, alignment: origin, child: child));
        return Padding(
          padding: EdgeInsets.only(bottom: widget.index == 0 ? _f.itemFirstGap : _f.itemGap),
          child: Transform.translate(
            offset: Offset(0, _move.value * start),
            child: Semantics(
              button: true,
              label: widget.item.label,
              excludeSemantics: true,
              child: GestureDetector(
                behavior: HitTestBehavior.opaque,
                onTap: widget.expanded ? widget.item.onTap : null,
                child: Row(mainAxisSize: MainAxisSize.min, children: [
                  pop(
                    _FabSurface(
                      label: true,
                      enabled: true,
                      child: ConstrainedBox(
                        constraints: BoxConstraints(maxWidth: _f.labelMaxWidth),
                        child: Padding(
                          padding: EdgeInsets.symmetric(horizontal: _f.labelPaddingH, vertical: _f.labelPaddingV),
                          child: Text(widget.item.label, maxLines: 2, overflow: TextOverflow.ellipsis, style: TextStyle(fontSize: _f.labelTextSize, color: CoThemeColor.of(context).onPrimary.resolve(context))),
                        ),
                      ),
                    ),
                    Alignment.centerRight,
                  ),
                  SizedBox(width: _f.labelGap),
                  pop(
                    _FabSurface(
                      label: false,
                      enabled: true,
                      child: SizedBox.square(dimension: _f.size, child: Center(child: widget.item.icon(CoThemeColor.of(context).onPrimary.resolve(context)))),
                    ),
                    Alignment.center,
                  ),
                ]),
              ),
            ),
          ),
        );
      },
    );
  }
}

/// FAB 材质底：主按钮、子项圆钮与标签共用（标签描边换主按钮那套）。
class _FabSurface extends StatelessWidget {
  const _FabSurface({required this.label, required this.enabled, required this.child});

  final bool label, enabled;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    return CoMaterialSurface(
      preset: label ? CoMaterialPreset.fabLabel : CoMaterialPreset.fab,
      fallbackColor: enabled ? CoThemeColor.of(context).primary.of(dark) : _f.disabledBg.of(dark),
      shape: coCapsuleShape,
      enabled: enabled,
      child: child,
    );
  }
}

/// 默认图标：加号，24dp、线宽 2dp、圆头（自绘）。
class _PlusPainter extends CustomPainter {
  _PlusPainter(this.color);

  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final w = _f.iconStroke, c = size.center(Offset.zero), r = size.shortestSide / 2 - w;
    final p = Paint()
      ..color = color
      ..strokeWidth = w
      ..strokeCap = StrokeCap.round;
    canvas.drawLine(c - Offset(r, 0), c + Offset(r, 0), p);
    canvas.drawLine(c - Offset(0, r), c + Offset(0, r), p);
  }

  @override
  bool shouldRepaint(_PlusPainter o) => o.color != color;
}
