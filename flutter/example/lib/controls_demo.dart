import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';

class ControlsDemo extends StatefulWidget {
  const ControlsDemo({super.key});

  @override
  State<ControlsDemo> createState() => _ControlsDemoState();
}

class _ControlsDemoState extends State<ControlsDemo> {
  int _tab = 0;
  DateTime _date = DateTime.now();
  late DateTime _month = DateTime(_date.year, _date.month);
  int _hour = 8, _minute = 30;
  String _digits = '';
  bool _expanded = true;

  @override
  Widget build(BuildContext context) {
    final color = CoTokens.color;
    final views = ['日历', '时间', '数字键盘'];
    final time = '${_hour.toString().padLeft(2, '0')}:${_minute.toString().padLeft(2, '0')}';
    return ColoredBox(color: color.bgGrouped.resolve(context), child: Column(children: [
      CoTopBar(title: '日期与输入', controller: null,
        navigation: CoBarAction(semanticLabel: '返回', icon: CoBackIcon.new, onTap: () => Navigator.of(context).pop())),
      CoChipTabBar(tabs: views, selectedIndex: _tab, onSelected: (value) => setState(() => _tab = value)),
      Expanded(child: CoChipTabPages(selectedIndex: _tab, pageCount: views.length, pageBuilder: (context, tab) => ListView(
        key: PageStorageKey(views[tab]), padding: EdgeInsets.only(top: CoTokens.list.groupTop, bottom: MediaQuery.paddingOf(context).bottom), children: [
        if (tab == 0) CoCard(contentPadding: EdgeInsets.zero, child: CoCalendarPicker(date: _date, month: _month,
          onChanged: (value) => setState(() => _date = value), onMonthChanged: (value) => setState(() => _month = value))),
        if (tab == 1) CoCard(contentPadding: EdgeInsets.zero, child: CoTimeLimitPicker(hour: _hour, minute: _minute, showUnits: true,
          onChanged: (h, m) => setState(() { _hour = h; _minute = m; }))),
        if (tab == 2) CoCard(contentPadding: EdgeInsets.zero, child: Column(children: [
          Text(_digits.isEmpty ? '输入数字' : _digits, maxLines: 1, overflow: TextOverflow.ellipsis,
            style: CoTokens.type.headlineS.toTextStyle(color: color.label1.resolve(context))),
          CoNumericKeyboard(lightEffect: true, animateEntry: true, onDigit: (value) => setState(() => _digits += value.toString()),
            rightAction: _digits.isEmpty ? null : const Text('删除'),
            onRightAction: _digits.isEmpty ? null : () => setState(() => _digits = _digits.substring(0, _digits.length - 1))),
        ])),
        SizedBox(height: CoTokens.list.groupTop),
        CoExpandableListGroup(title: '当前选择', expanded: _expanded, onExpandedChange: (value) => setState(() => _expanded = value),
          children: [
            CoListItem(title: '日期', position: CoCardPosition.middle, trailing: CoTrailingStatus('${_date.year}年${_date.month}月${_date.day}日', arrow: false)),
            CoListItem(title: '时间', position: CoCardPosition.tail, trailing: CoTrailingStatus(time, arrow: false)),
          ]),
      ]))),
    ]));
  }
}
