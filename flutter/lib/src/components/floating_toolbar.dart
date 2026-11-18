import 'package:flutter/physics.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter/widgets.dart';

import '../material_surface.dart';
import '../runtime.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../touch_motion.dart';

final _f = CoTokens.floatingToolbar;

/// 浮动工具栏的一项：给 [icon] 是图标项（44×40dp，[label] 作读屏描述），不给就是文字项（16sp medium，宽 52–200dp）。
/// [key] 标识增删动画中的同一项，组内唯一，默认取 [label]；标签会变化时传入稳定标识。
class CoToolbarAction {
  const CoToolbarAction({required this.label, required this.onTap, this.enabled = true, this.icon, Object? key}) : key = key ?? label;

  final String label;
  final VoidCallback onTap;
  final bool enabled;
  final Widget Function(Color tint)? icon;
  final Object key;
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

class _Group extends StatefulWidget {
  const _Group(this.items);

  final List<CoToolbarAction> items;

  @override
  State<_Group> createState() => _GroupState();
}

class _GroupState extends State<_Group> with TickerProviderStateMixin {
  late final _progress = AnimationController.unbounded(vsync: this, value: 1);
  late final _gap = AnimationController.unbounded(vsync: this, value: 0);
  late List<CoToolbarAction> _entries = widget.items;
  late Map<Object, double> _starts = {for (final a in widget.items) a.key: 1};
  late Set<Object> _targets = widget.items.map((a) => a.key).toSet();
  late double _insetFrom = widget.items.length <= 1 ? 0 : 1;
  late double _insetTo = _insetFrom;
  double _direction = 1;
  int _generation = 0;

  double _fraction(Object key) {
    final from = _starts[key] ?? 0;
    return (from + ((_targets.contains(key) ? 1 : 0) - from) * _progress.value).clamp(0.0, double.infinity);
  }

  @override
  void didUpdateWidget(_Group oldWidget) {
    super.didUpdateWidget(oldWidget);
    final keys = widget.items.map((a) => a.key).toList();
    assert(keys.toSet().length == keys.length, '工具栏项的 key 必须唯一');
    if (!listEquals(oldWidget.items.map((a) => a.key).toList(), keys)) _transition();
  }

  Future<void> _transition() async {
    final generation = ++_generation;
    final items = widget.items;
    final keys = items.map((a) => a.key).toSet();
    final previous = {for (final a in _entries) a.key: _fraction(a.key)};
    _insetFrom += (_insetTo - _insetFrom) * _progress.value.clamp(0.0, 1.0);
    _insetTo = items.length <= 1 ? 0 : 1;
    _direction = items.length < _targets.length ? 1 : -1;
    final merged = [...items];
    for (var index = 0; index < _entries.length; index++) {
      final old = _entries[index];
      if (!keys.contains(old.key)) merged.insert(index.clamp(0, merged.length), old);
    }
    _entries = merged;
    _starts = {for (final a in merged) a.key: previous[a.key] ?? 0};
    _targets = keys;
    _progress.stop();
    _progress.value = 0;
    if (CoMotion.reduced) {
      _gap.value = 0;
      _progress.value = 1;
    } else {
      await _gap.animateTo(_f.itemGapExtra, duration: _f.itemPendingDuration, curve: Curves.linear);
      if (!mounted || generation != _generation) return;
      _gap.animateTo(0, duration: _f.itemPendingDuration, curve: Curves.linear);
      await _progress.animateWith(SpringSimulation(_f.itemTransition.description, 0, 1, 0));
    }
    if (mounted && generation == _generation) setState(() => _entries = items);
  }

  @override
  void dispose() {
    _progress.dispose();
    _gap.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    final c = CoTokens.color;
    final any = widget.items.any((a) => a.enabled);
    return AnimatedBuilder(animation: Listenable.merge([_progress, _gap]), builder: (context, _) => CoTouchMotion(
      enabled: any && !_progress.isAnimating && !_gap.isAnimating,
      child: SizedBox(
        height: _f.height,
        child: CoMaterialSurface(
          preset: CoMaterialPreset.floatingBar,
          fallbackColor: c.bar.of(dark),
          shape: coCapsuleShape,
          spotlight: any ? CoSpotlightSpec.opaqueMedium2 : null,
          child: Padding(
            padding: EdgeInsets.symmetric(horizontal: _f.backgroundInset * (_insetFrom + (_insetTo - _insetFrom) * _progress.value.clamp(0.0, 1.0))),
            child: Row(mainAxisSize: MainAxisSize.min, children: [
              for (var i = 0; i < _entries.length; i++) ...[
                SizedBox(width: _f.itemGap * (1 + _direction * _gap.value) * _fraction(_entries[i].key).clamp(0.0, 1.0)
                  * _entries.take(i).fold<double>(0, (sum, a) => sum + _fraction(a.key)).clamp(0.0, 1.0)),
                _animatedItem(_entries[i]),
              ],
            ]),
          ),
        ),
      ),
    ));
  }

  Widget _animatedItem(CoToolbarAction previous) {
    final current = widget.items.where((a) => a.key == previous.key).firstOrNull;
    final amount = _fraction(previous.key);
    return IgnorePointer(ignoring: current == null || amount <= 0,
      child: ExcludeSemantics(excluding: current == null || amount <= 0,
        child: Align(widthFactor: amount, heightFactor: 1, child: Transform.scale(scale: amount,
          child: Opacity(opacity: amount.clamp(0.0, 1.0), child: _Item(current ?? previous))))));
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
