import 'package:flutter/widgets.dart';

import '../shapes.dart';
import '../theme.dart';
import '../tokens.g.dart';
import 'button.dart';

/// 受控月历，参数取自 COUIDateMonthView。month 仅使用年份和月份，日期范围包含两端。
class CoCalendarPicker extends StatelessWidget {
  CoCalendarPicker({super.key, required this.date, required this.onChanged, required this.month, required this.onMonthChanged,
    DateTime? min, DateTime? max, DateTime? today, this.firstDayOfWeek = DateTime.monday})
      : min = min ?? DateTime(CoTokens.dateTimePicker.yearMin, 1, 1), max = max ?? DateTime(CoTokens.dateTimePicker.yearMax, 12, 31), today = today ?? DateTime.now();
  final DateTime date, month, min, max, today;
  final ValueChanged<DateTime> onChanged, onMonthChanged;
  final int firstDayOfWeek;
  DateTime _day(DateTime value) => DateTime(value.year, value.month, value.day);
  int _monthIndex(DateTime value) => value.year * 12 + value.month;
  bool _sameDay(DateTime a, DateTime b) => a.year == b.year && a.month == b.month && a.day == b.day;
  @override
  Widget build(BuildContext context) {
    final a = _day(min), b = _day(max), value = _day(date), t = CoTokens.calendar, c = CoTokens.color;
    if (a.isAfter(b) || value.isBefore(a) || value.isAfter(b) || firstDayOfWeek < 1 || firstDayOfWeek > 7 ||
        _monthIndex(month) < _monthIndex(a) || _monthIndex(month) > _monthIndex(b)) { throw ArgumentError('日历日期范围无效'); }
    final first = DateTime(month.year, month.month), offset = (first.weekday - firstDayOfWeek + 7) % 7;
    final primary = CoThemeColor.of(context).primary.resolve(context);
    const weekLabels = ['一', '二', '三', '四', '五', '六', '日'];
    return LayoutBuilder(builder: (context, constraints) => SingleChildScrollView(scrollDirection: Axis.horizontal,
      child: SizedBox(width: constraints.maxWidth.clamp(t.minWidth, t.maxWidth),
      child: Padding(padding: EdgeInsets.symmetric(horizontal: t.paddingH), child: Column(mainAxisSize: MainAxisSize.min, children: [
        Row(children: [
          CoButton(text: '上个月', size: CoButtonSize.small, type: CoButtonType.secondary,
            onPressed: _monthIndex(month) > _monthIndex(a) ? () => onMonthChanged(DateTime(month.year, month.month - 1)) : null),
          Expanded(child: Center(child: Text('${month.year}年${month.month}月', style: TextStyle(fontSize: t.titleSize, color: c.label1.resolve(context))))),
          CoButton(text: '下个月', size: CoButtonSize.small, type: CoButtonType.secondary,
            onPressed: _monthIndex(month) < _monthIndex(b) ? () => onMonthChanged(DateTime(month.year, month.month + 1)) : null),
        ]),
        Row(children: [for (var i = 0; i < 7; i++) Expanded(child: SizedBox(height: t.weekHeight, child: Center(child:
          Text(weekLabels[(firstDayOfWeek - 1 + i) % 7], style: TextStyle(fontSize: t.textSize, color: c.label2.resolve(context), fontWeight: FontWeight.bold)))))]),
        for (var row = 0; row < 6; row++) Row(children: [
          for (var col = 0; col < 7; col++) _cell(context, DateTime(first.year, first.month, 1 - offset + row * 7 + col), a, b, primary),
        ]),
      ])))));
  }
  Widget _cell(BuildContext context, DateTime day, DateTime min, DateTime max, Color primary) {
    final t = CoTokens.calendar, c = CoTokens.color;
    final active = day.month == month.month && day.year == month.year && !day.isBefore(min) && !day.isAfter(max);
    final inMonth = day.month == month.month && day.year == month.year;
    final selected = inMonth && _sameDay(day, date), current = inMonth && _sameDay(day, today);
    return Expanded(child: Semantics(button: true, selected: selected, enabled: active, label: '${day.year}年${day.month}月${day.day}日',
      child: GestureDetector(onTap: active ? () => onChanged(day) : null, behavior: HitTestBehavior.opaque,
        child: SizedBox(height: t.dayHeight, child: Center(child: Container(width: t.selectionDiameter, height: t.selectionDiameter,
          decoration: ShapeDecoration(color: selected ? primary : null,
            shape: (coCapsuleShape as OutlinedBorder).copyWith(side: BorderSide(width: t.todayStroke, color: current && !selected ? primary : const Color(0x00000000)))),
          child: Center(child: ExcludeSemantics(child: Text('${day.day}', style: TextStyle(fontSize: t.textSize,
            color: selected ? c.onPrimary.resolve(context) : !active ? c.label3.resolve(context) : current ? primary : c.label1.resolve(context)))))))))));
  }
}
