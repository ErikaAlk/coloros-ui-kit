import 'package:flutter/widgets.dart';

import '../runtime.dart';
import '../material_surface.dart';
import '../native.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../touch_motion.dart';

/// COUIChipTab 材质关闭时的双层外观，选中层使用 (0, 0.2) 弹簧。
class CoChipTab extends StatefulWidget {
  const CoChipTab({super.key, required this.text, required this.selected, required this.onTap, this.enabled = true});
  final String text;
  final bool selected, enabled;
  final VoidCallback onTap;
  @override
  State<CoChipTab> createState() => _CoChipTabState();
}

class _CoChipTabState extends State<CoChipTab> with SingleTickerProviderStateMixin {
  late final _springs = CoSprings(this);
  late final _selected = _springs.add(widget.selected ? 1 : 0);
  @override
  void didUpdateWidget(CoChipTab oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.selected != widget.selected) _selected.animateTo(widget.selected ? 1 : 0, CoTokens.chipTab.selection);
  }
  @override
  void dispose() { _springs.dispose(); super.dispose(); }
  @override
  Widget build(BuildContext context) {
    final t = CoTokens.chipTab, c = CoTokens.color, dark = CoTheme.darkOf(context);
    return Semantics(button: true, selected: widget.selected, enabled: widget.enabled, child: CoTouchMotion(enabled: widget.enabled,
      child: GestureDetector(onTap: widget.enabled ? widget.onTap : null, behavior: HitTestBehavior.opaque,
        child: ValueListenableBuilder(valueListenable: CoNative.materialState, builder: (context, state, _) => AnimatedBuilder(animation: _springs, builder: (context, _) {
          final a = _selected.value.clamp(0.0, 1.0);
          final off = t.uncheckedOverlay.of(dark), on = t.checkedOverlay, stroke = t.stroke.of(dark);
          final base = Color.lerp(const Color(0x00000000), c.surfaceTop.of(dark), a)!;
          final bg = Color.alphaBlend(on.withValues(alpha: on.a * a), Color.alphaBlend(off.withValues(alpha: off.a * (1 - a)), base));
          return ConstrainedBox(constraints: BoxConstraints(minHeight: t.height, minWidth: CoTokens.chip.minWidth, maxWidth: CoTokens.chip.maxWidth),
            child: CoMaterialSurface(preset: CoMaterialPreset.chipTab, fallbackColor: bg, shape: coCapsuleShape, fraction: a,
              child: DecoratedBox(decoration: ShapeDecoration(shape: (coCapsuleShape as OutlinedBorder).copyWith(side: BorderSide(width: t.strokeWidth,
                color: state.viewMaterial && state.stroke && !state.materialOff ? const Color(0x00000000) : stroke.withValues(alpha: stroke.a * a)))),
                child: Padding(padding: EdgeInsets.symmetric(horizontal: CoTokens.chip.paddingH),
                  child: Center(widthFactor: 1, child: Text(widget.text, maxLines: 1, overflow: TextOverflow.ellipsis,
                    style: TextStyle(fontSize: t.textSize, fontWeight: FontWeight.w500, color: (widget.enabled ? c.label1 : c.label3).of(dark))))))));
        })))));
  }
}

/// 单选 Chip 标签栏。选中项变化时自动滚入可见区域。
class CoChipTabBar extends StatefulWidget {
  const CoChipTabBar({super.key, required this.tabs, required this.selectedIndex, required this.onSelected, this.enabled = true});
  final List<String> tabs;
  final int selectedIndex;
  final ValueChanged<int> onSelected;
  final bool enabled;
  @override
  State<CoChipTabBar> createState() => _CoChipTabBarState();
}

class _CoChipTabBarState extends State<CoChipTabBar> {
  List<GlobalKey> _keys = [];
  void _reveal() {
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!mounted || widget.selectedIndex < 0 || widget.selectedIndex >= _keys.length) return;
      final target = _keys[widget.selectedIndex].currentContext;
      if (target != null) Scrollable.ensureVisible(target, alignment: 0.5);
    });
  }
  @override
  void initState() { super.initState(); _reveal(); }
  @override
  void didUpdateWidget(CoChipTabBar oldWidget) { super.didUpdateWidget(oldWidget); _reveal(); }
  @override
  Widget build(BuildContext context) {
    if (widget.tabs.isEmpty || widget.selectedIndex < 0 || widget.selectedIndex >= widget.tabs.length) throw ArgumentError('标签和选中位置无效');
    if (_keys.length != widget.tabs.length) _keys = List.generate(widget.tabs.length, (_) => GlobalKey());
    return SingleChildScrollView(scrollDirection: Axis.horizontal, child: Row(mainAxisSize: MainAxisSize.min, children: [
      for (var i = 0; i < widget.tabs.length; i++) ...[
        if (i > 0) SizedBox(width: CoTokens.chipTab.gap),
        CoChipTab(key: _keys[i], text: widget.tabs[i], selected: i == widget.selectedIndex, enabled: widget.enabled, onTap: () => widget.onSelected(i)),
      ],
    ]));
  }
}
