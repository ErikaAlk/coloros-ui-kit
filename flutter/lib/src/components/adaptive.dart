import 'package:flutter/widgets.dart';

import '../theme.dart';
import '../tokens.g.dart';
import 'floating_navigation_bar.dart' show CoNavItem;

final _a = CoTokens.adaptive;

/// 窗口宽 ≥ 600dp（COUI 的中 / 大屏，列表-详情开始双栏的宽度）。
bool coIsExpanded(double width) => width >= _a.breakpoint;

/// 双栏时主栏宽：clamp(0.4 × 总宽, 280dp, 412dp)（COUIListDetailView）。
double coListPaneWidth(double total) => (total * _a.listRatio).clamp(_a.listMin, _a.listMax);

/// 列表-详情（COUIListDetailView，spec 06 §1.4）：宽 ≥ 600dp 时双栏，主栏 clamp(0.4 × 总宽, 280, 412dp)，中间 0.33dp 分割线，
/// 详情栏填满剩余，没选中时显示 [placeholder]；紧凑窗口退化为单栏：[showDetail] 为 true 时只显示详情，否则只显示列表。
/// 单栏时详情页的进出转场与返回由应用的导航负责（CoPageRoute）。builder 收到 expanded：双栏时详情页一般不显示返回键。
class CoListDetail extends StatelessWidget {
  const CoListDetail({super.key, required this.showDetail, required this.list, required this.detail, this.placeholder});

  final bool showDetail;
  final Widget Function(BuildContext context, bool expanded) list, detail;
  final Widget? placeholder;

  @override
  Widget build(BuildContext context) {
    return LayoutBuilder(builder: (context, box) {
      if (!coIsExpanded(box.maxWidth)) return showDetail ? detail(context, false) : list(context, false);
      final divider = CoTokens.color.divider.resolve(context);
      final dpr = MediaQuery.devicePixelRatioOf(context);
      return Row(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
        SizedBox(width: coListPaneWidth(box.maxWidth), child: list(context, true)),
        Container(width: (_a.divider * dpr).ceilToDouble() / dpr, color: divider),
        Expanded(child: showDetail ? detail(context, true) : (placeholder ?? const SizedBox.shrink())),
      ]);
    });
  }
}

/// 侧边导航栏（COUINavigationRailView，spec 03 §9）：中 / 大屏把一级导航从底栏移到左侧竖栏。宽 72dp，项 64dp 见方，图标 24dp、
/// 文字 10dp（不随系统字号）、文字顶距 2dp；选中项底是 8dp 圆角的 fill8〔推〕、图标换实心；右侧 0.33dp 分割线。[header] 放在项上方。
class CoNavigationRail extends StatelessWidget {
  const CoNavigationRail({super.key, required this.items, required this.selectedIndex, required this.onSelect, this.header});

  final List<CoNavItem> items;
  final int selectedIndex;
  final ValueChanged<int> onSelect;
  final Widget? header;

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    final c = CoTokens.color;
    final pad = MediaQuery.viewPaddingOf(context);
    final dpr = MediaQuery.devicePixelRatioOf(context);
    final rtl = Directionality.of(context) == TextDirection.rtl;
    final side = BorderSide(color: c.divider.of(dark), width: (_a.divider * dpr).ceilToDouble() / dpr);
    return DecoratedBox(
      decoration: BoxDecoration(border: rtl ? Border(left: side) : Border(right: side)),
      child: SizedBox(
        width: _a.railWidth,
        child: Padding(
          padding: EdgeInsets.only(top: pad.top + _a.railTop, bottom: pad.bottom + _a.railBottom),
          child: Column(children: [
            ?header,
            for (var i = 0; i < items.length; i++) ...[
              if (i > 0 || header != null) SizedBox(height: _a.railItemGap),
              _RailItem(items[i], i == selectedIndex, () {
                if (items[i].enabled) onSelect(i);
              }),
            ],
          ]),
        ),
      ),
    );
  }
}

class _RailItem extends StatelessWidget {
  const _RailItem(this.item, this.selected, this.onTap);

  final CoNavItem item;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    final c = CoTokens.color;
    final n = CoTokens.floatingNavBar;
    final tint = (item.enabled ? c.label1 : c.label3).of(dark);
    final label = (!item.enabled ? c.label3 : (selected ? c.label1 : c.label1Variant)).of(dark);
    return Semantics(
      selected: selected,
      button: true,
      label: item.label,
      excludeSemantics: true,
      onTap: item.enabled ? onTap : null,
      child: GestureDetector(
        behavior: HitTestBehavior.opaque,
        onTap: onTap,
        child: AnimatedContainer(
          duration: selected ? n.iconFadeIn : n.iconFadeOut,
          width: _a.railItem,
          height: _a.railItem,
          decoration: BoxDecoration(color: selected ? c.fill8.of(dark) : c.fill8.of(dark).withValues(alpha: 0), borderRadius: BorderRadius.circular(_a.railItemRadius)),
          child: Column(mainAxisAlignment: MainAxisAlignment.center, children: [
            SizedBox.square(
              dimension: _a.railIcon,
              child: AnimatedCrossFade(
                duration: n.iconFadeIn,
                reverseDuration: n.iconFadeOut,
                crossFadeState: selected ? CrossFadeState.showSecond : CrossFadeState.showFirst,
                firstChild: item.icon(false, tint),
                secondChild: item.icon(true, tint),
              ),
            ),
            SizedBox(height: _a.railTextTop),
            Text(item.label,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                textAlign: TextAlign.center,
                textScaler: TextScaler.noScaling,
                style: TextStyle(fontSize: _a.railText, fontWeight: FontWeight.w500, color: label)),
          ]),
        ),
      ),
    );
  }
}
