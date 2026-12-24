import 'package:flutter/widgets.dart';

import '../theme.dart';
import '../runtime.dart';
import '../tokens.g.dart';
import 'floating_navigation_bar.dart' show CoFloatingNavigationBar, CoNavItem;
import 'layout.dart';

final _a = CoTokens.adaptive;

/// 侧边窗格（spec 03 §9）：中屏覆盖、大屏推开内容。content 接收工具栏起始预留宽度；紧凑窗口只显示内容。
class CoSidePane extends StatelessWidget {
  const CoSidePane({super.key, required this.open, required this.onOpenChange, required this.pane, required this.content, this.overlay, this.toggle});

  final bool open;
  final ValueChanged<bool> onOpenChange;
  final Widget pane;
  final Widget Function(BuildContext context, double toolbarStartInset) content;
  final bool? overlay;
  final Widget Function(BuildContext context, bool open, VoidCallback onToggle)? toggle;

  @override
  Widget build(BuildContext context) => LayoutBuilder(builder: (context, box) {
    if (box.maxWidth < _a.breakpoint || box.maxHeight < _a.sidePaneMediumHeight) return content(context, 0);
    final covering = overlay ?? box.maxHeight < _a.sidePaneExpandedHeight;
    return TweenAnimationBuilder<double>(
      tween: Tween(begin: open ? 1 : 0, end: open ? 1 : 0),
      duration: CoMotion.reduced ? Duration.zero : _a.sidePaneDuration,
      curve: _a.sidePaneEase.curve,
      builder: (context, p, _) {
        final mask = CoTokens.color.scrim.resolve(context);
        final rtl = Directionality.of(context) == TextDirection.rtl;
        return ClipRect(child: Stack(fit: StackFit.expand, children: [
          Padding(padding: EdgeInsetsDirectional.only(start: covering ? 0 : _a.sidePaneWidth * p), child: content(context, toggle == null ? 0 : _a.sidePaneContentInset * (1 - p))),
          if (covering && p > 0) Semantics(label: '关闭侧边窗格', button: true, child: GestureDetector(
            behavior: HitTestBehavior.opaque,
            onTap: () => onOpenChange(false),
            child: ColoredBox(color: mask.withValues(alpha: mask.a * p)),
          )),
          if (p > 0) Align(alignment: AlignmentDirectional.centerStart, child: Transform.translate(
            offset: Offset((rtl ? 1 : -1) * _a.sidePaneWidth * (1 - p), 0),
            child: SizedBox(width: _a.sidePaneWidth, height: box.maxHeight, child: pane),
          )),
          if (toggle != null) PositionedDirectional(start: _a.sidePaneButtonStart, top: _a.sidePaneButtonTop,
            width: _a.sidePaneButtonSize, height: _a.sidePaneButtonSize, child: toggle!(context, open, () => onOpenChange(!open))),
        ]));
      },
    );
  });
}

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

/// 一级导航侧栏（spec 13 §1，排布同网页 Sidebar）：展开与宽屏窗口把一级导航放在左侧，宽 224dp。项高按触控密度取 48dp、圆角 12dp，
/// 24dp 图标加 16 号名称；选中项 fill8 底、实心图标、主题色图标和文字。[header] 放在项上方（如应用名）。
/// 右侧像竖栏一样画 0.33dp 分割线，避开状态栏与导航条，项多时在栏内滚动。
class CoNavigationSidebar extends StatelessWidget {
  const CoNavigationSidebar({super.key, required this.items, required this.selectedIndex, required this.onSelect, this.header})
      : _collapsed = false, _onToggle = null;

  const CoNavigationSidebar._adaptive({
    required this.items, required this.selectedIndex, required this.onSelect, required this.header,
    required bool collapsed, required VoidCallback onToggle,
  }) : _collapsed = collapsed, _onToggle = onToggle;

  final bool _collapsed;
  final VoidCallback? _onToggle;
  final List<CoNavItem> items;
  final int selectedIndex;
  final ValueChanged<int> onSelect;
  final Widget? header;

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    final pad = MediaQuery.viewPaddingOf(context);
    final dpr = MediaQuery.devicePixelRatioOf(context);
    final rtl = Directionality.of(context) == TextDirection.rtl;
    final side = BorderSide(color: CoTokens.color.divider.of(dark), width: (_a.divider * dpr).ceilToDouble() / dpr);
    final horizontal = _collapsed ? (_a.railWidth - _a.railItem) / 2 : _a.sidebarPaddingH;
    final showHeader = !_collapsed && header != null;
    return DecoratedBox(
      decoration: BoxDecoration(border: rtl ? Border(left: side) : Border(right: side)),
      child: SizedBox(
        width: _collapsed ? _a.railWidth : _a.sidePaneWidth,
        child: SingleChildScrollView(
          padding: EdgeInsetsDirectional.only(
            start: (rtl ? pad.right : pad.left) + horizontal,
            end: horizontal,
            top: pad.top + _a.sidebarPaddingV,
            bottom: pad.bottom + _a.sidebarPaddingV,
          ),
          child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
            if (_onToggle case final callback?)
              Padding(
                padding: EdgeInsetsDirectional.only(start: _a.sidebarPaddingH - horizontal, bottom: _a.sidebarItemGap),
                child: Align(
                  alignment: AlignmentDirectional.centerStart,
                  child: _SidebarToggle(collapsed: _collapsed, onTap: callback),
                ),
              ),
            if (showHeader)
              Padding(
                padding: EdgeInsetsDirectional.only(start: _a.sidebarItemPaddingH, end: _a.sidebarItemPaddingH, bottom: _a.sidebarHeaderBottom),
                child: header,
              ),
            for (var i = 0; i < items.length; i++) ...[
              if (i > 0 || showHeader) SizedBox(height: _a.sidebarItemGap),
              _item(i),
            ],
          ]),
        ),
      ),
    );
  }

  Widget _item(int index) {
    final item = items[index];
    final selected = index == selectedIndex;
    void select() {
      if (item.enabled) onSelect(index);
    }
    return _collapsed ? _RailItem(item, selected, select) : _SidebarItem(item, selected, select);
  }
}

class _SidebarToggle extends StatefulWidget {
  const _SidebarToggle({required this.collapsed, required this.onTap});
  final bool collapsed;
  final VoidCallback onTap;

  @override
  State<_SidebarToggle> createState() => _SidebarToggleState();
}

class _SidebarToggleState extends State<_SidebarToggle> {
  bool _focusVisible = false;

  @override
  Widget build(BuildContext context) {
    final tint = CoTokens.color.label1.resolve(context);
    return Semantics(
      button: true,
      label: widget.collapsed ? '展开侧栏' : '折叠侧栏',
      onTap: widget.onTap,
      child: FocusableActionDetector(
        onShowFocusHighlight: (visible) => setState(() => _focusVisible = visible),
        actions: {
          ActivateIntent: CallbackAction<ActivateIntent>(onInvoke: (_) {
            widget.onTap();
            return null;
          }),
        },
        child: GestureDetector(
          behavior: HitTestBehavior.opaque,
          excludeFromSemantics: true,
          onTap: widget.onTap,
          child: Container(
            width: _a.sidebarItem,
            height: _a.sidebarItem,
            decoration: BoxDecoration(
              borderRadius: BorderRadius.circular(_a.sidebarItemRadius),
              border: _focusVisible ? Border.all(color: tint, width: CoTokens.desktop.focusWidth) : null,
            ),
            child: Center(child: Transform.flip(
              flipX: Directionality.of(context) == TextDirection.rtl,
              child: CustomPaint(size: Size.square(_a.railIcon), painter: _SidebarToggleIcon(tint, widget.collapsed)),
            )),
          ),
        ),
      ),
    );
  }
}

class _SidebarToggleIcon extends CustomPainter {
  const _SidebarToggleIcon(this.tint, this.collapsed);
  final Color tint;
  final bool collapsed;

  @override
  void paint(Canvas canvas, Size size) {
    canvas.save();
    canvas.scale(size.width / 24);
    final stroke = Paint()
      ..color = tint
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1.6
      ..strokeCap = StrokeCap.round;
    canvas.drawRRect(RRect.fromRectAndRadius(const Rect.fromLTWH(3, 5, 18, 14), const Radius.circular(2)), stroke);
    canvas.drawLine(const Offset(9, 5), const Offset(9, 19), stroke);
    final tip = collapsed ? 17.0 : 13.0;
    final tail = collapsed ? 13.0 : 17.0;
    canvas.drawLine(Offset(tail, 9), Offset(tip, 12), stroke);
    canvas.drawLine(Offset(tip, 12), Offset(tail, 15), stroke);
    canvas.restore();
  }

  @override
  bool shouldRepaint(_SidebarToggleIcon oldDelegate) => tint != oldDelegate.tint || collapsed != oldDelegate.collapsed;
}

class _SidebarItem extends StatelessWidget {
  const _SidebarItem(this.item, this.selected, this.onTap);

  final CoNavItem item;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    final c = CoTokens.color;
    final n = CoTokens.floatingNavBar;
    final tint = !item.enabled ? c.label3.of(dark) : (selected ? CoThemeColor.of(context).primaryText.of(dark) : c.label1.of(dark));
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
          height: _a.sidebarItem,
          padding: EdgeInsetsDirectional.symmetric(horizontal: _a.sidebarItemPaddingH),
          decoration: BoxDecoration(color: selected ? c.fill8.of(dark) : c.fill8.of(dark).withValues(alpha: 0), borderRadius: BorderRadius.circular(_a.sidebarItemRadius)),
          child: Row(children: [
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
            SizedBox(width: _a.sidebarIconGap),
            Expanded(child: Text(item.label, maxLines: 1, overflow: TextOverflow.ellipsis, style: CoTokens.list.title.toTextStyle(color: tint))),
          ]),
        ),
      ),
    );
  }
}

/// 按窗口宽度放一级导航（spec 13 §1，与网页 AppShell 的触控布局相同）：紧凑窗口用 [compactBar]（默认悬浮底栏，浮在内容上），
/// 中等窗口用 72dp 竖栏（[CoNavigationRail]），展开与宽屏用 224dp 侧栏（[CoNavigationSidebar]），竖栏和侧栏把内容推到右侧。
/// 侧栏可手动折叠为竖栏。切换分级或折叠时内容留在原处，滚动位置、输入和选中状态不丢。[builder] 收到窗口宽度，用来算页边距与按钮宽度（[coButtonWidth]）。
class CoAdaptiveNavigation extends StatefulWidget {
  const CoAdaptiveNavigation({super.key, required this.items, required this.selectedIndex, required this.onSelect, required this.builder, this.header, this.compactBar});

  final List<CoNavItem> items;
  final int selectedIndex;
  final ValueChanged<int> onSelect;
  final Widget Function(BuildContext context, double windowWidth) builder;
  final Widget? header;

  /// 紧凑窗口贴底浮在内容上的导航，默认 [CoFloatingNavigationBar]。
  final Widget? compactBar;

  @override
  State<CoAdaptiveNavigation> createState() => _CoAdaptiveNavigationState();
}

class _CoAdaptiveNavigationState extends State<CoAdaptiveNavigation> {
  // 内容在 Stack 和 Row 之间换位置时靠它保留状态
  final _content = GlobalKey();
  bool _sidebarCollapsed = false;

  @override
  Widget build(BuildContext context) => LayoutBuilder(builder: (context, box) {
    final width = box.maxWidth;
    final windowClass = coWindowClass(width);
    final content = KeyedSubtree(key: _content, child: Builder(builder: (context) => widget.builder(context, width)));
    if (windowClass == CoWindowClass.compact) {
      return Stack(fit: StackFit.expand, children: [
        content,
        Align(
          alignment: Alignment.bottomCenter,
          child: widget.compactBar ?? CoFloatingNavigationBar(items: widget.items, selectedIndex: widget.selectedIndex, onSelect: widget.onSelect),
        ),
      ]);
    }
    return Row(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      if (windowClass == CoWindowClass.medium)
        CoNavigationRail(items: widget.items, selectedIndex: widget.selectedIndex, onSelect: widget.onSelect, header: widget.header)
      else
        CoNavigationSidebar._adaptive(
          items: widget.items, selectedIndex: widget.selectedIndex, onSelect: widget.onSelect, header: widget.header,
          collapsed: _sidebarCollapsed, onToggle: () => setState(() => _sidebarCollapsed = !_sidebarCollapsed),
        ),
      Expanded(child: content),
    ]);
  });
}
