import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:material_ui/material_ui.dart' show Icons;
import 'package:flutter/widgets.dart';

/// 日期与输入：Chip 标签切换三组控件（月历 / 时刻 / 数字键盘），下面是当前选择的汇总。
/// 页面结构：顶栏随滚动显出渐变模糊；标签栏和内容都在同一个滚动列表里，卡片之间按 DESIGN §6.1 留 12dp 以上。
class ControlsDemo extends StatefulWidget {
  const ControlsDemo({super.key});

  @override
  State<ControlsDemo> createState() => _ControlsDemoState();
}

class _ControlsDemoState extends State<ControlsDemo> {
  static const _views = ['日历', '时刻', '数字键盘'];
  final _scroll = ScrollController();
  int _tab = 0;
  DateTime _date = DateTime.now();
  late DateTime _month = DateTime(_date.year, _date.month);
  int _hour = 8, _minute = 30;
  String _digits = '';
  bool _expanded = true;

  @override
  void dispose() {
    _scroll.dispose();
    super.dispose();
  }

  String get _time => '${_hour.toString().padLeft(2, '0')}:${_minute.toString().padLeft(2, '0')}';

  // 三页高度不同：月历 = 上下 16 + 标题 32 + 星期 40 + 6 行 × 40，数字键盘与它同高，时刻 = 滚轮 + 上下 16。
  // 切换时容器高度按展开分组的 400ms 曲线过渡，下面的汇总卡片跟着移动，不留空白
  double _pageHeight(int tab) {
    final t = CoTokens.calendar, p = CoTokens.picker;
    return tab == 1 ? p.rowHeight * p.rows + CoTokens.list.paddingH * 2 : t.marginV * 2 + t.headerHeight + t.weekHeight + t.dayHeight * 6;
  }

  // 容器高度在过渡中可能比页面矮：页面按自身高度排版、顶端对齐，超出部分被裁掉
  Widget _page(BuildContext context, int tab) => ClipRect(child: OverflowBox(alignment: Alignment.topCenter, minHeight: 0, maxHeight: double.infinity, child: switch (tab) {
    0 => CoCard(contentPadding: EdgeInsets.zero, child: CoCalendarPicker(date: _date, month: _month,
      onChanged: (v) => setState(() => _date = v), onMonthChanged: (v) => setState(() => _month = v))),
    // 选择器左右再留 16dp：分割线距卡片边 32dp，同时钟新建闹钟（PJZ110 17.0.1.202 截图量得）
    1 => CoCard(contentPadding: EdgeInsets.all(CoTokens.list.paddingH), child: CoTimeLimitPicker(hour: _hour, minute: _minute,
      showUnits: true, use24Hour: true, onChanged: (h, m) => setState(() { _hour = h; _minute = m; }))),
    _ => SizedBox(height: _pageHeight(2), child: _Keypad(digits: _digits, onChanged: (v) => setState(() => _digits = v))),
  }));

  @override
  Widget build(BuildContext context) {
    final pad = MediaQuery.paddingOf(context);
    final l = CoTokens.list;
    return ColoredBox(color: CoTokens.color.bgGrouped.resolve(context), child: Stack(children: [
      ListView(controller: _scroll, padding: EdgeInsets.only(top: pad.top + CoTokens.topBar.height + 8, bottom: pad.bottom + l.listBottomPadding), children: [
        CoChipTabBar(tabs: _views, selectedIndex: _tab, onSelected: (v) => setState(() => _tab = v)),
        SizedBox(height: l.groupTop),
        TweenAnimationBuilder<double>(tween: Tween(end: _pageHeight(_tab)), duration: CoTokens.expandableList.duration, curve: CoTokens.expandableList.ease.curve,
          builder: (context, h, child) => SizedBox(height: h, child: child),
          child: CoChipTabPages(selectedIndex: _tab, pageCount: _views.length, pageBuilder: _page)),
        SizedBox(height: l.groupTop),
        CoExpandableListGroup(title: '当前选择', expanded: _expanded, onExpandedChange: (v) => setState(() => _expanded = v), children: [
          CoListItem(title: '日期', position: CoCardPosition.middle, trailing: CoTrailingStatus('${_date.year}年${_date.month}月${_date.day}日', arrow: false)),
          CoListItem(title: '时刻', position: CoCardPosition.middle, trailing: CoTrailingStatus(_time, arrow: false)),
          CoListItem(title: '数字', position: CoCardPosition.tail, trailing: CoTrailingStatus(_digits.isEmpty ? '未输入' : _digits, arrow: false)),
        ]),
      ]),
      Align(alignment: Alignment.topCenter, child: CoTopBar(title: '日期与输入', controller: _scroll,
        navigation: CoBarAction(semanticLabel: '返回', icon: CoBackIcon.new, onTap: () => Navigator.of(context).pop()))),
    ]));
  }
}

/// 数字键盘的典型场景是锁屏密码：深色壁纸上的白字键盘，开光效和逐键入场（COUINumericKeyboard 的 lightEffect）。
/// 壁纸是普通图片区域，不是卡片；按示例固定用深色主题，亮色页面里也能看清白光。
class _Keypad extends StatelessWidget {
  const _Keypad({required this.digits, required this.onChanged});
  final String digits;
  final ValueChanged<String> onChanged;

  @override
  Widget build(BuildContext context) {
    final dots = CoTokens.redDot.dot * 2;
    return Padding(padding: EdgeInsets.symmetric(horizontal: CoTokens.list.cardMarginH), child: ClipPath(clipper: ShapeBorderClipper(shape: coSmoothShape(CoTokens.list.cardRadius)),
      child: DecoratedBox(
        decoration: const BoxDecoration(gradient: LinearGradient(begin: Alignment.topLeft, end: Alignment.bottomRight,
          colors: [Color(0xFF1B2A49), Color(0xFF3A1C71), Color(0xFF0F2027)])),
        child: CoTheme(dark: true, child: Builder(builder: (context) => Column(children: [
          const SizedBox(height: 20),
          // 已输入的位数用圆点表示（密码不回显），最多 6 位
          Semantics(label: '已输入 ${digits.length} 位', child: Row(mainAxisAlignment: MainAxisAlignment.center, children: [
            for (var i = 0; i < 6; i++) Padding(padding: EdgeInsets.symmetric(horizontal: dots / 2), child: AnimatedContainer(
              duration: CoTokens.calendar.selectionEnter, width: dots, height: dots,
              decoration: BoxDecoration(shape: BoxShape.circle, color: i < digits.length ? const Color(0xFFFFFFFF) : const Color(0x00FFFFFF),
                border: Border.all(color: const Color(0xCCFFFFFF), width: 1)))),
          ])),
          const SizedBox(height: 16),
          Expanded(child: CoNumericKeyboard(lightEffect: true, animateEntry: true,
            onDigit: (v) { if (digits.length < 6) onChanged('$digits$v'); },
            rightActionLabel: '删除', rightAction: digits.isEmpty ? null : Icon(Icons.backspace_outlined, size: CoTokens.topBar.iconSize, color: CoTokens.color.label1.resolve(context)),
            onRightAction: digits.isEmpty ? null : () => onChanged(digits.substring(0, digits.length - 1)))),
          const SizedBox(height: 16),
        ]))),
      )));
  }
}
