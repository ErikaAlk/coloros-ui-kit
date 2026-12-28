import 'package:flutter/widgets.dart';

import '../material_surface.dart';
import '../runtime.dart';
import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import '../touch_motion.dart';

final _n = CoTokens.floatingNavBar;

/// 悬浮导航和上下留白的总高度，系统导航区单独计算。
double get coFloatingNavigationBarHeight => _n.barPaddingTop + _n.height + _n.toNavBar;

/// 用于滚动内容末尾的 padding。页面单独处理键盘，系统手势区随键盘收起恢复。
double coScrollBottomPadding(BuildContext context, {bool floatingNavigation = false, double? spacing}) {
  return MediaQuery.paddingOf(context).bottom +
      (spacing ?? CoTokens.list.listBottomPadding) +
      (floatingNavigation ? coFloatingNavigationBarHeight : 0.0);
}

double _itemWidth(double available, int count, double maxWidth, double dpr) {
  final raw = (available - _n.padding * 2 - _n.itemSpacing * (count - 1)) / count;
  return (raw.clamp(0.0, maxWidth) * dpr).floorToDouble() / dpr;
}

/// 导航项。图标由应用提供：selected 为 true 时画实心图形，否则线框（COUI 选中态换图形、不换品牌色）。
class CoNavItem {
  const CoNavItem({required this.label, required this.icon, this.enabled = true});

  final String label;
  final bool enabled;
  final Widget Function(bool selected, Color tint) icon;
}

/// 附属圆钮（相册样式，胶囊两侧）。COUI 不给它设无障碍描述，这里要求必填。
class CoAccessory {
  const CoAccessory({required this.semanticLabel, required this.onTap, required this.icon});

  final String semanticLabel;
  final VoidCallback onTap;
  final Widget Function(Color tint) icon;
}

/// ColorOS 17 底部悬浮导航栏（spec 03 §1–2）。放在页面底部（Stack 里 bottom 对齐），它自己处理导航条 inset。
class CoFloatingNavigationBar extends StatelessWidget {
  const CoFloatingNavigationBar({
    super.key,
    required this.items,
    required this.selectedIndex,
    required this.onSelect,
    this.startAccessory,
    this.endAccessory,
    this.dispatchWhenAlreadySelected = false,
  });

  final List<CoNavItem> items;
  final int selectedIndex;
  final ValueChanged<int> onSelect;
  final CoAccessory? startAccessory, endAccessory;
  final bool dispatchWhenAlreadySelected;

  @override
  Widget build(BuildContext context) {
    final bottom = MediaQuery.viewPaddingOf(context).bottom;
    // 胶囊与两侧圆钮互不重叠：共用一次背景快照
    return BackdropGroup(
      child: Padding(
        padding: EdgeInsets.fromLTRB(_n.barPaddingH, _n.barPaddingTop, _n.barPaddingH, bottom + _n.toNavBar),
        child: LayoutBuilder(
          builder: (context, c) {
            final room = (startAccessory != null ? _n.accessorySize + _n.accessoryGap : 0) + (endAccessory != null ? _n.accessorySize + _n.accessoryGap : 0);
            final n = items.length;
            final dpr = MediaQuery.devicePixelRatioOf(context);
            // item 宽 = min(70dp, (可用宽 − 两侧内边距 − 间距) / n)，截断到整 px
            final itemW = _itemWidth(c.maxWidth - room, n, _n.itemMaxWidth, dpr);
            final capsuleW = _n.padding * 2 + itemW * n + _n.itemSpacing * (n - 1);
            return SizedBox(
              height: _n.height,
              child: Stack(
                alignment: Alignment.center,
                children: [
                  if (startAccessory != null) Align(alignment: Alignment.centerLeft, child: _AccessoryButton(startAccessory!)),
                  if (endAccessory != null) Align(alignment: Alignment.centerRight, child: _AccessoryButton(endAccessory!)),
                  SizedBox(width: capsuleW, height: _n.height, child: _Capsule(this, itemW)),
                ],
              ),
            );
          },
        ),
      ),
    );
  }
}

/// 多选编辑操作。图标接收当前亮暗模式和可用状态对应的颜色。
class CoToolItem {
  const CoToolItem({required this.label, required this.icon, required this.onTap, this.enabled = true});
  final String label;
  final Widget Function(Color tint) icon;
  final VoidCallback onTap;
  final bool enabled;
}

/// 多选时替换底栏的编辑工具栏（spec 03 §4）。
class CoFloatingEditToolbar extends StatefulWidget {
  const CoFloatingEditToolbar({super.key, required this.items, required this.visible});
  final List<CoToolItem> items;
  final bool visible;
  @override
  State<CoFloatingEditToolbar> createState() => _EditToolbarState();
}

class _EditToolbarState extends State<CoFloatingEditToolbar> with SingleTickerProviderStateMixin {
  late final _springs = CoSprings(this);
  late final _shown = _springs.add(widget.visible ? 1 : 0);

  @override
  void didUpdateWidget(CoFloatingEditToolbar old) {
    super.didUpdateWidget(old);
    if (old.visible != widget.visible) _shown.animateTo(widget.visible ? 1 : 0, _n.editShow);
  }

  @override
  void dispose() {
    _springs.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final items = widget.items;
    if (items.isEmpty) return const SizedBox.shrink();
    final active = items.any((item) => item.enabled);
    final c = CoTokens.color;
    final bar = Padding(padding: EdgeInsets.fromLTRB(_n.barPaddingH, _n.barPaddingTop, _n.barPaddingH, MediaQuery.viewPaddingOf(context).bottom + _n.toNavBar),
      child: LayoutBuilder(builder: (context, bounds) {
        final w = _itemWidth(bounds.maxWidth, items.length, items.length == 1 ? _n.editSingleItemMaxWidth : _n.itemMaxWidth, MediaQuery.devicePixelRatioOf(context));
        return Align(heightFactor: 1, child: CoTouchMotion(enabled: active, child: CoMaterialSurface(
          preset: CoMaterialPreset.floatingBar, fallbackColor: c.bar.resolve(context), shape: coCapsuleShape,
          spotlight: active ? CoSpotlightSpec.opaqueMedium2 : null,
          child: SizedBox(height: _n.height, child: Padding(padding: EdgeInsets.symmetric(horizontal: _n.padding),
            child: Row(mainAxisSize: MainAxisSize.min, children: [
              for (final (i, item) in items.indexed) ...[
                if (i > 0) SizedBox(width: _n.itemSpacing),
                Semantics(button: true, enabled: item.enabled, child: GestureDetector(behavior: HitTestBehavior.opaque,
                  onTap: item.enabled ? item.onTap : null, child: SizedBox(width: w, height: _n.itemHeight, child: Column(children: [
                    SizedBox(height: _n.iconTop),
                    SizedBox.square(dimension: _n.iconSize, child: item.icon((item.enabled ? c.label1 : c.label3).resolve(context))),
                    SizedBox(height: _n.titleGap),
                    Text(item.label, maxLines: 1, overflow: TextOverflow.ellipsis, textScaler: TextScaler.noScaling,
                      style: TextStyle(fontSize: _n.titleSize, fontWeight: FontWeight.values[_n.titleWeight ~/ 100 - 1],
                        color: (item.enabled ? c.label1 : c.label3).resolve(context))),
                  ])))),
              ],
            ]))),
        )));
      }));
    return AnimatedBuilder(animation: _springs, child: bar, builder: (context, child) {
      if (!widget.visible && _shown.value == 0) return const SizedBox.shrink();
      return ExcludeSemantics(excluding: !widget.visible, child: IgnorePointer(ignoring: !widget.visible,
        child: FractionalTranslation(translation: Offset(0, 1 - _shown.value), child: child)));
    });
  }
}

class _Capsule extends StatefulWidget {
  const _Capsule(this.bar, this.itemW);

  final CoFloatingNavigationBar bar;
  final double itemW;

  @override
  State<_Capsule> createState() => _CapsuleState();
}

class _CapsuleState extends State<_Capsule> {
  int? _pressed; // 按住横向滑动时经过的项立即变为选中（只改视觉），抬手对最终项派发一次
  int? _down;
  bool _slidOff = false;

  int? _indexAt(double x) {
    final items = widget.bar.items;
    final i = ((x - _n.padding) / (widget.itemW + _n.itemSpacing)).floor().clamp(0, items.length - 1);
    return items[i].enabled ? i : null;
  }

  @override
  Widget build(BuildContext context) {
    final bar = widget.bar;
    final shown = _pressed ?? bar.selectedIndex;
    return CoTouchMotion(
      child: Listener(
        onPointerDown: (e) => setState(() {
          _down = _indexAt(e.localPosition.dx);
          _pressed = _down ?? _pressed;
          _slidOff = false;
        }),
        onPointerMove: (e) {
          final i = _indexAt(e.localPosition.dx);
          if (i != null && i != _pressed) setState(() => _pressed = i);
          if (i != null && i != _down) _slidOff = true;
        },
        onPointerUp: (_) {
          final t = _pressed;
          if (t != null && (t != bar.selectedIndex || (bar.dispatchWhenAlreadySelected && !_slidOff))) bar.onSelect(t);
          setState(() => _pressed = null);
        },
        onPointerCancel: (_) => setState(() => _pressed = null),
        child: CoMaterialSurface(
          preset: CoMaterialPreset.floatingBar,
          fallbackColor: CoTokens.color.bar.resolve(context),
          shape: coCapsuleShape,
          spotlight: CoSpotlightSpec.opaqueMedium2,
          child: Semantics(
            container: true,
            child: Padding(
              padding: EdgeInsets.symmetric(horizontal: _n.padding),
              child: Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  for (var i = 0; i < bar.items.length; i++) ...[
                    if (i > 0) SizedBox(width: _n.itemSpacing),
                    Semantics(
                      selected: i == bar.selectedIndex,
                      button: true,
                      onTap: i == bar.selectedIndex || !bar.items[i].enabled ? null : () => bar.onSelect(i),
                      child: _NavItem(bar.items[i], i == shown, widget.itemW),
                    ),
                  ],
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _NavItem extends StatelessWidget {
  const _NavItem(this.item, this.selected, this.width);

  final CoNavItem item;
  final bool selected;
  final double width;

  @override
  Widget build(BuildContext context) {
    final c = CoTokens.color;
    final dark = CoTheme.darkOf(context);
    final label = !item.enabled ? c.label3.of(dark) : (selected ? c.label1.of(dark) : c.label1Variant.of(dark));
    final tint = item.enabled ? c.label1.of(dark) : c.label3.of(dark);
    return SizedBox(
      width: width,
      height: _n.itemHeight,
      child: Column(
        children: [
          SizedBox(height: _n.iconTop),
          SizedBox.square(
            dimension: _n.iconSize,
            // 两态图形交叉淡入 200ms、淡出 100ms（spec 01 §6）
            child: TweenAnimationBuilder<double>(
              tween: Tween(end: selected ? 1 : 0),
              duration: selected ? _n.iconFadeIn : _n.iconFadeOut,
              builder: (context, a, _) => Stack(
                children: [
                  Opacity(opacity: 1 - a, child: item.icon(false, tint)),
                  Opacity(opacity: a, child: item.icon(true, tint)),
                ],
              ),
            ),
          ),
          SizedBox(height: _n.titleGap),
          Text(
            item.label,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            // COUI 标题固定 10dp，不随系统字号缩放（用户决定照原样）
            textScaler: TextScaler.noScaling,
            style: TextStyle(fontSize: _n.titleSize, fontWeight: FontWeight.w500, color: label, height: 1.2),
          ),
        ],
      ),
    );
  }
}

class _AccessoryButton extends StatelessWidget {
  const _AccessoryButton(this.a);

  final CoAccessory a;

  @override
  Widget build(BuildContext context) {
    final circle = coCapsuleShape;
    return Semantics(
      label: a.semanticLabel,
      button: true,
      child: CoTouchMotion(
        child: GestureDetector(
          onTap: a.onTap,
          child: SizedBox.square(
            dimension: _n.accessorySize,
            child: CoMaterialSurface(
              preset: CoMaterialPreset.accessory,
              fallbackColor: CoTokens.color.bar.resolve(context),
              shape: circle,
              spotlight: CoSpotlightSpec.opaqueMedium2,
              child: Center(child: a.icon(CoTokens.color.label1.resolve(context))),
            ),
          ),
        ),
      ),
    );
  }
}
