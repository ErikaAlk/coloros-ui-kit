import 'package:flutter/physics.dart';
import 'package:flutter/widgets.dart';

import '../material_surface.dart';
import '../runtime.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../touch_motion.dart';

final _f = CoTokens.floatingToolbar;

/// 浮动工具栏的一项：给 [icon] 是图标项（44×40dp，[label] 作读屏描述），不给就是文字项（16sp medium，宽 52–200dp）。
class CoToolbarAction {
  const CoToolbarAction({required this.label, required this.onTap, this.enabled = true, this.icon});

  final String label;
  final VoidCallback onTap;
  final bool enabled;
  final Widget Function(Color tint)? icon;
}

enum CoToolbarArrangement { spread, packed }

/// 浮动工具栏（COUIBottomFloatingToolbar，spec 03 §3）：非导航的底部操作栏，比如阅读器的上一章 / 目录 / 下一章。
/// [groups] 每组是一颗材质胶囊（最多 3 组，每组最多 7 项），胶囊高 44dp，项间距 4dp；组之间至少 16dp，[arrangement] 为 spread 时两端对齐。
/// 材质、跟手、光斑与悬浮底栏相同；[visible] 切换时缩放出现 (0.4, 0.5)、消失 (0, 0.25)。放在 Stack 底部，自己处理导航条 inset。
class CoFloatingToolbar extends StatefulWidget {
  const CoFloatingToolbar({super.key, required this.groups, this.visible = true, this.arrangement = CoToolbarArrangement.spread});

  final List<List<CoToolbarAction>> groups;
  final bool visible;
  final CoToolbarArrangement arrangement;

  @override
  State<CoFloatingToolbar> createState() => _CoFloatingToolbarState();
}

class _CoFloatingToolbarState extends State<CoFloatingToolbar> with SingleTickerProviderStateMixin {
  late final _shown = AnimationController.unbounded(vsync: this, value: widget.visible ? 1 : 0);

  @override
  void didUpdateWidget(CoFloatingToolbar old) {
    super.didUpdateWidget(old);
    if (old.visible == widget.visible) return;
    final to = widget.visible ? 1.0 : 0.0;
    if (CoMotion.reduced) {
      _shown.value = to;
    } else {
      _shown.animateWith(SpringSimulation((widget.visible ? _f.show : _f.hide).description, _shown.value, to, _shown.velocity));
    }
  }

  @override
  void dispose() {
    _shown.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final groups = widget.groups.take(3).toList();
    final bottom = MediaQuery.viewPaddingOf(context).bottom;
    return AnimatedBuilder(
      animation: _shown,
      builder: (context, child) {
        final s = _shown.value;
        if (s <= 0.001 && !widget.visible) return const SizedBox.shrink();
        return IgnorePointer(ignoring: !widget.visible, child: Transform.scale(scale: s, child: Opacity(opacity: s.clamp(0.0, 1.0), child: child)));
      },
      child: BackdropGroup(
        child: Padding(
          padding: EdgeInsets.fromLTRB(_f.marginH, 0, _f.marginH, bottom),
          child: ConstrainedBox(
            constraints: BoxConstraints(minHeight: _f.minHeight),
            child: Row(
              mainAxisAlignment: widget.arrangement == CoToolbarArrangement.spread && groups.length > 1 ? MainAxisAlignment.spaceBetween : MainAxisAlignment.center,
              children: [
                for (var g = 0; g < groups.length; g++) ...[
                  if (g > 0 && widget.arrangement == CoToolbarArrangement.packed) SizedBox(width: _f.groupGap),
                  _Group(groups[g].take(7).toList()),
                ],
              ],
            ),
          ),
        ),
      ),
    );
  }
}

class _Group extends StatelessWidget {
  const _Group(this.items);

  final List<CoToolbarAction> items;

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    final c = CoTokens.color;
    final any = items.any((a) => a.enabled);
    return CoTouchMotion(
      enabled: any,
      child: SizedBox(
        height: _f.height,
        child: CoMaterialSurface(
          preset: CoMaterialPreset.floatingBar,
          fallbackColor: c.bar.of(dark),
          shape: coCapsuleShape,
          spotlight: any ? CoSpotlightSpec.opaqueMedium2 : null,
          child: Padding(
            padding: EdgeInsets.symmetric(horizontal: (_f.height - _f.itemHeight) / 2),
            child: Row(mainAxisSize: MainAxisSize.min, children: [
              for (var i = 0; i < items.length; i++) ...[
                if (i > 0) SizedBox(width: _f.itemGap),
                _Item(items[i]),
              ],
            ]),
          ),
        ),
      ),
    );
  }
}

class _Item extends StatelessWidget {
  const _Item(this.a);

  final CoToolbarAction a;

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final tint = (a.enabled ? c.label1 : c.label3).resolve(context);
    final icon = a.icon;
    final child = icon != null
        ? ConstrainedBox(constraints: BoxConstraints(minWidth: _f.itemMinWidth), child: Center(child: SizedBox.square(dimension: _f.iconSize, child: icon(tint))))
        : ConstrainedBox(
            constraints: BoxConstraints(minWidth: _f.textMinWidth, maxWidth: _f.textMaxWidth),
            child: Center(
              widthFactor: 1,
              child: Padding(
                padding: EdgeInsets.symmetric(horizontal: _f.textPaddingH),
                child: Text(a.label, maxLines: 1, overflow: TextOverflow.ellipsis, style: _f.text.toTextStyle(color: tint)),
              ),
            ),
          );
    return Semantics(
      button: true,
      enabled: a.enabled,
      label: icon != null ? a.label : null,
      child: GestureDetector(behavior: HitTestBehavior.opaque, onTap: a.enabled ? a.onTap : null, child: SizedBox(height: _f.itemHeight, child: child)),
    );
  }
}
