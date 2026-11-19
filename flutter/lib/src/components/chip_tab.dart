import 'package:flutter/widgets.dart';

import '../runtime.dart';
import '../material_surface.dart';
import '../native.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../touch_motion.dart';

/// COUIChipTab，选中层使用 (0, 0.2) 弹簧。图标由应用提供，计数与红点位于文字之后。
class CoChipTab extends StatefulWidget {
  const CoChipTab({super.key, required this.text, required this.selected, required this.onTap, this.enabled = true,
    this.icon, this.count, this.showRedDot = false, this.iconOnly = false});
  final String text;
  final bool selected, enabled;
  final VoidCallback onTap;
  final Widget? icon;
  final String? count;
  final bool showRedDot, iconOnly;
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
    if (widget.iconOnly && widget.icon == null) throw ArgumentError('图标标签必须提供图标');
    final label = [widget.text, if (!widget.iconOnly && widget.count != null) widget.count!, if (!widget.iconOnly && widget.showRedDot) '有新通知'].join('，');
    final spot = t.spotlight;
    return Semantics(button: true, selected: widget.selected, enabled: widget.enabled, label: label, child: CoTouchMotion(enabled: widget.enabled,
      child: GestureDetector(onTap: widget.enabled ? widget.onTap : null, behavior: HitTestBehavior.opaque,
        child: ValueListenableBuilder(valueListenable: CoNative.materialState, builder: (context, state, _) => AnimatedBuilder(animation: _springs, builder: (context, _) {
          final a = _selected.value.clamp(0.0, 1.0);
          final off = t.uncheckedOverlay.of(dark), on = t.checkedOverlay, stroke = t.stroke.of(dark);
          final base = Color.lerp(const Color(0x00000000), c.surfaceTop.of(dark), a)!;
          final bg = Color.alphaBlend(on.withValues(alpha: on.a * a), Color.alphaBlend(off.withValues(alpha: off.a * (1 - a)), base));
          final fg = (widget.enabled ? c.label1 : c.label3).of(dark);
          return Align(widthFactor: 1, heightFactor: 1, child: ConstrainedBox(constraints: BoxConstraints(minHeight: t.height, minWidth: widget.iconOnly ? t.height : CoTokens.chip.minWidth,
            maxWidth: widget.iconOnly ? t.height : CoTokens.chip.maxWidth),
            child: CoMaterialSurface(preset: CoMaterialPreset.chipTab, fallbackColor: bg, shape: coCapsuleShape, fraction: a,
              spotlight: widget.enabled ? CoSpotlightSpec(spot.blend, spot.intensity, spot.radiusStart, spot.radiusEnd, spot.lightHeight, spot.ambient, spot.diffuse) : null,
              child: DecoratedBox(decoration: ShapeDecoration(shape: (coCapsuleShape as OutlinedBorder).copyWith(side: BorderSide(width: t.strokeWidth,
                color: state.viewMaterial && state.stroke && !state.materialOff ? const Color(0x00000000) : stroke.withValues(alpha: stroke.a * a)))),
                child: Padding(padding: EdgeInsetsDirectional.only(start: widget.iconOnly ? t.dotEndPadding : CoTokens.chip.paddingH,
                  end: widget.showRedDot || widget.iconOnly ? t.dotEndPadding : CoTokens.chip.paddingH),
                  child: ExcludeSemantics(child: Row(mainAxisSize: MainAxisSize.min, children: [
                    if (widget.icon != null) ...[IconTheme(data: IconThemeData(size: t.iconSize, color: fg), child: SizedBox(width: t.iconSize, height: t.iconSize, child: widget.icon)),
                      if (!widget.iconOnly) SizedBox(width: t.iconGap)],
                    if (!widget.iconOnly) ...[
                      Flexible(child: Text(widget.text, maxLines: 1, overflow: TextOverflow.ellipsis, style: TextStyle(fontSize: t.textSize, fontWeight: FontWeight.w500, color: fg))),
                      if (widget.count != null) ...[SizedBox(width: t.countGap), Flexible(child: Text(widget.count!, maxLines: 1, overflow: TextOverflow.ellipsis,
                        style: TextStyle(fontSize: t.countSize, color: c.label2.of(dark))))],
                      if (widget.showRedDot) ...[SizedBox(width: t.dotGap), SizedBox(width: CoTokens.redDot.dot, height: t.height,
                        child: Align(alignment: Alignment.topCenter, child: Padding(padding: EdgeInsets.only(top: t.dotTop),
                          child: Container(width: CoTokens.redDot.dot, height: CoTokens.redDot.dot, decoration: ShapeDecoration(color: CoTokens.redDot.bg.of(dark), shape: coCapsuleShape)))))],
                    ],
                  ])))))));
        })))));
  }
}

/// 单选 Chip 标签栏。选中项变化时自动滚入可见区域。
class CoChipTabBar extends StatefulWidget {
  const CoChipTabBar({super.key, required this.tabs, required this.selectedIndex, required this.onSelected, this.enabled = true,
    this.icons, this.counts, this.redDots = const {}, this.padding});
  final List<String> tabs;
  /// 滚动内容的内边距，默认左右 16dp（与卡片外边距对齐，首尾标签不贴屏边）。
  final EdgeInsetsGeometry? padding;
  final int selectedIndex;
  final ValueChanged<int> onSelected;
  final bool enabled;
  final List<Widget?>? icons;
  final List<String?>? counts;
  final Set<int> redDots;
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
    if (widget.icons != null && widget.icons!.length != widget.tabs.length || widget.counts != null && widget.counts!.length != widget.tabs.length ||
        widget.redDots.any((index) => index < 0 || index >= widget.tabs.length)) { throw ArgumentError('标签附件数量或位置无效'); }
    if (_keys.length != widget.tabs.length) _keys = List.generate(widget.tabs.length, (_) => GlobalKey());
    // 不裁剪：选中标签的阴影和焦散会伸出标签栏
    return SingleChildScrollView(scrollDirection: Axis.horizontal, clipBehavior: Clip.none,
      padding: widget.padding ?? EdgeInsets.symmetric(horizontal: CoTokens.list.cardMarginH), child: Row(mainAxisSize: MainAxisSize.min, children: [
      for (var i = 0; i < widget.tabs.length; i++) ...[
        if (i > 0) SizedBox(width: CoTokens.chipTab.gap),
        CoChipTab(key: _keys[i], text: widget.tabs[i], selected: i == widget.selectedIndex, enabled: widget.enabled, onTap: () => widget.onSelected(i),
          icon: widget.icons?[i], count: widget.counts?[i], showRedDot: widget.redDots.contains(i)),
      ],
    ]));
  }
}
