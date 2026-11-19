import 'package:flutter/widgets.dart';
import 'package:flutter/semantics.dart';

import '../theme.dart';
import '../tokens.g.dart';
import 'number_picker.dart';

final _t = CoTokens.dateTimePicker;
final _p = CoTokens.picker;

/// 组合选择器的外框：各列关掉自己的线，由这里画中心 ±24dp 两条通栏线，左右缩进 16dp（[inset] 为 false 时不缩进，12 小时制时间选择器）。
/// 外框占满可用宽度（COUI 的选择器都是 match_parent），各列作为一组水平居中；宽度不够时整组等比缩小。
class _PickerFrame extends StatelessWidget {
  const _PickerFrame({required this.children, this.inset = true});

  final List<Widget> children;
  final bool inset;

  @override
  Widget build(BuildContext context) {
    return CustomPaint(
      painter: _LinesPainter(_p.line.resolve(context), inset, MediaQuery.devicePixelRatioOf(context)),
      child: LayoutBuilder(builder: (context, box) {
        final row = SizedBox(height: _p.rowHeight * _p.rows, child: Row(mainAxisSize: MainAxisSize.min, children: children));
        if (!box.hasBoundedWidth) return row;
        return SizedBox(width: box.maxWidth, height: _p.rowHeight * _p.rows, child: Center(child: FittedBox(fit: BoxFit.scaleDown, child: row)));
      }),
    );
  }
}

class _LinesPainter extends CustomPainter {
  _LinesPainter(this.color, this.inset, this.dpr);

  final Color color;
  final bool inset;
  final double dpr;

  @override
  void paint(Canvas canvas, Size size) {
    final cy = size.height / 2, i = inset ? _p.lineInset : 0.0;
    final paint = Paint()
      ..color = color
      ..strokeWidth = 1 / dpr;
    canvas.drawLine(Offset(i, cy - _p.bandHalf), Offset(size.width - i, cy - _p.bandHalf), paint);
    canvas.drawLine(Offset(i, cy + _p.bandHalf), Offset(size.width - i, cy + _p.bandHalf), paint);
  }

  @override
  bool shouldRepaint(_LinesPainter o) => o.color != color || o.inset != inset || o.dpr != dpr;
}

/// 列顺序（COUIDatePicker 按 getBestDateTimePattern("yyyyMMMMdd")）：中日韩年月日，美式英语月日年，其他语言日月年。
List<String> coDateOrder(Locale locale) => switch (locale.languageCode) {
      'zh' || 'ja' || 'ko' || 'hu' || 'lt' => const ['y', 'M', 'd'],
      'en' when locale.countryCode == null || locale.countryCode == 'US' => const ['M', 'd', 'y'],
      _ => const ['d', 'M', 'y'],
    };

const _enMonths = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
const _enWeek = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];
const _zhWeek = ['周一', '周二', '周三', '周四', '周五', '周六', '周日'];
const _jaWeek = ['(月)', '(火)', '(水)', '(木)', '(金)', '(土)', '(日)'];

bool _cjk(Locale l) => l.languageCode == 'zh' || l.languageCode == 'ja';
String _year(int y, Locale l) => _cjk(l) ? '$y年' : (l.languageCode == 'ko' ? '$y년' : '$y');
String _month(int m, Locale l) => _cjk(l) ? '$m月' : (l.languageCode == 'ko' ? '$m월' : _enMonths[m - 1]);
String _day(int d, Locale l) => _cjk(l) ? '$d日' : (l.languageCode == 'ko' ? '$d일' : '$d');
int _daysIn(int y, int m) => DateTime(y, m + 1, 0).day;
DateTime _clampDate(DateTime d, DateTime a, DateTime b) => d.isBefore(a) ? a : (d.isAfter(b) ? b : d);

/// 日期选择器（COUIDatePicker，spec 05 §8）：年 96dp、月 96dp、日 62dp 三列，高 135dp；列序随语言变化。
/// 月、日在边界年份收窄范围且不循环；月份变短时日期自动收到当月最后一天。[min] / [max] 默认 1900-01-01 … 2100-12-31。
class CoDatePicker extends StatelessWidget {
  CoDatePicker({super.key, required this.date, required this.onChanged, DateTime? min, DateTime? max, this.locale, this.enabled = true})
      : min = min ?? DateTime(_t.yearMin, 1, 1),
        max = max ?? DateTime(_t.yearMax, 12, 31);

  final DateTime date, min, max;
  final ValueChanged<DateTime> onChanged;
  final Locale? locale;
  final bool enabled;

  @override
  Widget build(BuildContext context) {
    final l = locale ?? Localizations.maybeLocaleOf(context) ?? const Locale('zh');
    final d = _clampDate(DateTime(date.year, date.month, date.day), min, max);
    final mFirst = d.year == min.year ? min.month : 1, mLast = d.year == max.year ? max.month : 12;
    final atMinMonth = d.year == min.year && d.month == min.month, atMaxMonth = d.year == max.year && d.month == max.month;
    final dFirst = atMinMonth ? min.day : 1, dLast = atMaxMonth ? max.day : _daysIn(d.year, d.month);
    void emit(int y, int m, int day) => onChanged(_clampDate(DateTime(y, m, day.clamp(1, _daysIn(y, m))), min, max));
    Widget col(String c) => switch (c) {
          'y' => SizedBox(
              width: _t.yearWidth,
              child: CoNumberPicker(value: d.year, min: min.year, max: max.year, onChanged: (v) => emit(v, d.month, d.day), format: (v) => _year(v, l), showDivider: false, enabled: enabled)),
          'M' => SizedBox(
              width: _t.monthWidth,
              child: CoNumberPicker(
                  value: d.month, min: mFirst, max: mLast, wrap: mFirst == 1 && mLast == 12, onChanged: (v) => emit(d.year, v, d.day), format: (v) => _month(v, l), showDivider: false, enabled: enabled)),
          _ => SizedBox(
              width: _t.dayWidth,
              child: CoNumberPicker(
                  value: d.day,
                  min: dFirst,
                  max: dLast,
                  wrap: dFirst == 1 && dLast == _daysIn(d.year, d.month),
                  onChanged: (v) => emit(d.year, d.month, v),
                  format: (v) => _day(v, l),
                  showDivider: false, enabled: enabled)),
        };
    return _PickerFrame(children: [for (final c in coDateOrder(l)) col(c)]);
  }
}

/// 时间选择器（COUITimePicker 的时、分部分）：时、分各 62dp，12 小时制多一列上 / 下午 62dp、分割线不缩进；24 小时制两位补零。
/// 布局固定 LTR（与 COUI 一致）。[minuteStep] 传 5 就是每 5 分钟一格。[use24Hour] 默认跟随系统（MediaQuery.alwaysUse24HourFormat）。
class CoTimePicker extends StatelessWidget {
  const CoTimePicker({super.key, required this.hour, required this.minute, required this.onChanged, this.use24Hour, this.minuteStep = 1, this.amPm = const ['上午', '下午']});

  final int hour, minute;
  final void Function(int hour, int minute) onChanged;
  final bool? use24Hour;
  final int minuteStep;
  final List<String> amPm;

  @override
  Widget build(BuildContext context) {
    final h24 = use24Hour ?? MediaQuery.alwaysUse24HourFormatOf(context);
    return Directionality(
      textDirection: TextDirection.ltr,
      child: _PickerFrame(inset: h24, children: _timeColumns(hour, minute, onChanged, h24, minuteStep, amPm)),
    );
  }
}

/// COUITimeLimitPicker 的无单位文字形态：时分列各 76dp，使用时刻范围，24 小时制补零。
class CoTimeLimitPicker extends StatelessWidget {
  const CoTimeLimitPicker({super.key, required this.hour, required this.minute, required this.onChanged, this.use24Hour,
    this.amPm = const ['上午', '下午'], this.amPmFirst = true, this.showLabels = false, this.showUnits = false, this.enabled = true,
    this.hourLabel = '小时', this.minuteLabel = '分钟', this.hourUnit = '时', this.minuteUnit = '分'});
  final int hour, minute;
  final void Function(int hour, int minute) onChanged;
  final bool? use24Hour;
  final List<String> amPm;
  final bool amPmFirst;
  final bool showLabels, showUnits, enabled;
  final String hourLabel, minuteLabel, hourUnit, minuteUnit;
  @override
  Widget build(BuildContext context) {
    if (hour < 0 || hour > 23 || minute < 0 || minute > 59 || amPm.length != 2) throw ArgumentError('时间或上下午标签无效');
    final h24 = use24Hour ?? MediaQuery.alwaysUse24HourFormatOf(context), t = CoTokens.timeLimitPicker;
    String utterance(int h, int m) => '${h24 ? '' : '${amPm[h ~/ 12]}，'}${h24 ? h.toString().padLeft(2, '0') : (h + 11) % 12 + 1}$hourUnit，${m.toString().padLeft(2, '0')}$minuteUnit';
    void stopped(int h, int m) => SemanticsService.sendAnnouncement(View.of(context), utterance(h, m), TextDirection.ltr);
    final color = (enabled ? _p.selectedColor : CoTokens.color.label3).resolve(context);
    Widget label(String text, {bool bold = false}) => ExcludeSemantics(child: Text(text, textScaler: TextScaler.noScaling,
      style: TextStyle(fontSize: t.unitSize, color: color, fontWeight: bold ? FontWeight.bold : FontWeight.normal)));
    final period = SizedBox(width: _t.ampmWidth, child: CoNumberPicker(value: hour ~/ 12, min: 0, max: 1,
      onChanged: (v) => onChanged(hour % 12 + v * 12, minute), format: (v) => amPm[v], showDivider: false,
      enabled: enabled, semanticLabel: '上午或下午', onScrollStopped: (v) => stopped(hour % 12 + v * 12, minute)));
    return Semantics(enabled: enabled, value: utterance(hour, minute), child: Directionality(textDirection: TextDirection.ltr,
      child: _PickerFrame(children: [
      if (!h24 && amPmFirst) period,
      SizedBox(width: t.columnWidth, child: CoNumberPicker(value: h24 ? hour : (hour + 11) % 12 + 1, min: h24 ? 0 : 1, max: h24 ? 23 : 12,
        onChanged: (v) => onChanged(h24 ? v : v % 12 + hour ~/ 12 * 12, minute), wrap: true,
        format: (v) => h24 ? '$v'.padLeft(2, '0') : '$v', showDivider: false, enabled: enabled, unitText: showUnits ? hourUnit : null,
        semanticLabel: hourLabel, onScrollStopped: (v) => stopped(h24 ? v : v % 12 + hour ~/ 12 * 12, minute))),
      if (showLabels) SizedBox(width: t.labelWidth - t.labelOverlap,
        child: OverflowBox(alignment: Alignment.centerRight, maxWidth: t.labelWidth, child: label(hourLabel, bold: true))),
      SizedBox(width: t.columnWidth, child: CoNumberPicker(value: minute, min: 0, max: 59, onChanged: (v) => onChanged(hour, v), wrap: true,
        format: (v) => '$v'.padLeft(2, '0'), showDivider: false, enabled: enabled, unitText: showUnits ? minuteUnit : null,
        semanticLabel: minuteLabel, onScrollStopped: (v) => stopped(hour, v))),
      if (showLabels) Padding(padding: EdgeInsets.only(left: t.minuteLabelPadding), child: label(minuteLabel)),
      if (!h24 && !amPmFirst) period,
    ])));
  }
}

/// 日期 + 时间选择器（COUITimePicker 完整形态）：日期列 150dp 显示"M月d日 周几"，当天显示"今天"，后接时、分（与可选上 / 下午）。
/// 日期列范围是 [min]–[max]，默认前后各一年。
class CoDateTimePicker extends StatelessWidget {
  CoDateTimePicker({
    super.key,
    required this.value,
    required this.onChanged,
    DateTime? min,
    DateTime? max,
    this.use24Hour,
    this.minuteStep = 1,
    this.todayLabel = '今天',
    this.amPm = const ['上午', '下午'],
    this.locale,
  })  : min = min ?? DateTime(DateTime.now().year - 1, DateTime.now().month, DateTime.now().day),
        max = max ?? DateTime(DateTime.now().year + 1, DateTime.now().month, DateTime.now().day);

  final DateTime value, min, max;
  final ValueChanged<DateTime> onChanged;
  final bool? use24Hour;
  final int minuteStep;
  final String todayLabel;
  final List<String> amPm;
  final Locale? locale;

  @override
  Widget build(BuildContext context) {
    final l = locale ?? Localizations.maybeLocaleOf(context) ?? const Locale('zh');
    final h24 = use24Hour ?? MediaQuery.alwaysUse24HourFormatOf(context);
    final start = DateTime.utc(min.year, min.month, min.day);
    final days = DateTime.utc(max.year, max.month, max.day).difference(start).inDays;
    final idx = DateTime.utc(value.year, value.month, value.day).difference(start).inDays.clamp(0, days);
    final now = DateTime.now();
    String label(int i) {
      final d = start.add(Duration(days: i));
      if (d.year == now.year && d.month == now.month && d.day == now.day) return todayLabel;
      final w = d.weekday - 1;
      return switch (l.languageCode) {
        'zh' => '${d.month}月${d.day}日 ${_zhWeek[w]}',
        'ja' => '${d.month}月${d.day}日${_jaWeek[w]}',
        _ => '${_enWeek[w]}, ${_enMonths[d.month - 1]} ${d.day}',
      };
    }

    DateTime at(int dayIndex, int h, int m) {
      final d = start.add(Duration(days: dayIndex));
      return DateTime(d.year, d.month, d.day, h, m);
    }

    return Directionality(
      textDirection: TextDirection.ltr,
      child: _PickerFrame(inset: h24, children: [
        SizedBox(
          width: _t.dateWidth,
          child: CoNumberPicker(value: idx, min: 0, max: days, format: label, showDivider: false, onChanged: (i) => onChanged(at(i, value.hour, value.minute))),
        ),
        ..._timeColumns(value.hour, value.minute, (h, m) => onChanged(at(idx, h, m)), h24, minuteStep, amPm),
      ]),
    );
  }
}

List<Widget> _timeColumns(int hour, int minute, void Function(int, int) onChanged, bool h24, int minuteStep, List<String> amPm) {
  final step = minuteStep.clamp(1, 30);
  String two(int v) => v.toString().padLeft(2, '0');
  final pm = hour >= 12;
  return [
    if (!h24) ...[
      SizedBox(
          width: _t.ampmWidth,
          child: CoNumberPicker(value: pm ? 1 : 0, min: 0, max: 1, format: (v) => amPm[v], showDivider: false, onChanged: (v) => onChanged(hour % 12 + v * 12, minute))),
      SizedBox(
          width: _t.hourWidth,
          child: CoNumberPicker(
              value: (hour + 11) % 12 + 1, min: 1, max: 12, wrap: true, showDivider: false, onChanged: (v) => onChanged(v % 12 + (pm ? 12 : 0), minute))),
    ] else
      SizedBox(width: _t.hourWidth, child: CoNumberPicker(value: hour, min: 0, max: 23, wrap: true, format: two, showDivider: false, onChanged: (v) => onChanged(v, minute))),
    SizedBox(
        width: _t.minuteWidth,
        child: CoNumberPicker(
            value: minute ~/ step, min: 0, max: 59 ~/ step, wrap: true, format: (v) => two(v * step), showDivider: false, onChanged: (v) => onChanged(hour, v * step))),
  ];
}
